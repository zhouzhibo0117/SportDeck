package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;

/** About topics and page navigation. */
final class About {
  enum Topic {
    APP(Icon.INFO, "应用信息", "Overview", 2),
    STATUS(Icon.PULSE, "服务状态", "Service status", 1 + (League.ALL.size() + 7) / 8),
    REMOTE(Icon.DPAD, "遥控器指南", "Remote guide", 4),
    PRIVACY(Icon.SHIELD, "隐私与存储", "Privacy & storage", 2),
    CREDITS(Icon.MEDAL, "来源与许可", "Credits & licence", 4),
    HELP(Icon.FEEDBACK, "更新与反馈", "Updates & feedback", 1);

    final Icon icon;
    final int count;
    private final String zh, en;

    Topic(Icon icon, String zh, String en, int count) {
      this.icon = icon;
      this.zh = zh;
      this.en = en;
      this.count = count;
    }

    String title(Deck d) {
      return d.tr(zh, en);
    }
  }

  static final Topic[] TOPICS = Topic.values();
  final UpdateState update = new UpdateState();
  private Topic topic, activation;
  private int page;
  String platform = "Android";
  private String installed = "";

  void installed(String name) {
    installed = name == null ? "" : name.trim();
  }

  String version() {
    return installed.isEmpty() ? "—" : installed;
  }

  String build(Deck d) {
    return installed.isEmpty()
        ? d.tr("版本未知", "Version unavailable")
        : d.tr("版本 ", "Version ") + installed;
  }

  void check() {
    select(Topic.HELP);
    update.press();
  }

  void open() {
    select(Topic.APP);
  }

  private void select(Topic target) {
    if (topic == Topic.HELP && target != topic) update.leave();
    topic = target;
    activation = null;
    page = 0;
  }

  Topic topic() {
    return topic;
  }

  int page() {
    return page;
  }

  boolean isOpen() {
    return topic != null;
  }

  boolean showingStatus() {
    return topic == Topic.STATUS;
  }

  boolean input(Deck.Key key) {
    if (topic == Topic.HELP && key == LEFT && update.phase() == UpdateState.Phase.LISTENING) {
      update.cancel();
      return true;
    }
    if (topic == Topic.HELP && key == BACK && update.busy()) {
      update.cancel();
      return true;
    }
    if (key == BACK || key == MENU) {
      if (page > 0) page = 0;
      else select(null);
    } else if (key == UP || key == DOWN) {
      int i = topic.ordinal() + (key == DOWN ? 1 : -1);
      if (i >= 0 && i < TOPICS.length) select(TOPICS[i]);
    } else if (key == OK && activation != null) select(activation);
    else if (key == OK && topic == Topic.HELP) update.press();
    else if (key == RIGHT && topic == Topic.HELP && update.canReceive()) update.listen();
    else if (key == RIGHT || key == NEXT || key == OK) page = (page + 1) % topic.count;
    else if (key == LEFT || key == PREV) page = (page + topic.count - 1) % topic.count;
    return true;
  }

  String focus(Deck d) {
    if (topic == Topic.HELP)
      return topic.title(d) + "  " + update.title(d) + "  " + update.command(d);
    if (topic.count == 1) return topic.title(d);
    return topic.title(d)
        + "  "
        + (page + 1)
        + " / "
        + topic.count
        + "  "
        + AboutContent.current(d).title;
  }

  void controls(Deck d, SpokenControls controls) {
    for (Topic t : TOPICS) {
      controls.button(
          t.title(d),
          AboutPainter.LEFT_X,
          AboutPainter.top(t),
          AboutPainter.WIDTH,
          AboutPainter.HEIGHT,
          topic == t,
          () -> activation = t);
      controls.identify("about/" + t.name());
    }
    AboutContent content = AboutContent.current(d);
    controls.button(
        content.spoken(),
        AboutPainter.PANEL_X,
        AboutPainter.TOP,
        AboutPainter.PANEL_WIDTH,
        AboutPainter.PANEL_HEIGHT,
        false,
        null);
    controls.identify("about/read/" + topic.name() + "/" + page);
    if (topic == Topic.HELP && !update.command(d).isEmpty()) {
      controls.button(update.command(d), 650, 684, 655, 86, false, () -> activation = null);
      controls.identify("about/update/" + update.phase());
    }
    if (topic.count == 1) return;
    controls.button(d.tr("下一页", "Next page"), 1590, 161, 240, 84, false, () -> {});
    controls.identify("about/next/" + topic.name() + "/" + page);
  }
}
