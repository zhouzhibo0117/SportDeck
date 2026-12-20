package tv.sportdeck;

import static tv.sportdeck.StreamCheck.Status.*;

import java.net.*;
import java.security.cert.Certificate;
import java.util.*;
import java.util.concurrent.*;
import javax.net.ssl.HttpsURLConnection;

/** In-memory manifests and controlled executor handoffs. Nothing connects to a media host. */
final class PlaylistScenarios {
  private int count;
  private static final String ADDRESS = "https://demo.njscwh.com/live/game.m3u8";
  private static final String SEGMENT = "#EXTINF:2.00,\npart.ts\n";
  private static final String MEDIA = "#EXTM3U\n" + SEGMENT;

  private void check(boolean valid, String label) {
    if (!valid) throw new AssertionError(label);
    count++;
  }

  int run() throws Exception {
    check(StreamCheck.validate(ADDRESS, ignored -> MEDIA) == READY, "Relative segment");
    String master = "#EXTM3U\n#EXT-X-STREAM-INF:BANDWIDTH=2000000\nvideo/index.m3u8\n";
    for (String attributes :
        Arrays.asList(
            "",
            "BANDWIDTH=oops",
            "AUDIO=\"x,BANDWIDTH=12,y\"",
            "BANDWIDTH=0,BANDWIDTH=5000",
            "BANDWIDTH=18446744073709551616",
            "BANDWIDTH=0",
            "AVERAGE-BANDWIDTH=30",
            "CODECS=avc1")) {
      String broken = master.replace("BANDWIDTH=2000000", attributes);
      check(
          StreamCheck.validate(ADDRESS, url -> url.equals(ADDRESS) ? broken : MEDIA) == UNAVAILABLE,
          "Every variant needs a positive bandwidth");
    }
    check(
        LivePlaylist.parse(
                ADDRESS,
                master.replace(
                    "BANDWIDTH=2000000", "CODECS=\"avc1.4D401F,mp4a.40.2\",BANDWIDTH=02000000"))
            != null,
        "A quoted comma and a leading zero are valid");
    List<String> requested = new ArrayList<>();
    check(
        StreamCheck.validate(
                ADDRESS,
                url -> {
                  requested.add(url);
                  return url.equals(ADDRESS) ? master : MEDIA;
                })
            == READY,
        "Variant playlist");
    check(
        requested.equals(Arrays.asList(ADDRESS, "https://demo.njscwh.com/live/video/index.m3u8")),
        "Only manifests, never media");
    String edge = "https://v4-3c05bb0d3292d24d38cd557f07a641ef.livehwc4.com/channel/main.m3u8";
    String routed =
        master
            .replace("BANDWIDTH=2000000", "PROGRAM-ID=1,BANDWIDTH=2560000")
            .replace("video/index.m3u8", edge);
    check(
        StreamCheck.validate(ADDRESS, url -> url.equals(ADDRESS) ? routed : MEDIA) == READY,
        "The verified distribution host serves a child playlist with relative segments");
    check(!LiveSources.playlist(edge), "The distribution host cannot supply an initial feed");
    check(
        StreamCheck.validate(edge, ignored -> MEDIA) == UNAVAILABLE,
        "A distribution URL alone cannot authorize playback");
    for (String invalid :
        Arrays.asList(
            edge.replace("v4-", "v5-"),
            edge.replace("v4-", "another.v4-"),
            edge.replace(".com/", ".com.example/"),
            edge.replace("https:", "http:"),
            edge.replace("https://", "https://name@"),
            edge.replace(".com/", ".com:443/"),
            edge + "#fragment")) {
      String other = routed.replace(edge, invalid);
      check(
          StreamCheck.validate(ADDRESS, url -> url.equals(ADDRESS) ? other : MEDIA) == UNAVAILABLE,
          "No other tenant, authority or protocol");
    }
    check(
        StreamCheck.validate(
                ADDRESS,
                url ->
                    url.equals(ADDRESS)
                        ? routed
                        : MEDIA.replace("part.ts", "https://other.livehwc4.com/part.ts"))
            == UNAVAILABLE,
        "The distribution host cannot delegate segments to other tenants");
    String edgeSegment = edge.replace("main.m3u8", "part.ts");
    check(
        LivePlaylist.parse(ADDRESS, MEDIA.replace("part.ts", edgeSegment)) == null,
        "A media playlist cannot switch to the distribution host for a segment");
    check(
        LivePlaylist.parse(ADDRESS, "#EXTM3U\n#EXT-X-MAP:URI=\"" + edgeSegment + "\"\n" + SEGMENT)
            == null,
        "An initialization segment cannot introduce a distribution host");
    check(StreamCheck.validate(ADDRESS, url -> master) == UNAVAILABLE, "No recursion");
    check(
        StreamCheck.validate(
                ADDRESS,
                url -> {
                  if (url.equals(ADDRESS)) return master;
                  throw new StreamCheck.Denied();
                })
            == DENIED,
        "Child refusal ends the attempt");
    String mapped = "#EXTM3U\r\n#EXT-X-MAP:URI=\"init.mp4\"\r\n" + SEGMENT;
    check(StreamCheck.validate(ADDRESS, url -> mapped) == READY, "Relative init segment");
    for (String invalid :
        Arrays.asList(
            "#EXTM3U\n#EXTINF:4,\n",
            "#EXTM3U\n#EXTINF:oops,\npart.ts\n",
            "#EXTM3U\npart.ts\n",
            MEDIA + "second.ts\n",
            MEDIA + "#EXT-X-ENDLIST\n",
            MEDIA.replace("part.ts", "http://demo.njscwh.com/a.ts"),
            MEDIA.replace("part.ts", "https://example.org/audio.ts"),
            MEDIA.replace("part.ts", "//example.org/audio.ts"),
            MEDIA.replace("part.ts", "file:///data/test.ts"),
            mapped.replace("init.mp4", "https://example.org/other.mp4"),
            master.replace("video/index.m3u8", "https://example.org/video.m3u8"),
            master + "#EXT-X-MEDIA:TYPE=AUDIO,URI=\"https://example.org/audio.m3u8\"",
            master + SEGMENT,
            MEDIA + "#EXT-X-KEY:METHOD=AES-128,URI=\"key\""))
      check(StreamCheck.validate(ADDRESS, url -> invalid) == UNAVAILABLE, "Invalid playlist");
    StringBuilder many = new StringBuilder("#EXTM3U\n");
    for (int i = 0; i <= LivePlaylist.MAX_CHILDREN; i++)
      many.append("#EXT-X-STREAM-INF:BANDWIDTH=1\n").append(i).append(".m3u8\n");
    check(LivePlaylist.parse(ADDRESS, many.toString()) == null, "Bound the number of variants");
    List<String> choices = Arrays.asList("first", "second", "third");
    check("second".equals(StreamCheck.fallback(UNAVAILABLE, choices, null)), "Try one alternate");
    check(StreamCheck.fallback(UNAVAILABLE, choices, "second") == null, "Stop after second");
    check(StreamCheck.fallback(UNAVAILABLE, choices.subList(0, 1), null) == null, "Single feed");
    check(StreamCheck.fallback(DENIED, choices, null) == null, "No retries on refusal");
    for (int code : new int[] {401, 403, 407, 429, 451})
      check(LivePlaylist.denied(code), "Respect refusal " + code);
    cancellation();
    blockedReads();
    return count;
  }

