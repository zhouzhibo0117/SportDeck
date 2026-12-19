package tv.sportdeck;

import java.io.*;

/** Retain encoded crests separately from photos. Stale bytes need a conditional GET before use. */
public final class LogoCache {
  private static final int MAX_IMAGE = 512 * 1024;
  private final Disk disk;

  public LogoCache(File folder) {
    this(new Disk(folder, 32L * 1024 * 1024));
  }

  LogoCache(Disk disk) {
    this.disk = disk;
  }

  public static boolean accepts(String url) {
    return url != null
        && (url.startsWith("https://a.espncdn.com/i/leaguelogos/")
            || url.startsWith("https://a.espncdn.com/i/teamlogos/"))
        && url.indexOf('?') < 0
        && url.indexOf('#') < 0
        && !url.contains("..")
        && url.endsWith(".png");
  }

  static String header(String s) {
    if (s == null || s.length() > 512) return "";
    for (int i = 0; i < s.length(); i++) if (s.charAt(i) < 32 || s.charAt(i) > 126) return "";
    return s;
  }

  public static final class Saved {
    final String url;
    public final Web.Response response;
    public final long expires;

    Saved(String url, Web.Response response, long expires) {
      this.url = url;
      this.response = response;
      this.expires = expires;
    }

    public boolean fresh(long now) {
      return now < expires;
    }

    boolean canValidate() {
      return !response.tag.isEmpty() || !response.modified.isEmpty();
    }

    Web.Response confirm(String control, String tag, String modified) {
      return new Web.Response(
          response.bytes,
          control == null ? response.cacheSeconds : Web.ttl(control),
          tag == null ? response.tag : tag,
          modified == null ? response.modified : modified);
    }
  }

  public Saved get(String url, long now) {
    if (!accepts(url)) return null;
    Disk.Entry e = disk.read(url, now, true);
    if (e == null) return null;
    try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(e.data))) {
      String tag = in.readUTF(), modified = in.readUTF();
      int size = in.readInt();
      if (size <= 0 || size > MAX_IMAGE || size != in.available())
        throw new IOException("Corrupt logo");
      byte[] bytes = new byte[size];
      in.readFully(bytes);
      Web.Response result = new Web.Response(bytes, (e.expires - e.saved) / 1000, tag, modified);
      Saved saved = new Saved(url, result, e.expires);
      if (saved.fresh(now) || saved.canValidate()) return saved;
    } catch (IOException ignored) {
      // Incomplete records are cache misses.
    }
    disk.remove(url);
    return null;
  }

  /** Upgrades may already have a fresh copy in the photo store. Keep its original deadline. */
  public void migrate(String url, Disk.Entry entry) {
    put(url, new Web.Response(entry.data, (entry.expires - entry.saved) / 1000), entry.saved);
  }

  public void put(String url, Web.Response response, long now) {
    if (!accepts(url)) return;
    if (response.cacheSeconds <= 0
        || response.bytes.length == 0
        || response.bytes.length > MAX_IMAGE) {
      disk.remove(url);
      return;
    }
    ByteArrayOutputStream body = new ByteArrayOutputStream(response.bytes.length + 128);
    try (DataOutputStream out = new DataOutputStream(body)) {
      out.writeUTF(response.tag);
      out.writeUTF(response.modified);
      out.writeInt(response.bytes.length);
      out.write(response.bytes);
      disk.put(url, body.toByteArray(), now, response.cacheSeconds);
    } catch (IOException ignored) {
      // Keep the decoded bitmap available for this frame.
    }
  }

  public void remove(String url) {
    disk.remove(url);
  }

  public void clear() {
    disk.clear();
  }
}
