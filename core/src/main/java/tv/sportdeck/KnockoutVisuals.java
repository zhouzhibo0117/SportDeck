package tv.sportdeck;

/** Single-game values are kept apart from series, aggregate and shootout results. */
final class KnockoutVisuals {
  private KnockoutVisuals() {}

  static String stage(Match game, String round, boolean en) {
    String phase = game.context.label(en);
    if (phase.isEmpty() || phase.equals(round)) return round;
    return round.isEmpty() ? phase : phase + " · " + round;
  }

  static String extra(Match game, Bracket.Tie tie, boolean en) {
    String total = game.context.series() ? game.context.seriesLabel(game, en) : "";
    if (total.isEmpty() && tie != null && tie.aggregate && !tie.incomplete && game.context.leg == 2
        && tie.game.key.equals(game.key) && tie.score[0] >= 0 && tie.score[1] >= 0)
      total = (en ? "Aggregate " : "总比分 ") + tie.score[0] + "–" + tie.score[1];
    Match.Team a = game.teamAt(0), b = game.teamAt(1);
    if (a.pens >= 0 && b.pens >= 0 && a.pens != b.pens) {
      String pens = (en ? "Pens " : "点球 ") + a.pens + "–" + b.pens;
      return total.isEmpty() ? pens : total + " · " + pens;
    }
    return total.isEmpty() ? BracketView.resultLabel(game, en) : total;
  }

  static SemanticRow result(Match game, Bracket.Tie tie, String date, String round,
      String score, boolean open) {
    return (p, x, y, w, h, active) -> {
      // Keep both names, crests and the single-game score on the same reading line.
      // Reserve the full upper strip for dates, round/leg and secondary results.
      float meta = y + 24, cy = y + h - 34, center = x + w / 2 - 16;
      String label = stage(game, round, p.en);
      String detail = game.original != null ? game.status(p.en) : extra(game, tie, p.en);
      float dateWidth = Math.max(124, Math.min(250, p.s.measure(date, ViewerType.size(p.d, 22), true) + 4));
      p.left(date, x + 29, meta, dateWidth, 22, p.muted);
      p.left(label, x + 55 + dateWidth, meta, w - 534 - dateWidth, 22, p.blue);
      p.right(detail, x + w - 59, meta, 400, 22, p.muted);
      fixture(p, game, center, cy, w / 2 - 191, score);
      if (tie != null && game.nba() && game.original == null)
        BracketCues.margin(p, tie, game, x, y, w, meta, label, dateWidth, detail);
      if (open) Icon.RIGHT.draw(p.s, x + w - 30, y + h / 2, 25, active ? p.blue : p.muted);
      return true;
    };
  }

  private static void fixture(Painter p, Match game, float cx, float y, float width, String score) {
    Match.Team left = game.teamAt(0), right = game.teamAt(1);
    String a = left.name(p.en), b = right.name(p.en);
    // Keep the original pair unless a long name would force small or wrapped text.
    if (Math.max(p.s.measure(a, 23, true), p.s.measure(b, 23, true)) > width) {
      String first = CardNames.compact(left, game.nba(), p.en);
      String second = CardNames.compact(right, game.nba(), p.en);
      if (!Subject.fold(first).equals(Subject.fold(second))) {
        a = first;
        b = second;
      }
    }
    float size = ViewerType.size(p.d, 28);
    float widest = Math.max(p.s.measure(a, size, true), p.s.measure(b, size, true));
    if (widest > width) size = Math.max(20, size * width / widest * .99f);
    TextFit.fixed(p.s, a, cx - 143, y, width, size, Surface.RIGHT, p.ink);
    p.badge(left, cx - 105, y, 46);
    p.mid(score, cx, y, 143, 32, p.ink);
    p.badge(right, cx + 105, y, 46);
    TextFit.fixed(p.s, b, cx + 143, y, width, size, Surface.LEFT, p.ink);
  }

  static String format(Bracket.Tie tie, boolean en) {
    if (tie.series) return en ? "Finals · Series" : "决赛 · 系列赛";
    if (tie.aggregate) return en ? "Final · Aggregate" : "决赛 · 总比分";
    return en ? "Final · Game" : "决赛 · 单场";
  }

  static String score(Bracket.Tie tie, boolean en) {
    if (tie.incomplete || tie.score[0] < 0 || tie.score[1] < 0) return tie.result(en);
    return tie.score[0] + " – " + tie.score[1];
  }

  static void title(Studio.Row row, Bracket.Tie tie, String loaded) {
    Match game = tie.game;
    row.visual = (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      for (int i = 0; i < 2; i++) {
        Match.Team team = game.teamAt(i);
        p.badge(team, x + (i == 0 ? 56 : w - 85), cy, 62);
        p.teamLabel(team.name(p.en), x + (i == 0 ? 251 : w - 270),
            cy, 292, 27, Surface.CENTER, p.ink);
      }
      p.mid(format(tie, p.en), x + w / 2 - 8, cy - 19, 208, 22, p.muted);
      p.mid(score(tie, p.en), x + w / 2 - 8, cy + 14, 202, 31, p.blue);
      Icon.RIGHT.draw(p.s, x + w - 30, cy, 25, active ? p.blue : p.muted);
      return true;
    };
    row.aside = p -> {
      p.centered(Icon.CUP, format(tie, p.en), 413, 419, 551, 31, p.orange);
      for (int i = 0; i < 2; i++) {
        Match.Team team = game.teamAt(i);
        int pos = i == 0 ? 254 : 572;
        p.badge(team, pos, 558, 163);
        p.teamLabel(team.name(p.en), pos, 685, 288, 28, Surface.CENTER, p.ink);
      }
      p.mid(tie.result(p.en), 413, 773, 574, 43, p.ink);
      p.mid(loaded, 413, 857, 535, 25, p.muted);
      return true;
    };
  }
}
