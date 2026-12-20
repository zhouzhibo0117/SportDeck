package tv.sportdeck;

import java.util.*;

/** Never recycle the virtual ID of a disappeared action, even between two frames. */
final class SpokenIds {
  private Map<String, Integer> ids = Collections.emptyMap();
  private int next;

  Map<Integer, SpokenControls.Item> update(Deck d, long now) {
    Map<String, Integer> visible = new HashMap<>();
    Map<Integer, SpokenControls.Item> result = new LinkedHashMap<>();
    String screen =
        d.page
            + "/"
            + (d.directory.current == null ? "" : d.directory.current.key)
            + "/"
            + (d.studio.screen == null ? "" : d.studio.screen.view)
            + "/";
    for (SpokenControls.Item item : new SpokenControls(d, now).items) {
      String key = screen + item.identity;
      while (visible.containsKey(key)) key += "/";
      Integer id = ids.get(key);
      if (id == null) id = ++next;
      visible.put(key, id);
      result.put(id, item);
    }
    ids = visible;
    return result;
  }
}
