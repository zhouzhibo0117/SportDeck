package tv.sportdeck;

import android.graphics.Rect;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;

/** The decoder owns the playing state. This class only moves visible labels. */
final class FeedMotion {
  final boolean animate;
  private final View picker, bar;
  private final TextView[] marks, details;
  private final TextView hint;
  private boolean left, destination;
  private long dockAt, started;
  private final Runnable move = this::move, change = this::change;
  private final PlayerHud hud;
  int target = -1;
  private int previous, offset;
  private boolean rollback;
  private final Rect clip = new Rect();

  FeedMotion(
      PlayerHud hud,
      View picker,
      View bar,
      TextView[] marks,
      TextView[] details,
      TextView hint,
      boolean animate) {
    this.hud = hud;
    this.picker = picker;
    this.bar = bar;
    this.marks = marks;
    this.details = details;
    this.hint = hint;
    this.animate = animate;
  }

  void dock(boolean to) {
    cancelDock();
    destination = to;
    if (to == left) return;
    dockAt = SystemClock.uptimeMillis();
    move();
  }

  private void move() {
    float t =
        animate ? PlayerMotion.fraction(SystemClock.uptimeMillis(), dockAt, PlayerMotion.DOCK) : 1;
    if (t >= .5f && left != destination) hud.place(left = destination);
    float dx = picker.getWidth() * PlayerMotion.offset(t, left);
    bar.setTranslationX(dx);
    picker.setTranslationX(dx);
    bar.setAlpha(PlayerMotion.dockAlpha(t));
    picker.setAlpha(bar.getAlpha());
    if (t < 1) picker.postOnAnimation(move);
  }

  private void cancelDock() {
    picker.removeCallbacks(move);
    bar.setTranslationX(0);
    picker.setTranslationX(0);
    bar.setAlpha(1);
    picker.setAlpha(1);
  }

  void begin(int before, int index, int count) {
    reset();
    previous = before;
    target = index;
    offset = VideoSelection.firstVisible(index, count);
    rollback = false;
    waiting(false);
  }

  private boolean visible(int index) {
    return index >= offset && index < offset + marks.length;
  }

  private void mark(int index, float part) {
    if (!visible(index)) return;
    TextView mark = marks[index - offset];
    mark.setText("▶");
    mark.setScaleX(part);
    mark.setScaleY(part);
  }

  void waiting(boolean released) {
    if (target < 0) return;
    if (visible(previous)) {
      details[previous - offset].setText(
          released ? hud.tr("上一路", "Previous") : hud.tr("当前线路", "Current"));
      if (released) marks[previous - offset].setText("◁");
    }
    details[target - offset].setText(
        released ? hud.tr("等待首帧", "First frame…") : hud.tr("正在核验", "Checking…"));
    hint.setText(
        released
            ? hud.tr("返回 恢复原线路", "Back Restore feed")
            : hud.tr("返回 取消切换", "Back Cancel switch"));
  }

  void finish(boolean failed, boolean paused) {
    if (target < 0) return;
    rollback = failed;
    if (visible(previous))
      details[previous - offset].setText(
          !failed
              ? hud.tr("上一路", "Previous")
              : paused ? hud.tr("已暂停", "Paused") : hud.tr("仍在播放", "Still playing"));
    details[target - offset].setText(
        failed ? hud.tr("线路暂不可用", "Unavailable") : hud.tr("正在播放", "Playing"));
    hint.setText(
        failed
            ? hud.tr("切换未完成   ↑↓ 选源    返回 关闭", "Switch failed    ↑↓ Feed    Back Close")
            : hud.tr("已收到首帧", "First frame received"));
    started = SystemClock.uptimeMillis();
    change();
  }

  private void change() {
    float p =
        animate
            ? PlayerMotion.fraction(
                SystemClock.uptimeMillis(),
                started,
                rollback ? PlayerMotion.ROLLBACK : PlayerMotion.HANDOFF)
            : 1;
    if (!rollback) {
      mark(previous, Math.max(0, 1 - 2 * p));
      mark(target, Math.max(0, 2 * p - 1));
    } else {
      if (visible(previous)) {
        TextView status = details[previous - offset];
        clip.set(0, 0, (int) (status.getWidth() * p), status.getHeight());
        status.setClipBounds(p >= 1 ? null : clip);
      }
      TextView line = marks[target - offset];
      line.setText("━");
      line.setScaleX(1 - p);
    }
    if (p < 1) picker.postOnAnimation(change);
    else if (rollback) target = -1;
    else hud.close();
  }

  boolean accept(KeyEvent event, tv.sportdeck.Deck.Key key, boolean ready) {
    if (target < 0) return true;
    if (rollback) {
      reset();
      return true;
    }
    if (!ready
        && key != tv.sportdeck.Deck.Key.BACK
        && key != tv.sportdeck.Deck.Key.OK
        && event.getKeyCode() != KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) return false;
    hud.close();
    return true;
  }

  void reset() {
    if (left != destination) hud.place(left = destination);
    cancelDock();
    picker.removeCallbacks(change);
    target = -1;
    for (int i = 0; i < marks.length; i++) {
      marks[i].setScaleX(1);
      marks[i].setScaleY(1);
      details[i].setClipBounds(null);
    }
  }
}
