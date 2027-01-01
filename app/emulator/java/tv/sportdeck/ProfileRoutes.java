package tv.sportdeck;

import static tv.sportdeck.RemoteWalk.*;

/** Check stats with four visible spells, a split club/country list and a real D-pad focus ring. */
final class ProfileRoutes {
  private ProfileRoutes() {}

  static int pedri(RemoteWalk w, boolean en) throws Exception {
    if (en) w.key(MENU, R, OK, BACK);
    else w.key(MENU, D, R, R, OK, D, R, OK, BACK);
    w.competition(League.LIGA);
    w.await("LaLiga standings", d -> d.browse.hasRows());
    w.key(R, OK);
    w.await("LaLiga teams", d -> d.data.view == DataHub.BOOK && d.data.book.count() > 0);
    int club =
        w.read(
            d -> {
              SquadBook b = d.data.book;
              for (int i = 1; i <= b.count(); i++) if (b.team(i).id.equals("83")) return i;
              throw new AssertionError("Barcelona missing");
            });
    int diff = club - w.read(d -> d.data.book.club);
    for (int i = 0; i < Math.abs(diff); i++) w.key(diff > 0 ? D : U);
    w.await(
        "Pedri on Barcelona roster",
        d -> d.data.book.rows.stream().anyMatch(r -> "250465".equals(r.player.id)));
    w.key(R);
    int down =
        w.read(
            d -> {
              SquadBook b = d.data.book;
              for (int i = 0; i < b.rows.size(); i++)
                if ("250465".equals(b.rows.get(i).player.id)) return i - b.at;
              throw new AssertionError("Player missing");
            });
    for (int i = 0; i < Math.abs(down); i++) w.key(down > 0 ? D : U);
    w.key(OK);
    w.await(
        "Pedri career and profile",
        d -> {
          Directory.Entry e = d.directory.current;
          return e != null && e.person() && "250465".equals(e.athlete.id) && e.count() > 0
              && e.careerYear == 0 && d.profileCache.get(e.key) != null;
        });
    String prefix = en ? "pedri-en" : "pedri-zh";
    String key = w.read(d -> d.directory.current.key);
    Profile live = w.read(d -> d.profileCache.get(key));
    if (live.columns.isEmpty()) {
      // Distinguish an omitted provider summary from a broken parser. Exercise both layouts.
      org.json.JSONObject source = Archive.json(
          Web.get(EspnArchive.athlete(League.LIGA, "250465"), false).bytes);
      org.json.JSONObject athlete = source.getJSONObject("athlete");
      org.json.JSONObject summary = athlete.getJSONObject("statsSummary");
      if (!"250465".equals(athlete.optString("id")) || !"83".equals(athlete.getJSONObject("team").optString("id"))
          || summary.has("statistics") && summary.getJSONArray("statistics").length() > 0
          || !live.metrics.isEmpty()) throw new AssertionError("Unexpected loss of Pedri statistics");
      w.suite.report.append("Provider omitted Pedri statistics. Testing both layouts.\n");
      columns(w, prefix + "-empty");
      // Only the compact metric block from this same player's 2026/27 capture.
      summary.put("displayName", "2026-27 LALIGA Stats");
      org.json.JSONArray cells = new org.json.JSONArray();
      String[][] values = {
        {"starts-subIns", "START (SUB)", "13 (4)"}, {"totalGoals", "G", "1"},
        {"goalAssists", "A", "4"}, {"totalShots", "SHOT", "12"}
      };
      for (String[] row : values)
        cells.put(new org.json.JSONObject().put("name", row[0]).put("abbreviation", row[1])
            .put("displayValue", row[2]));
      summary.put("statistics", cells);
      Profile archived = Profile.parse(source.toString().getBytes("UTF-8"), "250465", w.read(d -> d.catalog));
      if (archived.columns.size() != 5) throw new AssertionError("Missing expanded starts and stats");
      try {
        w.read(d -> d.profileCache.put(key, archived));
        w.key(D, BACK);
        w.expect("statistics visible", d -> d.profileCache.get(key) == archived
            && d.directory.current != null && d.directory.current.careerYear == 0);
        columns(w, prefix + "-fixture");
      } finally {
        w.read(d -> d.profileCache.put(key, live));
      }
    } else {
      columns(w, prefix);
    }
    w.key(BACK);
    w.expect(
        "return to Barcelona",
        d ->
            d.directory.current == null && d.data.view == DataHub.BOOK && d.data.book.club == club);
    return w.presses;
  }

  private static void columns(RemoteWalk w, String prefix) throws Exception {
    w.shot(prefix);
    w.key(D);
    w.expect("club column", d -> d.directory.current.career.active());
    w.key(R);
    int visible =
        w.read(d -> Math.min(Directory.STINTS, d.directory.current.shownBio().national.size()));
    if (visible == 0) throw new AssertionError("Missing national team history");
    for (int i = 1; i < visible; i++) w.key(D);
    w.expect("national teams", d -> d.directory.current.career.column == Archive.Side.NATIONAL);
    w.shot(prefix + "-focus");
    w.key(BACK);
    w.expect("leave column", d -> d.directory.current != null && !d.directory.current.career.active());
  }
}
