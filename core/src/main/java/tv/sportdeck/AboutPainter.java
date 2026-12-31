package tv.sportdeck;

import static tv.sportdeck.Surface.*;

/** Fixed left focus rail. The adjacent page updates as the remote moves. */
final class AboutPainter extends Painter {
  static final int LEFT_X = 88, WIDTH = 448, TOP = 264, HEIGHT = 94;
  static final int PANEL_X = 590, PANEL_WIDTH = 1242, PANEL_HEIGHT = 684;
  private static final int INSET = 650, RIGHT_EDGE = 1772, CONTENT = RIGHT_EDGE - INSET;
  private final About about;

  AboutPainter(Surface s, Deck d, long now) {
    super(s, d, now);
    about = d.about;
  }

  static int top(About.Topic topic) {
    return TOP + 118 * topic.ordinal();
  }

  void draw() {
    AboutContent content = AboutContent.current(d);
    heading(Icon.GEAR, t("设置   /   关于", "Settings   /   About"), LEFT_X, 201, 1140, 46, ink);
    int count = about.topic().count;
    if (count > 1) {
      for (int i = 0; i < count; i++) {
        boolean active = i == about.page();
        float x = 1611 - (count - i) * 32;
        s.box(x, 196, active ? 24 : 12, 10, 5, active ? blue : blend(muted, bg, .58f));
      }
      Icon.LEFT.draw(s, 1631, 201, 27, muted);
      mid((about.page() + 1) + " / " + count, 1723, 201, 120, 29, ink);
      Icon.RIGHT.draw(s, 1814, 201, 27, muted);
    }
    for (About.Topic topic : About.TOPICS) {
      int y = top(topic);
      boolean selected = topic == about.topic();
      if (selected) {
        s.box(LEFT_X, y, WIDTH, HEIGHT, 27, blend(card, blue, dark ? .20f : .13f));
        ring(LEFT_X, y, WIDTH, HEIGHT, 27);
      }
      topic.icon.draw(s, 142, y + 47, 38, selected ? blue : muted);
      left(topic.title(d), 188, y + 47, 328, 31, selected ? ink : muted);
    }
    panelBox(PANEL_X, TOP, PANEL_WIDTH, PANEL_HEIGHT, 38);
    if (about.topic() == About.Topic.APP && about.page() == 0) overview(content);
    else {
      left(content.title, INSET, 341, CONTENT, 43, ink);
      if (content.licence != null) licence(content);
      else if (content.link != null) link(content);
      else if (about.topic() == About.Topic.HELP) pairing(content);
      else if (about.topic() == About.Topic.APP) highlights(content);
      else if (content.counts != null) status(content);
      else if (about.showingStatus() && about.page() > 0) competitions(content);
      else rows(content);
    }
    if (count == 1) {
      if (about.topic() == About.Topic.HELP && about.update.canReceive()) {
        footer(
            Icon.INFO,
            "",
            hint(Icon.UPDOWN, "栏目", "Sections"),
            hint(Icon.RIGHT, "从电脑接收", "Receive from PC"),
            hint(Icon.RETURN, "返回", "Back"));
      } else {
        footer(
            Icon.INFO,
            "",
            hint(Icon.UPDOWN, "栏目", "Sections"),
            about.update.phase() == UpdateState.Phase.DOWNLOADING
                ? hint(Icon.RETURN, "暂停", "Pause")
                : about.update.busy()
                    ? hint(Icon.RETURN, "取消", "Cancel")
                    : hint(Icon.RETURN, "返回", "Back"));
      }
      return;
    }
    footer(
        Icon.INFO,
        "",
        hint(Icon.UPDOWN, "栏目", "Sections"),
        hint(Icon.LEFTRIGHT, "翻页", "Page"),
        hint(Icon.OK, "下一页", "Next page"),
        hint(Icon.RETURN, "返回", "Back"));
  }

