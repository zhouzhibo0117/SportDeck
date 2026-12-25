package tv.sportdeck;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Locale;

/** Offline encoded-file workload. No decoding, network or Android rendering. */
final class LogoBench {
  private static final int COUNT = 768;

  private static String key(int i) {
    String folder =
        i % 3 == 0 ? "leaguelogos/soccer" : i % 3 == 1 ? "teamlogos/soccer" : "teamlogos/countries";
    return "https://a.espncdn.com/i/" + folder + "/500/" + (10000 + i) + ".png";
  }

  static void run() throws Exception {
    Path dir = Files.createTempDirectory("sportdeck-logo-bench-");
    LogoCache cache = new LogoCache(dir.toFile());
    byte[] payload = new byte[52 * 1024];
    long[] times = new long[COUNT];
    try {
      for (int i = 0; i < COUNT; i++) {
        payload[0] = (byte) i;
        payload[1] = (byte) (i >> 8);
        String url = key(i);
        long start = System.nanoTime();
        cache.put(url, new Web.Response(payload, 3600), System.currentTimeMillis());
        times[i] = System.nanoTime() - start;
      }
      Arrays.sort(times);
      long size = cache.used();
      cache = new LogoCache(dir.toFile());
      int hits = 0;
      long begin = System.nanoTime();
      for (int i = 0; i < COUNT; i++) {
        LogoCache.Saved saved = cache.get(key(i), System.currentTimeMillis());
        if (saved == null) continue;
        byte[] bytes = saved.response.bytes;
        if (bytes.length != payload.length || bytes[0] != (byte) i || bytes[1] != (byte) (i >> 8))
          throw new AssertionError("Wrong cached logo");
        hits++;
      }
      System.out.printf(
          Locale.ROOT,
          "Desktop logo files: %d/%d warm hits, %.1f MiB, write median %.3f ms p95 %.3f ms, read"
              + " pass %.1f ms%n",
          hits,
          COUNT,
          size / 1048576.0,
          times[COUNT / 2] / 1e6,
          times[(int) Math.ceil(.95 * COUNT) - 1] / 1e6,
          (System.nanoTime() - begin) / 1e6);
    } finally {
      cache.clear();
      Files.delete(dir);
    }
  }
}
