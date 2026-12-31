package tv.sportdeck;

final class ReplayTicks extends Painter {
  ReplayTicks(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  void draw(ParallelDay day) {
    if (day.duration <= 0) return;
    int index = 0;
    Analysis.Play next = null;
    Match game = null;
    for (ParallelDay.Track track : day.games) {
      float last = -1;
      int skip = day.ordinal(track);
      float y = 929 + 6 * index++;
      for (Analysis.Play p : track.data.plays) {
        if (next == null
            && day.nextTrack() == track
            && (p.elapsed > day.elapsed || p.elapsed == day.elapsed && skip-- <= 0)) {
          next = p;
          game = track.game;
        }
        float x = 89 + 1740f * p.elapsed / day.duration;
        if (x - last < 4) continue;
        s.line(x, y, x, y + 4, 2, GameChart.bySide(this, track.game, p.side));
        last = x;
      }
    }
    if (next != null && !day.playing)
      right(
          t("下一次得分  ", "Next  ")
              + game.team(next.side).scoreLabel(en)
              + "   "
              + next.clock
              + "   "
              + game.displayScore(next),
          1820,
          893,
          536,
          22,
          GameChart.bySide(this, game, next.side));
  }
}
