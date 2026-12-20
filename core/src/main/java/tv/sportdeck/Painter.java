package tv.sportdeck;

import static tv.sportdeck.Surface.*;

import java.util.*;

/** Shared drawing primitives in 1920 × 1080 design units. */
abstract class Painter {
  final Surface s;
  final Deck d;
  final long now;
  final boolean en, dark;
  final int bg, card, ink, muted, soft, focus, red, blue, orange;
  static final int WHITE = 0xffffffff, BLACK = 0xff101622;

  Painter(Surface s, Deck d, long now) {
    this.s = s;
    this.d = d;
    this.now = now;
    en = d.english;
    dark = d.dark();
    bg = dark ? 0xff090c13 : 0xffecf0f5;
    card = dark ? 0xff191e28 : WHITE;
    ink = dark ? 0xfff7f9fc : BLACK;
    muted = dark ? 0xffbdc6d3 : 0xff465365;
    soft = dark ? 0xff242b38 : 0xffdce3ed;
    focus = dark ? WHITE : 0xff1a548e;
    red = dark ? 0xffff91a4 : 0xff9c1634;
    blue = dark ? 0xff80caff : 0xff1466bd;
    orange = dark ? 0xffffb471 : 0xffa74108;
  }

  void reusable(PanelStamp.Slot slot, Match m, Match.Detail detail, Runnable draw) {
    s.panel(new PanelStamp(slot, m, detail, d, s), draw);
  }

  String t(String cn, String eng) {
    return en ? eng : cn;
  }

  final String phaseLabel(Match m) {
    if (m.state == Match.State.PRE) return m.status(en);
    return phase(m, false);
  }

  static int alpha(int value, int a) {
    return (value & 0xffffff) | (a << 24);
  }

  static int blend(int a, int b, float k) {
    int out = 0xff000000;
    for (int i = 0; i <= 16; i += 8)
      out |= (int) (((a >> i) & 255) * (1 - k) + ((b >> i) & 255) * k) << i;
    return out;
  }

  void text(
      String msg, float x, float y, float max, float size, boolean bold, int align, int color) {
    if (msg == null || msg.isEmpty() || max <= 0) return;
    float width = s.measure(msg, size, bold);
    if (width > max) {
      float old = size;
      size = Math.max(Math.min(size, 20), size * max / width * .993f);
      if (size != old) width = s.measure(msg, size, bold);
    }
    if (width > max + 1) {
      int low = 0, high = msg.length();
      while (low < high) {
        int n = (low + high + 1) / 2;
        if (s.measure(msg.substring(0, n) + "…", size, bold) > max) high = n - 1;
        else low = n;
      }
      if (low > 0 && Character.isHighSurrogate(msg.charAt(low - 1))) low--;
      msg = msg.substring(0, low) + "…";
    }
    s.label(msg, x, y, size, bold, align, color);
  }

  /** Balance names across up to two lines at word boundaries. */
  void playerLabel(String name, float x, float y, float width, float size, int align) {
    nameLabel(name, x, y, width, size, align, ink, size);
  }

  void teamLabel(String name, float x, float y, float width, float size, int color) {
    nameLabel(name, x, y, width, size, LEFT, color, 22);
  }

  private void nameLabel(
      String name,
      float x,
      float y,
      float width,
      float size,
      int align,
      int color,
      float minSingleLine) {
    if (s.measure(name, minSingleLine, true) <= width) {
      text(name, x, y, width, size, true, align, color);
      return;
    }
    float font = size > 31 ? 35 : 23;
    float best = Float.MAX_VALUE;
    int split = -1;
    for (int i = 1; i < name.length() - 1; i++) {
      if (name.charAt(i) != ' ' && name.charAt(i) != '-') continue;
      int pos = name.charAt(i) == '-' ? i + 1 : i;
      float widest =
          Math.max(
              s.measure(name.substring(0, pos).trim(), font, true),
              s.measure(name.substring(pos).trim(), font, true));
      if (widest < best) {
        split = pos;
        best = widest;
      }
    }
    if (split < 0 && s.measure(name, 20, true) > width) {
      // A long, single surname still gets a second line. Keep surrogate pairs intact.
      split = name.offsetByCodePoints(0, name.codePointCount(0, name.length()) / 2);
    }
    if (split <= 0) {
      text(name, x, y, width, size, true, align, color);
      return;
    }
    float delta = font > 30 ? 21 : 14;
    text(name.substring(0, split).trim(), x, y - delta, width, font, true, align, color);
    text(name.substring(split).trim(), x, y + delta, width, font, true, align, color);
  }

