package tv.sportdeck;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;
import javax.net.ssl.HttpsURLConnection;

/** The address bulletin can nominate schedule roots only, never match pages or media hosts. */
final class JrsDirectory {
  static final String USER_AGENT = "SportDeck/0.7 (Linux; Television)";
  static final String FALLBACK = "https://www.jrs33.com/";
  static final long REFRESH_MS = 12 * 60 * 60 * 1000L, RETRY_MS = 10 * 60 * 1000L;
  private static final int LIMIT = 65536;
  private static final String HOST = "www[.]jrs[0-9]{2,4}[.]com";
  private static final Pattern ROOT = Pattern.compile("https://" + HOST + "/");
  private static final Pattern HIDDEN =
      Pattern.compile("(?is)<!--.*?-->|<(script|style|template)\\b[^>]*>.*?</\\1\\s*>");
  private static final Pattern GROUP = Pattern.compile("(?is)<ul\\b[^>]*>(.*?)</ul\\s*>");
  private static final Pattern DATE = Pattern.compile("\\[(20[0-9]{2}/[0-9]{2}/[0-9]{2})更新\\]");
  private static final Pattern LINK =
      Pattern.compile(
          "(?i)<a\\s+href\\s*=\\s*['\"]https?://(" + HOST + ")/?['\"][^>]*>\\s*\\1\\s*</a\\s*>");

  final long edition;
  final List<String> roots;

  private JrsDirectory(long edition, Collection<String> roots) {
    this.edition = edition;
    this.roots = Collections.unmodifiableList(new ArrayList<>(roots));
  }

  static boolean allowed(String url) {
    return url != null && ROOT.matcher(url).matches();
  }

  static JrsDirectory parse(String html) {
    long newest = 0;
    LinkedHashSet<String> result = new LinkedHashSet<>();
    if (html == null || html.length() > LIMIT) return new JrsDirectory(0, result);
    Matcher group = GROUP.matcher(HIDDEN.matcher(html).replaceAll(""));
    while (group.find()) {
      String block = group.group(1);
      Matcher date = DATE.matcher(block);
      if (!date.find()) continue;
      long stamp = Dates.parse(date.group(1).replace('/', '-') + "T00:00Z");
      if (stamp == 0 || stamp < newest) continue;
      Matcher links = LINK.matcher(block).region(date.end(), block.length());
      while (links.find()) {
        if (stamp > newest) {
          newest = stamp;
          result.clear();
        }
        if (result.size() < 3) result.add("https://" + links.group(1).toLowerCase(Locale.US) + "/");
      }
    }
    return new JrsDirectory(newest, result);
  }

  static JrsDirectory restore(long edition, String saved) {
    Set<String> roots = new LinkedHashSet<>();
    if (saved != null && saved.length() < 256)
      for (String url : saved.split(" ")) if (allowed(url) && roots.size() < 3) roots.add(url);
    return new JrsDirectory(roots.isEmpty() ? 0 : edition, roots);
  }

  List<String> candidates(String verified, boolean preferVerified) {
    Set<String> order = new LinkedHashSet<>();
    if (preferVerified && allowed(verified)) order.add(verified);
    order.addAll(roots);
    if (allowed(verified)) order.add(verified);
    order.add(FALLBACK);
    return new ArrayList<>(order);
  }

  static boolean due(long last, long now, boolean failed) {
    return last <= 0 || last > now || now - last >= (failed ? RETRY_MS : REFRESH_MS);
  }

  static JrsDirectory fetch() throws IOException {
    HttpsURLConnection connection =
        (HttpsURLConnection) new URL("https://www.jrs0.com/").openConnection();
    try {
      connection.setConnectTimeout(3500);
      connection.setReadTimeout(3500);
      connection.setUseCaches(false);
      connection.setInstanceFollowRedirects(false);
      connection.setRequestProperty("User-Agent", USER_AGENT);
      connection.setRequestProperty("Accept", "text/html");
      if (connection.getResponseCode() != 200 || connection.getContentLength() > LIMIT)
        throw new IOException("Address bulletin unavailable");
      try (InputStream in = connection.getInputStream();
          ByteArrayOutputStream out = new ByteArrayOutputStream()) {
        byte[] buffer = new byte[4096];
        long start = System.nanoTime();
        for (int n; (n = in.read(buffer)) != -1; ) {
          if (n + out.size() > LIMIT || System.nanoTime() - start > 5000000000L)
            throw new IOException("Address bulletin limit");
          out.write(buffer, 0, n);
        }
        return parse(new String(out.toByteArray(), StandardCharsets.UTF_8));
      }
    } finally {
      connection.disconnect();
    }
  }
}
