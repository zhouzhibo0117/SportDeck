package tv.sportdeck;

import java.util.*;

/** ESPN roles in pitch order, facing right. A roster can be re-ordered by substitutions. */
final class Formation {
  private Formation() {}

  /** Use actual positions on each pitch. A list still uses its existing two-column order. */
  static boolean move(Deck deck, Match.Detail data, Deck.Key key) {
    int side = deck.playerSide;
    int[][] pitch = positions(data.sides[side]);
    if (pitch == null || key == Deck.Key.OK) return false;
    int dx = key == Deck.Key.LEFT ? -1 : key == Deck.Key.RIGHT ? 1 : 0;
    int dy = key == Deck.Key.UP ? -1 : key == Deck.Key.DOWN ? 1 : 0;
    for (int col = 0; col < pitch.length; col++)
      for (int row = 0; row < pitch[col].length; row++) {
        if (pitch[col][row] != deck.pick) continue;
        int dest = col + dx;
        float fraction = (row + .5f) / pitch[col].length;
        if (dest < 0 || dest >= pitch.length) {
          if (side + dx < 0 || side + dx > 1 || data.sides[side + dx].starters.isEmpty())
            return true;
          deck.playerSide = side + dx;
          pitch = positions(data.sides[side + dx]);
          if (pitch == null) {
            deck.extra = 1;
            deck.pick = 0;
            return true;
          }
          dest = dx < 0 ? pitch.length - 1 : 0;
        }
        int[] line = pitch[dest];
        deck.pick = line[Deck.clamp((int) (fraction * line.length) + dy, line.length)];
        return true;
      }
    return false;
  }

  private static String formation(String name) {
    switch (name.trim().replace('–', '-').replace('−', '-').replace(" ", "")) {
      case "4-1-4-1":
        return "G|LB CD-L CD-R RB|DM|LM CM-L CM-R RM|F";
      case "4-1-3-2":
        return "G|LB CD-L CD-R RB|SW|LM CM RM|CF-L CF-R";
      case "4-3-2-1":
        return "G|LB CD-L CD-R RB|CM-L CM CM-R|CF-L CF-R|F";
      case "4-4-1-1":
        return "G|LB CD-L CD-R RB|LM CM-L CM-R RM|RCF|F";
      case "5-4-1":
        return "G|LB CD-L CD CD-R RB|LM CM-L CM-R RM|F";
      case "4-5-1":
        return "G|LB CD-L CD-R RB|LM CM-L AM CM-R RM|F";
      case "3-4-3":
        return "G|CD-L CD CD-R|LM CM-L CM-R RM|CF-L F CF-R";
      case "4-2-3-1":
        return "G|LB CD-L CD-R RB|LM RM|AM-L AM AM-R|F";
      case "4-3-3":
        return "G|LB CD-L CD-R RB|LM CM RM|LF F RF";
      case "4-4-2":
        return "G|LB CD-L CD-R RB|LM CM-L CM-R RM|CF-L CF-R";
      case "5-3-2":
        return "G|LB CD-L CD CD-R RB|CM-L CM CM-R|CF-L CF-R";
      case "3-5-2":
        return "G|CD-L CD CD-R|LM CM-L AM CM-R RM|CF-L CF-R";
      case "3-1-4-2":
        return "G|CD-L CD CD-R|SW|LM CM-L CM-R RM|CF-L CF-R";
      case "3-5-1-1":
        return "G|CD-L CD CD-R|LM CM-L AM CM-R RM|RCF|F";
      case "3-4-2-1":
        return "G|CD-L CD CD-R|LM CM-L CM-R RM|CF-L CF-R|F";
      default:
        return null;
    }
  }

  /** Build on the parsing thread. Validate the exact order before reusing role indices. */
  static final class Layout {
    final List<Match.Player> starters;
    final String shape;
    final int[][] positions;

    Layout(Match.Side side) {
      starters = new ArrayList<>(side.starters);
      shape = side.formation;
      positions = resolve(side);
    }
  }

  static int[][] positions(Match.Side side) {
    Layout saved = side.lineup;
    return saved != null
            && saved.shape.equals(side.formation)
            && saved.starters.equals(side.starters)
        ? saved.positions
        : resolve(side);
  }

  /** Return null if there is no unambiguous mapping. The UI then shows the actual roster. */
  private static int[][] resolve(Match.Side side) {
    String spec = formation(side.formation);
    if (spec == null || side.starters.size() != 11) return null;
    // Resolve by the match's unique tactical roles, never by feed order or shirt number.
    Set<String> players = new HashSet<>();
    Map<String, Integer> byRole = new HashMap<>();
    for (int i = 0; i < side.starters.size(); i++) {
      Match.Player player = side.starters.get(i);
      if (!player.id.isEmpty() && !players.add(player.id)) return null;
      String role = player.position.trim().toUpperCase(Locale.US);
      if ("GK".equals(role)) role = "G";
      if (byRole.put(role, i) != null) return null;
    }
    String[] lines = spec.split("[|]");
    int[][] result = new int[lines.length][];
    for (int i = 0; i < lines.length; i++) {
      String[] roles = lines[i].split(" ");
      result[i] = new int[roles.length];
      for (int j = 0; j < roles.length; j++) {
        Integer index = byRole.remove(roles[j]);
        if (index == null) return null;
        result[i][j] = index;
      }
    }
    return byRole.isEmpty() ? result : null;
  }

  static String role(Match.Player p, boolean en) {
    return (p.number.isEmpty() ? "" : "#" + p.number + "   ") + role(p.position, en);
  }

  static String role(String name, boolean en) {
    if (!en)
      switch (name) {
        case "G":
        case "GK":
          name = "门将";
          break;
        case "RB":
          name = "右后卫";
          break;
        case "LB":
          name = "左后卫";
          break;
        case "D":
          name = "后卫";
          break;
        case "CB":
        case "CD":
          name = "中后卫";
          break;
        case "M":
          name = "中场";
          break;
        case "F":
          name = "前锋";
          break;
        case "DM":
          name = "后腰";
          break;
        case "CM-L":
          name = "左中前卫";
          break;
        case "CM-R":
          name = "右中前卫";
          break;
        case "CD-L":
          name = "左中卫";
          break;
        case "CD-R":
          name = "右中卫";
          break;
        case "CF-L":
        case "LF":
          name = "左前锋";
          break;
        case "CF-R":
        case "RF":
          name = "右前锋";
          break;
        case "AM-L":
          name = "左前腰";
          break;
        case "AM-R":
          name = "右前腰";
          break;
        case "RCF":
          name = "影锋";
          break;
        case "SW":
          name = "清道夫";
          break;
        case "CM":
          name = "中前卫";
          break;
        case "LM":
          name = "左前卫";
          break;
        case "RM":
          name = "右前卫";
          break;
        case "AM":
          name = "前腰";
          break;
        case "CF":
          name = "中锋";
          break;
        default:
          break;
      }
    return name;
  }
}