  private void overview(AboutContent content) {
    Brand.wordmark(s, ink, INSET, 414, 2.34f);
    int accent = blend(card, blue, dark ? .23f : .20f);
    for (int i = 0; i < 3; i++) {
      int radius = 152 - 30 * i;
      s.border(1590 - radius, 477 - radius, radius * 2, radius * 2, radius, 3, accent);
    }
    Icon.PULSE.draw(s, 1590, 477, 121, blue);
    disc(1712, 386, 11, dark ? 0xffff5776 : 0xffd31850);
    s.line(INSET, 684, RIGHT_EDGE, 684, 2, soft);
    for (int i = 0; i < content.rows.size(); i++) {
      AboutContent.Row row = content.rows.get(i);
      float x = INSET + i * 391;
      heading(row.icon, row.name, x, 766, 340, 27, muted);
      left(row.value, x, 831, 342, 31, ink);
    }
  }

  private void pairing(AboutContent content) {
    UpdateState update = about.update;
    AboutContent.Row status = content.rows.get(0);
    heading(Icon.SCREEN, status.name, INSET, 435, CONTENT, 34, ink);
    if (update.phase() == UpdateState.Phase.RECEIVING) {
      left(status.value, INSET, 531, CONTENT, 33, ink);
      s.box(INSET, 607, CONTENT, 15, 7, soft);
      if (update.progress() > 0) s.box(INSET, 607, CONTENT * update.progress() / 100f, 15, 7, blue);
      left(content.rows.get(1).name, INSET, 703, CONTENT, 30, muted);
      return;
    }
    String code = update.pairingCode();
    if (code.isEmpty()) {
      centered(Icon.SYNC, status.value, 1211, 641, CONTENT, 36, muted);
      return;
    }
    mid(t("配对码", "Pairing code"), 1211, 524, CONTENT, 30, muted);
    for (int i = 0; i < 2; i++) {
      int x = 1028 + i * 366;
      s.box(x - 169, 569, 338, 134, 29, blend(card, blue, .14f));
      mid(code.length() == 8 ? code.substring(i * 4, i * 4 + 4) : "—", x, 636, 311, 82, ink);
    }
    centered(Icon.LAYOUT, status.value, 1211, 773, CONTENT, 37, ink);
    int secs = update.secondsLeft();
    String clock = String.format(java.util.Locale.ROOT, "%d:%02d", secs / 60, secs % 60);
    centered(
        Icon.TIMER,
        t("剩余  ", "Expires in  ") + clock,
        1211,
        859,
        CONTENT,
        28,
        secs <= 20 ? orange : muted);
  }

  private void status(AboutContent content) {
    String[] labels = {t("失败", "Failed"), t("等待", "Waiting"), t("已同步", "Synced")};
    Icon[] marks = {Icon.WARNING, Icon.CLOCK, Icon.CHECK};
    for (int i = 0; i < 3; i++) {
      int x = INSET + i * 381;
      int hue = i == 2 ? blue : content.counts[i] == 0 || i == 1 ? muted : orange;
      s.box(x, 400, 359, 117, 25, blend(card, hue, .108f));
      heading(marks[i], labels[i], x + 23, 458, 199, 28, hue);
      right("" + content.counts[i], x + 329, 458, 104, 48, ink);
    }
    left(content.rows.get(0).value, INSET, 564, CONTENT, 25, muted);
    AboutContent.Row rules = content.rows.get(1);
    s.line(INSET, 616, RIGHT_EDGE, 616, 2, soft);
    heading(rules.icon, rules.name, INSET, 687, 545, 31, ink);
    right(rules.value, RIGHT_EDGE, 687, 545, 26, muted);
    s.line(INSET, 757, RIGHT_EDGE, 757, 2, soft);
    heading(Icon.PHOTO, content.rows.get(2).name, INSET, 807, 626, 28, muted);
    d.cache.bars(this, INSET, 880, CONTENT);
  }

