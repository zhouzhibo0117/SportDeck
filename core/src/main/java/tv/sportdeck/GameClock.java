package tv.sportdeck;

import java.util.regex.*;

/** NBA game time in milliseconds, excluding stoppages. */
final class GameClock {
  private static final Pattern CLOCK =
      Pattern.compile("(?:(\\d{1,2}):)?(\\d{1,2})(?:\\.(\\d{1,3}))?");

  private GameClock() {}

  static int end(int period) {
    return Math.min(4, period) * 720000 + Math.max(0, period - 4) * 300000;
  }

  static int remaining(String text, int period) {
    if (period < 1 || period > 64 || text == null) return -1;
    Matcher clock = CLOCK.matcher(text.trim());
    if (!clock.matches()) return -1;
    int min = clock.group(1) == null ? 0 : Integer.parseInt(clock.group(1)),
        sec = Integer.parseInt(clock.group(2));
    if (sec >= 60) return -1;
    int t = (min * 60 + sec) * 1000;
    if (clock.group(3) != null) t += Integer.parseInt((clock.group(3) + "000").substring(0, 3));
    return t > (period > 4 ? 300000 : 720000) ? -1 : t;
  }

  static int minute(String label) {
    int n = 0;
    for (int i = 0; i < label.length(); i++) {
      char c = label.charAt(i);
      if (c < '0' || c > '9') return i == 0 ? -1 : n;
      if (n > 180) return -1;
      n = n * 10 + c - '0';
    }
    return label.isEmpty() ? -1 : n;
  }

  static boolean close(Match m) {
    if (!m.live() || !m.scored() || m.phase.contains("HALF") || m.phase.contains("END_PERIOD"))
      return false;
    if (m.nba()) {
      int left = remaining(m.clock, m.period);
      return m.period >= 4
          && left >= 0
          && left <= 300000
          && Math.abs(m.home.score - m.away.score) <= 5;
    }
    return m.phase.contains("PENALT")
        || m.period == 5
        || (m.period >= 2 && minute(m.clock) >= 80 && Math.abs(m.home.score - m.away.score) <= 1);
  }

  static boolean late(Match m) {
    if (!close(m) || m.phase.contains("END") || m.phase.contains("BREAK")) return false;
    return m.nba()
        ? remaining(m.clock, m.period) <= 120000
        : m.period != 5 && m.clock.contains("+") && minute(m.clock) >= 90;
  }
}
