package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

import java.util.*;

/** A bounded drill-down. Leaving a player restores the exact team row or original match/list. */
final class Directory {
  static final int ROWS = 6;
  static final int STINTS = 4;

  interface ImageState {
    boolean failed(String url);
  }

  ImageState images = url -> false;
  Entry current;
  Entry parent;
  final Map<String, Archive.Identity> identities =
      new LinkedHashMap<String, Archive.Identity>(32, .75f, true) {
        protected boolean removeEldestEntry(Map.Entry<String, Archive.Identity> e) {
          return size() > 64;
        }
      };

  boolean missing(String url) {
    return url == null || url.isEmpty() || images.failed(url);
  }

  boolean needsPhoto(Match.Player p, Profile profile) {
    return p != null
        && missing(p.photo)
        && missing(p.alternate)
        && (profile == null || missing(profile.photo));
  }

  static final class Entry {
    final League league;
    final Match.Team team;
    final Match.Player athlete;
    final String key;
    final Set<String> loaded = new HashSet<>(), pending = new HashSet<>(), errors = new HashSet<>();
    final List<Archive.Season> history = new ArrayList<>();
    final List<Archive.Award> awards = new ArrayList<>();
    Archive.Roster roster;
    Archive.Club club;
    Archive.Bio bio;
    int tab;
    final int[] cursor = new int[4];

    Entry(League l, Match.Team t, Match.Player a) {
      league = l;
      team = t;
      athlete = a;
      key = l.sport() + "." + (a == null ? t.id : a.id);
    }

    boolean person() {
      return athlete != null;
    }

    int count() {
      switch (tab) {
        case 0:
          return bio == null ? 0 : bio.clubs.size();
        case 1:
          return history.size();
        case 2:
          return awards.size();
        case 3:
          return roster == null ? 0 : roster.players.size();
        default:
          return 0;
      }
    }

    int size() {
      return tab == 0 ? STINTS : ROWS;
    }

    int offset() {
      return cursor[tab] / size() * size();
    }

    int pages() {
      return Math.max(1, (count() + size() - 1) / size());
    }

    String name(boolean en) {
      return person() ? athlete.en : team.name(en);
    }

    String title(Deck d, int n) {
      switch (n) {
        case 0:
          return d.tr("概览", "Overview");
        case 1:
          return d.tr("历年数据", "Seasons");
        case 2:
          return d.tr("荣誉", "Honours");
        default:
          return d.tr("球员名单", "Squad");
      }
    }

    String focus(Deck d) {
      String label = name(d.english) + "  " + title(d, tab);
      if (tab == 3 && count() > 0) label += "  " + roster.players.get(cursor[3]).en;
      return label;
    }

    boolean busy() {
      if (tab == 0)
        return pending.contains("club")
            || pending.contains("bio")
            || pending.contains("profile")
            || pending.contains("roster");
      if (tab == 1) for (String tag : pending) if (tag.startsWith("season")) return true;
      if (tab == 2)
        return pending.contains("bio")
            || pending.contains("profile")
            || pending.contains("identity")
            || pending.contains("honours");
      return tab == 3 && pending.contains("roster");
    }
  }

  void open(League l, Match.Team t, Match.Player p) {
    parent = current;
    current = new Entry(l, t, p);
  }

  void input(Deck.Key key) {
    Entry e = current;
    if (key == BACK) {
      current = parent;
      parent = null;
      return;
    }
    int n = e.person() ? 3 : 4;
    if (key == LEFT || key == RIGHT) {
      e.tab = (e.tab + (key == LEFT ? -1 : 1) + n) % n;
      return;
    }
    if (key == OK) {
      if (e.tab == 3 && e.count() > 0) {
        open(e.league, e.team, e.roster.players.get(e.cursor[3]));
        return;
      }
      if (!e.errors.isEmpty()) {
        e.loaded.removeAll(e.errors);
        e.errors.clear();
        return;
      }
    }
    int by = key == UP || key == PREV ? -1 : key == DOWN || key == NEXT || key == OK ? 1 : 0;
    if (by == 0) return;
    if (e.tab == 3 && key != NEXT && key != PREV)
      e.cursor[3] = Math.max(0, Math.min(e.count() - 1, e.cursor[3] + by));
    else e.cursor[e.tab] = e.size() * ((e.offset() / e.size() + by + e.pages()) % e.pages());
  }
}
