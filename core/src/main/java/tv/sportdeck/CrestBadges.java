package tv.sportdeck;

/** Bind a cue only to its exact crest draw. A missing image still uses Painter's placeholder. */
final class CrestBadges {
  private CrestBadges() {}

  static void game(Painter p, Match game, int side, boolean focus,
      float x, float y, float width, float height) {
    CrestTimeline.Play play = p.d.motion.crests.game(p.d, game, side, focus,
        p.d.page == Deck.Page.DETAIL && p.d.studio.screen == null, null);
    draw(p, game.teamAt(side), play, x, y, width, height);
  }

  static void tie(Painter p, Bracket.Tie tie, int side, boolean focus,
      float x, float y, float size) {
    CrestTimeline.Play play = p.d.motion.crests.game(p.d, tie.game, side, focus, false, tie);
    draw(p, tie.game.teamAt(side), play, x, y, size, size);
  }

  static void team(Painter p, League league, Match.Team team, int edition, boolean focus,
      float x, float y, float width, float height) {
    CrestTimeline.Play play = p.d.motion.crests.team(p.d, league, team, edition, focus,
        p.d.directory.current != null && p.d.studio.screen == null);
    draw(p, team, play, x, y, width, height);
  }

  static void champion(Painter p, League league, Match.Team team, int edition, boolean focus,
      float x, float y, float size) {
    CrestTimeline.Play play = p.d.motion.crests.subject(p.d, league, team, edition, focus,
        CrestTimeline.Cue.TITLE);
    draw(p, team, play, x, y, size, size);
  }

  private static void draw(Painter p, Match.Team t, CrestTimeline.Play play,
      float x, float y, float w, float h) {
    if (play == null) {
      p.badge(t, x, y, w, h);
      return;
    }
    play.artwork = t.logo;
    p.s.crestMotion(play);
    try {
      p.badge(t, x, y, w, h);
    } finally {
      p.s.crestMotion(null);
    }
  }
}
