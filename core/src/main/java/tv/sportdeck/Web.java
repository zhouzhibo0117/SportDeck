package tv.sportdeck;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import javax.net.ssl.HttpsURLConnection;

/**
 * Fixed network boundary. No cookies, API secrets, cross-origin redirects or user-provided hosts.
 */
public final class Web {
  // The public schedule treats any Android token as a handset, even on Android TV.
  static final String USER_AGENT = "SportDeck (Linux; Television)";
  static final String COPA_TROPHY =
      "https://www.thesportsdb.com/images/icons/honours/Copa_America-trophy.png";
  private static final Set<String> MEDIA =
      new HashSet<>(
          Arrays.asList(
              "a.espncdn.com",
              "img.uefa.com",
              "images.fotmob.com",
              "www.stadiumguide.com",
              "editorial.uefa.com",
              "olvallee.twic.pics",
              "www.frosinonecalcio.com"));

  private static final java.util.regex.Pattern TROPHY =
      java.util.regex.Pattern.compile(
          "https://r2[.]thesportsdb[.]com/images/media/league/trophy/[a-zA-Z0-9]+[.]png/small");

  private static final java.util.regex.Pattern PORTRAIT =
      java.util.regex.Pattern.compile(
          "https://r2[.]thesportsdb[.]com/images/media/player/(cutout|thumb)/[a-zA-Z0-9]+[.](png|jpg|webp)/small");
  private static final java.util.regex.Pattern RECORD =
      java.util.regex.Pattern.compile(
          "https://www[.]thesportsdb[.]com/api/v1/json/123/((searchplayers[.]php[?]p=|searchteams[.]php[?]t=)([a-zA-Z0-9._+*-]|%[0-9a-fA-F]{2}){1,240}|lookuphonours[.]php[?]id=[0-9]{1,16})");

  public static boolean trophy(String address) {
    return address != null
        && (HonourArt.allowed(address)
            || address.startsWith("https://r2.thesportsdb.com/images/media/league/trophy/")
                && TROPHY.matcher(address).matches());
  }

  public static boolean allowed(String address, boolean media) {
    try {
      URI u = new URI(address);
      if (!"https".equals(u.getScheme()) || u.getRawUserInfo() != null || u.getPort() != -1)
        return false;
      if (media
          && (HonourArt.allowed(address)
              || SeasonMarks.allowed(address)
              || ClubMarks.digest(address) != null)) return true;
      if (media && "cdn.ssref.net".equals(u.getHost())) return HistoricalTeams.allowed(address);
      if (media && "cdn.nba.com".equals(u.getHost())) return NbaPortraits.allowed(address);
      if (media && "r2.thesportsdb.com".equals(u.getHost()))
        return TROPHY.matcher(address).matches() || PORTRAIT.matcher(address).matches();
      if (!media && "www.thesportsdb.com".equals(u.getHost()))
        return RECORD.matcher(address).matches();
      return media ? MEDIA.contains(u.getHost()) : "site.api.espn.com".equals(u.getHost());
    } catch (Exception e) {
      return false;
    }
  }

  public static final class Response {
    public final byte[] bytes;
    public final long cacheSeconds;

    final String tag, modified;

    Response(byte[] bytes, long ttl) {
      this(bytes, ttl, "", "");
    }

    Response(byte[] bytes, long ttl, String tag, String modified) {
      this.tag = LogoCache.header(tag);
      this.modified = LogoCache.header(modified);
      this.bytes = bytes;
      this.cacheSeconds = ttl;
    }
  }

  /** Use one working resolution for a portrait, from the roster thumbnail to the 248-unit duel. */
  public static boolean portrait(String url) {
    return url.startsWith("https://img.uefa.com/imgml/TP/players/")
        || url.startsWith("https://images.fotmob.com/image_resources/playerimages/")
        || url.startsWith("https://a.espncdn.com/i/headshots/")
        || NbaPortraits.allowed(url)
        || url.startsWith("https://r2.thesportsdb.com/images/media/player/");
  }

  public static String compactPortrait(String url) {
    String root = "https://a.espncdn.com";
    if (!url.startsWith(root + "/i/headshots/nba/players/full/") || !url.endsWith(".png"))
      return url;
    String id = url.substring(url.lastIndexOf('/') + 1, url.length() - 4);
    return id.matches("[0-9]{1,16}")
        ? root + "/combiner/i?img=" + url.substring(root.length()) + "&w=300&h=218"
        : url;
  }

