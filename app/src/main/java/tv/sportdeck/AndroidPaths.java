package tv.sportdeck;

import android.graphics.Path;
import android.os.Handler;
import java.util.IdentityHashMap;
import java.util.Map;

/** Compiled outlines for one rendering surface. Only the UI thread touches the cache. */
final class AndroidPaths {
  private final Map<VectorPath, Path> paths = new IdentityHashMap<>();

  // The world outline is by far the largest path on first entry to Schedule.
  // Only publish the finished path on the UI thread, and let an early draw win.
  void prepareWorld(Handler ui) {
    Thread worker =
        new Thread(
            () -> {
              android.os.Process.setThreadPriority(android.os.Process.THREAD_PRIORITY_BACKGROUND);
              Path world = compile(Land.WORLD);
              ui.post(
                  () -> {
                    if (!paths.containsKey(Land.WORLD)) paths.put(Land.WORLD, world);
                  });
            },
            "SportDeck map");
    worker.start();
  }

  private static Path compile(VectorPath shape) {
    Path output = new Path();
    shape.plot(sink(output));
    return output;
  }

  static VectorPath.Sink sink(Path output) {
    return new VectorPath.Sink() {
      public void move(float x, float y) {
        output.moveTo(x, y);
      }

      public void line(float x, float y) {
        output.lineTo(x, y);
      }

      public void quad(float a, float b, float x, float y) {
        output.quadTo(a, b, x, y);
      }

      public void cubic(float a, float b, float c, float d, float x, float y) {
        output.cubicTo(a, b, c, d, x, y);
      }

      public void close() {
        output.close();
      }
    };
  }

  Path get(VectorPath shape) {
    Path cached = paths.get(shape);
    if (cached == null) {
      cached = compile(shape);
      paths.put(shape, cached);
    }
    return cached;
  }
}
