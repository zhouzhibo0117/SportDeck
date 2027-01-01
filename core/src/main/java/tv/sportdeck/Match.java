package tv.sportdeck;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Immutable scoreboard row. Details have an independent lifetime. */
public final class Match {
  public enum State {
    PRE,
    LIVE,
    FINAL,
    POSTPONED,
    CANCELLED,
    PAUSED
  }

  public final League league;
  public final String id, key, venue, background, logo, clock, phase;
  public final long start;
  public final State state;
  public final int period;
  public final Team home, away;
  final GameInfo context;
  final Match original; // Only a presentation copy has an original.

  final String darkLogo;
  private volatile TeamColors chartColors;

  // Immutable inputs. A refreshed match has its own cache, even for the same event and detail.
  TeamColors chartColors(boolean dark) {
    TeamColors pair = chartColors;
    if (pair == null || pair.dark != dark)
      chartColors = pair = new TeamColors(teamAt(0), teamAt(1), dark);
    return pair;
  }

  Match(
      League league,
      String id,
      long start,
      State state,
      String phase,
      String clock,
      int period,
      Team home,
      Team away,
      String venue,
      String background,
      String logo) {
    this(
        league,
        id,
        start,
        state,
        phase,
        clock,
        period,
        home,
        away,
        venue,
        background,
        logo,
        "",
        GameInfo.EMPTY);
  }

  Match(
      League league,
      String id,
      long start,
      State state,
      String phase,
      String clock,
      int period,
      Team home,
      Team away,
      String venue,
      String background,
      String logo,
      String darkLogo,
      GameInfo context) {
    original = null;
    this.context = context;
    this.league = league;
    this.id = id;
    key = league.key + ":" + id;
    this.start = start;
    this.state = state;
    this.phase = phase;
    this.clock = clock;
    this.period = period;
    this.home =
        league.basketball()
            ? HistoricalTeams.season(home, context.year)
            : FootballCrests.game(league, home, start, context.year);
    this.away =
        league.basketball()
            ? HistoricalTeams.season(away, context.year)
            : FootballCrests.game(league, away, start, context.year);
    this.venue = venue;
    this.background = background;
    this.logo = logo;
    this.darkLogo = darkLogo;
  }

  /**
   * Keep team identity and kickoff without exposing score, shootout, records, phase or statistics.
   */
  Match(Match source, boolean delayed) {
    original = source;
    league = source.league;
    id = source.id;
    key = source.key;
    start = source.start;
    state = source.state;
    phase = delayed ? "WAIT" : "HIDDEN";
    clock = "";
    period = 0;
    home = concealedTeam(source.home);
    away = concealedTeam(source.away);
    venue = source.venue;
    background = source.background;
    logo = source.logo;
    darkLogo = source.darkLogo;
    context = GameInfo.EMPTY;
  }

  private static Team concealedTeam(Team t) {
    return new Team(
        t.id,
        t.en,
        t.zh,
        t.shortEn,
        t.abbr,
        t.logo,
        "",
        t.color,
        -1,
        -1,
        Collections.emptyList(),
        Collections.emptyMap(),
        t.former,
        t.alternateColor);
  }

  String competitionLogo(boolean dark) {
    return dark && !darkLogo.isEmpty() ? darkLogo : logo;
  }

  public Team team(int i) {
    return i == 0 ? home : away;
  }

  /** Source arrays always use 0 for home and 1 for away. Slot 0 is left or top on screen. */
  public int sideAt(int slot) {
    return nba() ? 1 - slot : slot;
  }

  public Team teamAt(int slot) {
    return team(sideAt(slot));
  }

  public String spoken(boolean en) {
    return teamAt(0).name(en)
        + (scored() ? "  " + displayScore() : "")
        + "  "
        + teamAt(1).name(en)
        + "  "
        + status(en)
        + "  "
        + Dates.stamp(start, en);
  }

  public String displayScore() {
    return scored() ? teamAt(0).score + " – " + teamAt(1).score : "–";
  }

  String displayScore(Analysis.Play play) {
    return nba() ? play.away + " – " + play.home : play.score();
  }

  public boolean live() {
    return state == State.LIVE;
  }

  boolean halftime() {
    return phase.contains("HALFTIME") || phase.contains("HALF_TIME");
  }

  public boolean nba() {
    return league.basketball();
  }

  public boolean scored() {
    return home.score >= 0 && away.score >= 0;
  }

  public String score() {
    return scored() ? home.score + " – " + away.score : "–";
  }

  public String status(boolean en) {
    if (original != null)
      return phase.equals("WAIT")
          ? (en ? "Waiting for delay" : "等待延迟比分")
          : (en ? "Score hidden" : "防剧透");
    switch (state) {
      case PRE:
        return en ? "Upcoming" : "未开赛";
      case POSTPONED:
        return en ? "Postponed" : "延期";
      case CANCELLED:
        return en ? "Cancelled" : "取消";
      case PAUSED:
        return en ? "Suspended" : "暂停";
      case FINAL:
        if (phase.equals("STATUS_FINAL_COIN_TOSS")) return en ? "Coin toss" : "掷币决胜";
        if (phase.equals("STATUS_FINAL_AET_GOLDEN_GOAL")) return en ? "Golden goal" : "加时金球";
        if (home.pens >= 0 && away.pens >= 0 && home.pens != away.pens)
          return (en ? "Pens " : "点球 ") + home.pens + "–" + away.pens;
        if (phase.contains("AET")) return en ? "AET" : "加时完场";
        return en ? (nba() ? "Final" : "FT") : "已完场";
      default:
        if (halftime()) return en ? "Halftime" : "中场休息";
        if (phase.contains("PENALT")) return en ? "Penalties" : "点球大战";
        String s;
        if (nba()) {
          if (period > 4) s = en ? "OT" + (period - 4) : "加时 " + (period - 4);
          else s = en ? "Q" + period : "第 " + period + " 节";
          if (phase.contains("END_PERIOD")) return en ? "End of " + s : s + "结束";
        } else if (period > 2) s = en ? "Extra time" : "加时";
        else s = period == 1 ? (en ? "1st Half" : "上半场") : (en ? "2nd Half" : "下半场");
        return (s + "  " + clock).trim();
    }
  }

