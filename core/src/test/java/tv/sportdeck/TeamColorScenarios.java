package tv.sportdeck;

import java.util.Collections;
import org.json.JSONObject;

/** Contrast and identity checks cover both renderer palettes, including equal and absent kits. */
final class TeamColorScenarios {
  private static void expect(boolean value, String message) {
    if (!value) throw new AssertionError(message);
  }

  private static Match.Team team(int color, int alt) {
    return new Match.Team("30", "Charlotte Hornets", "", "", "CHA", "", "", color, -1, -1,
        Collections.emptyList(), Collections.emptyMap(), false, alt);
  }

  private static double contrast(int a, int b) {
    double u = TeamColors.luminance(a) + .05, v = TeamColors.luminance(b) + .05;
    return Math.max(u, v) / Math.min(u, v);
  }

  private static void verify(Painter p, TeamColors colors) {
    expect(!TeamColors.similar(colors.left, colors.right, p.dark), "Indistinct match colours");
    for (int side = 0; side < 2; side++) {
      int c = colors.slot(side);
      expect(c >>> 24 == 255, "Opaque paint");
      expect(contrast(c, p.card) >= 4.5 && contrast(c, p.soft) >= 4.5, "Low-contrast chart");
    }
  }

  static void run(Painter p, Match game) throws Exception {
    int[] swatches = {0, TeamColors.UNKNOWN, 0xff000000, 0xffffffff, 0xff999999, 0xff0000ff,
        0xffff0000, 0xff00ff00, 0xffffde00, 0xff008ca8, 0xff007ac1, 0xff003813, 0xffbe2734,
        0xff0044cd, 0xff0045ce, 0xff054185, 0xff061642, 0xff00788c, 0xfff42727, 0xffe20520};
    for (int a : swatches) for (int b : swatches)
      verify(p, new TeamColors(team(a, 0), team(b, 0), p.dark));
    verify(p, new TeamColors(null, null, p.dark));
    TeamColors pair = game.chartColors(p.dark);
    expect(pair == game.chartColors(p.dark), "Repeated colour lookup is cached");
    expect(pair.lineKey(5) != pair.lineKey(4), "Overtime invalidates the lead plot");
    expect(new TeamColors(game.teamAt(1), game.teamAt(0), p.dark).lineKey(4) != pair.lineKey(4),
        "Swapped team colours invalidate the lead plot");
    expect(GameChart.bySide(p, game, -1) == p.muted, "Unknown scoring side has no team tint");
    expect(new Match(game, true).chartColors(p.dark).lineKey(4) == pair.lineKey(4),
        "Hidden score preserves kit colours");
    JSONObject entry = new JSONObject().put("id", "30").put("displayName", "Charlotte Hornets")
        .put("color", "#DF0022").put("alternateColor", "007733");
    Catalog names = p.d.catalog;
    Match.Team modern = new EspnFeed(names, null).team(League.NBA,
        new JSONObject().put("team", entry), Match.State.PRE);
    Match.Team old = new RankingParser(names).team(League.NBA, entry, "30", 2013);
    expect(modern.color == 0xffdf0022 && modern.alternateColor == 0xff007733, "Feed colours");
    expect(old.former && old.color == 0xffaf481a && old.alternateColor == 0,
        "Bobcats identity excludes current Hornets colours");
    TeamColors clash = new TeamColors(modern, modern, p.dark);
    verify(p, clash);
    expect((clash.left >> 16 & 255) > (clash.left >> 8 & 255)
        && (clash.right >> 8 & 255) > (clash.right >> 16 & 255), "Alternate kit breaks a tie");
    Match.Team soccer = new RankingParser(names).team(League.PREMIER, entry.put("id", "364"), "364", 2024);
    expect(soccer.alternateColor == modern.alternateColor, "Historical crest copy retains alternate");
    Match match = new Match(League.PREMIER, "1", 0, Match.State.FINAL, "", "", 2, soccer,
        team(0xff0000ff, 0), "", "", "");
    expect(GameChart.bySide(p, match, 0) == GameChart.team(p, match, 0)
        && GameChart.bySide(p, match, 1) == GameChart.team(p, match, 1), "Football home first");
    Match.Team clt = Subject.team("21300", "Charlotte FC", "", "CLT",
        "https://a.espncdn.com/i/teamlogos/soccer/500/21300.png");
    Match.Team orl = Subject.team("12011", "Orlando City SC", "", "ORL",
        "https://a.espncdn.com/i/teamlogos/soccer/500/12011.png");
    TeamColors missing = new TeamColors(clt, orl, p.dark);
    verify(p, missing);
    expect((missing.left & 255) > (missing.left >> 8 & 255)
        && (missing.right >> 16 & 255) > (missing.right >> 8 & 255),
        "MLS scoreboard without colours uses the two exact crest colours");
    expect(CrestColors.swatch("https://unrelated.test/soccer/500/21300.png", false) == 0
        && CrestColors.swatch(clt.logo, true) == 0, "Never borrow a colour from an unrelated mark");
    expect(EspnFeed.color("bogus") == TeamColors.UNKNOWN, "Bad feed colour");
  }
}
