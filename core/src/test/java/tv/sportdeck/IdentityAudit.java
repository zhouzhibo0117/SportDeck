package tv.sportdeck;

import java.io.*;
import java.nio.file.*;
import java.util.*;

public final class IdentityAudit {
  static PrintWriter w;
  static Catalog catalog;
  static int n;
  static Set<String> terms = new TreeSet<>();

  static void term(String kind, String raw, String zh, String en) {
    if (raw.isEmpty()) return;
    terms.add(String.join("\t", kind, TextFit.clean(raw), TextFit.clean(zh), TextFit.clean(en)));
  }

  static int paired, ellipses;

  static void cards(DesktopSurface s, Match m) {
    for (boolean en : new boolean[] {false, true})
      for (boolean zoom : new boolean[] {false, true})
        for (int width : new int[] {152, 204, 308}) {
          s.beginFrame(false);
          s.labels.clear();
          CardNames.draw(s, m, en, width > 260, 100, 400, width, -1, zoom);
          paired++;
          if (s.textBounds.boxes.size() != 2) throw new AssertionError("Labels " + m.key);
          if (s.textBounds.text.get(0).equals(s.textBounds.text.get(1)))
            throw new AssertionError("Indistinguishable " + m.key + " " + s.textBounds.text);
          for (int j = 0; j < 2; j++) {
            if (s.textBounds.boxes.get(j).getMaxX() > 100.1 + width)
              throw new AssertionError("Card " + m.key);
            if (s.textBounds.text.get(j).endsWith("…")) ellipses++;
          }
        }
  }

  private static void add(
      String src, League l, int year, Match.Team t, Match.Player p, String title, String event) {
    if (t == null) t = Subject.team("", "", "", "", "");
    String[] line = {
      src,
      l.toString(),
      l.sport(),
      "" + year,
      t.id,
      t.en,
      t.zh,
      t.shortEn,
      t.abbr,
      CardNames.compact(t, l.basketball(), true),
      CardNames.compact(t, l.basketball(), false),
      t.logo,
      p == null ? "" : p.id,
      p == null ? title : p.en,
      p == null ? "" : p.shortEn,
      event,
      SeasonMarks.resource(t.logo)
    };
    for (int i = 0; i < line.length; i++)
      line[i] = line[i] == null ? "" : TextFit.clean(line[i]).trim();
    w.println(String.join("\t", line));
    n++;
  }

  private static byte[] raw(Path base, String url) throws IOException {
    Path file = base.resolve(RankingAudit.key(url));

    try (InputStream in = Files.newInputStream(file)) {
      return RankingAudit.unpack(in);
    }
  }

