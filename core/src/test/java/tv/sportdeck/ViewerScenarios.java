package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** Regression cases from the TV walkthrough. No live feed or Android state. */
final class ViewerScenarios {
  private int checks;

  private void check(boolean condition, String reason) {
    if (!condition) throw new AssertionError(reason);
    checks++;
  }

  int run() throws Exception {
    TestData data = new TestData();
    Deck d = data.deck;
    d.studio.open(Studio.View.TONIGHT);
    String window = d.studio.caption;
    d.input(LEFT, data.now);
    check(!window.equals(d.studio.caption), "Left must retrieve the previous evening");
    d.input(RIGHT, data.now);
    check(window.equals(d.studio.caption), "Independent evening choice survives refresh");
    d.studio.close();
    check(ArchiveSearch.year("NBA 2015-16") == 2016, "Keep the end year for a split season");
    check(ArchiveSearch.year("2015-12-30") == 2015, "A civil date is not a split season");
    clocks();
    shelf(data);
    taskCounts(data);
    Deck followed = new Deck(new Boards());
    followed.library.extras.pending.add("nba:401910132");
    followed.go(4, data.now);
    followed.tabs.top(data.now);
    followed.input(DOWN, data.now);
    check(followed.nav == TabNavigation.RECAP, "pending result is the first follow action");
    followed.input(OK, data.now);
    check(followed.studio.screen.extra instanceof FollowRecap, "open catch up without typing");
    followed.input(BACK, data.now);
    check(
        followed.navigation && followed.nav == TabNavigation.RECAP,
        "catch up returns to same action");
    navigation(data);
    logoMotion(data.now);
    previewChecks(data);
    return checks;
  }

  private void logoMotion(long now) throws Exception {
    DesktopSurface canvas = new DesktopSurface();
    for (boolean en : new boolean[] {false, true})
      for (int theme : new int[] {1, 2})
        for (int mode : new int[] {0, 1, 2, 3}) {
          Deck d = new Deck(new Boards());
          d.english = en;
          d.appearance = theme;
          d.largeRankings(theme == 2);
          d.reduceMotion = mode == 3;
          d.effects = d.reduceMotion ? 0 : mode;
          d.input(MENU, now);
          for (int i = 0; i < 6; i++) d.input(DOWN, now);
          ViewerOptions option = ViewerOptions.at(d);
          check(option == ViewerOptions.LOGO_MOTION && d.logoMotion && d.col == 1,
              "Logo animations default to On, including when temporarily suppressed");
          String title = en ? "Team logo animations" : "球队 Logo 动效";
          String reason = mode == 0 ? d.tr("聚焦", "focus")
              : mode == 3 ? d.tr("系统", "System") : d.tr("完整", "Full");
          canvas.labels.clear();
          new DeckPainter(canvas, d, now).draw();
          canvas.textBounds.check(153, 975);
          check(canvas.focusCount == 1 && canvas.labels.contains(title)
              && canvas.labels.contains(option.note(d)) && option.note(d).contains(reason),
              "Localized setting and current animation policy fit with one focus ring");
          List<SpokenControls.Item> choices = new ArrayList<>();
          for (SpokenControls.Item item : new SpokenControls(d, now).items)
            if (item.toggle && item.text.startsWith(title)) choices.add(item);
          check(choices.size() == 2, "Two accessible choices for team logo animations");
          SpokenControls.Item off = choices.get(0), on = choices.get(1);
          check(on.selected && !off.selected && on.y == OptionsPainter.rowTop(d.row)
              && on.h == OptionsPainter.HEIGHT && on.text.equals(FocusLabels.focusLabel(d))
              && on.text.contains(reason), "Spoken state matches the selected button");
          d.input(LEFT, now);
          check(d.col == 0 && d.logoMotion && !d.changed, "Preview does not save");
          d.input(BACK, now);
          check(d.page == Deck.Page.HOME && d.logoMotion, "Back cancels an unapplied choice");
          d.input(MENU, now);
          off.focus.run();
          d.input(off.activate, now);
          check(!d.logoMotion && d.changed && d.animated() == (mode == 0),
              "Accessible action saves Off independently of the global policy");
          d.changed = false;
          d.input(UP, now);
          d.input(DOWN, now);
          check(d.col == 0 && !d.changed, "Off persists across focus changes");
          d.input(RIGHT, now);
          d.input(OK, now);
          check(d.logoMotion && d.changed && d.animated() == (mode == 0),
              "Remote OK saves On without changing the global policy");
          d.effects = 0;
          d.reduceMotion = false;
          check(d.animated() && d.logoMotion, "Restoring full effects keeps the saved choice");
        }
  }