  private void keyPath(String text, float x, float y) {
    String[] actions = text.split("  ·  ");
    if (actions.length > 1) {
      float room = (RIGHT_EDGE - x) / actions.length;
      for (int i = 0; i < actions.length; i++) {
        if (i > 0) s.line(x + room * i - 14, y - 19, x + room * i - 14, y + 19, 2, soft);
        keyPath(actions[i], x + room * i, y, room - 25);
      }
    } else keyPath(text, x, y, RIGHT_EDGE - x);
  }

  private void keyPath(String text, float x, float y, float room) {
    String[] pieces = text.split(" → ");
    Icon[] keys = new Icon[pieces.length];
    float width = 0;
    for (int i = 0; i < pieces.length; i++) {
      String label = pieces[i];
      keys[i] =
          label.equals(t("上", "Up"))
              ? Icon.UP
              : label.equals(t("下", "Down"))
                  ? Icon.DOWN
                  : label.equals(t("左", "Left"))
                      ? Icon.LEFT
                      : label.equals(t("右", "Right"))
                          ? Icon.RIGHT
                          : label.equals(t("左右", "Left / Right"))
                              ? Icon.LEFTRIGHT
                              : label.equals(t("确定", "OK")) ? Icon.OK : null;
      width += (keys[i] != null ? 60 : s.measure(label, 26, true)) + 36;
    }
    float scale = Math.min(1, room / (width - 36));
    for (int i = 0; i < pieces.length; i++) {
      Icon icon = keys[i];
      float w = scale * (icon != null ? 60 : s.measure(pieces[i], 26, true));
      if (i > 0) Icon.RIGHT.draw(s, x - 18 * scale, y, 18 * scale, muted);
      if (icon == null) left(pieces[i], x, y, w, 26, muted);
      else {
        s.box(x, y - 22, w, 44, 12, blend(card, blue, .17f));
        if (icon == Icon.OK) mid("OK", x + w / 2, y, w - 6, 23, ink);
        else icon.draw(s, x + w / 2, y, Math.min(w - 6, 27), ink);
      }
      x += w + 36 * scale;
    }
  }

  private void highlights(AboutContent content) {
    for (int i = 0; i < 3; i++) {
      AboutContent.Row row = content.rows.get(i);
      int y = 473 + i * 171;
      if (i > 0) s.line(INSET, y - 85, RIGHT_EDGE, y - 85, 2, soft);
      s.box(INSET, y - 58, 235, 116, 22, blend(card, blue, .10f));
      if (i == 0) {
        Icon.BASKETBALL.draw(s, INSET + 37, y, 37, orange);
        mid("99–97", INSET + 117, y, 109, 31, ink);
        Icon.JERSEY.draw(s, INSET + 198, y, 36, blue);
      } else if (i == 1) {
        for (int j = 0; j < 3; j++) {
          int x = INSET + 52 + 65 * j;
          s.box(x - 28, y - 29, 56, 58, 12, j == 1 ? blue : soft);
          mid("" + (12 + j), x, y, 48, 24, j == 1 ? bg : ink);
        }
        Icon.STARRED.draw(s, INSET + 142, y - 29, 22, orange);
      } else {
        for (int j = 0; j < 3; j++) {
          s.box(INSET + 30, y - 31 + 24 * j, 61 + j * 20, 13, 6, blue);
          s.box(INSET + 97 + j * 20, y - 31 + 24 * j, 108 - j * 20, 13, 6, orange);
        }
      }
      heading(row.icon, row.name, INSET + 280, y - 31, 814, 31, ink);
      TextFit.twoLines(s, row.value, INSET + 280, y + 28, 820, 27, LEFT, muted, 24);
    }
  }