  private void cancellation() throws Exception {
    BlockingQueue<Runnable> ui = new LinkedBlockingQueue<>();
    LiveRead<String> read = new LiveRead<>(ui::add);
    List<String> delivered = new ArrayList<>();
    read.start(request -> "stale", delivered::add);
    Runnable old = ui.poll(3, TimeUnit.SECONDS);
    check(old != null, "Old response queued");
    CountDownLatch started = new CountDownLatch(1);
    CountDownLatch stopped = new CountDownLatch(1);
    read.start(
        request -> {
          started.countDown();
          try {
            new CountDownLatch(1).await(5, TimeUnit.SECONDS);
          } catch (InterruptedException cancelled) {
            stopped.countDown();
            Thread.currentThread().interrupt();
          }
          return "cancelled";
        },
        delivered::add);
    check(started.await(3, TimeUnit.SECONDS), "Read started");
    read.start(request -> "current", delivered::add);
    check(stopped.await(3, TimeUnit.SECONDS), "Replacement interrupts the running read");
    old.run();
    Runnable current = ui.poll(3, TimeUnit.SECONDS);
    check(current != null, "Replacement response queued");
    current.run();
    check(delivered.equals(Collections.singletonList("current")), "Ignore old and cancelled reads");
    read.start(request -> "late", delivered::add);
    Runnable late = ui.poll(3, TimeUnit.SECONDS);
    check(late != null, "Late response queued");
    read.cancel();
    late.run();
    check(delivered.size() == 1, "Stop suppresses queued callbacks");
  }

  private static void waitFor(CountDownLatch latch) {
    while (latch.getCount() > 0) {
      try {
        latch.await();
      } catch (InterruptedException ignored) {
        // Model blocking I/O that only responds to disconnect().
      }
    }
  }

  private static URL socket(CountDownLatch busy, Runnable closing) throws Exception {
    return new URL(
        null,
        "https://in-memory.invalid/",
        new URLStreamHandler() {
          @Override
          protected URLConnection openConnection(URL url) {
            return new HttpsURLConnection(url) {
              final CountDownLatch disconnected = new CountDownLatch(1);

              @Override
              public String getCipherSuite() {
                return "";
              }

              @Override
              public Certificate[] getLocalCertificates() {
                return null;
              }

              @Override
              public Certificate[] getServerCertificates() {
                return null;
              }

              @Override
              public boolean usingProxy() {
                return false;
              }

              @Override
              public void connect() {}

              @Override
              public void disconnect() {
                closing.run();
                disconnected.countDown();
              }

              @Override
              public int getResponseCode() {
                busy.countDown();
                waitFor(disconnected);
                return 200;
              }
            };
          }
        });
  }

  private void blockedReads() throws Exception {
    CountDownLatch busy = new CountDownLatch(2);
    CountDownLatch closing = new CountDownLatch(1);
    CountDownLatch release = new CountDownLatch(1);
    CountDownLatch closed = new CountDownLatch(1);
    URL slow =
        socket(
            busy,
            () -> {
              closing.countDown();
              waitFor(release);
            });
    URL fast = socket(busy, closed::countDown);
    BlockingQueue<Runnable> ui = new LinkedBlockingQueue<>();
    LiveRead<Integer> first = new LiveRead<>(ui::add);
    LiveRead<Integer> second = new LiveRead<>(ui::add);
    try {
      first.start(req -> req.open(slow).getResponseCode(), n -> {});
      second.start(req -> req.open(fast).getResponseCode(), n -> {});
      check(busy.await(3, TimeUnit.SECONDS), "Both network workers are busy");
      first.cancel();
      check(closing.await(3, TimeUnit.SECONDS), "Disconnect does not need an idle read worker");
      second.start(req -> 200, n -> {});
      check(closed.await(3, TimeUnit.SECONDS), "A slow disconnect cannot block the other socket");
      check(
          ui.poll(3, TimeUnit.SECONDS) != null, "Replacement completes while a socket is closing");
    } finally {
      release.countDown();
      first.cancel();
      second.cancel();
    }
  }
}