  private void previewChecks(TestData fixtures) throws Exception {
    long now = fixtures.now;
    DesktopSurface s = new DesktopSurface();
    for (int n : new int[] {1, 6, 12, 23, 24, 25, League.ALL.size(), 30, 31, 42, 60}) {
      CompetitionGrid grid = new CompetitionGrid(n);
      for (int j = 0; j < n; j++) {
        float x = grid.x(j), y = grid.y(j), radius = grid.size / 2;
        check(
            x - radius >= 120 && x + radius <= 706 && y - radius >= 451 && y + radius <= 912,
            "crest clear of count and edges " + n);
        for (int k = 0; k < j; k++) {
          if (Math.abs(y - grid.y(k)) < grid.size + 6 && Math.abs(x - grid.x(k)) < grid.size + 6)
            throw new AssertionError("overlapping competition marks " + n);
        }
      }
    }
    for (boolean en : new boolean[] {true, false}) {
      for (int theme : new int[] {1, 2}) {
        for (boolean large : new boolean[] {false, true}) {
          Deck d = new Deck(fixtures.boards);
          d.catalog = fixtures.names;
          d.english = en;
          d.appearance = theme;
          d.largeRankings(large);
          d.reduceMotion = large;
          d.reconcile(now);
          d.input(UP, now);
          s.labels.clear();
          new DeckPainter(s, d, now).draw();
          s.textBounds.check(45, 135);
          for (String label :
              en
                  ? new String[] {"Games", "Discover", "Data", "Following", "Game Center"}
                  : new String[] {"比赛", "发现", "数据", "关注", "观赛中心"})
            check(s.labels.contains(label), "complete toolbar label " + label);
          check(!s.labels.contains(en ? "Home" : "赛场"), "no second Home tab");
          for (int history = 0; history < 3; history++) {
            if (history > 0) d.library.remember(new Subject(League.ALL.get(history), null, null));
            d.input(UP, now);
            check(
                d.studio.screen.view == Studio.View.FIND && !d.tabs.focused(), "search owns input");
            d.input(LEFT, now);
            if (history > 0) check(d.studio.screen.option == history - 1, "recent item cycles");
            for (int k = 0; k < d.studio.rows.size(); k++) {
              Studio.Row item = d.studio.selected();
              int index = d.studio.screen.cursor;
              if (item.icon == Icon.CUP) {
                s.labels.clear();
                new DeckPainter(s, d, now).draw();
                String count = League.ALL.size() + (en ? " competitions" : " 项赛事");
                int pos = s.textBounds.text.indexOf(count);
                check(
                    pos >= 0 && s.textBounds.boxes.get(pos).getCenterY() < 426,
                    "count above badges");
                s.textBounds.check(50, 950);
              }
              for (Deck.Key key : new Deck.Key[] {LEFT, RIGHT}) {
                d.input(key, now);
                check(d.studio.screen.cursor == index && !d.tabs.focused(), "stay on Find row");
                new DeckPainter(s, d, now).draw();
                check(
                    s.focusCount == 1 && s.focusBounds.x >= 750 && s.focusBounds.y >= 135,
                    "only the search row owns the outline");
              }
              d.input(DOWN, now);
            }
            d.input(BACK, now);
            check(d.tabs.focused() && d.nav == 0, "search restores exact tab");
          }
        }
      }
    }
    for (String slug :
        new String[] {
          "2026-27-english-premier-league",
          "french-ligue-2",
          "2026-italian-serie-b",
          "round-of-unknown",
          "other-provider-label"
        }) {
      org.json.JSONObject data =
          new org.json.JSONObject(new String(TestData.bytes("eng.1"), "UTF-8"));
      org.json.JSONObject event = EspnFeed.first(data, "events");
      event.put("season", new org.json.JSONObject().put("year", 2026).put("slug", slug));
      Match match = fixtures.feed.parse(League.PREMIER, data.toString().getBytes("UTF-8")).get(0);
      check(match.context.stage.equals(slug), "retain original stage for joins");
      for (boolean en : new boolean[] {false, true}) {
        Deck d = new Deck(new Boards());
        d.english = en;
        d.studio.match(match);
        s.labels.clear();
        new DeckPainter(s, d, now).draw();
        check(
            match.context.label(en).isEmpty()
                && match.context.suffix(en).isEmpty()
                && s.labels.contains(match.league.label(en)),
            "provider season slug never rendered");
        for (String label : s.labels)
          if (label.contains(slug.replace('-', ' '))) throw new AssertionError(label);
      }
    }
    check(
        "半决赛".equals(RoundName.name("semifinals", false))
            && "Round of 16".equals(RoundName.name("round-of-16", true)),
        "retain real stages");
  }

