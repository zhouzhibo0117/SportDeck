package tv.sportdeck;

import android.graphics.*;
import android.os.*;

/** The same source bitmap and placement are used on both ends of every animation. */
final class CrestPlayer {
  CrestTimeline.Play play;
  private CrestArt fallback;

  boolean draw(Pictures pictures, SceneView scene, Canvas canvas, String url, Bitmap b, RectF dst,
      float width, float height, boolean dark) {
    if (play == null || pictures.cacheOnly || width <= 0 || height <= 0) return false;
    if (!play.artwork.equals(url)
        && !(dark && ClubMarks.forDark(play.id, play.artwork).equals(url))) return false;
    ClubFilm film = null;
    if (!play.nba) {
      film = pictures.clubs.get(b, play.id, pictures.bundled.index.id(url, dark) != 0);
      if (film == null) return false;
    }
    if (Build.VERSION.SDK_INT >= 29 && scene != null && canvas.isHardwareAccelerated())
      return scene.crests.record(canvas, b, dst, width, height, dark,
          Math.min(scene.getWidth() / 1920f, scene.getHeight() / 1080f), play, film);
    if (fallback == null) fallback = new CrestArt();
    float part = play.phase(SystemClock.uptimeMillis(), CrestArt.duration(play, film, height));
    if (part < 1) pictures.clubs.nextFrame();
    canvas.save();
    canvas.clipRect(dst.centerX() - width / 2 - height * .14f, dst.centerY() - height * .64f,
        dst.centerX() + width / 2 + height * .14f, dst.centerY() + height * .64f);
    fallback.render(canvas, b, dst, width, height, play, film, dark, part);
    canvas.restore();
    return true;
  }
}
