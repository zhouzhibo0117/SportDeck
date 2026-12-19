package tv.sportdeck;

import java.io.IOException;
import java.util.Collections;
import java.util.List;

/** Provider boundary. Never block the UI thread with these methods. */
public interface Feed extends RankingFeed {
  /** Saved results are published in one pass to keep the first visible match list stable. */
  final class Saved {
    final League league;
    final List<Match> games;
    final long fetched;

    public Saved(League league, List<Match> games, long fetched) {
      this.league = league;
      this.games = games;
      this.fetched = fetched;
    }
  }

  default List<Saved> restore() {
    return Collections.emptyList();
  }

  List<Match> board(League league, String date) throws IOException;

  default Explorer explorer() throws IOException {
    throw new IOException("Explorer unavailable");
  }

  default ArchiveFeed archive() {
    return null;
  }

  default Profile profile(League league, String athleteId) throws IOException {
    throw new IOException("No profile provider");
  }

  Match.Detail detail(Match game) throws IOException;
}
