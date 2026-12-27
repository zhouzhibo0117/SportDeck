package tv.sportdeck;

import java.util.Locale;

/** A modest lift for secondary text, bounded by the original column and baseline. */
final class ViewerType {
  static float size(Deck d, float size) {
    if (!d.browse.large || size < 20 || size > 42) return size;
    return size + Math.min(size < 27 ? 3 : 2, size * .125f);
  }

  static String initials(Match.Player who) {
    if (!who.number.trim().isEmpty()) return who.number;
    String[] words = who.en.trim().split("\\s+");
    if (words.length == 0 || words[0].isEmpty()) return "";
    StringBuilder value = new StringBuilder();
    value.appendCodePoint(words[0].codePointAt(0));
    if (words.length > 1) value.appendCodePoint(words[words.length - 1].codePointAt(0));
    return value.toString().toUpperCase(Locale.ROOT);
  }

  static Painter.Portrait player(
      Painter p, League league, Match.Player player, float x, float y, float size) {
    Painter.Portrait status =
        player == null ? Painter.Portrait.ABSENT : p.portrait(league, player, x, y, size);
    if (status == Painter.Portrait.READY) return status;
    String mark = player == null ? "" : initials(player);
    if (status == Painter.Portrait.ABSENT || mark.isEmpty()) {
      Icon.JERSEY.draw(p.s, x, y, size * .72f, p.muted);
      if (size >= 100 && player != null && !player.number.isEmpty())
        p.mid(player.number, x, y + size * .04f, size * .32f, size * .16f, p.ink);
    } else p.mid(mark, x, y, size * .72f, Math.max(20, size * .31f), p.ink);
    if (status == Painter.Portrait.FAILED || status == Painter.Portrait.LOADING) {
      float place = x + size * .32f, top = y - size * .32f, edge = Math.max(17, size * .25f);
      p.disc(place, top, edge * .64f, p.card);
      (status == Painter.Portrait.LOADING ? Icon.CLOCK : Icon.SYNC)
          .draw(p.s, place, top, edge, status == Painter.Portrait.LOADING ? p.blue : p.orange);
    }
    return status;
  }

  static Painter.Hint[] shortcuts(Painter p, Painter.Hint[] hints) {
    if (!p.d.desk.atOrigin()) return hints;
    Painter.Hint[] out = java.util.Arrays.copyOf(hints, hints.length + 1);
    out[hints.length] = new Painter.Hint(Icon.RETURN, p.t("菜单 · 原比赛", "Menu · Original game"));
    return out;
  }
}
