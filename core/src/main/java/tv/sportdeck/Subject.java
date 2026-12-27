package tv.sportdeck;

import java.text.Normalizer;
import java.util.*;
import java.util.regex.Pattern;
import org.json.*;

/** A provider ID is namespaced by sport and entity type. Transfers don't change the player key. */
final class Subject {
  private static final Pattern ID = Pattern.compile("[0-9]{1,16}");
  private static final Pattern SEPARATORS = Pattern.compile("[\\p{M}\\s.\\-'’]");
  final League league;
  final Match.Team team;
  final Match.Player player;
  final String key;

  Subject(League l, Match.Team t, Match.Player p) {
    league = l;
    team = t;
    player = p;
    key =
        p != null ? l.sport() + "/p/" + p.id : t != null ? l.sport() + "/t/" + t.id : "l/" + l.key;
  }

  boolean valid() {
    return player != null
        ? ID.matcher(player.id).matches()
        : team == null || ID.matcher(team.id).matches();
  }

  String name(boolean en) {
    return player != null ? player.en : team != null ? team.name(en) : league.label(en);
  }

  String meta(boolean en) {
    if (team == null && player == null) {
      if (league.basketball()) return en ? "Basketball" : "篮球";
      if (league == League.EURO_QUAL || league == League.WORLD_QUAL)
        return en ? "Football   ·   Qualifying" : "足球   ·   预选赛";
      return en ? "Football" : "足球";
    }
    return league.label(en) + (player != null && team != null ? "   ·   " + team.name(en) : "");
  }

  static String fold(String value) {
    return SEPARATORS
        .matcher(Normalizer.normalize(value.toLowerCase(Locale.ROOT), Normalizer.Form.NFD))
        .replaceAll("")
        .replace('ø', 'o')
        .replace('ł', 'l');
  }

  static Match.Team team(String id, String en, String zh, String abbr, String logo) {
    return new Match.Team(
        id,
        en,
        zh,
        en,
        abbr,
        logo,
        "",
        0xff465365,
        -1,
        -1,
        Collections.emptyList(),
        Collections.emptyMap());
  }

  JSONArray encode() {
    return new JSONArray()
        .put(league.key)
        .put(team == null ? "" : team.id)
        .put(team == null ? "" : team.en)
        .put(team == null ? "" : team.zh)
        .put(team == null ? "" : team.abbr)
        .put(team == null ? "" : team.logo)
        .put(player == null ? "" : player.id)
        .put(player == null ? "" : player.en)
        .put(player == null ? "" : player.photo)
        .put(player == null ? "" : player.alternate);
  }

  static Subject decode(JSONArray a) {
    return decode(a, null);
  }

  static Subject decode(JSONArray a, Catalog names) {
    if (a == null || a.length() != 10) return null;
    League l = League.of(a.optString(0));
    if (l == null) return null;
    Match.Team t =
        a.optString(2).isEmpty()
            ? null
            : team(
                a.optString(1),
                Catalog.full(l, a.optString(1), a.optString(2)),
                names == null
                    ? a.optString(3)
                    : names.get(l.sport() + "." + a.optString(1), 1, a.optString(3)),
                names == null || l.basketball() || ClubMarks.mapped(a.optString(5))
                    ? a.optString(4)
                    : names.code(l, a.optString(1), a.optString(4)),
                names == null ? a.optString(5) : names.badge(l, a.optString(1), a.optString(5)));
    if (l.basketball()) t = HistoricalTeams.restore(t);
    else if (!l.nationalTeams()) t = FootballCrests.restore(t, a.optString(5).isEmpty());
    Match.Player p =
        a.optString(6).isEmpty()
            ? null
            : new Match.Player(
                a.optString(6),
                a.optString(7),
                a.optString(7),
                "",
                "",
                a.optString(8),
                a.optString(9),
                new String[0]);
    if (p != null && names != null) p = names.normalizePlayer(l, p);
    Subject s = new Subject(l, t, p);
    return s.valid() ? s : null;
  }
}
