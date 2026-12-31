package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** Exercise the visible controls and their spoken counterparts on Android and Java2D. */
final class ViewingScenarios {
  private final PlaybackScenarios fixture;
  private final DesktopSurface s;
  private int count;

  ViewingScenarios(PlaybackScenarios fixture, DesktopSurface surface) {
    this.fixture = fixture;
    this.s = surface;
  }

  private void check(boolean ok, String name) {
    if (!ok) throw new AssertionError(name);
    count++;
  }

  int run() {
    for (boolean en : new boolean[] {false, true}) {
      for (int theme : new int[] {1, 2}) {
        Match m = fixture.match("20383", 147, 145);
        Deck d = fixture.board(m);
        d.english = en;
        d.appearance = theme;
        d.reduceMotion = true;
        d.browse.large = true;
        playback(d, m);
        dates(d);
        settings(d);
      }
    }
    empty();
    return count;
  }

  private void show(Deck d) {
    s.beginFrame(d.menu.active());
    s.labels.clear();
    new MenuSheet(s, d, fixture.at).draw();
    s.textBounds.check(40, 1040);
    check(s.focusCount == 1, "one menu focus");
  }

  private void playback(Deck d, Match m) {
    WatchSession session = new WatchSession(d, m, fixture.at);
    ScoreStrip normal = new ScoreStrip(session, d.english, fixture.at, false);
    check(
        normal.spoken().contains(m.displayScore()) && normal.height() == ScoreStrip.HEIGHT,
        "strip order");
    s.beginFrame(false);
    normal.draw(s);
    s.textBounds.check(0, normal.height());
    d.desk.tools(m, fixture.at);
    for (QuickMenu.Choice item : d.menu.items)
      check(
          !item.label.contains(d.tr("加入平行比赛日", "Add to parallel matchday")),
          "live is not a replay");
    ViewerPlayback.menu(d, m);
    show(d);
    d.menu.choose(0);
    ScoreStrip hidden = new ScoreStrip(session, d.english, fixture.at, true);
    check(
        hidden.height() == ScoreStrip.HEIGHT
            && !hidden.spoken().contains("147")
            && !hidden.spoken().contains("145"),
        "no narration or calibration while hidden");
    ViewerPlayback.menu(d, m);
    check(
        d.menu.items.get(0).value.equals(d.studio.on(true))
            && d.menu.items.get(0).label.equals(d.tr("本场防剧透", "Hide this game’s score")),
        "toggle subject is the protection");
    d.menu.close();
    d.desk.all(fixture.at);
    show(d);
    check(
        !d.menu.items.get(0).spoken(d.english).contains("147")
            && !s.labels.contains(m.displayScore()),
        "all games respects protection");
    ViewerPlayback.menu(d, m);
    d.menu.choose(0);
    ViewerPlayback.menu(d, m);
    d.menu.choose(2);
    for (int i = 0; i < 8; i++) {
      d.menu.cursor = i;
      show(d);
    }
    d.menu.choose(6);
    check(d.library.playback.delay == 0 && d.menu.cursor == 6, "delay minimum and focus");
    d.menu.choose(7);
    check(d.library.playback.delay == 1 && d.menu.cursor == 7, "one second adjustment");
    ViewerPlayback.menu(d, m);
    d.menu.choose(3);
    Set<Icon> icons = new HashSet<>();
    for (QuickMenu.Choice option : d.menu.items) icons.add(option.icon);
    check(icons.size() == 3, "different feed priorities");
    show(d);
    d.library.playback.alertMenu(d, 0);
    for (int i = 0; i < 7; i++) {
      String old = d.menu.items.get(i).value;
      d.menu.choose(i);
      check(
          !old.equals(d.menu.items.get(i).value)
              && d.menu.cursor == i
              && !d.menu.items.get(i).current,
          "single alert status");
      show(d);
    }
    FeedExperience stats = new FeedExperience();
    String label = "原声12";
    stats.first(m.key, label, 1000, 1280, 720, fixture.at);
    String brief = stats.summary(m.key, label, d.english, fixture.at, false);
    check(
        brief.contains("1280")
            && !brief.contains("1.0 s")
            && stats.summary(m.key, label, d.english, fixture.at, true).contains("1.0 s"),
        "only focused line shows start time");
    check(
        FeedExperience.identifier(label, 1).equals("12")
            && FeedExperience.identifier("中文高清Q⑤", 1).equals("Q⑤"),
        "source IDs");
    check(
        !stats.summary("eng.1:20383", label, d.english, fixture.at, true).contains("1280"),
        "isolated source observations");
    d.menu.close();
  }

