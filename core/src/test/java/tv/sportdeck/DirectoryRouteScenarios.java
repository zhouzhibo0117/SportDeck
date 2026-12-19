package tv.sportdeck;

import java.util.*;

final class DirectoryRouteScenarios {
  private int checks;

  private void check(boolean ok, String reason) {
    checks++;
    if (!ok) throw new AssertionError(reason);
  }

  private String group(String date, String... hosts) {
    StringBuilder html =
        new StringBuilder("<ul><li><span class='redbig'>[" + date + "更新]</span></li>");
    for (String host : hosts)
      html.append("<li><a href=\"http://")
          .append(host)
          .append("\" target=\"_blank\">")
          .append(host)
          .append("</a></li>");
    return html.append("</ul>").toString();
  }

  int run() {
    String agent = Web.USER_AGENT.toLowerCase(Locale.ROOT);
    check(
        agent.contains("television") && !agent.contains("android"),
        "Schedule must stay on the TV layout. Android triggers the phone site.");
    String current = group("2026/10/05", "www.jrs39.com", "www.jrs13.com", "www.jrs39.com");
    String old = group("2025/06/05", "www.jrs33.com", "www.jrs04.com");
    String malicious = group("2027/02/01", "www.jrs87.com");
    String first = "https://www.jrs39.com/", second = "https://www.jrs13.com/";
    JrsDirectory routes =
        JrsDirectory.parse(
            current
                + old
                + "<!--"
                + malicious
                + "--><script>"
                + malicious
                + "</script>"
                + group("2027/02/30", "www.jrs88.com")
                + group(
                    "2027/03/02",
                    "www.jrs99.com.elsewhere.test",
                    "127.0.0.1",
                    "www.jrs66.com:444"));
    check(
        routes.roots.equals(Arrays.asList(first, second)),
        "Newest dated entries win, in published order");
    check(JrsDirectory.parse(old + current).roots.equals(routes.roots), "New entries below old");
    check(
        routes
            .candidates(JrsDirectory.FALLBACK, false)
            .equals(Arrays.asList(first, second, JrsDirectory.FALLBACK)),
        "New domain tried, unique fallback");
    check(routes.candidates(second, true).get(0).equals(second), "Reuse a verified backup");
    check(
        JrsDirectory.parse(null)
            .candidates("bad", true)
            .equals(Collections.singletonList(JrsDirectory.FALLBACK)),
        "Empty/offline fallback");
    check(
        JrsDirectory.parse(current.replace("http://www.jrs", "http://www.jrs0")).roots.isEmpty(),
        "Require label and link to agree");
    check(
        JrsDirectory.parse(String.join("", Collections.nCopies(700, current))).roots.isEmpty(),
        "Bounded input");
    check(
        JrsDirectory.restore(10, first + " https://bad.example/ " + second)
            .roots
            .equals(routes.roots),
        "Recheck persisted sources");
    for (String bad :
        new String[] {
          "http://www.jrs39.com/",
          first + "x",
          first + "?id=1",
          first + "#x",
          "https://www.jrs39.com:443/",
          "https://www.jrs39.com@localhost/",
          "https://127.0.0.1/",
          "https://www.jrs0.com/",
          "https://www.jrs39.com.evil.test/"
        }) check(!JrsDirectory.allowed(bad), "Reject untrusted root");
    check(
        !JrsDirectory.due(10, 11, false)
            && JrsDirectory.due(10, 10 + JrsDirectory.REFRESH_MS, false)
            && JrsDirectory.due(20, 10, false),
        "Refresh and clock change");
    check(
        !JrsDirectory.due(10, 1000, true) && JrsDirectory.due(10, 10 + JrsDirectory.RETRY_MS, true),
        "Retry cooldown");
    return checks;
  }
}
