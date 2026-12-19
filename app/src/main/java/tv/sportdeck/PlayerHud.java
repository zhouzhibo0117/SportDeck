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
  private final VideoSelection selection;
  private final boolean en, dark;
  private final int w, h;
  private final LinearLayout card, picker;
  private final TextView heading, subtitle;
  private final TextView[] rows;
  private final Runnable dismiss = () -> hide();

  PlayerHud(Activity activity, VideoSelection selection, boolean english, boolean dark) {
    this.selection = selection;
    en = english;
    this.dark = dark;
    screen = new FrameLayout(activity);
    w = activity.getResources().getDisplayMetrics().widthPixels;
    h = activity.getResources().getDisplayMetrics().heightPixels;
    screen.setBackgroundColor(Color.BLACK);
    surface = new SurfaceView(activity);
    screen.addView(surface, new FrameLayout.LayoutParams(-1, -1, Gravity.CENTER));
    card = column();
    card.setPadding(w / 21, h / 36, w / 24, h / 24);
    GradientDrawable fade =
        new GradientDrawable(
            GradientDrawable.Orientation.TOP_BOTTOM,
            new int[] {0x00102030, 0xb209101d, 0xf309101d});
    card.setBackground(fade);
    heading = text(.038f, Color.WHITE, true);
    subtitle = text(.026f, 0xffd5e3f7, false);
    heading.setPadding(0, h / 24, 0, h / 98);
    card.addView(heading);
    card.addView(subtitle);
    screen.addView(card, new FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM));
    picker = column();
    picker.setPadding(w / 70, h / 38, w / 70, h / 36);
    picker.setBackground(round(dark ? 0xf2141e30 : 0xf2f6f8fc, h * .031f));
    int ink = dark ? Color.WHITE : 0xff101b2b;
    TextView title = text(.034f, ink, true);
    title.setText(en ? "Live feeds" : "切换信号");
    title.setPadding(w / 95, 0, 0, h / 65);
    picker.addView(title);
    rows = new TextView[Math.min(7, selection.labels.size())];
    for (int i = 0; i < rows.length; i++) {
      TextView row = text(.027f, ink, false);
      row.setPadding(w / 76, 0, w / 105, 0);
      LinearLayout.LayoutParams box = new LinearLayout.LayoutParams(-1, h / 13);
      box.setMargins(0, h / 210, 0, h / 210);
      picker.addView(row, box);
      rows[i] = row;
    }
    TextView hint = text(.0205f, dark ? 0xffc3d3eb : 0xff42546b, false);
    hint.setPadding(w / 95, h / 64, 0, 0);
    hint.setText(
        en ? "↑ ↓   Select      OK   Switch      Back   Close" : "↑ ↓  选择      确定  切换      返回  关闭");
    picker.addView(hint);
    FrameLayout.LayoutParams box =
        new FrameLayout.LayoutParams(
            (int) (w * (en ? .40f : .34f)), -2, Gravity.END | Gravity.CENTER_VERTICAL);
    box.rightMargin = w / 24;
    picker.setVisibility(View.GONE);
    screen.addView(picker, box);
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
    t.setSingleLine(true);
    t.setEllipsize(TextUtils.TruncateAt.END);
    t.setGravity(Gravity.CENTER_VERTICAL);
    if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
    return t;
  }

  private GradientDrawable round(int color, float radius) {
    GradientDrawable bg = new GradientDrawable();
    bg.setColor(color);
    bg.setCornerRadius(radius);
    return bg;
  }

  void size(int width, int height) {
    if (width <= 0 || height <= 0 || screen.getWidth() <= 0 || screen.getHeight() <= 0) return;
    double scale =
        Math.min((double) screen.getWidth() / width, (double) screen.getHeight() / height);
    surface.setLayoutParams(
        new FrameLayout.LayoutParams(
            (int) Math.round(width * scale), (int) Math.round(height * scale), Gravity.CENTER));
  }

  boolean choosing() {
    return picker.getVisibility() == View.VISIBLE;
  }

  void close() {
    picker.setVisibility(View.GONE);
  }

  void hide() {
    card.removeCallbacks(dismiss);
    card.setVisibility(View.GONE);
  }

  void info(String title, String line, boolean autoHide) {
    card.removeCallbacks(dismiss);
    heading.setText(title);
    subtitle.setText(line);
    if (!choosing()) card.setVisibility(View.VISIBLE);
    if (autoHide) card.postDelayed(dismiss, 4400);
  }

  void choose(int selected, int current) {
    hide();
    int offset =
        Math.max(0, Math.min(selected - rows.length / 2, selection.labels.size() - rows.length));
    for (int i = 0; i < rows.length; i++) {
      int index = i + offset;
      TextView row = rows[i];
      boolean focus = selected == index;
      String name = LiveSources.display(selection.labels.get(index), en);
      row.setText((current == index ? "✓   " : "") + name + "      " + selection.quality(index));
      row.setTypeface(Typeface.DEFAULT, focus ? Typeface.BOLD : Typeface.NORMAL);
      row.setTextColor(focus == dark ? 0xff101c2e : 0xfff7faff);
      row.setBackground(
          round(
              focus ? (dark ? 0xfff7faff : 0xff142843) : (dark ? 0xff24344a : 0xffe5ebf3),
              h * .016f));
    }
    picker.setVisibility(View.VISIBLE);
  }
}
