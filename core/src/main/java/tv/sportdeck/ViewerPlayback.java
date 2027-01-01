package tv.sportdeck;

import java.util.*;
import org.json.JSONArray;
import tv.sportdeck.PlayerMotion.Score;

/** Viewer settings plus a presentation layer. Nothing here replaces a source board or a replay. */
final class ViewerPlayback {
  static final int QUALITY = 0, STABLE = 1, FAST = 2;
  static final int START = 1, GOAL = 2, CLOSE = 4, FINAL = 8, SCORE = 16, EVENT = 32;
  private static final String GAME_KEY = "[a-z0-9._]{1,40}:[a-zA-Z0-9_-]{1,64}";
  private static final int ALL = START | GOAL | CLOSE | FINAL | SCORE | EVENT;
  private final Set<String> protectedGames = new LinkedHashSet<>(),
      revealed = new LinkedHashSet<>();
  private long eveningStart, eveningEnd, now;
  private List<Match> raw, shown;
  private final Map<String, Match> masks = new LinkedHashMap<>();
  private int presentedDelay;
  int delay, mode, alerts = ALL;
  boolean quiet;
  int calibration = -1;
  Match text;

  void returned(Deck d) {
    if (calibration >= 0) {
      delay = calibration;
      calibration = -1;
      apply(d);
    }
    if (text != null) {
      Match target = text;
      text = null;
      d.video.onInput();
      if (d.page == Deck.Page.DETAIL && target.key.equals(d.current().key)) {
        d.tools = d.profiles = false;
        d.tab = d.extra = 0;
      } else {
        d.visit(target);
        d.tab = 0;
      }
    }
  }

  final ScoreHistory history = new ScoreHistory();
  final FeedExperience feeds = new FeedExperience();

  JSONArray save() {
    return new JSONArray()
        .put(new JSONArray(protectedGames))
        .put(eveningStart)
        .put(eveningEnd)
        .put(new JSONArray(revealed))
        .put(delay)
        .put(mode)
        .put(alerts)
        .put(quiet);
  }

  void restore(JSONArray value) {
    if (value == null) return;
    restoreKeys(value.optJSONArray(0), protectedGames);
    long from = value.optLong(1), to = value.optLong(2);
    if (from > 0 && to > from && to - from <= 24 * 3600000L) {
      eveningStart = from;
      eveningEnd = to;
      restoreKeys(value.optJSONArray(3), revealed);
    }
    delay = Deck.clamp(value.optInt(4), 121);
    mode = Deck.clamp(value.optInt(5), 3);
    alerts = value.optInt(6, ALL) & ALL;
    quiet = value.optBoolean(7);
    raw = null;
  }

  private static void restoreKeys(JSONArray values, Set<String> keys) {
    if (values == null) return;
    for (int i = 0; i < Math.min(128, values.length()); i++) {
      String k = values.optString(i);
      if (k.matches(GAME_KEY)) keys.add(k);
    }
  }

  boolean protectedScore(String key, long start) {
    return protectedGames.contains(key)
        || eveningEnd > 0 && start >= eveningStart && start < eveningEnd && !revealed.contains(key);
  }

  boolean hideMeeting(Analysis.Record r) {
    return protectedScore(r.eventKey, r.date)
        || r.eventKey.isEmpty() && !protectedGames.isEmpty()
        || delay > 0 && r.date > 0 && now >= r.date && now - r.date <= 8 * 3600000L;
  }

  boolean protectedScore(Match m) {
    return m != null && protectedScore(m.key, m.start);
  }

  private void protect(Match m) {
    if (protectedScore(m)) {
      protectedGames.remove(m.key);
      if (m.start >= eveningStart && m.start < eveningEnd) add(revealed, m.key);
    } else {
      revealed.remove(m.key);
      if (m.start < eveningStart || m.start >= eveningEnd) add(protectedGames, m.key);
    }
  }

  private static void add(Set<String> keys, String k) {
    if (!k.matches(GAME_KEY)) return;
    if (keys.size() >= 128) keys.remove(keys.iterator().next());
    keys.add(k);
  }

  void tonight(long at) {
    long[] span = Studio.evening(at);
    boolean turnOff = eveningStart == span[0];
    eveningStart = turnOff ? 0 : span[0];
    eveningEnd = turnOff ? 0 : span[1];
    revealed.clear();
    raw = null;
  }

  long offset() {
    return delay * 1000L;
  }

  // On a cold start a feed can already be paused or final. Never treat a fresh
  // observation as an older score. Completed archive games stay immediately available.
  private boolean recent(Match m) {
    if (m.live() || m.state == Match.State.PAUSED) return true;
    return m.state == Match.State.FINAL
        && m.start > 0
        && now >= m.start
        && now - m.start <= 8 * 3600000L;
  }

  boolean delayed(Match m) {
    m = original(m);
    return delay > 0 && m != null && m.state != Match.State.PRE && (recent(m) || history.has(m));
  }

