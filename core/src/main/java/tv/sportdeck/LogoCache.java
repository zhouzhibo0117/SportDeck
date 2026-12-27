package tv.sportdeck;

import java.io.*;

/** Retain encoded crests separately from photos. Stale bytes need a conditional GET before use. */
public final class LogoCache {
  static final String TEAM_BASE = "https://images.fotmob.com/image_resources/logo/teamlogo/";
  private static final String ESPN_RESIZE = "https://a.espncdn.com/combiner/i?img=/i/";
  // ESPN supplies these two competition badge formats through its image resizer.
  private static final java.util.regex.Pattern COMPETITION =
      java.util.regex.Pattern.compile(
          "(?:leaguelogos/soccer/500(?:-dark)?/[0-9]{1,16}|teamlogos/leagues/500(?:-dark)?/nba)[.]png(?:&w=500&h=500&transparent=true)?");

  private static int maxImage(String url) {
    // Three reviewed transparent New York marks are slightly larger than 512 KiB.
    return (SeasonMarks.allowed(url) ? 544 : 512) * 1024;
  }

  static final int DISK_MIB = 96;
  static final int DECODE_SIZE = 256;
  private static final java.util.regex.Pattern TEAM =
      java.util.regex.Pattern.compile("[0-9]{1,16}[.]png");
  private final Disk disk;

  public LogoCache(File folder) {
    this(new Disk(folder, DISK_MIB * 1024L * 1024));
  }

  LogoCache(Disk disk) {
    this.disk = disk;
  }

  public static boolean accepts(String url) {
    if (FootballCrests.flagAsset(url) != null
        || Web.trophy(url)
        || HistoricalTeams.allowed(url)
        || SeasonMarks.allowed(url)
        || ClubMarks.mapped(url)) return true;
    if (url != null && url.startsWith(ESPN_RESIZE))
      return COMPETITION.matcher(url.substring(ESPN_RESIZE.length())).matches();
    return url != null
        && (url.startsWith("https://a.espncdn.com/i/leaguelogos/")
            || url.startsWith("https://a.espncdn.com/i/teamlogos/")
            || url.startsWith(TEAM_BASE)
                && TEAM.matcher(url).region(TEAM_BASE.length(), url.length()).matches())
        && url.indexOf('?') < 0
        && url.indexOf('#') < 0
        && !url.contains("..")
        && url.endsWith(".png");
  }

  // Independent decoded image pools prevent a stadium photo from evicting the entire fixture list.
  static int decodedBudget(long heap, boolean logos) {
    long reserved = Math.min(20L << 20, heap / 12);
    return (int) (logos ? reserved : Math.min(24L << 20, heap / 5 - reserved));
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
      if (size <= 0 || size > maxImage(url) || size != in.available())
        throw new IOException("Corrupt logo");
      byte[] bytes = new byte[size];
      in.readFully(bytes);
      SeasonMarks.verify(url, bytes);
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
        || response.bytes.length > maxImage(url)) {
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

  public boolean clear() {
    return disk.clear();
  }

  long used() {
    return disk.used();
  }
}