  public static void main(String[] args) throws Exception {
    if (args.length == 2) {
      widths(Paths.get(args[0]), Paths.get(args[1]));
      return;
    }
    Path dir = Paths.get(args[0]), draw = Paths.get(args[1]);
    catalog = TestData.catalog();
    w =
        new PrintWriter(
            new BufferedWriter(new OutputStreamWriter(new FileOutputStream(args[2]), "UTF-8")));
    w.println(
        "source\tleague\tsport\tyear\tid\ten\tzh\tshort\tabbr\tcompact\tcn\tlogo\tpid\tplayer\tnick"
            + "\tmatch\tresource");
    RankingArchive source = new RankingArchive(catalog, url -> Archive.json(raw(dir, url)));
    int queries = 0, fail = 0;
    Set<String> expected = new HashSet<>();
    for (League l : League.ALL)
      for (int y : RankingSeason.years(l, RankingAudit.AT))
        for (Rankings.Metric m : RankingAudit.metrics(l)) expected.add(l + " " + y + " " + m);
    for (String line : Files.readAllLines(dir.resolve("results.tsv"))) {
      String[] args2 = line.split("[ \\t]");
      League l = League.valueOf(args2[0]);
      int year = Integer.parseInt(args2[1]);
      try {
        Rankings r = source.load(l, Rankings.Metric.valueOf(args2[2]), year);
        int prev = n;
        for (Rankings.Page page : r.pages) {
          term("group", page.group, page.title(false), page.title(true));
          for (Rankings.Row row : page.rows) {
            term(
                "note",
                row.note,
                StandingLanguage.note(row.note, false, ""),
                StandingLanguage.note(row.note, true, ""));
            add("rank", l, year, row.team, row.athlete, row.player, args2[2]);
          }
        }
        if (!Integer.toString(n - prev).equals(args2[3]))
          throw new AssertionError(line + " got " + (n - prev));
      } catch (IOException ex) {
        if (!args2[3].equals("unavailable")) throw ex;
        fail++;
      }
      if (!expected.remove(args2[0] + " " + args2[1] + " " + args2[2]))
        throw new AssertionError("Unknown or repeated " + line);
      queries++;
    }
    if (!expected.isEmpty()) throw new AssertionError("Missing queries " + expected);
    System.out.println("queries=" + queries + " records=" + n + " unavailable=" + fail);
    w.flush();
    DesktopSurface s = new DesktopSurface();
    s.measureOnly = true;
    SeasonFeed playoffs =
        new SeasonFeed(
            new EspnFeed(catalog, null),
            (l, date, limit) -> raw(draw, DrawAudit.address(l, date, limit)));
    for (League l : new League[] {League.NBA, League.CHAMPIONS, League.AMERICAS}) {
      for (int year = l == League.NBA ? 1984 : l == League.CHAMPIONS ? 2003 : 2021;
          year <= (l == League.AMERICAS ? 2021 : 2026);
          year++) {
        for (Match m : playoffs.load(l, year).games) {
          cards(s, m);
          add("game", l, year, m.away, null, "", m.id);
          add("game", l, year, m.home, null, "", m.id);
        }
      }
    }
    for (League l : League.ALL)
      for (DataIndex.Entry row : catalog.champions(l)) {
        if (row.year.matches("[0-9]{4}"))
          add("title", l, Integer.parseInt(row.year), row.subject.team, null, "", "");
      }
    for (League l : League.ALL)
      for (int year : catalog.awardYears(l))
        for (String field : catalog.awards(l, year)) {
          int at = field.indexOf('=');
          if (at < 1) continue;
          String type = field.substring(0, at);
          AwardType kind = AwardType.valueOf(type);
          term("award", l + " " + type, kind.text(false, l), kind.text(true, l));
          for (String winner : field.substring(at + 1).split(";")) {
            String[] a = winner.split("~");
            Subject who = SeasonAwards.linked(catalog, l, year, a);
            Match.Team team =
                who != null
                    ? who.team
                    : a.length >= 3 ? SeasonAwards.team(catalog, l, a[2], year) : null;
            Match.Player player =
                who != null
                    ? who.player
                    : a.length >= 3
                        ? new Match.Player(
                            a[1], a[0], PlayerNames.tail(a[0]), "", "", "", new String[0])
                        : null;
            add("award", l, year, team, player, a[0], type);
          }
        }
    for (String line : Files.readAllLines(Paths.get("app/src/main/assets/names.tsv"))) {
      String[] f = line.split("\t", -1);
      String[] pair = f[0].split("[.]", 2);
      if (pair.length < 2) continue;
      String id = pair[1];
      switch (pair[0]) {
        case "soccer":
          League l = catalog.nationalTeam(id) ? League.WORLD : League.PREMIER;
          add("catalog", l, 0, FootballAward.team(catalog, l, id, 0), null, "", "");
          break;
        case "nba":
        case "retired":
          add(
              "catalog",
              League.NBA,
              0,
              Subject.team(
                  id,
                  f[2],
                  f[1],
                  catalog.code(League.NBA, id, f[3]),
                  catalog.badge(League.NBA, id, "")),
              null,
              "",
              "");
          break;
        case "club":
          add(
              "catalog",
              League.PREMIER,
              0,
              LeaderHistory.club(catalog, League.PREMIER, 0, "@" + id),
              null,
              "",
              "");
          break;
      }
    }
    for (int y = 1947; y <= 1989; y++)
      for (String[] a : EarlyBasketball.records(catalog, y)) {
        Match.Player player =
            PlayerNames.at(
                League.NBA,
                catalog.player(League.NBA, a[2], a[0], a[0], "", "", "", new String[0]),
                y,
                0);
        for (String id : a[1].split("[+]"))
          add("roster", League.NBA, y, EarlyBasketball.team(catalog, id, y), player, "", "");
      }
    w.close();
    for (League l : League.ALL) {
      term("league", l.toString(), l.label(false), l.label(true));
      term("compact", l.toString(), l.compact(false), l.compact(true));
    }
    Files.write(Paths.get(args[2]).resolveSibling("terms.tsv"), terms);
    System.out.println("total=" + n + " pairedCards=" + paired + " labelsWithEllipsis=" + ellipses);
  }

