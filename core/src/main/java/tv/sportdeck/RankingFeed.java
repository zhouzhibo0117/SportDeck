package tv.sportdeck;

import java.io.IOException;

/** Only requested while browsing a season table or leaders. */
public interface RankingFeed {
  Rankings rankings(League league, Rankings.Metric metric) throws IOException;

  /** A missing archive must never fall through to the current leaderboard. */
  default Rankings rankings(League league, Rankings.Metric metric, int season) throws IOException {
    if (season != 0) throw new IOException("Historical ranking unavailable");
    return rankings(league, metric);
  }
}
