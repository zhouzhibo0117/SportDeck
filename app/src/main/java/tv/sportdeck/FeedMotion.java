package tv.sportdeck;

import android.graphics.Rect;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;

/** The decoder owns the playing state. This class only moves visible labels. */
final class FeedMotion {
  final boolean animate;
  private final FeedPicker picker;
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
      FeedPicker picker,
      TextView[] marks,
      TextView[] details,
      TextView hint,
      boolean animate) {
    this.hud = hud;
    this.picker = picker;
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
    float t = animate ? CueInk.unit((SystemClock.uptimeMillis()-dockAt)/250f) : 1;
    if (t >= .44f && left != destination) hud.place(left = destination);
    float side = left ? -1 : 1;
    float body = t<.44f ? CueInk.part(t,0,.44f) : 1-CueInk.part(t,.49f,.98f);
    float focus = t<.44f ? body : 1-CueInk.part(t,.44f,.87f);
    picker.dock(side * body, side * focus);
    if (t < 1) picker.postOnAnimation(move);
  }

  private void cancelDock() {
    picker.removeCallbacks(move);
    picker.dock(0,0);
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

  void waiting(boolean released) {
    if (target < 0) return;
    if (visible(previous)) {
      details[previous - offset].setText(
          released ? hud.tr("上一路", "Previous") : hud.tr("当前线路", "Current"));
      if (released) marks[previous - offset].setText("◁");
    }
    LoadingMark.bind(details[target - offset], true, animate);
    details[target - offset].setText(
        released ? hud.tr("加载中…", "Loading…") : hud.tr("连接中…", "Connecting…"));
    hint.setText(
        released
            ? hud.tr("返回 恢复原线路", "Back Restore feed")
            : hud.tr("返回 取消切换", "Back Cancel switch"));
  }

  void finish(boolean failed, boolean paused) {
    if (target < 0) return;
    LoadingMark.bind(details[target - offset], false, animate);
    rollback = failed;
    if (visible(previous))
      details[previous - offset].setText(
          !failed
              ? hud.tr("上一路", "Previous")
              : paused ? hud.tr("已暂停", "Paused") : hud.tr("仍在播放", "Still playing"));
    details[target - offset].setText(
        failed ? hud.tr("线路暂不可用", "Unavailable") : hud.tr("正在播放", "Playing"));
    hint.setText(
        failed ? hud.tr("切换未完成   ↑↓ 选源    返回 关闭", "Switch failed    ↑↓ Feed    Back Close") : "");
    if (!failed && animate)
      hud.received(target,target-offset,visible(previous)?marks[previous-offset]:null,marks[target-offset]);
    started = SystemClock.uptimeMillis();
    change();
  }

  private void change() {
    float p =
        animate
            ? rollback ? PlayerMotion.fraction(SystemClock.uptimeMillis(), started, PlayerMotion.ROLLBACK)
                : CueInk.unit((SystemClock.uptimeMillis()-started)/477f)
            : 1;
    if (!rollback) {
      picker.advance(p);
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
    picker.reset();
    target = -1;
    for (int i = 0; i < marks.length; i++) {
      LoadingMark.bind(details[i], false, animate);
      marks[i].setScaleX(1);
      marks[i].setScaleY(1);
      details[i].setClipBounds(null);
    }
  }
}
