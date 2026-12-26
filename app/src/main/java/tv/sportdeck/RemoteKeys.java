package tv.sportdeck;

import android.view.KeyEvent;
import tv.sportdeck.Deck.Key;

/** Android key codes shared by the scoreboard and player. */
final class RemoteKeys {
  private RemoteKeys() {}

  static boolean arrow(Key key) {
    return key == Key.UP || key == Key.DOWN || key == Key.LEFT || key == Key.RIGHT;
  }

  static Key playback(KeyEvent event) {
    Key key = map(event.getKeyCode());
    return arrow(key)
            || key == Key.OK
            || key == Key.BACK
            || event.getKeyCode() == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
        ? key
        : null;
  }

  static Key map(int code) {
    switch (code) {
      case KeyEvent.KEYCODE_DPAD_UP:
        return Key.UP;
      case KeyEvent.KEYCODE_DPAD_DOWN:
        return Key.DOWN;
      case KeyEvent.KEYCODE_DPAD_LEFT:
        return Key.LEFT;
      case KeyEvent.KEYCODE_DPAD_RIGHT:
        return Key.RIGHT;
      case KeyEvent.KEYCODE_DPAD_CENTER:
      case KeyEvent.KEYCODE_BUTTON_A:
      case KeyEvent.KEYCODE_NUMPAD_ENTER:
      case KeyEvent.KEYCODE_ENTER:
        return Key.OK;
      case KeyEvent.KEYCODE_BACK:
      case KeyEvent.KEYCODE_BUTTON_B:
      case KeyEvent.KEYCODE_ESCAPE:
        return Key.BACK;
      case KeyEvent.KEYCODE_SEARCH:
        return Key.SEARCH;
      case KeyEvent.KEYCODE_MENU:
      case KeyEvent.KEYCODE_S:
        return Key.MENU;
      case KeyEvent.KEYCODE_F:
      case KeyEvent.KEYCODE_STAR:
      case KeyEvent.KEYCODE_PROG_YELLOW:
        return Key.STAR;
      case KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE:
      case KeyEvent.KEYCODE_SPACE:
        return Key.PAUSE;
      case KeyEvent.KEYCODE_PAGE_UP:
      case KeyEvent.KEYCODE_CHANNEL_UP:
        return Key.PREV;
      case KeyEvent.KEYCODE_PAGE_DOWN:
      case KeyEvent.KEYCODE_CHANNEL_DOWN:
        return Key.NEXT;
      default:
        return null;
    }
  }
}
