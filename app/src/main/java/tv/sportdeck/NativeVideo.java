package tv.sportdeck;

import android.media.*;
import android.os.Build;
import android.view.SurfaceHolder;

final class NativeVideo {
  private NativeVideo() {}

  static void configure(MediaPlayer p, SurfaceHolder screen, Runnable unsupported) {
    p.setAudioAttributes(
        new AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
            .build());
    p.setDisplay(screen);
    p.setScreenOnWhilePlaying(true);
    if (Build.VERSION.SDK_INT >= 26)
      p.setOnDrmInfoListener(
          (mp, info) -> {
            if (info != null) unsupported.run();
          });
  }
}
