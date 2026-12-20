package tv.sportdeck;

import java.io.*;
import java.util.*;
import java.util.concurrent.*;

/** Each visible subject owns its requests. A late response cannot update a different subject. */
final class DirectoryEngine {
  private final Feed feed;
  private final ArchiveFeed archive;
  private final Deck deck;
  private final Executor ui;
  private final Runnable repaint;
  private Directory.Entry active;
  private int version;
  private ScheduledThreadPoolExecutor workers;
  private final List<Future<?>> jobs = new ArrayList<>();

  DirectoryEngine(Feed feed, Deck deck, Executor ui, Runnable repaint) {
    this.feed = feed;
    archive = feed.archive();
    this.deck = deck;
    this.ui = ui;
    this.repaint = repaint;
  }

  private void cancel() {
    version++;
    for (Future<?> f : jobs) f.cancel(true);
    jobs.clear();
    if (active != null) active.pending.clear();
    active = null;
  }

  void stop() {
    cancel();
    if (workers != null) workers.shutdownNow();
    workers = null;
  }

  private interface Publish<T> {
    void apply(T data);
  }

  private <T> void request(String tag, Callable<T> read, Publish<T> publish) {
    Directory.Entry e = active;
    if (e.loaded.contains(tag) || !e.pending.add(tag)) return;
    int token = version;
    if (workers == null) {
      workers = new ScheduledThreadPoolExecutor(3);
      workers.setRemoveOnCancelPolicy(true);
    }
    for (Iterator<Future<?>> i = jobs.iterator(); i.hasNext(); ) if (i.next().isDone()) i.remove();
    jobs.add(
        workers.schedule(
            () -> {
              T value = null;
              boolean failed = false;
              try {
                value = read.call();
              } catch (Exception ex) {
                failed = true;
              }
              T result = value;
              boolean error = failed;
              ui.execute(
                  () -> {
                    if (token != version || e != deck.directory.current) return;
                    e.pending.remove(tag);
                    e.loaded.add(tag);
                    if (error) e.errors.add(tag);
                    else publish.apply(result);
                    check();
                    repaint.run();
                  });
            },
            110,
            TimeUnit.MILLISECONDS));
  }

  void check() {
    Directory.Entry e = deck.directory.current;
    if (active != e) {
      cancel();
      active = e;
    }
    if (e == null || archive == null) return;
    if (e.person()) person(e);
    else team(e);
  }

  private void person(Directory.Entry e) {
    League l = e.league;
    String id = e.athlete.id;
    if (!id.matches("[0-9]{1,16}")) return;
    if (e.loaded.add("playerIndex"))
      PlayerHonours.merge(e, PlayerHonours.read(deck.catalog, l, id));
    Profile profile = deck.profileCache.get(e.key);
    if (profile == null)
      request(
          "profile",
          () -> feed.profile(l, id),
          p -> {
            if (p != null) deck.profileCache.put(e.key, p);
          });
    request(
        "bio",
        () -> archive.biography(l, id),
        b -> {
          e.bio = b;
          PlayerHonours.merge(e, b.awards);
        });
    if (e.tab == 1)
      request("season", () -> archive.seasons(l, id, e.team.id), rows -> e.history.addAll(rows));
    Archive.Identity who = deck.directory.identities.get(e.key);
    if (profile != null
        && who == null
        && !deck.directory.identities.containsKey(e.key)
        && (e.tab == 2 || deck.directory.needsPhoto(e.athlete, profile))) {
      request(
          "identity",
          () -> archive.identity(l, profile),
          candidate -> deck.directory.identities.put(e.key, candidate));
    }
    if (e.tab == 2 && who != null) {
      request("honours", () -> archive.honours(l, who), items -> PlayerHonours.merge(e, items));
    }
  }

  static int[] seasons(League l, Calendar c) {
    List<Integer> available = SeasonIndex.years(l, c);
    int[] years = new int[Math.min(available.size(), SeasonIndex.BATCH)];
    for (int i = 0; i < years.length; i++) years[i] = available.get(i);
    return years;
  }

  private void team(Directory.Entry e) {
    League l = e.league;
    String team = e.team.id;
    if (!team.matches("[0-9]{1,16}")) return;
    if (e.loaded.add("titles")) e.awards.addAll(archive.titles(l, team));
    if (e.tab == 0) request("club", () -> archive.club(l, e.team), club -> e.club = club);
    request("roster", () -> archive.roster(l, team), roster -> e.roster = roster);
    if (e.tab != 1) return;
    if (e.requestedYears.isEmpty()) {
      for (int year : seasons(l, Calendar.getInstance())) e.requestedYears.add(year);
    }
    for (int year : e.requestedYears) {
      request(
          "season" + year,
          () -> archive.record(l, team, year),
          record -> {
            if (record != null && record.year == year && l.key.equals(record.competition)) {
              e.addSeason(record);
            }
          });
    }
  }
}
