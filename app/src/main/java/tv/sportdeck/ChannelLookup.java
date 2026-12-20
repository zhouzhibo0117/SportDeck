package tv.sportdeck;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;

/** Focus and OK share one lookup. A newer ticket supersedes earlier results. */
final class ChannelLookup {
  interface Result {
    void complete(String address, StreamCheck.Status status);
  }

  private ListingPage reader;
  private final StreamCheck check = new StreamCheck(new Handler(Looper.getMainLooper())::post);

  void start(
      Activity activity,
      LiveSources.Game game,
      VideoSelection selection,
      LiveTuning tuning,
      int index,
      Result result) {
    int ticket = tuning.begin(index);
    reader =
        new ListingPage(
            game,
            selection.labels.get(index),
            (labels, address, denied) -> {
              if (!tuning.active(ticket)) return;
              reader = null;
              if (address == null) {
                tuning.finish(ticket);
                result.complete(
                    null, denied ? StreamCheck.Status.DENIED : StreamCheck.Status.UNAVAILABLE);
                return;
              }
              check.check(
                  game.rules,
                  address,
                  status -> {
                    if (tuning.finish(ticket)) result.complete(address, status);
                  });
            });
    reader.start(activity);
  }

  void cancel() {
    check.cancel();
    if (reader != null) reader.close();
    reader = null;
  }
}
