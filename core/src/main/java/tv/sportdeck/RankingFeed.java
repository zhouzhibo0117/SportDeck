package tv.sportdeck;

import java.io.IOException;

/** Only requested while browsing a season table or leaders. */
public interface RankingFeed {
  Rankings rankings(League league, Rankings.Metric metric) throws IOException;
}
