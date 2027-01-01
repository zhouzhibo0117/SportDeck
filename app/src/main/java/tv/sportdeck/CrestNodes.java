package tv.sportdeck;

import android.annotation.TargetApi;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.*;

/** Keep only moving badge display lists live. The parent owns layout, clips and z-order. */
@TargetApi(29)
final class CrestNodes {
  private static final int LIMIT = 6;
  private final List<Node> pool = new ArrayList<>();
  private final CrestArt art = new CrestArt();
  private int visible;

  private static final class Node {
    final RenderNode layer = new RenderNode("SportDeck team crest");
    final RectF target = new RectF();
    Bitmap bitmap;
    ClubFilm film;
    CrestTimeline.Play play;
    float width, height;
    int duration;
    float density;
    final Canvas tile = new Canvas();
    final Paint filter = new Paint(Paint.FILTER_BITMAP_FLAG);
    final Bitmap[] buffers = new Bitmap[3];
    int cursor;
    boolean dark;

    void release() {
      bitmap = null;
      film = null;
      play = null;
    }

    // Complex moving clip paths otherwise generate many GPU stencil passes. Rasterize just the
    // local mark at display resolution, cycling through buffers while the renderer presents them.
    private void paintFrame(Canvas out, CrestArt art, float part) {
      int w = (int) Math.ceil(layer.getWidth() * density);
      int h = (int) Math.ceil(layer.getHeight() * density);
      Bitmap frame = buffers[cursor];
      if (frame == null || frame.getWidth() != w || frame.getHeight() != h)
        buffers[cursor] = frame = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888);
      cursor = (cursor + 1) % buffers.length;
      frame.eraseColor(Color.TRANSPARENT);
      tile.setBitmap(frame);
      tile.scale(density, density);
      art.render(tile, bitmap, target, width, height, play, film, dark, part);
      tile.setBitmap(null);
      out.save();
      out.scale(1 / density, 1 / density);
      out.drawBitmap(frame, 0, 0, filter);
      out.restore();
    }

    boolean update(CrestArt art, long now, boolean initial) {
      if (play == null) return false;
      float part = play.phase(now, duration);
      if (!initial && part == 0) return true;
      Canvas out = layer.beginRecording();
      try {
        if (part > 0 && part < 1) paintFrame(out, art, part);
        else art.render(out, bitmap, target, width, height, play, film, dark, part);
      } finally {
        layer.endRecording();
      }
      if (part >= 1) release();
      return part < 1;
    }
  }

  void begin() {
    for (int i = 0; i < visible; i++) pool.get(i).release();
    visible = 0;
  }

  void clear() {
    begin();
    end();
    pool.clear();
  }

  void end() {
    for (int i = visible; i < pool.size(); i++) {
      RenderNode node = pool.get(i).layer;
      if (node.hasDisplayList()) node.discardDisplayList();
    }
  }

  void update(View scene, long now) {
    boolean running = false;
    for (int i = 0; i < visible; i++) running |= pool.get(i).update(art, now, false);
    if (running) scene.postInvalidateOnAnimation();
  }

  boolean record(Canvas canvas, Bitmap b, RectF dst, float w, float h, boolean dark, float density,
      CrestTimeline.Play play, ClubFilm film) {
    if (visible == LIMIT) return false;
    if (visible == pool.size()) pool.add(new Node());
    Node n = pool.get(visible++);
    int left = (int) Math.floor(dst.centerX() - w / 2 - h * .14f);
    int top = (int) Math.floor(dst.centerY() - h * .64f);
    int right = (int) Math.ceil(dst.centerX() + w / 2 + h * .14f);
    int bottom = (int) Math.ceil(dst.centerY() + h * .64f);
    n.layer.setPosition(left, top, right, bottom);
    n.target.set(dst);
    n.target.offset(-left, -top);
    n.density = Math.min(2, Math.max(1, density));
    n.width = w;
    n.height = h;
    n.bitmap = b;
    n.play = play;
    n.film = film;
    n.dark = dark;
    n.duration = CrestArt.duration(play, film, h);
    n.update(art, SystemClock.uptimeMillis(), true);
    canvas.drawRenderNode(n.layer);
    return true;
  }
}
