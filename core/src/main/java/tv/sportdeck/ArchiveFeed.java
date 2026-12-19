package tv.sportdeck;

import java.io.IOException;
import java.util.List;

/** On-demand queries only. These requests never occupy the scoreboard workers. */
interface ArchiveFeed {
  Archive.Club club(League league, Match.Team team) throws IOException;

  Archive.Roster roster(League league, String id) throws IOException;

  Archive.Season record(League league, String id, int year) throws IOException;

  List<Archive.Award> titles(League league, String team);

  Archive.Bio biography(League league, String id) throws IOException;

  List<Archive.Season> seasons(League league, String id, String team) throws IOException;

  Archive.Identity identity(League league, Profile p) throws IOException;

  List<Archive.Award> honours(League league, Archive.Identity who) throws IOException;
}