  private static void widths(Path source, Path output) throws Exception {
    Set<String> teams = new TreeSet<>(),
        players = new TreeSet<>(),
        brief = new TreeSet<>(),
        codes = new TreeSet<>(),
        nick = new TreeSet<>();
    try (BufferedReader reader = Files.newBufferedReader(source)) {
      reader.readLine();
      String line;
      while ((line = reader.readLine()) != null) {
        String[] f = line.split("\t", -1);
        teams.add(f[5]);
        teams.add(f[6]);
        codes.add(f[8]);
        brief.add(f[9]);
        brief.add(f[10]);
        players.add(f[13]);
        nick.add(f[14]);
      }
    }
    DesktopSurface surface = new DesktopSurface();
    surface.measureOnly = true;
    try (PrintWriter log = new PrintWriter(Files.newBufferedWriter(output))) {
      log.println("role\twidth\tsize\ttotal\ttwoLines\tellipsis\toverflow\tlongestEllipsized");
      run(
          surface, log, "team", teams, true, 246, 26, 286, 27, 288, 26, 345, 29, 370, 29, 382, 28,
          522, 31, 543, 32, 552, 29, 681, 34, 741, 34, 745, 34);
      run(surface, log, "column", teams, false, 280, 26, 305, 26, 341, 26, 366, 29, 389, 32);
      run(surface, log, "card", brief, false, 63, 24, 96, 24, 152, 29, 204, 29, 308, 36);
      run(surface, log, "code", codes, false, 65, 21, 103, 30, 119, 23);
      run(surface, log, "shirt", nick, false, 98, 24, 140, 24, 185, 24);
      run(
          surface, log, "player", players, true, 165, 24, 282, 27, 331, 26, 355, 29, 355, 34, 366,
          27, 395, 29, 431, 28, 440, 29, 447, 29, 500, 30, 524, 30, 531, 29, 558, 29, 565, 30, 589,
          29, 655, 34);
    }
  }

  private static void run(
      DesktopSurface s,
      PrintWriter log,
      String role,
      Set<String> names,
      boolean dual,
      int... dims) {
    names.remove("");
    int[][] stats = new int[dims.length / 2][3];
    String[] longest = new String[stats.length];
    Arrays.fill(longest, "");
    for (String name : names)
      for (int i = 0; i < stats.length; i++) {
        int width = dims[i * 2], size = dims[i * 2 + 1];
        s.beginFrame(false);
        s.labels.clear();
        if (dual) TextFit.twoLines(s, name, 100, 400, width, size, Surface.LEFT, -1, size * .90f);
        else TextFit.line(s, name, 100, 400, width, size, true, Surface.LEFT, -1);
        int count = s.textBounds.boxes.size();
        if (count == 2) stats[i][0]++;
        boolean clipped = false, bad = count < 1 || count > (dual ? 2 : 1);
        double end = 0;
        for (int j = 0; j < count; j++) {
          java.awt.geom.Rectangle2D r = s.textBounds.boxes.get(j);
          if (r.getMinX() < 99.9 || r.getMaxX() > 100.1 + width || r.getMinY() < end) bad = true;
          end = r.getMaxY();
          if (s.textBounds.text.get(j).endsWith("…")) clipped = true;
        }
        if (clipped) {
          stats[i][1]++;
          if (name.length() > longest[i].length()) longest[i] = name;
        }
        if (bad) {
          stats[i][2]++;
          System.err.println(role + " " + width + " " + name);
        }
      }
    for (int i = 0; i < stats.length; i++)
      log.println(
          role
              + "\t"
              + dims[i * 2]
              + "\t"
              + dims[i * 2 + 1]
              + "\t"
              + names.size()
              + "\t"
              + stats[i][0]
              + "\t"
              + stats[i][1]
              + "\t"
              + stats[i][2]
              + "\t"
              + longest[i]);
    log.flush();
    System.out.println(role + " " + names.size() + " x " + stats.length);
  }
}
