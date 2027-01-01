package tv.sportdeck;

/** The same track number links each scoreboard, points row, and scoring event. */
final class ReplayTicks extends Painter {
  ReplayTicks(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  static void marker(Painter p, int index, float x, float y) {
    p.disc(x, y, 20, blend(p.card, p.blue, .18f));
    p.mid("" + (index + 1), x, y, 35, 24, p.blue);
  }

  static void teamTracks(Painter p, ParallelDay day, Match.Team team, float y, float dx) {
    int n = 0;
    for (int i = 0; i < day.games.size(); i++) {
      Match game = day.games.get(i).game;
      if (game.home.id.equals(team.id) || game.away.id.equals(team.id))
        marker(p, i, 216 + dx + (n++ * 47), y);
    }
    p.left(team.name(p.en), 208 + dx + n * 47, y, 704 - n * 47, 30, p.ink);
  }

  void draw(ParallelDay day, boolean masked) {
    draw(day, masked, new ReplayCues(this, day, masked, false));
  }

  void draw(ParallelDay day, boolean masked, ReplayCues motion) {
    if (day.duration <= 0) return;
    ParallelDay.Track next = masked || day.playing ? null : day.nextTrack();
    float w = next == null ? 1740 : 992;
    s.box(89, 909, w, 8, 4, soft);
    float cursor = motion.cursor(w);
    if (cursor > 89) s.box(89, 909, cursor - 89, 8, 4, blue);
    disc(cursor, 913, 9, blue);
    if (masked) return;
    for (int i = 0; i < day.games.size(); i++) {
      ParallelDay.Track track = day.games.get(i);
      float last = -1;
      int skip = day.ordinal(track);
      float y = 889 + (i > 1 ? 38 : 0) + (i % 2) * 10;
      for (Analysis.Play play : track.data.plays) {
        float x = 89 + w * play.elapsed / day.duration;
        if (next == track
            && (play.elapsed > day.elapsed || play.elapsed == day.elapsed && skip-- <= 0)) {
          s.border(x - 8, y - 8, 16, 16, 8, 3, ink);
          marker(this, i, 1148, 913);
          Match game = track.game;
          badge(game.team(play.side), 1214, 913, 56);
          left(t("下一次得分", "Next score"), 1263, 913, 126, 24, muted);
          String name = CardNames.compact(game.team(play.side), game.nba(), en);
          if (s.measure(name, ViewerType.size(d, 22), true) > 145)
            name = game.team(play.side).scoreLabel(en);
          mid(name, 1470, 913, 145, 27, ink);
          mid(play.clock, 1607, 913, 114, 27, blue);
          right(game.displayScore(play), 1819, 913, 142, 29, ink);
          next = null;
        }
        if (play.elapsed == day.elapsed) motion.catchMark(x, y);
        if (x - last < 9) continue;
        disc(x, y, 4, GameChart.bySide(this, track.game, play.side));
        last = x;
      }
    }
  }
}
