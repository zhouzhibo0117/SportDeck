package tv.sportdeck;

import java.util.Map;

/** Main-thread policy. An offline check must never evict a valid package. */
final class RuleState {
  enum Result {
    BUNDLED,
    CURRENT,
    UPDATED,
    OFFLINE,
    REJECTED,
    FALLBACK,
    RESET
  }

  static final long INTERVAL = 6 * 3600000L;
  static final long COOLDOWN = 15 * 60000L;
  long checked, verified, floor;
  String digest = "";
  boolean automatic = true;
  RuleFile current, previous;
  Result result = Result.BUNDLED;
  private int failures;

  LiveRules active() {
    return current == null ? LiveRules.BUNDLED : current.rules;
  }

  private static RuleFile saved(Object raw, long now) {
    if (!(raw instanceof String)) return null;
    String value = (String) raw;
    if (value.isEmpty() || value.length() > 2 * RuleFile.LIMIT) return null;
    try {
      return RuleFile.verify(RuleFile.decode(value), now);
    } catch (IllegalArgumentException damaged) {
      return null;
    }
  }

  static RuleState load(Map<String, ?> values, long now) {
    RuleState state = new RuleState();
    Object auto = values.get("auto"),
        checked = values.get("checked"),
        floor = values.get("version");
    state.automatic = auto == null || Boolean.TRUE.equals(auto);
    if (checked instanceof Long) state.checked = (long) checked;
    Object verification = values.get("verified");
    if (verification instanceof Long && (long) verification > 0 && (long) verification <= now)
      state.verified = (long) verification;
    if (floor instanceof Long) state.floor = Math.max(0, (long) floor);
    if (values.get("digest") instanceof String) state.digest = (String) values.get("digest");
    if (values.containsKey("result")) {
      try {
        state.result = Result.valueOf(String.valueOf(values.get("result")));
      } catch (IllegalArgumentException invalid) {
        state.result = Result.FALLBACK;
      }
    }
    state.restore(
        saved(values.get("current"), now),
        saved(values.get("previous"), now),
        values.containsKey("current") || values.containsKey("previous"),
        now);
    return state;
  }

  void restore(RuleFile latest, RuleFile backup, boolean hadCache, long now) {
    if (latest != null && latest.rules.version > floor) {
      floor = latest.rules.version;
      digest = latest.digest;
    }
    current =
        latest != null
                && latest.rules.version <= floor
                && (latest.rules.version < floor || latest.digest.equals(digest))
            ? latest
            : null;
    previous = backup != null && backup.rules.version < floor ? backup : null;
    if (current == null && (hadCache || previous != null)) fallback();
    expire(now);
  }

  private void fallback() {
    current = previous;
    previous = null;
    result = Result.FALLBACK;
  }

  void expire(long now) {
    if (previous != null && previous.rules.expires <= now) previous = null;
    if (current != null && current.rules.expires <= now) fallback();
  }

  void reset() {
    previous = current = null;
    verified = 0;
    automatic = false;
    failures = 0;
    result = Result.RESET;
  }

  void discovery(boolean success) {
    failures = success ? 0 : Math.min(failures + 1, 3);
  }

  boolean due(long now) {
    if (result == Result.FALLBACK) return automatic;
    long interval =
        failures >= 3 || result == Result.OFFLINE || result == Result.REJECTED
            ? COOLDOWN
            : INTERVAL;
    return automatic && (checked == 0 || now < checked || now - checked >= interval);
  }

  static boolean acceptable(RuleFile file, long floor, String digest, long now) {
    return file != null
        && file.rules.expires > now
        && (file.rules.version > floor
            || file.rules.version == floor && file.digest.equals(digest));
  }

  void finish(RuleFile file, boolean rejected, long now) {
    expire(now);
    checked = now;
    failures = 0;
    if (file == null) result = rejected ? Result.REJECTED : Result.OFFLINE;
    else if (!acceptable(file, floor, digest, now)) result = Result.REJECTED;
    else if (current != null && file.digest.equals(current.digest)) {
      verified = now;
      result = Result.CURRENT;
    } else {
      verified = now;
      previous = current;
      current = file;
      digest = file.digest;
      floor = file.rules.version;
      result = Result.UPDATED;
    }
  }
}