  private void dates(Deck d) {
    DatePicker picker = new DatePicker(d, null, fixture.at);
    for (int month = 0; month < 24; month++) {
      picker.date.set(2024 + month / 12, month % 12, 1);
      picker.days();
      QuickMenu q = d.menu;
      MenuLayout box = new MenuLayout(q);
      check(box.width(0) > box.width(1) * 6 && box.y(0) < box.y(1), "separate month button");
      for (int day = 1; day < q.items.size(); day++) {
        picker.date.set(Calendar.DATE, day);
        int expected = (picker.date.get(Calendar.DAY_OF_WEEK) + 5) % 7;
        check(
            box.x(day) == box.x(0) + box.step * expected
                && box.y(day) + box.height < box.bottom - 85,
            "calendar cell and footer");
        if (day > 7)
          check(box.x(day) == box.x(day - 7) && box.y(day) > box.y(day - 7), "week alignment");
      }
      q.input(DOWN);
      check(q.cursor == 1, "month to first day");
      q.input(UP);
      check(q.cursor == 0, "first week to month");
      if (month == 1 || month == 8) {
        q.cursor = q.items.size() - 1;
        show(d);
        check(
            new SpokenControls(d, fixture.at).items.size() == q.items.size(),
            "no blank weekday targets");
      }
      q.close();
      check(q.weekday < 0 && q.columns == 1, "no calendar state left on next menu");
    }
  }

  private void settings(Deck d) {
    d.about.open();
    d.about.installed(ReleaseHighlights.VERSION);
    d.about.input(RIGHT);
    check(
        AboutContent.current(d).title.contains(ReleaseHighlights.VERSION),
        "notes match installed version");
    d.about.input(DOWN);
    d.boards.fail(League.WORLD);
    int[] counts = AboutContent.current(d).counts;
    check(
        counts[0] == 1 && counts[0] + counts[1] + counts[2] == League.ALL.size(),
        "mutually exclusive sync counts");
    d.about.input(RIGHT);
    check(AboutContent.current(d).rows.get(0).league == League.WORLD, "failures first");
    for (int i = 0; i < 4; i++) d.about.input(DOWN);
    UpdateState u = d.about.update;
    d.about.input(RIGHT);
    u.address(u.generation(), "192.0.2.10:45678", "00000000");
    AboutContent pair = AboutContent.current(d);
    check(
        pair.link == null && !pair.spoken().contains("GitHub") && u.secondsLeft() > 0,
        "pairing excludes repository");
    s.beginFrame(false);
    s.labels.clear();
    new AboutPainter(s, d, fixture.at).draw();
    check(
        s.labels.contains("0000") && s.labels.contains("192.0.2.10:45678"),
        "pairing code keeps leading zeros");
    d.about.input(BACK);
    check(
        u.pairingCode().isEmpty() && AboutContent.current(d).link != null,
        "Back disarms and restores feedback");
    LiveSettings rules = d.video.service;
    rules.state.automatic = true;
    rules.confirm = true;
    check(
        ViewerOptions.RESET.title(d).equals(d.tr("关闭自动更新", "Turn off automatic updates")),
        "no identical rules arrow");
    d.cache.logos = 1024 * 1024;
    d.cache.photos = 7 * 1024 * 1024;
    d.cache.open(d);
    check(
        d.menu.items.get(0).value.contains("7.0") && d.menu.items.get(1).value.contains("8.0"),
        "show estimated recovery by action");
    show(d);
    d.menu.close();
  }

  private void empty() {
    Deck d = new Deck(new Boards());
    d.navigation = false;
    d.cursor.input(0, 0, 0, true, fixture.at);
    check(!d.retry && d.page == Deck.Page.HOME, "loading cannot retry");
    for (League league : League.ALL) d.boards.replace(league, Collections.emptyList(), fixture.at);
    d.cursor.input(0, 0, 0, true, fixture.at);
    check(!d.retry && d.page == Deck.Page.SCHEDULE, "empty leads to schedule");
  }
}
