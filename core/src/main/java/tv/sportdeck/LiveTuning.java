package tv.sportdeck;

import java.util.Arrays;

/**
 * One match, one active lookup. A remote press can adopt speculative work on the same channel.
 * Playlist URLs stay in RAM for at most one minute of reuse, regardless of intervening focus moves.
 */
final class LiveTuning {
  static final long TTL = 60000;
  private final String[] addresses;
  private final long[] expires;
  private int generation;
  private int loading = -1;

  LiveTuning(int size) {
    addresses = new String[size];
    expires = new long[size];
  }

  int size() {
    return addresses.length;
  }

  void remember(int index, String address, long checkedAt) {
    addresses[index] = address;
    expires[index] = checkedAt + TTL;
  }

  String get(int index, long now) {
    if (now >= expires[index]) addresses[index] = null;
    return addresses[index];
  }

  void invalidate(int index) {
    addresses[index] = null;
  }

  long nextChange(long now) {
    long next = Long.MAX_VALUE;
    for (int i = 0; i < addresses.length; i++)
      if (addresses[i] != null && expires[i] > now) next = Math.min(next, expires[i]);
    return next;
  }

  int neighbour(int current, long now) {
    if (current < 0 || size() < 2) return -1;
    int index = current + 1 < size() ? current + 1 : current - 1;
    return get(index, now) == null ? index : -1;
  }

  boolean loading(int index) {
    return loading == index;
  }

  int begin(int index) {
    loading = index;
    return ++generation;
  }

  boolean finish(int ticket) {
    if (ticket != generation || loading < 0) return false;
    loading = -1;
    return true;
  }

  boolean active(int ticket) {
    return loading >= 0 && ticket == generation;
  }

  void cancel() {
    generation++;
    loading = -1;
  }

  void clear() {
    cancel();
    Arrays.fill(addresses, null);
  }
}
