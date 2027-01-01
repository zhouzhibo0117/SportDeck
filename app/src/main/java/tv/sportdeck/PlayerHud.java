package tv.sportdeck;

import android.app.Activity;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.*;
import android.widget.*;

/** One safe-area overlay shared by playback, buffering, and the remote's channel chooser. */
final class PlayerHud {
  final FrameLayout screen;
  final SurfaceView surface;
  final SideScores scores;
  final SideStats stats;
  final FeedMotion motion;
  private final BoardFonts fonts;
  private VideoSelection selection;
  private String[] identifiers;
  private final WatchSession session;
  private final boolean en, dark;
  private final int w, h;
  private int videoWidth, videoHeight;
  private final LinearLayout card;
  private final FeedPicker picker;
  private boolean toggled;
  private final TextView heading, subtitle, title, hint;
  private LiveTuning tuning;
  private final View bar;
  private long pauseStart = -1;
  private final Runnable timer = this::clock;
  private boolean showClock;
  private final GradientDrawable[] normal, active;
  private final TextView[] rows, details, marks, numbers;
  private int highlighted, playing;
  private final Runnable refresh =
      () -> {
        if (choosing()) choose(highlighted, playing);
      };
  private final Runnable dismiss = () -> hide();

  PlayerHud(
      Activity activity,
      VideoSelection selection,
      LiveTuning tuning,
      boolean english,
      boolean dark,
      WatchSession session) {
    this.session = session;
    fonts = BoardFonts.get(activity.getAssets());
    this.tuning = tuning;
    this.selection = selection;
    en = english;
    this.dark = dark;
    // SurfaceView reserves a transparent region at layout time. All overlays must occupy
    // their real measured positions, including during rapid D-pad reversals.
    screen =
        new FrameLayout(activity) {
          @Override
          protected void onMeasure(int widthSpec, int heightSpec) {
            fit(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec));
            super.onMeasure(widthSpec, heightSpec);
          }
        };
    w = activity.getResources().getDisplayMetrics().widthPixels;
    h = activity.getResources().getDisplayMetrics().heightPixels;
    screen.setBackgroundColor(Color.BLACK);
    surface = new SurfaceView(activity);
    screen.addView(surface, new FrameLayout.LayoutParams(-1, -1, Gravity.TOP | Gravity.LEFT));
    boolean animated = activity.getIntent().getBooleanExtra("motion", false);
    scores = new SideScores(activity, screen, en, dark, animated, session);
    stats = new SideStats(activity, screen, en, dark, animated, session);
    card = column();
    card.setPadding(w / 21, h / 36, w / 24, h / 24);
    GradientDrawable fade =
        new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[] {0x00102030, 0xb209101d, 0xf309101d});
    card.setBackground(fade);
    heading = text(.038f, Color.WHITE, true);
    subtitle = text(.026f, 0xffd5e3f7, false);
    heading.setMaxLines(2);
    subtitle.setMaxLines(2);
    heading.setPadding(0, h / 24, 0, h / 98);
    card.addView(heading);
    card.addView(subtitle);
    screen.addView(card, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
    picker = new FeedPicker(activity);
    picker.setPadding(w / 70, h / 38, w / 70, h / 36);
    picker.setBackground(round(dark ? 0xf2141e30 : 0xf2f6f8fc, h * .031f));
    int ink = dark ? Color.WHITE : 0xff101b2b;
    title = text(.030f, ink, true);
    title.setText(en ? "Live feeds" : "切换信号");
    title.setPadding(w / 95, 0, 0, h / 65);
    picker.addView(title);
    rows = new TextView[7];
    details = new TextView[rows.length];
    marks = new TextView[rows.length];
    numbers = new TextView[rows.length];
    normal = new GradientDrawable[rows.length];
    active = new GradientDrawable[rows.length];
    bar = new View(activity);
    bar.setBackground(round(dark ? 0xffa2bbd8 : 0xff536982, h * .002f));
    FrameLayout list = new FrameLayout(activity);
    LinearLayout entries = column();
    FrameLayout.LayoutParams rowsBox = new FrameLayout.LayoutParams(-1, -2);
    rowsBox.rightMargin = w / 120;
    list.addView(entries, rowsBox);
    picker.addView(list, new LinearLayout.LayoutParams(-1, -2));
    for (int i = 0; i < rows.length; i++) {
      normal[i] = round(dark ? 0xff24344a : 0xffe5ebf3, h * .016f);
      active[i] = round(dark ? 0xfff7faff : 0xff142843, h * .016f);
      TextView row = text(.022f, ink, false);
      row.setMaxLines(2);
      row.setPadding(0, 0, w / 130, 0);
      LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(-1, h / 15);
      box.setMargins(0, h / 210, 0, h / 210);
      LinearLayout line = new LinearLayout(activity);
      line.setOrientation(LinearLayout.HORIZONTAL);
      TextView marker = marks[i] = text(.023f, ink, true);
      marker.setGravity(Gravity.CENTER);
      line.addView(marker, new LinearLayout.LayoutParams(w / 47, -1));
      TextView number = numbers[i] = text(.026f, ink, true);
      number.setGravity(Gravity.CENTER);
      number.setPadding(0, 0, w / 145, 0);
      line.addView(number, new LinearLayout.LayoutParams(w / 25, -1));
      line.addView(row, new LinearLayout.LayoutParams(0, -1, 1f));
      TextView detail = text(.023f, ink, false);
      detail.setPadding(0, 0, w / 76, 0);
      line.addView(detail, new LinearLayout.LayoutParams(-2, -1));
      details[i] = detail;
      entries.addView(line, box);
      rows[i] = row;
    }
    measureIdentifiers();
    hint = text(.0205f, dark ? 0xffc3d3eb : 0xff42546b, false);
    motion = new FeedMotion(this, picker, marks, details, hint, animated);
    hint.setMaxLines(2);
    hint.setPadding(w / 95, h / 64, 0, 0);
    picker.addView(hint);
    FrameLayout.LayoutParams box =
        new FrameLayout.LayoutParams(
            (int) (w * (en ? .452f : .396f)), -2, Gravity.END | Gravity.CENTER_VERTICAL);
    box.rightMargin = w / 24;
    picker.setVisibility(View.GONE);
    screen.addView(picker, box);
    {
      int track = (h / 15 + 2 * (h / 210)) * rows.length;
      FrameLayout.LayoutParams scroll =
          new FrameLayout.LayoutParams(
              Math.max(3, w / 410),
              Math.max(h / 27, track * 7 / selection.labels.size()),
              Gravity.RIGHT | Gravity.TOP);
      bar.setVisibility(View.GONE);
      list.addView(bar, scroll);
    }
  }

  // Circled digits often use a wider fallback font on TVs. Keep one aligned column even
  // when scrolling past the widest identifier, or rebinding the chooser to another game.
  private void measureIdentifiers() {
    identifiers = new String[selection.labels.size()];
    TextView number = numbers[0];
    int width = w / 25;
    for (int i = 0; i < identifiers.length; i++) {
      String id = identifiers[i] = FeedExperience.identifier(selection.labels.get(i), i);
      float length = android.text.Layout.getDesiredWidth(id, number.getPaint());
      width = Math.max(width, (int) Math.ceil(length) + number.getPaddingRight() + w / 160);
    }
    for (TextView cell : numbers) {
      cell.getLayoutParams().width = width;
      cell.requestLayout();
    }
  }

  void bind(VideoSelection feeds, LiveTuning urls) {
    close();
    hide();
    selection = feeds;
    measureIdentifiers();
    tuning = urls;
    int track = (h / 15 + 2 * (h / 210)) * rows.length;
    bar.getLayoutParams().height = Math.max(h / 27, track * 7 / feeds.labels.size());
    bar.requestLayout();
  }

  private LinearLayout column() {
    LinearLayout panel = new LinearLayout(screen.getContext());
    panel.setOrientation(LinearLayout.VERTICAL);
    return panel;
  }

  private TextView text(float scale, int color, boolean bold) {
    TextView t = new TextView(screen.getContext());
    t.setTextColor(color);
    t.setTextSize(TypedValue.COMPLEX_UNIT_PX, h * scale);
    t.setMaxLines(1);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setGravity(Gravity.CENTER_VERTICAL);
    fonts.apply(t, TypeStyle.of("", scale * 1080, bold));
    return t;
  }

  private GradientDrawable round(int color, float radius) {
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(color);
    bg.setCornerRadius(radius);
    return bg;
  }

  void size(int width, int height) {
    if (width <= 0 || height <= 0 || (width == videoWidth && height == videoHeight)) return;
    videoWidth = width;
    videoHeight = height;
    screen.requestLayout();
  }

  private void fit(int width, int height) {
    if (width <= 0 || height <= 0) return;
    PlayerLayout p =
        new PlayerLayout(
            width, height, videoWidth, videoHeight, scores.open || stats.open, stats.open);
    FrameLayout.LayoutParams frame = (FrameLayout.LayoutParams) surface.getLayoutParams();
    frame.width = p.width;
    frame.height = p.height;
    frame.leftMargin = p.x;
    frame.topMargin = p.y;
    scores.fit(p);
    stats.fit(p);
    // Buffering and the pause clock can return while the other games are open.
    FrameLayout.LayoutParams info = (FrameLayout.LayoutParams) card.getLayoutParams();
    info.leftMargin = p.offset;
    info.rightMargin = width - p.column - p.offset;
  }

  boolean choosing() {
    return picker.getVisibility() == View.VISIBLE && motion.target < 0;
  }

  void paused(boolean value) {
    toggled = motion.animate && value != (pauseStart >= 0);
    if (value && pauseStart < 0) pauseStart = android.os.SystemClock.elapsedRealtime();
    if (!value) {
      pauseStart = -1;
      card.removeCallbacks(timer);
    }
  }

  private void clock() {
    card.removeCallbacks(timer);
    if (pauseStart < 0 || !showClock || choosing()) return;
    long elapsed = android.os.SystemClock.elapsedRealtime() - pauseStart;
    if (android.os.SystemClock.elapsedRealtime() - expanded >= 15000 && !compact) compact(true);
    String prefix = heading.getCompoundDrawables()[0] instanceof PauseGlyph ? "" : "Ⅱ   ";
    heading.setText(prefix + tr("已暂停   ", "Paused   ") + VideoSelection.pauseTime(elapsed));
    card.postDelayed(timer, 1000 - elapsed % 1000);
  }

  void playing(String title, int index, boolean paused) {
    String hint =
        stats.open && stats.inPlayers()
            ? tr(
                "     ↑↓ 选人   ←→ 换队   确定 暂停 / 继续   返回",
                "     ↑↓ Player   ←→ Team   OK Pause / resume   Back")
            : stats.open
                ? tr(
                    "     ↑↓ 翻页   确定 暂停 / 继续   返回 收起",
                    "     ↑↓ Page   OK Pause / resume   Back Close")
                : en
                    ? "     ↑ Feeds   ↓ Score   ← Stats   → Other games   OK Pause / resume   Back"
                          + " Scores"
                    : "     ↑ 选源   ↓ 比分   ← 本场数据   → 旁场   确定 暂停 / 继续   返回 比分页";
    String measured = selection.decodedSize(index);
    info(title, (measured.isEmpty() ? tr("未实测", "Unmeasured") : measured) + hint, !paused);
    PauseGlyph.set(heading, paused, toggled);
    toggled = false;
    showClock = paused;
    if (paused) clock();
  }

  private Runnable wait;

  void progress(int current, int target, boolean decoding, boolean restoring) {
    if (motion.target == target) {
      motion.waiting(decoding);
      return;
    }
    String stage =
        restoring
            ? (en ? "Restoring feed" : "正在恢复线路")
            : decoding ? (en ? "Loading video" : "正在加载画面") : (en ? "Finding feed" : "正在找信号");
    String back =
        current < 0
            ? (en ? "Back Scores" : "返回 比分")
            : decoding ? (en ? "Back Restore" : "返回 原线路") : (en ? "Back Cancel" : "返回 取消切换");
    String line = selection.name(target, en) + "    ·    " + back;
    info(stage, line, false);
    LoadingMark.bind(heading, true, motion.animate);
    long start = android.os.SystemClock.elapsedRealtime();
    wait =
        new Runnable() {
          public void run() {
            if (wait != this) return;
            heading.setText(
                stage + "    " + (android.os.SystemClock.elapsedRealtime() - start) / 1000 + " s");
            card.postDelayed(this, 1000);
          }
        };
    card.postDelayed(wait, 3000);
  }

  private void endWait() {
    PauseGlyph.set(heading, false, false);
    LoadingMark.bind(heading, false, false);
    if (wait != null) card.removeCallbacks(wait);
    wait = null;
  }

  void close() {
    motion.reset();
    bar.setVisibility(View.GONE);
    picker.removeCallbacks(refresh);
    picker.setVisibility(View.GONE);
  }

  void stop() {
    close();
    hide();
    scores.stop();
    stats.stop();
  }

  void hide() {
    endWait();
    card.removeCallbacks(timer);
    picker.removeCallbacks(refresh);
    card.removeCallbacks(dismiss);
    card.setVisibility(View.GONE);
  }

  void info(String title, String line, boolean autoHide) {
    endWait();
    card.removeCallbacks(dismiss);
    showClock = false;
    expanded = android.os.SystemClock.elapsedRealtime();
    if (compact) compact(false);
    heading.setText(title);
    clock();
    subtitle.setText(line);
    if (!choosing()) card.setVisibility(View.VISIBLE);
    if (autoHide) card.postDelayed(dismiss, 4400);
  }

  // A preflight can finish between highlighting a row and pressing OK.
  boolean confirmFeed(int selected, int current) {
    if (selection.canSelect(selected, current, android.os.SystemClock.elapsedRealtime()))
      return true;
    choose(selected, current);
    if (current >= 0 && current != selected) {
      motion.begin(current, selected, selection.labels.size());
      motion.finish(true, pauseStart >= 0);
    }
    return false;
  }

  void switching(int selected, int current) {
    picker.removeCallbacks(refresh);
    motion.begin(current, selected, selection.labels.size());
  }

  void choose(int selected, int current) {
    motion.reset();
    hide();
    highlighted = selected;
    playing = current;
    long now = android.os.SystemClock.elapsedRealtime();
    long change = Math.min(tuning.nextChange(now), selection.nextChange(now));
    boolean blocked = !selection.canSelect(selected, current, now);
    if (blocked) change = Math.min(change, now + 1000);
    hint.setText(
        blocked
            ? tr("线路暂不可用    ↑↓ 选源    返回 关闭", "Unavailable    ↑↓ Feed    Back Close")
            : tr(
                "↑↓ 选源    ←→ 靠边    确定 切换    返回 关闭",
                "↑↓ Feed    ←→ Side    OK Switch    Back Close"));
    if (change < Long.MAX_VALUE) picker.postDelayed(refresh, change - now);
    int count = selection.labels.size();
    int offset = VideoSelection.firstVisible(selected, count);
    boolean outside = current >= 0 && (current < offset || current >= offset + rows.length);
    String suffix = outside ? "     ▶  " + identifiers[current] : "";
    title.setText(
        (en ? "Live feeds" : "切换信号")
            + (count > 7 ? "    " + (selected + 1) + " / " + count : "")
            + suffix);
    if (count > 7) {
      int track = (h / 15 + 2 * (h / 210)) * 7;
      FrameLayout.LayoutParams thumb = (FrameLayout.LayoutParams) bar.getLayoutParams();
      thumb.topMargin = PlayerLayout.barTop(track, thumb.height, offset, count);
      bar.requestLayout();
      bar.setVisibility(View.VISIBLE);
    } else bar.setVisibility(View.GONE);
    for (int i = 0; i < rows.length; i++) {
      ((View) rows[i].getParent()).setVisibility(i < count ? View.VISIBLE : View.GONE);
      if (i >= count) continue;
      int index = i + offset;
      TextView row = rows[i];
      boolean focus = selected == index;
      String label = selection.labels.get(index);
      String game = session.current.match.key;
      numbers[i].setText(identifiers[index]);
      row.setText(session.viewer.feeds.summary(game, label, en, now, focus));
      row.setContentDescription(session.viewer.feeds.name(game, label, en, now));
      marks[i].setText(current == index ? (pauseStart >= 0 ? "Ⅱ" : "▶") : "");
      boolean missing = selection.unavailable(index, now);
      details[i].setText(
          index == current
              ? (pauseStart >= 0 ? tr("暂停", "Paused") : tr("播放中", "Playing"))
              : missing || focus && selection.retryDeadline(index) > 0
                  ? selection.rowStatus(tuning, index, current, false, en, now, focus)
                  : selection.status(tuning, index, current, false, en, now));
      row.setTypeface(fonts.face(focus ? TypeStyle.LABEL : TypeStyle.BODY));
      row.setTextColor(focus == dark ? 0xff101c2e : 0xfff7faff);
      details[i].setTextColor(row.getCurrentTextColor());
      LoadingMark.bind(
          details[i],
          current != index && !selection.unavailable(index, now) && tuning.loading(index),
          motion.animate);
      marks[i].setTextColor(row.getCurrentTextColor());
      numbers[i].setTextColor(focus == dark ? 0xff0c568b : 0xffa2deff);
      row.setAlpha(missing && !focus ? .72f : 1f);
      View box = (View) row.getParent();
      boolean edge = i == 0 && offset > 0 || i == rows.length - 1 && offset + rows.length < count;
      box.setAlpha(edge && !focus && current != index ? .68f : 1);
      box.setBackground(focus ? active[i] : normal[i]);
    }
    int row = selected - offset;
    long deadline = motion.animate && selected != current && !tuning.loading(selected)
        ? selection.retryDeadline(selected) : 0;
    picker.focus((View) rows[row].getParent(), marks[row], deadline);
    picker.setVisibility(View.VISIBLE);
  }

  void received(int index, int row, TextView from, TextView to) {
    String label = selection.labels.get(index), key = session.current.match.key;
    long now = android.os.SystemClock.elapsedRealtime();
    rows[row].setText(session.viewer.feeds.summary(key, label, en, now, true));
    rows[row].setContentDescription(session.viewer.feeds.name(key, label, en, now));
    picker.received(from, to, rows[row], selection.decodedSize(index));
  }

  void place(boolean left) {
    FrameLayout.LayoutParams box = (FrameLayout.LayoutParams) picker.getLayoutParams();
    box.gravity = (left ? Gravity.LEFT : Gravity.RIGHT) | Gravity.CENTER_VERTICAL;
    box.leftMargin = box.rightMargin = w / 24;
    picker.setLayoutParams(box);
  }

  long expanded;
  boolean compact;

  private void compact(boolean small) {
    compact = small;
    FrameLayout.LayoutParams box = (FrameLayout.LayoutParams) card.getLayoutParams();
    box.width = small ? -2 : -1;
    box.gravity = Gravity.BOTTOM | Gravity.END;
    card.setLayoutParams(box);
    subtitle.setVisibility(small ? View.GONE : View.VISIBLE);
    heading.setTypeface(fonts.face(small ? TypeStyle.LABEL : TypeStyle.TITLE));
    heading.setTextSize(TypedValue.COMPLEX_UNIT_PX, h * (small ? .026f : .038f));
  }

  void kept(int index, int current) {
    info(
        selection.unavailable(index, android.os.SystemClock.elapsedRealtime())
            ? tr("线路暂不可用", "Feed temporarily unavailable")
            : tr("切换未完成", "Feed unavailable"),
        tr("保留当前信号   ", "Keeping   ") + selection.name(current, en),
        true);
  }

  void holding(int restore) {
    info(
        en ? "Paused" : "已暂停",
        (en ? "OK Resume     " : "确定 继续    ")
            + (restore < 0 ? (en ? "Back Scores" : "返回 比分") : (en ? "Back Restore" : "返回 原线路")),
        false);
  }

  String tr(String zh, String english) {
    return en ? english : zh;
  }
}