  private void rows(AboutContent content) {
    boolean compact = content.rows.size() == 4;
    float step = compact ? 142 : 176;
    for (int i = 0; i < content.rows.size(); i++) {
      AboutContent.Row row = content.rows.get(i);
      float y = (compact ? 435 : 467) + step * i;
      if (i > 0) s.line(INSET, y - step / 2, RIGHT_EDGE, y - step / 2, 2, soft);
      int tint = row.icon == Icon.WARNING ? orange : blue;
      disc(INSET + 40, y, 40, blend(card, tint, .12f));
      row.icon.draw(s, INSET + 40, y, 42, tint);
      left(row.name, INSET + 116, y - 26, CONTENT - 116, 33, ink);
      if (about.topic() == About.Topic.REMOTE) {
        String path = row.value;
        if (about.page() == 0 && i == 1) path = t("上 → 上", "Up → Up");
        keyPath(path, INSET + 116, y + 32);
      } else text(row.value, INSET + 116, y + 32, CONTENT - 116, 29, false, LEFT, muted);
    }
  }

  private void competitions(AboutContent content) {
    right(t("最近成功时间  ·  本地", "Last success  ·  Local time"), RIGHT_EDGE, 341, 510, 26, muted);
    int i = 0;
    String previous = "";
    for (AboutContent.Row row : content.rows) {
      float y = 431 + 64 * i++;
      if (i > 1) s.line(INSET, y - 32, RIGHT_EDGE, y - 32, 1, soft);
      int tint = row.icon == Icon.WARNING ? orange : row.icon == Icon.CLOCK ? muted : blue;
      row.icon.draw(s, INSET + 19, y, 29, tint);
      left(row.name, INSET + 63, y, 478, 28, ink);
      s.box(1211, y - 22, 159, 44, 15, blend(card, tint, .11f));
      mid(row.status, 1290, y, 146, 24, tint);
      if (row.icon == Icon.CHECK && previous.equals(row.stamp))
        right(t("同上", "Same time"), RIGHT_EDGE, y, 380, 22, muted);
      else right(row.stamp, RIGHT_EDGE, y, 380, 24, muted);
      previous = row.icon == Icon.CHECK ? row.stamp : "";
    }
  }

  private void link(AboutContent content) {
    UpdateState update = about.update;
    AboutContent.Row status = content.rows.get(0), action = content.rows.get(1);
    heading(status.icon, status.name, INSET, 438, 686, 37, update.error() ? orange : ink);
    left(status.value, INSET, 505, 698, 28, muted);
    if (update.phase() == UpdateState.Phase.DOWNLOADING
        || update.phase() == UpdateState.Phase.RECEIVING
        || update.phase() == UpdateState.Phase.PAUSED) {
      left(action.name, INSET, 631, 655, 27, ink);
      s.box(INSET, 571, 655, 12, 6, soft);
      if (update.progress() > 0) s.box(INSET, 571, 655 * update.progress() / 100f, 12, 6, blue);
    } else if (update.phase() == UpdateState.Phase.AVAILABLE) {
      TextFit.twoLines(s, action.name, INSET, 590, 695, 28, LEFT, ink, 26);
    } else left(action.name, INSET, 588, 690, 29, ink);
    if (!action.value.isEmpty()) {
      int tint = dark ? BLACK : WHITE;
      s.box(INSET, 684, 655, 86, 26, blue);
      Icon.OK.draw(s, INSET + 52, 727, 38, tint);
      left(action.value, INSET + 99, 727, 536, 32, tint);
    }
    content.link.draw(s, 1395, 399);
    s.line(INSET, 816, RIGHT_EDGE, 816, 2, soft);
    heading(Icon.FEEDBACK, content.rows.get(2).value, INSET, 879, 680, 28, muted);
    right("GitHub  /  SportDeck", RIGHT_EDGE, 879, 820, 28, ink);
  }

  private void licence(AboutContent content) {
    float y = 414;
    for (String line : content.licence) {
      text(line, INSET, y, CONTENT, 25, false, LEFT, ink);
      y += line.isEmpty() ? 17 : 39;
    }
  }
}
