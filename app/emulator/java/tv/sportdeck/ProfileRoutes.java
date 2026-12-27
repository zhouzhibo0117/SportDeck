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
        "Pedri career and statistics",
        d -> {
          Directory.Entry e = d.directory.current;
          if (e == null || !e.person() || !e.athlete.id.equals("250465") || e.count() < 1)
            return false;
          Profile p = d.profileCache.get(e.key);
          return p != null && !p.columns.isEmpty() && e.careerYear == 0;
        });
    String prefix = en ? "pedri-en" : "pedri-zh";
    w.shot(prefix);
    w.key(D);
    w.expect("club column", d -> d.directory.current.career.active());
    w.key(R);
    int visible =
        w.read(d -> Math.min(Directory.STINTS, d.directory.current.shownBio().national.size()));
    for (int i = 1; i < visible; i++) w.key(D);
    w.shot(prefix + "-focus");
    w.key(BACK, BACK);
    w.expect(
        "return to Barcelona",
        d ->
            d.directory.current == null && d.data.view == DataHub.BOOK && d.data.book.club == club);
    return w.presses;
  }
}
