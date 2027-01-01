package tv.sportdeck;

final class OptionsPainter extends Painter {
  OptionsPainter(Surface s, Deck d, long now) {
    super(s, d, now);
  }

  static final int LAYOUT_Y = 278, LAYOUT_H = 304, OPTIONS_Y = 624;

  static int layoutX(int index) {
    return 88 + index * 591;
  }

  private void layouts() {
    heading(Icon.LAYOUT, ViewerOptions.MODE.title(d), 88, 196, 900, 46, ink);
    for (int i = 0; i < 3; i++) {
      float x = layoutX(i);
      s.box(x, LAYOUT_Y, 562, LAYOUT_H, 28, card);
      if (d.row == 0 && d.col == i) ring(x, LAYOUT_Y, 562, LAYOUT_H, 28);
      s.box(x + 10, LAYOUT_Y + 10, 542, 200, 22, blend(bg, blue, .09f));
      if (i == 1)
        for (int cell = 0; cell < 6; cell++) {
          float l = x + 26 + cell % 3 * 173, top = LAYOUT_Y + 29 + cell / 3 * 86;
          s.box(l, top, 161, 74, 11, soft);
          disc(l + 24, top + 37, 12, blue);
          disc(l + 136, top + 37, 12, orange);
          mid("–", l + 80, top + 37, 52, 24, ink);
        }
      else if (i == 2)
        s.directorPreview(x + 281, LAYOUT_Y + 110, dark, d.animated() && d.row == 0 && d.col == 2);
      else {
        Match game = d.hero();
        if (game != null) {
          badge(game.teamAt(0), x + 126, LAYOUT_Y + 110, 104);
          badge(game.teamAt(1), x + 436, LAYOUT_Y + 110, 104);
        }
        mid(
            game == null
                ? "vs"
                : game.scored() ? game.displayScore() : Dates.format(game.start, "HH:mm"),
            x + 281,
            LAYOUT_Y + 110,
            216,
            55,
            ink);
      }
      heading(MODES[i], mode(i), x + 29, LAYOUT_Y + 257, 430, 30, ink);
      if (d.homeMode() == i) Icon.CHECK.draw(s, x + 508, LAYOUT_Y + 257, 31, ink);
    }
  }

  static final int TOP = 253, HEIGHT = 87;

  static int rowTop(int row) {
    return TOP + HEIGHT * row;
  }

  private String notice() {
    ViewerOptions focused = ViewerOptions.at(d);
    if (focused == ViewerOptions.ABOUT) return "";
    if (focused.size > 1 && d.col != focused.choice(d)) return t("按确认应用", "OK to apply");
    return d.video.service.open ? t("已签名规则", "Signed rules") : t("自动保存", "Autosaved");
  }

  /** The global Settings cards don't change while the outline moves. */
  FooterNote focusOnly() {
    float x = 1648 - (ViewerOptions.at(d).size - 1 - d.col) * 282;
    ring(x - 132, rowTop(d.row) + HEIGHT / 2f - 34, 264, 68, 34);
    String note = notice();
    return note.isEmpty() ? null : new FooterNote(s, d, Icon.CHECK, note, muted);
  }

