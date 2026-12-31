package tv.sportdeck;

import static android.view.accessibility.AccessibilityNodeInfo.*;

import android.graphics.Rect;
import android.os.Bundle;
import android.view.View;
import android.view.accessibility.*;
import java.util.*;

/** Virtual views use the same dispatch path as physical remote keys. */
final class BoardNodes extends AccessibilityNodeProvider {
  interface Actions {
    void key(Deck.Key key);
  }

  private final View host;
  private final Deck deck;
  private final Actions actions;
  private int focus = -1;

  BoardNodes(View host, Deck deck, Actions actions) {
    this.host = host;
    this.deck = deck;
    this.actions = actions;
    host.setImportantForAccessibility(View.IMPORTANT_FOR_ACCESSIBILITY_YES);
  }

  private final SpokenIds stable = new SpokenIds();

  private Map<Integer, SpokenControls.Item> visible() {
    Map<Integer, SpokenControls.Item> active = stable.update(deck, System.currentTimeMillis());
    if (!active.containsKey(focus)) focus = -1;
    return active;
  }

  @Override
  public AccessibilityNodeInfo createAccessibilityNodeInfo(int id) {
    Map<Integer, SpokenControls.Item> list = visible();
    if (id == HOST_VIEW_ID) {
      AccessibilityNodeInfo node = AccessibilityNodeInfo.obtain(host);
      host.onInitializeAccessibilityNodeInfo(node);
      node.setContentDescription(null);
      for (Integer i : list.keySet()) node.addChild(host, i);
      return node;
    }
    if (!list.containsKey(id)) return null;
    SpokenControls.Item c = list.get(id);
    AccessibilityNodeInfo n = AccessibilityNodeInfo.obtain();
    n.setSource(host, id);
    n.setParent(host);
    n.setClassName(
        c.toggle
            ? "android.widget.RadioButton"
            : c.focus == null ? "android.widget.TextView" : "android.widget.Button");
    n.setPackageName(host.getContext().getPackageName());
    n.setText(c.text);
    n.setVisibleToUser(host.isShown());
    n.setEnabled(true);
    n.setSelected(c.selected);
    n.setCheckable(c.toggle);
    n.setChecked(c.toggle && c.selected);
    n.setFocusable(true);
    n.setAccessibilityFocused(focus == id);
    n.addAction(focus == id ? ACTION_CLEAR_ACCESSIBILITY_FOCUS : ACTION_ACCESSIBILITY_FOCUS);
    if (c.focus != null) {
      n.setClickable(true);
      n.addAction(ACTION_CLICK);
    }
    float scale = Math.min(host.getWidth() / 1920f, host.getHeight() / 1080f);
    Rect r =
        new Rect(
            (int) (c.x * scale),
            (int) (c.y * scale),
            (int) ((c.x + c.w) * scale),
            (int) ((c.y + c.h) * scale));
    r.offset(
        (int) ((host.getWidth() - 1920 * scale) / 2),
        (int) ((host.getHeight() - 1080 * scale) / 2));
    n.setBoundsInParent(r);
    int[] position = new int[2];
    host.getLocationOnScreen(position);
    r.offset(position[0], position[1]);
    n.setBoundsInScreen(r);
    return n;
  }

  @Override
  public AccessibilityNodeInfo findFocus(int type) {
    return focus >= 0 && type == FOCUS_ACCESSIBILITY ? createAccessibilityNodeInfo(focus) : null;
  }

  @Override
  public boolean performAction(int id, int action, Bundle args) {
    if (id == HOST_VIEW_ID) return host.performAccessibilityAction(action, args);
    Map<Integer, SpokenControls.Item> list = visible();
    if (!list.containsKey(id)) return false;
    if (action == ACTION_CLICK) {
      SpokenControls.Item c = list.get(id);
      Runnable r = c.focus;
      if (r == null) return false;
      if (r != SpokenControls.BACK) r.run();
      actions.key(r == SpokenControls.BACK ? Deck.Key.BACK : c.activate);
      focus = -1;
      host.sendAccessibilityEvent(AccessibilityEvent.TYPE_WINDOW_CONTENT_CHANGED);
      return true;
    }
    if (action != ACTION_ACCESSIBILITY_FOCUS && action != ACTION_CLEAR_ACCESSIBILITY_FOCUS)
      return false;
    focus = action == ACTION_ACCESSIBILITY_FOCUS ? id : -1;
    AccessibilityEvent event =
        AccessibilityEvent.obtain(
            focus < 0
                ? AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUS_CLEARED
                : AccessibilityEvent.TYPE_VIEW_ACCESSIBILITY_FOCUSED);
    event.setSource(host, id);
    event.setPackageName(host.getContext().getPackageName());
    event.getText().add(list.get(id).text);
    return host.getParent() != null && host.getParent().requestSendAccessibilityEvent(host, event);
  }
}