  void sampleQuery(Match m, long at) {
    if (m == null || m.original != null) return;
    if (m.live()
        || m.state == Match.State.PAUSED
        || m.state == Match.State.FINAL
            && m.start > 0
            && at >= m.start
            && at - m.start <= 8 * 3600000L) history.independently(m, at);
  }

  void sample(Match m, long at) {
    if (m != null && m.state != Match.State.PRE && (recent(m) || history.has(m)))
      history.remember(m, at);
  }

  static Match original(Match m) {
    return m == null || m.original == null ? m : m.original;
  }

  private Match project(Match input) {
    Match m = original(input);
    if (m == null) return null;
    if (protectedScore(m)) return concealed(input, false);
    if (!delayed(m)) return m;
    Score score = history.snapshot(m, now - offset());
    return score == null ? concealed(input, true) : score.match;
  }

  private Match concealed(Match input, boolean wait) {
    if (input.original != null && wait == input.phase.equals("WAIT")) return input;
    Match source = original(input);
    Match prior = masks.get(source.key);
    if (prior != null && prior.original == source && wait == prior.phase.equals("WAIT"))
      return prior;
    Match result = new Match(source, wait);
    if (masks.size() >= 128) masks.remove(masks.keySet().iterator().next());
    masks.put(source.key, result);
    return result;
  }

  static Match visible(Deck d, Match m) {
    return d.library.playback.project(m);
  }

  /** For caller-owned text, a newer raw snapshot is also unsafe to display. */
  static boolean hidden(Deck d, Match m) {
    ViewerPlayback p = d.library.playback;
    return m != null
        && (m.original != null
            || p.protectedScore(m)
            || p.delayed(m) && !p.history.eligible(m, p.now - p.offset()));
  }

  Match.Detail detail(Match m, Match.Detail latest) {
    if (m == null
        || m.original != null
        || protectedScore(m)
        || latest != null && !latest.key.equals(m.key)) return null;
    if (latest != null && !latest.matches(m)) latest = null;
    if (!delayed(m)) return latest;
    if (!history.eligible(m, now - offset())) return null;
    if (latest != null && latest.fetched > 0 && latest.fetched <= now - offset()) return latest;
    return history.detail(m, now - offset());
  }

  void observe(Deck d, long at) {
    boolean crossed = delay > 0 && history.crossed(now - offset(), at - offset());
    now = at;
    if (raw == d.boards.games() && !crossed && presentedDelay == delay) return;
    presentedDelay = delay;
    raw = d.boards.games();
    for (Match m : raw) {
      sample(m, d.boards.observedAt(m));
    }
    shown = projectList(raw);
  }

  boolean tick(Deck d, long at) {
    boolean due = delay > 0 && history.crossed(now - offset(), at - offset());
    if (due) observe(d, at);
    return d.moments.publish(at) || due;
  }

  boolean filtering() {
    return delay > 0 || !protectedGames.isEmpty() || eveningEnd > 0;
  }

  private List<Match> projectList(List<Match> input) {
    if (!filtering()) return input;
    List<Match> result = new ArrayList<>(input.size());
    boolean reordered = false;
    for (Match m : input) {
      Match value = project(m);
      result.add(value);
      reordered |= value.state != m.state;
    }
    if (reordered) Collections.sort(result, Refresh.ORDER);
    return Collections.unmodifiableList(result);
  }

  static List<Match> games(Deck d) {
    ViewerPlayback p = d.library.playback;
    if (p.raw != d.boards.games()) p.observe(d, p.now);
    return p.shown;
  }

  static void menu(Deck d, Match target) {
    ViewerPlayback p = d.library.playback;
    Match m = original(target);
    d.menu.start(Icon.SCREEN, d.tr("观赛设置", "Viewing options"));
    if (m != null) {
      boolean hidden = p.protectedScore(m);
      QuickMenu.Choice shield =
          d.menu
              .add(
                  Icon.SHIELD,
                  d.tr("本场防剧透", "Hide this game’s score"),
                  () -> {
                    p.protect(m);
                    p.apply(d);
                  })
              .detail(
                  hidden
                      ? d.tr("关闭后只揭晓这场比分", "Turn off to reveal this game only")
                      : m.teamAt(0).name(d.english) + " · " + m.teamAt(1).name(d.english))
              .value(d.studio.on(hidden));
      ViewingRows.toggle(shield, hidden);
    }
    long at = System.currentTimeMillis();
    boolean active = p.eveningStart == Studio.evening(at)[0];
    QuickMenu.Choice tonight =
        d.menu
            .add(
                Icon.SHIELD,
                d.tr("今晚防剧透", "Hide tonight’s scores"),
                () -> {
                  p.tonight(at);
                  p.apply(d);
                })
            .detail(d.tr("当地开赛时间 18:00 至次日 12:00", "Local starts from 6 pm to noon the next day"))
            .value(d.studio.on(active));
    ViewingRows.toggle(tonight, active);
    d.menu
        .add(Icon.TIMER, d.tr("比分延迟", "Score delay"), () -> p.delayMenu(d, 0))
        .detail(d.tr("同步延后比分、动态和提醒", "Also delays the activity log and alerts"))
        .value(p.delay + " s");
    d.menu
        .add(Icon.LIVE, d.tr("自动选源", "Automatic feed"), () -> p.strategy(d))
        .detail(d.tr("手动选源优先", "Your manual choice comes first"))
        .value(p.strategyName(d, p.mode));
    d.menu
        .add(Icon.BELL, d.tr("提醒类型", "Alert types"), () -> p.alertMenu(d, 0))
        .detail(d.tr("开赛、进球、决胜时刻和完场", "Starts, goals, close finishes and finals"));
  }