  void mid(String v, float x, float y, float w, float size, int color) {
    text(v, x, y, w, size, true, CENTER, color);
  }

  void left(String v, float x, float y, float w, float size, int color) {
    text(v, x, y, w, size, true, LEFT, color);
  }

  void right(String v, float x, float y, float w, float size, int color) {
    text(v, x, y, w, size, true, RIGHT, color);
  }

  void disc(float x, float y, float radius, int color) {
    s.box(x - radius, y - radius, 2 * radius, 2 * radius, radius, color);
  }

  void ring(float x, float y, float w, float h, float r) {
    if (!d.menu.active()) focusRing(x, y, w, h, r);
  }

  void focusRing(float x, float y, float w, float h, float r) {
    s.focus(x - 6, y - 6, w + 12, h + 12, r + 6, focus);
  }

  /** Elevated controls sample the stadium. Score and table backgrounds are opaque. */
  void control(float x, float y, float w, float h, float r, boolean over) {
    if (!d.glass()) {
      s.box(x, y, w, h, r, soft);
      return;
    }
    s.box(x + 2, y + 6, w - 4, h, r, alpha(BLACK, dark ? 64 : 18));
    s.box(x - 1, y + 2, w + 2, h + 1, r, alpha(BLACK, dark ? 65 : 13));
    if (over) s.frost(x, y, w, h, r);
    int base = over ? (dark ? 0xcb131e31 : 0xe4f5f9ff) : soft;
    s.tint(x, y, w, h, r, alpha(blend(base, WHITE, dark ? .13f : .44f), base >>> 24), base);
    s.border(x + .8f, y + .8f, w - 1.6f, h - 1.6f, r, 1.6f, alpha(WHITE, dark ? 74 : 215));
    if (w > h * 1.5f)
      s.line(x + r, y + 1.5f, x + w - r, y + 1.5f, 1.5f, alpha(WHITE, dark ? 84 : 240));
  }

  void mapRow(float x, float y, float w, float h, float r, boolean selected) {
    int fill = selected ? soft : card;
    s.box(x, y, w, h, r, d.glass() ? alpha(fill, selected ? 212 : dark ? 182 : 193) : fill);
    if (d.glass())
      s.border(x + .7f, y + .7f, w - 1.4f, h - 1.4f, r, 1.4f, alpha(ink, dark ? 22 : 14));
  }

  void panelBox(float x, float y, float w, float h, float r) {
    if (d.glass()) s.box(x + 2, y + 6, w - 4, h - 1, r, alpha(BLACK, dark ? 97 : 14));
    s.box(x, y, w, h, r, card);
    if (d.glass())
      s.border(x + .7f, y + .7f, w - 1.4f, h - 1.4f, r, 1.4f, alpha(ink, dark ? 19 : 12));
  }

  static final Icon[] TABS = {Icon.PULSE, Icon.TACTICS, Icon.PEOPLE, Icon.INSIGHTS, Icon.TABLE};
  static final Icon[] MODES = {Icon.ARENA, Icon.GRID, Icon.DIRECTOR};