  void draw() {
    boolean layout = d.page == Deck.Page.HOME_LAYOUT;
    LiveSettings service = d.video.service;
    if (layout) layouts();
    else if (service.open) {
      heading(Icon.WATCH, t("直播线路规则", "Live feed rules"), 88, 204, 1250, 49, ink);
      panelBox(88, 274, 1744, 140, 34);
      heading(Icon.SHIELD, service.loading ? t("本地规则", "Saved rules") : service.version(d),
          139, 319, 754, 34, ink);
      left(
          t("最近验证成功  ", "Last verified  ")
              + (service.state.verified > 0 ? Dates.stamp(service.state.verified, en) : "—"),
          139,
          371,
          788,
          24,
          muted);
      RuleState.Result status = service.state.result;
      boolean warn =
          !service.checking
              && (status == RuleState.Result.REJECTED
                  || status == RuleState.Result.OFFLINE
                  || status == RuleState.Result.FALLBACK);
      Icon badge =
          service.checking || service.loading
              ? Icon.LOADING
              : warn ? Icon.WARNING : status == RuleState.Result.BUNDLED ? Icon.CLOCK : Icon.CHECK;
      centered(badge, service.status(d), 1450, 344, 654, 30, warn ? ink : blue);
    } else heading(Icon.GEAR, t("设置", "Settings"), 88, 204, 1250, 49, ink);
    ViewerOptions[] rows = ViewerOptions.rows(d);
    int first = layout ? 1 : 0;
    float top = layout ? OPTIONS_Y : service.open ? 444 : TOP;
    float height = layout ? 142 : service.open ? 159 : HEIGHT;
    if (rows.length > first) panelBox(88, top, 1744, height * (rows.length - first), 34);
    for (int i = first; i < rows.length; i++) {
      ViewerOptions item = rows[i];
      float y = top + height * (i - first + .5f);
      if (i > first) s.line(132, y - height / 2, 1788, y - height / 2, 2, soft);
      boolean confirm = item == ViewerOptions.RESET && service.confirm;
      String note = item.note(d);
      heading(
          confirm ? Icon.BACK : item.icon,
          item.title(d),
          139,
          note.isEmpty() ? y : y - 20,
          720,
          33,
          confirm ? orange : ink);
      boolean sample =
          !layout
              && !service.open
              && (item == ViewerOptions.THEME || item == ViewerOptions.EFFECTS);
      if (item == ViewerOptions.CACHE) d.cache.bars(this, 139, y + 22, 1100);
      else if (!note.isEmpty())
        text(
            note,
            139,
            y + 22,
            sample ? 545 : 776,
            24,
            confirm,
            Surface.LEFT,
            confirm ? orange : muted);
      if (sample && !s.separateAtlas() && d.row == i) preview(1);
      for (int j = 0; j < item.size; j++) {
        float cx = 1648 - (item.size - 1 - j) * 282;
        boolean action = item.size == 1 || item == ViewerOptions.ABOUT,
            hot = d.row == i && d.col == j,
            checked = !action && item.choice(d) == j;
        if (checked || action)
          s.box(cx - 132, y - 34, 264, 68, 34, confirm ? blend(card, orange, .20f) : soft);
        if (hot) ring(cx - 132, y - 34, 264, 68, 34);
        Icon mark =
            action
                ? item == ViewerOptions.CACHE ? Icon.DELETE : service.open ? item.icon : Icon.RIGHT
                : checked ? Icon.CHECK : null;
        if (mark != null)
          centered(
              confirm ? Icon.BACK : mark,
              item.value(d, j),
              cx,
              y,
              240,
              27,
              confirm ? orange : checked ? blue : ink);
        else mid(item.value(d, j), cx, y, 242, 27, ink);
      }
    }
    footer(
        service.open ? Icon.SHIELD : Icon.CHECK,
        notice(),
        hint(Icon.DPAD, "选择", "Select"),
        hint(Icon.OK, "确认", "Confirm"),
        service.open ? hint(Icon.RETURN, "返回", "Back") : hint(Icon.RETURN, "完成", "Done"));
  }

  static boolean sampling(Deck d) {
    if (d.about.isOpen()
        || d.page != Deck.Page.SETTINGS
        || d.menu.active()
        || d.video.service.open
        || d.studio.screen != null) return false;
    ViewerOptions item = ViewerOptions.at(d);
    return (item == ViewerOptions.THEME || item == ViewerOptions.EFFECTS)
        && d.col != item.choice(d);
  }

  void preview(float at) {
    if (!sampling(d)) return;
    boolean effects = ViewerOptions.at(d) == ViewerOptions.EFFECTS;
    boolean night = effects ? dark : d.col == 0 ? d.systemDark : d.col == 2;
    int paper = night ? 0xff1b293d : 0xfff4f7fc, letter = night ? 0xfff5f6fa : 0xff13213a;
    float y = rowTop(d.row) + HEIGHT / 2f;
    s.box(701, y - 40, 211, 80, 17, paper);
    mid(t("预览", "Preview"), 806, y - 17, 180, 19, letter);
    float dx = effects && d.col == 0 ? 26 * (1 - at) * (1 - at) : 0;
    mid("2 – 1", 806 - dx, y + 13, 126, 26, letter);
    if (effects) s.border(750 - dx, y - 4, 112, 35, 14, d.col == 2 ? 4 : 2, letter);
    else s.border(701, y - 40, 211, 80, 17, 2, soft);
  }
}