  public static final class MissingImage extends IOException {
    MissingImage() {
      super("Missing image");
    }
  }

  private Web() {}

  public static Response get(String address, boolean media) throws IOException {
    return fetch(address, media, null);
  }

  public static Response logo(String address, LogoCache.Saved saved) throws IOException {
    if (!LogoCache.accepts(address)) throw new IOException("Not a supported logo");
    return fetch(address, true, saved != null && address.equals(saved.url) ? saved : null);
  }

  private static Response fetch(String address, boolean media, LogoCache.Saved prior)
      throws IOException {
    for (int i = 0; i < 3; i++) {
      if (!allowed(address, media)) throw new IOException("Source not allowed");
      HttpsURLConnection c = (HttpsURLConnection) new URL(address).openConnection();
      try {
        c.setConnectTimeout(5500);
        c.setReadTimeout(8500);
        c.setUseCaches(false);
        c.setInstanceFollowRedirects(false);
        c.setRequestProperty("User-Agent", USER_AGENT);
        c.setRequestProperty("Accept-Encoding", "gzip");
        c.setRequestProperty(
            "Accept",
            SeasonMarks.vector(address)
                ? "image/svg+xml"
                : media ? "image/png,image/jpeg,image/webp" : "application/json");
        if (!media) c.setRequestProperty("Cache-Control", "no-cache");
        if (prior != null) {
          if (!prior.response.tag.isEmpty())
            c.setRequestProperty("If-None-Match", prior.response.tag);
          else if (!prior.response.modified.isEmpty())
            c.setRequestProperty("If-Modified-Since", prior.response.modified);
        }
        int code = c.getResponseCode();
        if (code == 304 && prior != null && prior.canValidate())
          return prior.confirm(
              c.getHeaderField("Cache-Control"),
              c.getHeaderField("ETag"),
              c.getHeaderField("Last-Modified"));
        if (code >= 300 && code < 400 && c.getHeaderField("Location") != null) {
          if (HistoricalTeams.allowed(address)
              || SeasonMarks.allowed(address)
              || ClubMarks.mapped(address)) throw new IOException("Unexpected logo redirect");
          prior = null;
          String next = new URL(c.getURL(), c.getHeaderField("Location")).toString();
          if (NbaPortraits.allowed(address) || NbaPortraits.allowed(next))
            throw new IOException("Unexpected portrait redirect");
          address = next;
          continue;
        }
        if (media && (code == 404 || code == 410)) throw new MissingImage();
        if (code != 200) throw new IOException("HTTP " + code);
        if (media
            && (c.getContentType() == null
                || !c.getContentType().toLowerCase(Locale.US).startsWith("image/")))
          throw new IOException("Expected an image");
        try (InputStream raw = c.getInputStream();
            InputStream stream =
                "gzip".equalsIgnoreCase(c.getContentEncoding()) ? new GZIPInputStream(raw) : raw) {
          byte[] content = read(stream, media ? 5 * 1024 * 1024 : 6 * 1024 * 1024);
          if (NbaPortraits.allowed(address)) NbaPortraits.verify(address, content);
          SeasonMarks.verify(address, content);
          return new Response(
              content,
              ttl(c.getHeaderField("Cache-Control")),
              i == 0 ? c.getHeaderField("ETag") : null,
              i == 0 ? c.getHeaderField("Last-Modified") : null);
        }
      } finally {
        c.disconnect();
      }
    }
    throw new IOException("Too many redirects");
  }

  static long ttl(String control) {
    long max = 7 * 86400;
    if (control == null) return max;
    for (String part : control.toLowerCase(Locale.US).split(",")) {
      String v = part.trim();
      if (v.startsWith("no-cache")
          || v.equals("no-store")
          || v.equals("private")
          || v.startsWith("private=")) return 0;
      if (v.startsWith("max-age=")) {
        try {
          max = Math.max(0, Math.min(max, Long.parseLong(v.substring(8))));
        } catch (NumberFormatException ignored) {
          return 0;
        }
      }
    }
    return max;
  }

  static byte[] read(InputStream in, int limit) throws IOException {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    byte[] block = new byte[16384];
    for (int n; (n = in.read(block)) != -1; ) {
      if (Thread.currentThread().isInterrupted()) throw new InterruptedIOException();
      if (out.size() + n > limit) throw new IOException("Response exceeds limit");
      out.write(block, 0, n);
    }
    return out.toByteArray();
  }
}
