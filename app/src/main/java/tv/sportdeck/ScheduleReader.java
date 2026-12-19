package tv.sportdeck;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import java.io.IOException;
import java.util.*;
import org.json.JSONArray;

/** Refresh the bulletin in parallel with the known schedule. Only one WebView runs at a time. */
final class ScheduleReader {
  interface Result {
    void complete(JSONArray rows);
  }

  private final Activity activity;
  private final SharedPreferences prefs;
  private final Handler main = new Handler(Looper.getMainLooper());
  private final Set<String> tried = new HashSet<>();
  private JrsDirectory bulletin;
  private String verified;
  private boolean preferVerified, refreshing, failed;
  private long checked;
  private int generation;
  private ListingPage page;
  private Result result;

  ScheduleReader(Activity activity) {
    this.activity = activity;
    prefs = activity.getSharedPreferences("liveSchedules", Activity.MODE_PRIVATE);
    restore();
  }

  private void restore() {
    bulletin = JrsDirectory.restore(prefs.getLong("edition", 0), prefs.getString("roots", ""));
    verified = prefs.getString("verified", "");
    preferVerified = prefs.getBoolean("preferred", false);
    checked = prefs.getLong("checked", 0);
    failed = prefs.getBoolean("failed", false);
  }

  boolean busy() {
    return result != null;
  }

  void read(Result result) {
    close();
    this.result = result;
    refresh(false);
    next();
  }

  void stop() {
    generation++;
    refreshing = false;
    close();
  }

  void close() {
    if (page != null) page.close();
    page = null;
    result = null;
    tried.clear();
  }

  private void refresh(boolean lost) {
    long now = System.currentTimeMillis();
    if (refreshing || !JrsDirectory.due(checked, now, lost || failed)) return;
    refreshing = true;
    int attempt = ++generation;
    new Thread(
            () -> {
              try {
                JrsDirectory found = JrsDirectory.fetch();
                main.post(() -> received(attempt, found));
              } catch (IOException | RuntimeException unavailable) {
                main.post(() -> received(attempt, null));
              }
            },
            "schedule-bulletin")
        .start();
  }

  private void received(int attempt, JrsDirectory found) {
    if (attempt != generation) return;
    refreshing = false;
    if (prefs.getLong("edition", 0) > bulletin.edition) restore();
    checked = System.currentTimeMillis();
    failed = found == null || found.roots.isEmpty() || found.edition < bulletin.edition;
    SharedPreferences.Editor editor =
        prefs.edit().putLong("checked", checked).putBoolean("failed", failed);
    if (!failed) {
      if (found.edition > bulletin.edition || !found.roots.equals(bulletin.roots)) {
        preferVerified = false;
        editor.putBoolean("preferred", false);
      }
      bulletin = found;
      editor.putLong("edition", found.edition).putString("roots", TextUtils.join(" ", found.roots));
    }
    editor.apply();
    if (busy() && page == null) next();
  }

  private void next() {
    if (!busy()) return;
    for (String address : bulletin.candidates(verified, preferVerified)) {
      if (!tried.add(address)) continue;
      JrsDirectory snapshot = bulletin;
      page =
          ListingPage.schedule(
              address,
              (rows, denied) -> {
                page = null;
                if (rows != null) {
                  verified = address;
                  preferVerified =
                      snapshot.edition == bulletin.edition && snapshot.roots.equals(bulletin.roots);
                  prefs
                      .edit()
                      .putString("verified", address)
                      .putBoolean("preferred", preferVerified)
                      .apply();
                  finish(rows);
                } else if (denied) finish(null);
                else {
                  refresh(true);
                  next();
                }
              });
      page.start(activity);
      return;
    }
    if (!refreshing) finish(null);
  }

  private void finish(JSONArray rows) {
    Result callback = result;
    close();
    callback.complete(rows);
  }
}