  /** Reserve the mark before fitting the label, then align the pair as a single unit. */
  void caption(
      Icon icon,
      String label,
      float x,
      float y,
      float width,
      float size,
      int color,
      int align,
      boolean bold,
      boolean movable) {
    if (label == null || label.isEmpty()) return;
    float side = size * 1.04f, gap = Math.max(7, size * .32f);
    float room = width - side - gap;
    float measured = s.measure(label, size, bold);
    float length = Math.min(room, measured);
    float left = x - (align + 1) * .5f * (length + side + gap);
    if (d.animated() && (icon == Icon.LIVE || icon == Icon.WATCH))
      s.live(icon, left + side / 2, y, side, color);
    else if (movable) s.movable(icon, left + side / 2, y, side, color);
    else icon.draw(s, left + side / 2, y, side, color);
    text(label, left + side + gap, y, room, size, bold, LEFT, color);
  }

  void heading(Icon icon, String label, float x, float y, float width, float size, int color) {
    caption(icon, label, x, y, width, size, color, LEFT, true, false);
  }

  void centered(Icon icon, String label, float x, float y, float width, float size, int color) {
    caption(icon, label, x, y, width, size, color, CENTER, true, false);
  }

  void watchButton(float x, float y, float width, boolean focused) {
    Match match = d.page == Deck.Page.HOME ? d.hero() : d.current();
    s.watchControl(
        match == null ? "" : match.key,
        focused,
        () -> {
          control(x - width / 2, y - 37, width, 74, 37, true);
          pill(x, y, width, 74, Icon.WATCH, d.tr("看直播", "Watch live"), focused, focused);
        });
  }

  void pill(
      float cx,
      float cy,
      float w,
      float h,
      Icon mark,
      String label,
      boolean selected,
      boolean key) {
    if (selected || key) s.box(cx - w / 2, cy - h / 2, w, h, h / 2, selected ? ink : soft);
    if (key) ring(cx - w / 2, cy - h / 2, w, h, h / 2);
    caption(mark, label, cx, cy, w - 19, 27, selected ? bg : ink, CENTER, true, key);
  }

  Icon statusIcon(Match m) {
    if (m.live() && d.boards.stale(m, now)) return Icon.WARNING;
    switch (m.state) {
      case LIVE:
        return Icon.LIVE;
      case PAUSED:
        return Icon.PAUSE;
      case PRE:
        return Icon.CLOCK;
      case FINAL:
        return Icon.FINISH;
      default:
        return Icon.WARNING;
    }
  }

  void arrow(float x, float y, float side, float scale, int color) {
    s.line(x - 6 * side * scale, y - 11 * scale, x + 5 * side * scale, y, 3 * scale, color);
    s.line(x + 5 * side * scale, y, x - 6 * side * scale, y + 11 * scale, 3 * scale, color);
  }

  void star(float x, float y, float radius, boolean fill, int color) {
    (fill ? Icon.STARRED : Icon.STAR).draw(s, x, y, radius * 2.4f, color);
  }

  void symbol(float x, float y, Icon icon, boolean key, boolean over) {
    control(x - 34, y - 34, 68, 68, 34, over);
    if (key) ring(x - 34, y - 34, 68, 68, 34);
    int tint = icon == Icon.STARRED ? orange : ink;
    if (key || (icon == Icon.GEAR || icon == Icon.LAYOUT) && d.navigation)
      s.movable(icon, x, y, 35, tint);
    else icon.draw(s, x, y, 35, tint);
  }

  enum Portrait {
    READY,
    LOADING,
    FAILED,
    ABSENT
  }

  Portrait portrait(League l, Match.Player player, float cx, float cy, float size) {
    String[] urls = portraits(d, l, player);
    boolean failed = false;
    for (String url : urls) {
      if (url.isEmpty()) continue;
      if (s.image(url, cx - size / 2, cy - size / 2, size, size, Surface.ImageFit.PORTRAIT))
        return Portrait.READY;
      if (!s.failed(url)) return Portrait.LOADING;
      failed = true;
    }
    return failed ? Portrait.FAILED : Portrait.ABSENT;
  }

