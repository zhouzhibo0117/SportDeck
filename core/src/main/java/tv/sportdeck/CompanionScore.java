package tv.sportdeck;

import tv.sportdeck.PlayerMotion.Score;

/** Keep both team labels, the score and its timestamp tied to the same visible observation. */
final class CompanionScore {
  final String league, status, left, center, right, updated;
  final Match game;
  final boolean revealed;

  CompanionScore(WatchSession session, Score raw, long now, boolean en) {
    Score sample = session.display(raw, now);
    Match m = sample == null ? raw.match : sample.match;
    game = m;
    revealed = sample != null;
    league = m.league.compact(en);
    Match.Team first = m.teamAt(0), second = m.teamAt(1);
    String a = first.scoreLabel(en), b = second.scoreLabel(en);
    boolean same = a.equalsIgnoreCase(b);
    left = same ? first.name(en) : a;
    right = same ? second.name(en) : b;
    if (sample != null) status = m.status(en);
    else if (session.viewer.protectedScore(m)) status = en ? "Score hidden" : "防剧透";
    else status = en ? "Waiting for delay" : "等待延迟比分";
    if (m.state == Match.State.PRE) center = m.start != 0 ? Dates.format(m.start, "HH:mm") : "–";
    else center = sample == null ? "–" : m.displayScore();
    updated = sample == null || sample.at <= 0 ? "" : Dates.format(sample.at, "HH:mm:ss");
  }
}
