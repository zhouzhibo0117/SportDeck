package tv.sportdeck;

import static tv.sportdeck.League.*;

import org.json.JSONObject;

final class NbaPortraitScenarios {
  private int count;

  private void check(boolean valid, String message) {
    if (!valid) throw new AssertionError(message);
    count++;
  }

  int run(Catalog names) throws Exception {
    String iverson = NbaPortraits.BASE + "947.png";
    String allen = NbaPortraits.BASE + "951.png";
    JSONObject athlete =
        new JSONObject()
            .put("id", "366")
            .put("uid", "s:40~l:46~a:366")
            .put("displayName", "Allen Iverson")
            .put("displayDOB", "7/6/1975");
    Match.Player p = names.player(NBA, athlete, "", "", new String[0]);
    check(
        iverson.equals(p.photo) && p.alternate.equals(names.portrait(NBA, "366")),
        "start with audited photo when ESPN omits headshot");
    String supplied = names.portrait(NBA, "366");
    athlete.put("headshot", new JSONObject().put("href", supplied));
    p = names.player(NBA, athlete, "", "", new String[0]);
    check(p.photo.equals(supplied) && p.alternate.equals(iverson), "preserve feed priority");
    check(
        Web.allowed(iverson, true) && Web.portrait(iverson) && !Web.allowed(iverson, false),
        "exact CDN image only");
    check(Web.compactPortrait(iverson).equals(iverson), "native 260px");
    for (String url :
        new String[] {
          iverson + "?v=1",
          iverson + "#v",
          iverson.replace("https:", "http:"),
          iverson.replace("260x190", "1040x760"),
          iverson.replace("947.", "2072."),
          iverson.replace("947.", "9999999."),
          iverson.replace("nba.com", "nba.com.invalid")
        }) check(!Web.allowed(url, true), "reject unverified URL " + url);
    check(!names.badge(NBA, "1", iverson).equals(iverson), "portrait cannot stand in for crest");
    check(NbaPortraits.lookup(PREMIER, "366", "Allen Iverson", null).isEmpty(), "wrong sport");
    check(NbaPortraits.lookup(NBA, "9", "Allen Iverson", null).isEmpty(), "wrong player");
    check(NbaPortraits.lookup(NBA, "366", "A. Iverson", null).isEmpty(), "short name");
    check(NbaPortraits.lookup(NBA, "692", "Michael Redd", null).isEmpty(), "skip gray silhouette");
    check(NbaPortraits.lookup(NBA, "9", "Ray Allen", null).equals(allen), "Ray Allen");
    check(
        NbaPortraits.lookup(NBA, "136", "Vince Carter", null).endsWith("/1713.png"),
        "Vince Carter");
    check(
        NbaPortraits.lookup(NBA, "974", "Gilbert Arenas", null).endsWith("/2240.png"),
        "Gilbert Arenas");
    check(
        NbaPortraits.lookup(NBA, "1035", "Michael Jordan", null).endsWith("/893.png"),
        "Michael Jordan");
    check(NbaPortraits.checked(NBA, p, null, iverson).equals(iverson), "restored portrait");
    check(NbaPortraits.checked(NBA, p, null, allen).isEmpty(), "restored cross-player portrait");
    check(
        NbaPortraits.checked(PREMIER, p, null, iverson).isEmpty(), "restored cross-sport portrait");
    athlete.put("displayDOB", "6/7/1975");
    check(
        names.player(NBA, athlete, "", "", new String[0]).alternate.isEmpty(),
        "conflicting birthday");
    Profile conflict =
        Profile.parse(
            new JSONObject().put("athlete", athlete).toString().getBytes("UTF-8"), "366", names);
    check(NbaPortraits.checked(NBA, p, conflict, iverson).isEmpty(), "cached profile conflict");
    athlete.remove("displayDOB");
    athlete.put("uid", "s:600~l:2~a:366").put("headshot", new JSONObject().put("href", allen));
    p = names.player(NBA, athlete, "", "", new String[0]);
    check(
        !NbaPortraits.allowed(p.photo) && !NbaPortraits.allowed(p.alternate), "foreign UID or URL");
    try {
      NbaPortraits.verify(iverson, new byte[] {1, 2, 3});
      throw new AssertionError("changed portrait accepted");
    } catch (Web.MissingImage expected) {
      count++;
    }
    return count;
  }
}
