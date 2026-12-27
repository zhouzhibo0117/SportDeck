package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** A local, shuffled collection. Only the companion game follows scoreboard updates. */
final class Discover {
  static final int SHUFFLE = 0, LINKS = 1, FORM = 2, ALL = 3, FOOTBALL = 4, NBA = 5;
  static final int PICKS = 6, FEATURE = 7, OTHER = 8, FIRST = 9, LAST = 12;
  static final int[] X = {356, 548, 799, 1003, 1141, 1330, 1500, 88, 1152, 88, 530, 972, 1414};
  static final int[] WIDTH = {175, 234, 187, 121, 172, 151, 332, 1040, 680, 418, 418, 418, 418};

  static int top(int i) {
    return i < FEATURE ? 177 : i < FIRST ? 270 : 690;
  }

  static int height(int i) {
    return i < FEATURE ? 65 : i < FIRST ? 332 : 250;
  }

  private final Deck d;
  private final Random random = new Random();
  InForm form;
  private Classics index;
  private ClassicPicks picks;
  private final List<Classics.Entry> bag = new ArrayList<>();
  private int position;
  int filter = ALL, cursor = FEATURE;
  Classics.Entry feature;
  Match other;
  private Classics.Entry fallback;
  private boolean missing;
  private long checked;

  Discover(Deck d) {
    this.d = d;
  }

  void enter(long now) {
    if (index == null) {
      index = new Classics(d.catalog);
      picks = new ClassicPicks(d, index);
      mix(now);
    } else refresh(now);
  }

  boolean accepts(Match m) {
    return acceptsLeague(m.league);
  }

  boolean acceptsLeague(League league) {
    return filter == ALL || (filter == NBA) == league.basketball();
  }

  /** Finish a cycle before repeating an item. Explicit jumps can revisit earlier games. */
  private void mix(long now) {
    bag.clear();
    for (Classics.Entry entry : index.entries) if (accepts(entry.game)) bag.add(entry);
    Collections.shuffle(bag, random);
    if (bag.get(0) == feature) Collections.swap(bag, 0, 1);
    show(0, now);
  }

  private void show(int i, long now) {
    position = i;
    feature = bag.get(i);
    fallback = bag.get((i + 1) % bag.size());
    chooseOther(now);
  }

  void pick(Classics.Entry entry, long now) {
    int at = bag.indexOf(entry);
    if (at < 0) return;
    cursor = FEATURE;
    show(at, now);
  }

  private void next(long now) {
    if (picks.active()) {
      if (!picks.pick(now)) MatchExtras.open(d, picks, 0);
      return;
    }
    if (position + 1 < bag.size()) show(position + 1, now);
    else mix(now);
  }

  private boolean sharedTeam(Match game) {
    if (game.nba() != feature.game.nba()) return false;
    for (int i = 0; i < 2; i++) {
      String id = game.team(i).id;
      if (id.equals(feature.game.home.id) || id.equals(feature.game.away.id)) return true;
    }
    return false;
  }

  private boolean close(Match game) {
    return !ViewerPlayback.hidden(d, game)
        && game.scored()
        && Math.abs(game.home.score - game.away.score) <= (game.nba() ? 5 : 1);
  }

  private boolean tracked(Match game) {
    return d.favorite(game) || d.library.match(game);
  }

  /** Rank by game state and local interests. No external popularity is inferred. */
  private int priority(Match game, long now) {
    if (game == null
        || !accepts(game)
        || game.key.equals(feature.game.key)
        || d.boards.stale(game, now)) return -1;
    long day = 86400000L, until = game.start - now;
    int score;
    if (game.live()) score = 100;
    else if (game.state == Match.State.PRE && until > 0 && until < 7 * day)
      score = until < day ? 55 : 25;
    else if (game.state == Match.State.FINAL && until <= 0 && until > -3 * day && game.scored())
      score = until > -day ? 40 : 15;
    else return -1;
    if (tracked(game)) score += 30;
    if (sharedTeam(game)) score += 18;
    if (close(game)) score += 15;
    if (BracketSeason.supports(game.league) && BracketSeason.knockout(game)) score += 8;
    return score;
  }