  private void apply(Deck d) {
    raw = null;
    d.changed = true;
    d.toast = "";
    d.toastUntil = 0;
    d.moments.privacyChanged(delay != presentedDelay);
    if (d.page == Deck.Page.DETAIL && protectedScore(d.current())) {
      d.profiles = d.shooting = d.detailControls.focusEvents = d.detailControls.periods = false;
      d.pick = -1;
      d.extra = 0;
    }
    d.reconcile(System.currentTimeMillis());
  }

  private void delayMenu(Deck d, int cursor) {
    d.menu.start(Icon.TIMER, d.tr("比分延迟", "Score delay") + "   ·   " + delay + " s");
    int[] choices = {0, 10, 20, 30, 45, 60, -1, 1};
    for (int i = 0; i < choices.length; i++) {
      final int index = i, value = choices[i];
      boolean fine = index >= 6;
      String title =
          fine
              ? (value < 0 ? "−1 s" : "+1 s")
              : value == 0 ? d.tr("不延迟", "No delay") : value + " s";
      QuickMenu.Choice preset =
          d.menu
              .add(
                  Icon.TIMER,
                  title,
                  () -> {
                    delay = Deck.clamp(fine ? delay + value : value, 121);
                    apply(d);
                    if (fine) delayMenu(d, index);
                  })
              .current(!fine && delay == value)
              .detail(fine ? d.tr("微调 · 0 到 120 秒", "Fine tune · 0–120 s") : "");
      ViewingRows.delay(preset, fine ? Deck.clamp(delay + value, 121) : value);
    }
    d.menu.cursor = cursor;
  }

  String strategyName(Deck d, int i) {
    return i == QUALITY
        ? d.tr("清晰度优先", "Quality first")
        : i == STABLE ? d.tr("稳定优先", "Stability first") : d.tr("起播快优先", "Fast start");
  }

  private void strategy(Deck d) {
    d.menu.start(Icon.LIVE, d.tr("自动选源", "Automatic feed"));
    for (int i = 0; i < 3; i++) {
      final int n = i;
      d.menu
          .add(
              n == QUALITY ? Icon.SCREEN : n == STABLE ? Icon.PULSE : Icon.TIMER,
              strategyName(d, n),
              () -> {
                mode = n;
                d.changed = true;
              })
          .current(mode == i)
          .detail(
              i == QUALITY
                  ? d.tr("播放稳定后比较分辨率", "Compare resolution after startup")
                  : i == STABLE
                      ? d.tr(
                          "参考本场近期卡顿、失败和起播耗时",
                          "Use recent stalls, failures and start times in this game")
                      : d.tr("参考本场近期起播耗时", "Use recent start times for this game"));
    }
    d.menu.cursor = mode;
  }

  void alertMenu(Deck d, int cursor) {
    d.menu.start(Icon.BELL, d.tr("提醒类型", "Alert types"));
    String[] labels = {
      d.tr("开赛", "Kickoff / tipoff"),
      d.tr("进球", "Goals"),
      d.tr("末段胶着", "Close finish"),
      d.tr("完场", "Final"),
      d.tr("普通得分与反超", "Score updates and lead changes"),
      d.tr("红牌、点球及球员目标等", "Cards, penalties and milestones"),
      d.tr("自动静默正在看的比赛", "Mute the game I’m watching")
    };
    for (int i = 0; i < labels.length; i++) {
      final int n = i;
      boolean active = i == 6 ? quiet : (alerts & (1 << i)) != 0;
      QuickMenu.Choice event =
          d.menu
              .add(
                  i == 6 ? Icon.PAUSE : MomentBanner.icon(1 << i),
                  labels[i],
                  () -> {
                    if (n == 6) quiet = !quiet;
                    else alerts ^= 1 << n;
                    d.changed = true;
                    alertMenu(d, n);
                  })
              .value(d.studio.on(active));
      ViewingRows.toggle(event, active);
    }
    d.menu.cursor = cursor;
  }
}
