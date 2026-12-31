package tv.sportdeck;

import android.os.SystemClock;
import android.view.accessibility.AccessibilityNodeInfo;
import java.util.ArrayList;
import java.util.List;

/** Read through Android's accessibility client, including selection and virtual click dispatch. */
final class SpokenRoute {
  private SpokenRoute() {}

  private static void read(AccessibilityNodeInfo node, List<AccessibilityNodeInfo> nodes) {
    if (node == null) return;
    if (node.getText() != null && node.isVisibleToUser()) nodes.add(node);
    for (int i = 0; i < node.getChildCount(); i++) read(node.getChild(i), nodes);
  }

  static AccessibilityNodeInfo control(RemoteWalk w, boolean selected, String... words) {
    long until = SystemClock.uptimeMillis() + 3000;
    List<AccessibilityNodeInfo> nodes = new ArrayList<>();
    do {
      nodes.clear();
      read(w.suite.getUiAutomation().getRootInActiveWindow(), nodes);
      for (AccessibilityNodeInfo node : nodes) {
        if (selected && !node.isSelected()) continue;
        String text = node.getText().toString();
        boolean found = true;
        for (String word : words) found &= text.contains(word);
        if (found && node.isEnabled()) {
          w.suite.report.append("Android node ").append(text).append("\n");
          return node;
        }
      }
      SystemClock.sleep(80);
    } while (SystemClock.uptimeMillis() < until);
    StringBuilder labels = new StringBuilder();
    for (AccessibilityNodeInfo node : nodes) labels.append(node.getText()).append(" / ");
    throw new AssertionError("No accessible " + words[0] + " among " + labels);
  }

  static void shortcut(RemoteWalk w, boolean en) throws Exception {
    String name = "Kevin Durant";
    control(w, true, name, en ? "Rank 1" : "第 1 名", "28.0");
    AccessibilityNodeInfo node = control(w, false, en ? "Compare menu" : "对比菜单", name);
    if (!node.isClickable() || !node.performAction(AccessibilityNodeInfo.ACTION_CLICK))
      throw new AssertionError("Cannot open comparison from Android");
    w.await("accessible comparison shortcut", d -> d.menu.active() && d.menu.title.equals(name));
    control(w, true, en ? "Compare players" : "加入球员对比");
    w.key(RemoteWalk.BACK);
    w.expect("accessible shortcut returns to same player",
        d -> !d.menu.active() && d.pick == 0 && !d.data.comparison.pending());
    if (w.read(d -> d.pickTeam)) w.key(RemoteWalk.L);
  }
}