  private void chooseOther(long now) {
    checked = now;
    missing = false;
    Match best = null, previous = other;
    int top = -1, ties = 0;
    for (Match game : ViewerPlayback.games(d)) {
      int score = priority(game, now);
      if (score < 0) continue;
      if (previous != null && previous.key.equals(game.key)) score -= 12;
      if (score > top) {
        top = score;
        best = game;
        ties = 1;
      } else if (score == top && random.nextInt(++ties) == 0) best = game;
    }
    other = best != null ? best : fallback.game;
  }

  /** Replace scores by key. Never silently retarget a focused card during a refresh. */
  void refresh(long now) {
    if (feature == null || form != null) return;
    checked = now;
    boolean locked = cursor == OTHER && !d.navigation;
    if (other != fallback.game) {
      Match update = ViewerPlayback.visible(d, d.boards.match(other.key));
      missing = update == null;
      if (update != null) other = update;
      if (locked) return;
      int rank = priority(update, now);
      if (rank >= 0) {
        for (Match game : ViewerPlayback.games(d))
          if (priority(game, now) > rank) {
            chooseOther(now);
            return;
          }
        return;
      }
    }
    if (!locked) chooseOther(now);
  }

  boolean archivedOther() {
    return other == fallback.game;
  }

  boolean unavailable(long now) {
    return !archivedOther() && (missing || priority(other, now) < 0);
  }

  String reason(long now) {
    if (ViewerPlayback.hidden(d, other)) return d.tr("比分已隐藏", "Score hidden");
    if (archivedOther()) return d.tr("更多经典", "Another classic");
    if (unavailable(now)) return d.tr("赛况已变 · 确定刷新", "Game changed · OK to refresh");
    if (tracked(other)) return d.tr("来自关注", "Following");
    if (sharedTeam(other)) return d.tr("同队比赛", "Same team");
    if (close(other))
      return other.live() ? d.tr("比分胶着", "Close game") : d.tr("比分接近", "Close finish");
    if (BracketSeason.supports(other.league) && BracketSeason.knockout(other))
      return d.tr("淘汰赛", "Knockout");
    if (other.live()) return d.tr("正在进行", "Live now");
    return other.scored() ? d.tr("近期赛果", "Recent result") : d.tr("即将开赛", "Coming up");
  }

  String control(int i) {
    switch (i) {
      case SHUFFLE:
        return d.tr("换一批", "Shuffle");
      case LINKS:
        return d.tr("关联比赛", "Related games");
      case FORM:
        return d.tr("近期焦点", "In form");
      case ALL:
        return d.tr("全部", "All");
      case FOOTBALL:
        return d.tr("足球", "Football");
      case PICKS:
        return d.tr("抽选与专题", "Picks & stories");
      default:
        return "NBA";
    }
  }

  String headline() {
    return ViewerPlayback.hidden(d, feature.game)
        ? d.tr("比分已隐藏", "Score hidden")
        : feature.headline(d.english);
  }

  List<ProfileLabels.Metric> cardStats(Subject card) {
    return ViewerPlayback.hidden(d, feature.game)
        ? Collections.emptyList()
        : ProfileLabels.box(card);
  }

  private String label(int i) {
    if (i < FEATURE) return control(i);
    if (i == FEATURE)
      return headline() + "  " + ViewerPlayback.visible(d, feature.game).spoken(d.english);
    if (i == OTHER)
      return reason(checked)
          + (unavailable(checked) ? "" : "  " + ViewerPlayback.visible(d, other).spoken(d.english));
    Subject s = feature.cards[i - FIRST];
    String note =
        ViewerPlayback.hidden(d, feature.game)
            ? d.tr("已隐藏", "Hidden")
            : ProfileLabels.spoken(cardStats(s), d.english);
    return s.name(d.english) + "  " + s.meta(d.english) + "  " + note;
  }