  private void clocks() {
    TimeZone old = TimeZone.getDefault();
    try {
      TimeZone.setDefault(TimeZone.getTimeZone("America/New_York"));
      for (String date :
          new String[] {"2024-03-10T04:00Z", "2024-11-03T03:00Z", "2025-01-01T05:00Z"}) {
        long now = Dates.parse(date);
        GamePeriod night = GamePeriod.night(now);
        check(
            night.contains(now) && !night.contains(night.end) && night.contains(night.end - 1),
            "half open evening");
        check(night.next(1).next(-1).start == night.start, "round trip across DST or New Year");
        check(
            Dates.format(night.start, "HH:mm").equals("18:00")
                && Dates.format(night.end, "HH:mm").equals("12:00"),
            "local boundary");
        check(
            GamePeriod.night(night.end - 1).start == night.start
                && GamePeriod.night(night.end).start == night.next(1).start,
            "noon");
      }
    } finally {
      TimeZone.setDefault(old);
    }
  }

  private Match sample(Match model, String id, long at, Match.State state) {
    return new Match(model.league, id, at, state, "", "", 1, model.home, model.away, "", "", "");
  }

  private void taskCounts(TestData f) {
    long now = f.now;
    Match live = sample(f.boards.match("nba:401910132"), "108", now - 3600000, Match.State.LIVE);
    for (int task = 0; task < 3; task++) {
      Deck d = new Deck(new Boards());
      d.boards.replace(live.league, Collections.singletonList(live), now);
      d.reconcile(now);
      List<Deck.Key> route = new ArrayList<>();
      if (task == 0) {
        d.video.available(live.key);
        route.addAll(Arrays.asList(RIGHT, OK));
      } else {
        route.add(UP);
        route.add(DOWN);
        for (int i = 0; i < (task == 1 ? 5 : 2); i++) route.add(RIGHT);
        route.add(OK);
        if (task == 1) route.addAll(Arrays.asList(UP, OK));
      }
      for (Deck.Key key : route) check(d.input(key, now), "unexpected exit while switching tabs");
      if (task == 0)
        check(d.video.consume(live.key) && route.size() == 2, "verified live in two presses");
      else {
        GamePeriod target =
            task == 1 ? GamePeriod.night(now).next(-1) : GamePeriod.week(now).next(1);
        check(
            d.page == Deck.Page.SCHEDULE
                && d.timeline.period.key.equals(target.key)
                && !d.menu.active()
                && !d.navigation,
            "direct route to " + target.key);
        check(route.size() == (task == 1 ? 10 : 5), "day and week key budget");
      }
    }
  }

