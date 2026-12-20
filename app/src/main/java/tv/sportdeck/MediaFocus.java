package tv.sportdeck;

import android.media.AudioManager;

final class MediaFocus {
  final AudioManager audio;
  private boolean hasFocus;
  private final AudioManager.OnAudioFocusChangeListener audioListener;

  MediaFocus(AudioManager audio, Runnable lost) {
    this.audio = audio;
    audioListener =
        v -> {
          if (v < 0 && hasFocus) lost.run();
        };
  }

  boolean focus() {
    hasFocus =
        audio.requestAudioFocus(
                audioListener, AudioManager.STREAM_MUSIC, AudioManager.AUDIOFOCUS_GAIN)
            == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
    return hasFocus;
  }

  void abandonFocus() {
    if (!hasFocus) return;
    hasFocus = false;
    audio.abandonAudioFocus(audioListener);
  }
}