  void badge(Match.Team team, float x, float y, float size) {
    badge(team, x, y, size, size);
  }

  void badge(Match.Team team, float x, float y, float widthLimit, float size) {
    boolean reverse =
        dark
            && team.logo.contains("/soccer/500/")
            && (team.id.equals("111") || team.id.equals("364") || team.id.equals("367"));
    String url = reverse ? team.logo.replace("/500/", "/500-dark/") : team.logo;
    if (reverse && s.failed(url)) url = team.logo;
    if (url.contains("/teamlogos/soccer/") && d.catalog != null && s.failed(url)) {
      String alternate = d.catalog.footballBadge(team.id);
      if (!alternate.isEmpty()) url = alternate;
    }
    if (url.isEmpty()
        || !s.image(
            url, x - widthLimit / 2, y - size / 2, widthLimit, size, Surface.ImageFit.CREST)) {
      disc(x, y, size * .46f, blend(card, team.color, .21f));
      float width = size * .79f, font = size * .31f;
      String abbr = team.abbr;
      if (abbr.isEmpty() || abbr.codePointCount(0, abbr.length()) > 4) {
        String name = team.en.isEmpty() ? team.name(en) : team.en;
        abbr =
            name.substring(
                    0,
                    name.offsetByCodePoints(0, Math.min(3, name.codePointCount(0, name.length()))))
                .toUpperCase(Locale.ROOT);
      }
      float measured = s.measure(abbr, font, true);
      if (measured > width) font *= .95f * width / measured;
      mid(abbr, x, y, width, font, ink);
    }
  }

  void league(Match m, float x, float y, float size) {
    String url = m.competitionLogo(dark);
    if (dark && !url.isEmpty() && s.failed(url)) url = m.logo;
    if (url.isEmpty()
        || !s.image(
            url,
            x - size * .45f,
            y - size * .45f,
            size * .9f,
            size * .9f,
            Surface.ImageFit.CONTAIN))
      (m.nba() ? Icon.BASKETBALL : Icon.BALL).draw(s, x, y, size * .82f, ink);
  }

  String mode(int i) {
    return ViewerOptions.MODE.value(d, i);
  }

  String tab(int i) {
    return tabLabel(d, i);
  }

  static String tabLabel(Deck deck, int i) {
    switch (i) {
      case 0:
        return deck.tr("赛况", "Overview");
      case 1:
        return deck.tr("战术", "Tactics");
      case 2:
        return deck.tr("球员", "Players");
      case 3:
        return deck.tr("深度分析", "Insights");
      default:
        return deck.tr("技术统计", "Box Score");
    }
  }

  String phase(Match m, boolean full) {
    if (m.state == Match.State.PRE) return Dates.format(m.start, full ? "MM/dd  HH:mm" : "HH:mm");
    if (d.boards.stale(m, now) && (m.live() || m.state == Match.State.PAUSED))
      return t("待更新", "Stale");
    return m.status(en);
  }

  String value(Match.Team team, String key) {
    String v = team.stats.get(key);
    return v == null ? "–" : v;
  }

  boolean updateFailed() {
    return d.page == Deck.Page.HOME ? d.home.failed(d.boards) : d.boards.failures() > 0;
  }

  boolean updatePending() {
    return d.page == Deck.Page.HOME ? d.home.pending(d.boards) : d.boards.pending();
  }

