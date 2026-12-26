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