  public static final class Team {
    public final String id, en, zh, shortEn, abbr, logo, record;
    public final int color, score, pens;
    final boolean former;
    final int alternateColor;
    public final List<String> periods;
    public final Map<String, String> stats;

    Team(
        String id,
        String en,
        String zh,
        String shortEn,
        String abbr,
        String logo,
        String record,
        int color,
        int score,
        int pens,
        List<String> periods,
        Map<String, String> stats) {
      this(id, en, zh, shortEn, abbr, logo, record, color, score, pens, periods, stats, false);
    }

    Team(
        String id,
        String en,
        String zh,
        String shortEn,
        String abbr,
        String logo,
        String record,
        int color,
        int score,
        int pens,
        List<String> periods,
        Map<String, String> stats,
        boolean former) {
      this(id, en, zh, shortEn, abbr, logo, record, color, score, pens, periods, stats, former, 0);
    }

    Team(
        String id,
        String en,
        String zh,
        String shortEn,
        String abbr,
        String logo,
        String record,
        int color,
        int score,
        int pens,
        List<String> periods,
        Map<String, String> stats,
        boolean former,
        int alternateColor) {
      this.alternateColor = alternateColor;
      this.former = former;
      this.id = id;
      this.en = en;
      this.zh = zh;
      this.shortEn = shortEn.isEmpty() ? en : shortEn;
      this.abbr = abbr;
      this.logo = logo;
      this.record = record;
      this.color = color;
      this.score = score;
      this.pens = pens;
      this.periods = Collections.unmodifiableList(periods);
      this.stats = Collections.unmodifiableMap(stats);
    }

    // A missing scoreboard code is not a licence to truncate the first three letters.
    String scoreLabel(boolean english) {
      return abbr.isEmpty() || abbr.equals("–") ? name(english) : abbr;
    }

    public String name(boolean english) {
      return english ? en : zh;
    }
  }

  public static final class Player {
    public final String id, en, shortEn, number, position, photo, alternate;
    public final String[] stats;

    Player(
        String id,
        String en,
        String shortEn,
        String number,
        String position,
        String photo,
        String[] stats) {
      this(id, en, shortEn, number, position, photo, "", stats);
    }

    Player(
        String id,
        String en,
        String shortEn,
        String number,
        String position,
        String photo,
        String alternate,
        String[] stats) {
      this.alternate = alternate;
      this.en = en;
      this.shortEn = shortEn;
      this.id = id;
      this.number = number;
      this.position = position;
      this.photo = photo;
      this.stats = stats;
    }
  }

  public static final class Moment {
    public final String time, en, kind, id;
    final boolean scoring;
    final long order;
    public final int side;

    Moment(String time, int side, String kind, String en) {
      this(time, side, kind, en, "", false, 0);
    }

    Moment(String time, int side, String kind, String en, String id, boolean scoring, long order) {
      this.scoring = scoring;
      this.order = order;
      this.id = id;
      this.time = time;
      this.side = side;
      this.kind = kind;
      this.en = en;
    }
  }

  public static final class Shot {
    public final double x, y;
    public final boolean made;

    final String player;
    final int period;

    boolean visible() {
      double screen = (y + 5.25) * 8.55;
      return x >= 0 && x <= 50 && screen >= -4 && screen <= 46 * 8.55 + 3;
    }

    Shot(double x, double y, boolean made) {
      this(x, y, made, "", 0);
    }

    Shot(double x, double y, boolean made, String player, int period) {
      this.player = player;
      this.period = period;
      this.x = x;
      this.y = y;
      this.made = made;
    }
  }

  public static final class Side {
    public String formation = "", honors = "";
    Formation.Layout lineup;
    FieldList field;
    int missingLocations, heaves;
    final Appearances appearances = new Appearances();
    public final List<Player> starters = new ArrayList<>(), players = new ArrayList<>();
    final List<String> verifiedLineup = new ArrayList<>();
    public final List<Shot> shots = new ArrayList<>();
    public final List<String[]> recent = new ArrayList<>();
    public Map<String, String> stats = Collections.emptyMap();
  }

  /** Constructed only on the feed worker and published as a complete unit. */
  public static final class Detail {
    public final String key;
    public final Side[] sides = {new Side(), new Side()};
    public final List<Moment> events = new ArrayList<>();
    final Analysis analysis = new Analysis();
    public final List<int[]> lead = new ArrayList<>();
    public final long fetched;
    private final State parsedState;

    Detail(String key, long fetched) {
      this(key, fetched, null);
    }

    Detail(String key, long fetched, State parsedState) {
      this.key = key;
      this.fetched = fetched;
      this.parsedState = parsedState;
    }

    // Previews contain season leaders. After kickoff the same fields hold match totals.
    boolean matches(Match game) {
      return key.equals(game.key)
          && (parsedState == null || (parsedState == State.PRE) == (game.state == State.PRE));
    }

    Player player(int side, int index) {
      List<Player> list = sides[side].players;
      return list.isEmpty() ? null : list.get((index % pairs()) % list.size());
    }

    String athleteKey(int side, int index) {
      Player p = player(side, index);
      return p == null ? "" : p.id;
    }

    public int pairs() {
      return Math.max(sides[0].players.size(), sides[1].players.size());
    }
  }
}
