package tv.sportdeck;

import java.io.*;
import java.net.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;

/** Fail HTTPS connects inside this one instrumentation process without changing the AVD network. */
final class OfflineRoute extends RemoteWalk {
  OfflineRoute(EmulatorSuite suite, String folder) {
    super(suite, folder);
  }

  /** Only the 30 built-in matches, launched with Android networking disabled for this UID. */
  int classics() throws Exception {
    launch();
    Pictures pictures = pictures();
    tab(2);
    expect("local collection", d -> d.discover.feature != null);
    int count = read(d -> new Classics(d.catalog).entries.size());
    Set<String> seen = new HashSet<>(), sports = new HashSet<>();
    for (int i = 0; i < count; i++) {
      if (i != 0) key(NEXT);
      Match game = read(d -> d.discover.feature.game);
      if (!seen.add(game.key)) throw new AssertionError("Repeated classic " + game.key);
      await(
          "local badges " + game.key,
          d -> {
            for (Match.Team team : new Match.Team[] {game.home, game.away}) {
              String url = d.dark() ? ClubMarks.forDark(team.id, team.logo) : team.logo;
              if (pictures.failed(url) || !pictures.hasBadge(url)) return false;
            }
            return true;
          });
      String sport = game.nba() ? "nba" : "football";
      if (sports.add(sport)) shot("offline-discover-" + sport);
    }
    if (sports.size() != 2) throw new AssertionError("Missing sport");
    key(BACK);
    expect("Back to tabs", d -> d.navigation);
    suite
        .report
        .append("Offline Discover matches ")
        .append(seen.size())
        .append(", keys ")
        .append(presses)
        .append("\n");
    return seen.size() * 2;
  }

  int run() throws Exception {
    ProxySelector saved = ProxySelector.getDefault();
    AtomicInteger blocked = new AtomicInteger();
    // Android can retry a refused proxy using a direct route. Fail resolution for the
    // application feed itself and leave every other host to the device's selector.
    ProxySelector outage =
        new ProxySelector() {
          @Override
          public List<Proxy> select(URI address) {
            if ("site.api.espn.com".equals(address.getHost())) {
              blocked.incrementAndGet();
              throw new UncheckedIOException(new ConnectException("Test feed outage"));
            }
            return saved == null
                ? Collections.singletonList(Proxy.NO_PROXY)
                : saved.select(address);
          }

          @Override
          public void connectFailed(URI url, SocketAddress address, IOException e) {}
        };
    try {
      try {
        ProxySelector.setDefault(outage);
        launch();
        await("blocked network request", d -> blocked.get() > 0);
        shot("error-home");
        tab(2);
        expect("local classics", d -> d.discover.feature != null);
        shot("offline-classic");
        ProxySelector.setDefault(outage);
        int requests = blocked.get();
        key(BACK, R, D, D);
        await("actual ranking request", d -> blocked.get() > requests);
        await("ranking failure", d -> d.browse.failed > 0 && d.browse.pending == 0);
        expect(
            "no stale data",
            d -> d.browse.ranking == null && d.browse.focus == Browse.Focus.OPTIONS);
        shot("error-ranking");
      } finally {
        ProxySelector.setDefault(saved);
      }
      League league = read(d -> d.browse.league);
      key(OK);
      await(
          "same query after retry",
          d -> d.browse.league == league && d.browse.hasRows() && d.browse.failed == 0);
      shot("recovered-ranking");
      key(BACK);
      expect("return from retry", d -> d.data.cursor == DataHub.SEARCH);
      return presses;
    } finally {
      close();
    }
  }
}