  private void shelf(TestData f) {
    Deck d = new Deck(new Boards());
    d.catalog = f.names;
    Match template = f.boards.match("nba:401910132");
    long now = f.now;
    Match live = sample(template, "101", now - 1000, Match.State.LIVE);
    Match future = sample(template, "102", now + 604800000L, Match.State.PRE);
    Match soon = sample(template, "103", now + 1800000, Match.State.PRE);
    Match recent = sample(template, "104", now - 9000000, Match.State.FINAL);
    Match yesterday = sample(template, "105", now - 20000000, Match.State.FINAL);
    List<Match> games = Arrays.asList(future, yesterday, live, recent, soon);
    d.boards.replace(template.league, games, now);
    d.reconcile(now);
    check(
        d.hero() == live && d.others().indexOf(recent) < d.others().indexOf(future),
        "live then recent before next week");
    check(!d.video.verified(live, now), "a score is not a verified video");
    d.video.checking = live.key;
    d.video.checkingUntil = now + 5000;
    check(d.video.checking(live, now), "checking");
    d.video.offers.put(live.key, now + LiveTuning.TTL);
    check(
        d.video.verified(live, now)
            && !d.video.checking(live, now)
            && !d.video.verified(live, now + LiveTuning.TTL),
        "verified and expiry");
    check(
        ViewerDesk.overdue(soon, soon.start)
            && !ViewerDesk.overdue(live, now)
            && !ViewerDesk.overdue(soon, now),
        "wait for feed");
    d.input(DOWN, now);
    d.input(DOWN, now);
    check(d.menu.active(), "multiview tools on rail");
    d.menu.close();
    d.desk.slots(recent, now);
    d.menu.choose(1);
    check(d.library.pins.get(1).equals(recent.key), "pin in slot 2");
    d.menu.choose(1);
    check(d.library.pins.isEmpty(), "undo restores exact pins");
    d.desk.all(now);
    d.menu.choose(4);
    check(d.hero() == future && !d.inRail(), "jump to end of schedule");
    d.boards.replace(template.league, games, now + 1);
    d.reconcile(now + 1);
    check(d.hero() == future, "refresh keeps manual choice");
    d.openMatch(live);
    d.studio.open(Studio.View.FIND);
    d.input(MENU, now);
    check(
        d.page == Deck.Page.DETAIL && d.current() == live && d.studio.screen == null,
        "jump back to game");
    d.input(BACK, now);
    d.desk.resume(now);
    check(d.held == live, "resume uses event ID across same-team fixtures");
    d.input(BACK, now);
    d.search(template.home.en);
    List<Match> hits = new ArrayList<>();
    for (Studio.Row r : d.studio.rows)
      if (r.game != null && games.contains(r.game)) hits.add(r.game);
    check(
        hits.equals(Arrays.asList(live, soon, future, recent, yesterday)),
        "chronological upcoming and newest finals first");
    for (int i = 0; i < 3; i++) d.input(RIGHT, now);
    check(
        d.studio.screen.option == 3 && d.studio.rows.get(1).game == live,
        "remote filter for games");
    d.input(DOWN, now);
    d.studio.screen.error = true;
    d.studio.rebuild();
    check(
        d.studio.selected().game == live && d.studio.screen.option == 3,
        "offline keeps selected match");
    d.studio.close();
    d.search("NBA 2015-16");
    check(d.studio.rows.stream().anyMatch(r -> r.icon == Icon.BRACKET), "hyphen season draw");
    d.search("NBA 2016");
    check(d.studio.rows.stream().anyMatch(r -> r.icon == Icon.CALENDAR), "civil year available");
    d.search("夏洛特山猫");
    check(
        d.studio.rows.stream()
            .anyMatch(
                r ->
                    r.subject != null
                        && r.subject.team != null
                        && HistoricalTeams.badgeYear(r.subject.team) == 2014),
        "period-specific nickname");
    check(SearchChoices.phrase("ZMG").equals(SearchChoices.phrase("字母哥")), "nickname and initials");
    d.studio.close();
    d.go(1, now);
    boolean initial = d.timeline.period.contains(soon.start);
    d.favorites.add(soon.key);
    d.timeline.autoSelect = false;
    d.restoreRow(soon.key, now);
    d.timeline.toggleFollow(now);
    check(initial && d.list().size() == 1 && d.current() == soon, "temporary follows only");
    d.timeline.toggleFollow(now);
    check(d.list().size() > 1 && d.current() == soon, "clear without losing game");
    Match moved = sample(template, "103", future.start, Match.State.PRE);
    d.boards.replace(template.league, Arrays.asList(moved, live), now + 2);
    d.restoreRow(soon.key, now + 2);
    d.filterFocus = false;
    d.timeline.bar = -1;
    check(d.timeline.moved(d.current()) == moved, "cross-week redirect");
    d.input(OK, now + 2);
    check(
        d.current() == moved && d.favorite(moved) && d.timeline.moved(moved) == null,
        "one follow survives move");
    d.boards.replace(template.league, Arrays.asList(soon), now - 1);
    check(d.boards.match(soon.key) == moved, "ignore stale schedule");
    Deck between = new Deck(new Boards());
    Match just = sample(template, "308", now - 100000, Match.State.FINAL);
    between.boards.replace(template.league, Arrays.asList(just, soon), now);
    between.go(1, now);
    check(
        between.current() == just && GameTimeline.boundary(between.list(), now) == 1,
        "nearest focus is independent of the time divider");
    check(
        GameTimeline.boundary(Collections.singletonList(just), now) == 1,
        "time divider after last completed game");
    for (int mode = 0; mode < 3; mode++) {
      Deck empty = new Deck(new Boards());
      empty.setLayout(mode, now);
      empty.input(UP, now);
      empty.input(DOWN, now);
      check(
          empty.page == Deck.Page.SCHEDULE && empty.timeline.bar == 0,
          "compact schedule on empty home " + mode);
    }
    d.timeline.failed = 1;
    d.timeline.pending = 2;
    check(d.timeline.progress().contains("/"), "partial count");
  }