  String sync(Match m) {
    if (d.archived())
      return t("历史赛果  ·  ", "Result  ·  ") + Dates.format(m.start, "yyyy/MM/dd  HH:mm");
    if (d.page == Deck.Page.HISTORY || d.page == Deck.Page.RANKINGS) {
      Browse b = d.browse;
      if (b.pending > 0) return t("正在更新", "Updating");
      if (b.failed > 0) return t("更新不完整", "Partial data");
      return b.received > 0 ? freshness(b.received) : "";
    }
    if (d.page == Deck.Page.HOME && d.home.count() == 0) return "";
    long at =
        m != null
            ? d.boards.fetched(m.league)
            : d.page == Deck.Page.HOME ? d.home.latest(d.boards) : d.boards.lastSuccess;
    if (m != null && d.boards.stale(m, now))
      return at <= 0
          ? t("等待更新", "Waiting")
          : t("上次更新  ", "Last sync  ") + Dates.format(at, "MM/dd HH:mm");
    if (at == 0) return updatePending() ? t("正在连接", "Connecting") : t("连接失败", "Offline");
    return updateFailed()
        ? t("部分赛事延迟  ", "Partial data  ") + Dates.format(at, "HH:mm:ss")
        : freshness(at);
  }

  int leagueWindow(int selected, int count, int visible, float start, float height) {
    int first = Math.max(0, Math.min(selected - visible / 2, count - visible));

    float track = height - 22, thumb = track * visible / count;
    s.box(468, start + 5, 4, track, 2, soft);
    s.box(468, start + 5 + track * first / count, 4, thumb, 2, alpha(muted, 190));
    return first;
  }

  static final class Hint {
    final Icon key;
    final String label;

    Hint(Icon key, String label) {
      this.key = key;
      this.label = label;
    }
  }

  Hint hint(Icon key, String cn, String english) {
    return new Hint(key, t(cn, english));
  }

  Icon syncIcon(Match game) {
    if (d.archived()) return Icon.HISTORY;
    return updateFailed() || (game != null && d.boards.stale(game, now)) ? Icon.WARNING : Icon.SYNC;
  }

  void footer(Icon icon, String note, Hint... hints) {
    if (d.navigation
        && (d.studio.screen == null || d.studio.atRoot())
        && d.directory.current == null) {
      hints = NavigationHints.forTab(d);
    }
    FooterNote caption = note.isEmpty() ? null : new FooterNote(s, d, icon, note, muted);
    float x = 88;
    float limit = 1828 - (caption == null ? 0 : caption.width) - 64;
    float requested = 0;
    for (Hint hint : hints) if (hint != null) requested += s.measure(hint.label, 24, false) + 87;
    float scale = Math.min(1, (limit - x + 30) / Math.max(requested, 1));
    for (Hint hint : hints) {
      if (hint == null) continue;
      float keyW = 46 * scale;
      s.box(x, 1004 - 18 * scale, keyW, 36 * scale, 10, soft);
      if (hint.key == Icon.OK) mid("OK", x + keyW / 2, 1004, keyW - 5, 20 * scale, ink);
      else hint.key.draw(s, x + keyW / 2, 1004, 28 * scale, ink);
      x += 57 * scale;
      float width = s.measure(hint.label, 24 * scale, false);
      text(hint.label, x, 1004, width + 2, 24 * scale, false, LEFT, muted);
      x += width + 30 * scale;
    }
    if (caption != null) s.footerNote(caption);
  }

  void empty(String title, String subtitle, float x, float y, float w) {
    Icon.INFO.draw(s, x, y - 85, 56, muted);
    mid(title, x, y, w, 40, ink);
    text(subtitle, x, y + 65, w, 27, false, CENTER, muted);
  }

  private String freshness(long at) {
    long seconds = (now - at) / 1000;
    return seconds < 0 || seconds > 600
        ? t("上次更新 ", "Updated  ") + Dates.format(at, "HH:mm")
        : seconds < 60 ? t("刚刚更新", "Just now") : (seconds / 60) + t(" 分钟前", " min ago");
  }

  static String[] portraits(Deck d, League l, Match.Player player) {
    String key = l.sport() + "." + player.id;
    Profile profile = d.profileCache.get(key);
    Archive.Identity who = d.directory.identities.get(key);
    return new String[] {
      player.photo,
      player.alternate,
      profile == null ? "" : profile.photo,
      who == null ? "" : who.portrait,
      who == null ? "" : who.thumb
    };
  }
}
