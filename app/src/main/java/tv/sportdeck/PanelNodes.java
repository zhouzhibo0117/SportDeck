package tv.sportdeck;

import android.annotation.TargetApi;
import android.graphics.Canvas;
import android.graphics.RenderNode;
import java.util.EnumMap;

/** Display lists only. No full-screen hardware layers or per-tab bitmap copies. */
@TargetApi(29)
final class PanelNodes {
  private static final class Tile {
    final RenderNode node = new RenderNode("SportDeck panel");
    PanelStamp stamp;

    Tile() {
      node.setPosition(0, 0, 1920, 1080);
    }
  }

  private final EnumMap<PanelStamp.Slot, Tile> tiles = new EnumMap<>(PanelStamp.Slot.class);

  void clear() {
    for (Tile t : tiles.values()) t.node.discardDisplayList();
    tiles.clear();
  }

  void draw(AndroidSurface surface, Canvas parent, PanelStamp key, Runnable draw) {
    Tile tile = tiles.get(key.slot);
    if (tile == null) {
      tile = new Tile();
      tiles.put(key.slot, tile);
    }
    if (!key.same(tile.stamp) || !tile.node.hasDisplayList()) {
      tile.stamp = null;
      Canvas recording = tile.node.beginRecording();
      try {
        surface.attach(recording);
        draw.run();
        tile.stamp = key;
      } finally {
        surface.attach(parent);
        tile.node.endRecording();
      }
    }
    parent.drawRenderNode(tile.node);
  }
}