  private void navigation(TestData f) {
    Deck d = f.deck;
    long now = f.now;
    d.go(0, now);
    d.options(Deck.Page.HOME_LAYOUT);
    check(ViewerOptions.rows(d).length == 1, "one fixed navigation layout");
    d.input(BACK, now);
    d.input(UP, now);
    d.input(RIGHT, now);
    check(d.page == Deck.Page.DISCOVER && d.nav == 2, "skip standalone schedule");
    d.input(LEFT, now);
    d.input(OK, now);
    d.input(UP, now);
    d.input(DOWN, now);
    check(d.page == Deck.Page.SCHEDULE && d.timeline.bar == 0, "schedule below spotlight");
    d.input(UP, now);
    d.input(UP, now);
    check(d.studio.screen.view == Studio.View.FIND, "find from header");
    SearchChoices.book(d);
    d.menu.choose(League.NBA.position());
    check(
        d.data.view == DataHub.BOOK && d.page == Deck.Page.RANKINGS && !d.studio.wantsKeyboard,
        "roster without keyboard");
    d.options(Deck.Page.SETTINGS);
    for (int i = 1; i < ViewerOptions.rows(d).length; i++) d.input(DOWN, now);
    d.about.update.isolated = true;
    d.input(RIGHT, now);
    d.input(OK, now);
    check(
        d.about.topic() == About.Topic.HELP && !d.about.update.busy(),
        "Beta never checks stable channel");
    int[] pixels = new int[64 * 64];
    for (int y = 9; y < 55; y++) for (int x = 12; x < 52; x++) pixels[64 * y + x] = 0xff111524;
    int[] before = pixels.clone();
    check(
        NightContrast.small(pixels, 64, 64) && before[9 * 64 + 12] != pixels[9 * 64 + 12],
        "small badge contrast");
    for (int i = 0; i < pixels.length; i++)
      if ((pixels[i] >>> 24) != (before[i] >>> 24)) throw new AssertionError("expanded outline");
    check(pixels[32 * 64 + 32] == before[32 * 64 + 32], "inner colours intact");
  }
}