  String focus() {
    return form == null ? label(cursor) : form.label(form.cursor);
  }

  void controls(SpokenControls c) {
    if (form != null) {
      form.controls(c);
      return;
    }
    for (int i = 0; i <= LAST; i++) {
      final int target = i;
      c.button(
          label(i),
          X[i],
          top(i),
          WIDTH[i],
          height(i),
          !d.navigation && i == cursor,
          () -> {
            d.navigation = false;
            cursor = target;
          });
      String id = i < FEATURE ? "control/" + i : i == OTHER ? other.key : feature.game.key;
      if (i >= FIRST) id += "/" + feature.cards[i - FIRST].key;
      c.identify("discover/" + id);
    }
  }

  private void links(long now) {
    boolean en = d.english;
    d.menu.start(Icon.PEOPLE, d.tr("同一球员或球队的经典比赛", "More with these players or teams"));
    for (Classics.Entry entry : index.entries) {
      Subject who = feature.connection(entry);
      if (who == null) continue;
      Match game = entry.game;
      QuickMenu.Choice choice =
          d.menu
              .add(
                  Icon.HISTORY,
                  game.teamAt(0).name(en) + "  ·  " + game.teamAt(1).name(en),
                  () -> {
                    cursor = FEATURE;
                    show(bag.indexOf(entry), now);
                  })
              .detail(who.name(en) + "   ·   " + game.league.label(en))
              .value(Dates.full(game.start, en));
      if (who.player != null) choice.player(who.league, who.player);
      else choice.team(who.team);
    }
    d.menu.add(
        Icon.PEOPLE, d.tr("三至五场短专题", "Stories in 3–5 games"), () -> ClassicStories.show(d, index));
  }

  boolean input(Deck.Key key, long now) {
    if (key == MENU) return false;
    if (form != null) {
      if (key == BACK || key == UP && form.cursor < 0) {
        form = null;
        refresh(now);
        if (key == UP) d.top(now);
      } else form.input(key, now);
      return true;
    }
    if (key == BACK || key == UP && cursor < FEATURE) d.top(now);
    else if (key == NEXT) next(now);
    else if (key == PREV) show(Deck.wrap(position - 1, bag.size()), now);
    else if (key == LEFT || key == RIGHT) {
      int by = key == LEFT ? -1 : 1;
      int low = cursor < FEATURE ? 0 : cursor < FIRST ? FEATURE : FIRST;
      int high = cursor < FEATURE ? PICKS : cursor < FIRST ? OTHER : LAST;
      cursor = Math.max(low, Math.min(high, cursor + by));
    } else if (key == UP)
      cursor =
          cursor == FEATURE ? SHUFFLE : cursor == OTHER ? filter : cursor < LAST ? FEATURE : OTHER;
    else if (key == DOWN) {
      if (cursor < FEATURE) cursor = cursor < ALL || cursor == PICKS ? FEATURE : OTHER;
      else if (cursor < FIRST) cursor = cursor == FEATURE ? FIRST : LAST;
    } else if (key == OK) {
      if (cursor == SHUFFLE) next(now);
      else if (cursor == LINKS) links(now);
      else if (cursor == FORM) form = new InForm(d, index, now);
      else if (cursor == PICKS) MatchExtras.open(d, picks, 0);
      else if (cursor < FEATURE) {
        if (filter != cursor) {
          filter = cursor;
          mix(now);
        } else cursor = FEATURE;
      } else if (cursor == FEATURE) d.visit(feature.game);
      else if (cursor == OTHER) {
        if (unavailable(now)) chooseOther(now);
        else d.visit(other);
      } else d.visit(feature.cards[cursor - FIRST]);
    } else if (key == STAR && cursor >= FIRST) {
      d.studio.toggle(feature.cards[cursor - FIRST]);
    } else if (key == STAR && cursor == OTHER && !archivedOther() && !unavailable(now))
      d.favoriteToggle(other, now);
    return true;
  }
}
