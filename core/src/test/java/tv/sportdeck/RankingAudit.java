package tv.sportdeck;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;
import org.json.JSONObject;

/**
 * Explicit, one-time local capture for the Android ranking replay. Keep the directory private and
 * outside the checkout. Two readers share one request budget and cache identical responses.
 */
public final class RankingAudit {
  static final long AT = Dates.parse("2026-12-18T20:12Z");
  private static long next;
  private static volatile boolean stopped;
  private static int reads;
  private static final Map<String, String> results = new ConcurrentSkipListMap<>();

  private static synchronized void reserve() throws IOException {
    if (stopped) throw new IOException("Capture stopped");
    long pause = next - System.currentTimeMillis();
    if (pause > 0)
      try {
        Thread.sleep(pause);
      } catch (InterruptedException e) {
        Thread.currentThread().interrupt();
        throw new InterruptedIOException();
      }
    next = System.currentTimeMillis() + 520;
    reads++;
  }

  static String key(String url) {
    try {
      byte[] hash =
          MessageDigest.getInstance("SHA-256").digest(url.getBytes(StandardCharsets.UTF_8));
      StringBuilder b = new StringBuilder();
      for (byte value : hash) b.append(Integer.toHexString((value & 255) + 256).substring(1));
      return b + ".gz";
    } catch (java.security.NoSuchAlgorithmException e) {
      throw new AssertionError(e);
    }
  }

  static byte[] unpack(InputStream raw) throws IOException {
    try (InputStream in = new GZIPInputStream(raw)) {
      return Web.read(in, 6 * 1024 * 1024);
    }
  }

  static JSONObject decode(InputStream raw) throws IOException {
    return Archive.json(unpack(raw));
  }

  static byte[] fetch(Path root, String url) throws IOException {
    Path path = root.resolve(key(url));
    if (Files.exists(path)) return unpack(Files.newInputStream(path));
    reserve();
    byte[] bytes;
    try {
      bytes = Web.get(url, false).bytes;
    } catch (IOException e) {
      if ("HTTP 429".equals(e.getMessage()) || "HTTP 403".equals(e.getMessage())) stopped = true;
      throw e;
    }
    Archive.json(bytes);
    Path temp = Files.createTempFile(root, "ranking-", ".tmp");
    try (OutputStream out = new GZIPOutputStream(Files.newOutputStream(temp))) {
      out.write(bytes);
    }
    Files.move(temp, path, StandardCopyOption.REPLACE_EXISTING);
    return bytes;
  }

  static List<Rankings.Metric> metrics(League league) {
    List<Rankings.Metric> list = new ArrayList<>(Rankings.Metric.forLeague(league));
    if (league.basketball())
      for (Rankings.Metric m : Rankings.Metric.forLeague(league))
        if (m.total() != m) list.add(m.total());
    return list;
  }

  private static int capture(Path root, Catalog names, League l) {
    RankingArchive source = new RankingArchive(names, url -> Archive.json(fetch(root, url)));
    int errors = 0;
    for (int year : RankingSeason.years(l, AT)) {
      for (Rankings.Metric metric : metrics(l)) {
        if (stopped) return errors + 1;
        String id = l + " " + year + " " + metric;
        try {
          Rankings r = source.load(l, metric, year);
          int rows = 0;
          for (Rankings.Page page : r.pages) rows += page.rows.size();
          results.put(id, Integer.toString(rows));
          System.out.println(id + " rows=" + rows);
        } catch (IOException e) {
          results.put(id, "unavailable");
          errors++;
          System.out.println(id + " unavailable " + e.getMessage());
        }
      }
    }
    return errors;
  }

  public static void main(String[] args) throws Exception {
    if (args.length != 2 || !"--capture".equals(args[0]))
      throw new IllegalArgumentException("--capture <external private cache>");
    Path root = Files.createDirectories(Paths.get(args[1])).toRealPath();
    if (root.startsWith(Paths.get("").toRealPath()))
      throw new IllegalArgumentException("External cache required");
    Catalog names = TestData.catalog();
    ExecutorService pool = Executors.newFixedThreadPool(2);
    int unavailable = 0;
    try {
      List<Future<Integer>> work = new ArrayList<>();
      for (League l : League.ALL) work.add(pool.submit(() -> capture(root, names, l)));
      for (Future<Integer> result : work) unavailable += result.get();
    } finally {
      pool.shutdownNow();
    }
    System.out.println("requests=" + reads + " unavailable=" + unavailable);
    if (stopped) throw new IOException("Service refused requests, stopped");
    List<String> lines = new ArrayList<>();
    for (Map.Entry<String, String> entry : results.entrySet())
      lines.add(entry.getKey() + "\t" + entry.getValue());
    Files.write(root.resolve("results.tsv"), lines, StandardCharsets.UTF_8);
  }
}
