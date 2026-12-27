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
      text(row.value, INSET + 116, y + 32, CONTENT - 116, 29, false, LEFT, muted);
    }
  }

  private void competitions(AboutContent content) {
    right(t("最近成功时间  ·  本地", "Last success  ·  Local time"), RIGHT_EDGE, 341, 510, 26, muted);
    int i = 0;
    for (AboutContent.Row row : content.rows) {
      float y = 431 + 64 * i++;
      if (i > 1) s.line(INSET, y - 32, RIGHT_EDGE, y - 32, 1, soft);
      int tint = row.icon == Icon.WARNING ? orange : row.icon == Icon.CLOCK ? muted : blue;
      row.icon.draw(s, INSET + 19, y, 29, tint);
      left(row.name, INSET + 63, y, 478, 28, ink);
      text(row.value, RIGHT_EDGE, y, 555, 27, false, RIGHT, tint);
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
