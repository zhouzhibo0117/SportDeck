package tv.sportdeck;

import java.util.*;
import java.util.zip.CRC32;
import org.json.JSONObject;

/**
 * Retired players with audited ESPN and NBA IDs. The league CDN serves HTTP 200 for silhouettes.
 */
final class NbaPortraits {
  static final String BASE = "https://cdn.nba.com/headshots/nba/latest/260x190/";
  private static final Map<String, NbaPortraits> players = new HashMap<>();
  private static final Map<String, NbaPortraits> photos = new HashMap<>();
  private final String url, name, birth;
  private final int crc;

  private NbaPortraits(int nba, String name, String birth, int crc) {
    this.url = BASE + nba + ".png";
    this.name = name;
    this.birth = birth;
    this.crc = crc;
  }

  private static void add(String espn, int nba, String name, String birth, int crc) {
    NbaPortraits p = new NbaPortraits(nba, name, birth, crc);
    players.put(espn, p);
    photos.put(p.url, p);
  }

  static String lookup(League l, String id, String name, JSONObject a) {
    NbaPortraits p = l == League.NBA ? players.get(id) : null;
    if (p == null || !p.name.equalsIgnoreCase(name)) return "";
    if (a != null) {
      String uid = a.optString("uid"), birthday = a.optString("displayDOB");
      if (!uid.isEmpty() && !uid.equals("s:40~l:46~a:" + id)) return "";
      if (!birthday.isEmpty() && !p.birth.equals(Profile.isoDate(birthday))) return "";
      String iso = a.optString("dateOfBirth");
      if (!iso.isEmpty() && !iso.equals(p.birth) && !iso.startsWith(p.birth + "T")) return "";
    }
    return p.url;
  }

  // Restored favorites and cached profiles can bypass Catalog.player.
  static String checked(League l, Match.Player player, Profile profile, String url) {
    if (!url.startsWith(BASE)) return url;
    NbaPortraits p = photos.get(url);
    if (p == null || !url.equals(lookup(l, player.id, player.en, null))) return "";
    if (profile != null
        && (!p.name.equalsIgnoreCase(profile.name)
            || !profile.birthday.isEmpty() && !p.birth.equals(profile.birthday))) return "";
    return url;
  }

  static boolean allowed(String url) {
    return photos.containsKey(url);
  }

  // Reject replacements until reviewed. CRC only detects changes to the PNG received over HTTPS.
  static void verify(String url, byte[] bytes) throws Web.MissingImage {
    CRC32 sum = new CRC32();
    sum.update(bytes);
    NbaPortraits p = photos.get(url);
    if (p == null || p.crc != (int) sum.getValue()) throw new Web.MissingImage();
  }

  static {
    // ESPN id, NBA id, full name, birth date, checksum of the reviewed 260x190 PNG.
    add("3", 949, "Shareef Abdur-Rahim", "1976-12-11", 0x3e0a3687);
    add("9", 951, "Ray Allen", "1975-07-20", 0xf29d43f7);
    add("37", 787, "Charles Barkley", "1963-02-20", 0xc5def696);
    add("61", 1710, "Mike Bibby", "1978-05-13", 0xc0003068);
    add("68", 302, "Mookie Blaylock", "1967-03-20", 0x205207c9);
    add("91", 1882, "Elton Brand", "1979-03-11", 0xea02a44e);
    add("110", 977, "Kobe Bryant", "1978-08-23", 0x5a51e00d);
    add("125", 948, "Marcus Camby", "1974-03-22", 0x1c4f4fbc);
    add("136", 1713, "Vince Carter", "1977-01-26", 0x023cd8e0);
    add("147", 57, "Doug Christie", "1970-05-09", 0x28e6faf6);
    add("215", 1495, "Tim Duncan", "1976-04-25", 0xc922eed5);
    add("261", 708, "Kevin Garnett", "1976-05-19", 0x028263ba);
    add("336", 255, "Grant Hill", "1972-10-05", 0x50a57da2);
    add("366", 947, "Allen Iverson", "1975-06-07", 0x449a90d2);
    add("391", 134, "Kevin Johnson", "1966-03-04", 0x1b6022cc);
    add("440", 1510, "Brevin Knight", "1975-11-08", 0x3b6e9fc9);
    add("501", 252, "Karl Malone", "1963-07-24", 0xda1ef6d4);
    add("532", 1503, "Tracy McGrady", "1979-05-24", 0x7fe492d7);
    add("552", 397, "Reggie Miller", "1965-08-24", 0x8c9cd3e3);
    add("582", 904, "Chris Mullin", "1963-07-30", 0xa210467d);
    add("588", 87, "Dikembe Mutombo", "1966-06-25", 0x125a2780);
    add("592", 959, "Steve Nash", "1974-02-07", 0xf4f759b5);
    add("609", 1717, "Dirk Nowitzki", "1978-06-19", 0x8abc3167);
    add("614", 406, "Shaquille O'Neal", "1972-03-06", 0x54bc014e);
    add("619", 165, "Hakeem Olajuwon", "1963-01-21", 0xc7a1e7f4);
    add("640", 56, "Gary Payton", "1968-07-23", 0x675c5fec);
    add("662", 1718, "Paul Pierce", "1977-10-13", 0xc94d4445);
    add("663", 937, "Scottie Pippen", "1965-09-25", 0x4957b7ae);
    add("687", 689, "Theo Ratliff", "1973-04-17", 0xc987d731);
    add("704", 782, "Mitch Richmond", "1965-06-30", 0x00ff7ac9);
    add("715", 764, "David Robinson", "1965-08-06", 0x2af933f6);
    add("726", 23, "Dennis Rodman", "1961-05-13", 0x6313169f);
    add("812", 304, "John Stockton", "1962-03-26", 0xc03f14c3);
    add("881", 952, "Antoine Walker", "1976-08-12", 0x9911cd3a);
    add("897", 185, "Chris Webber", "1973-03-01", 0x9c36af06);
    add("974", 2240, "Gilbert Arenas", "1982-01-06", 0xcdee8ba3);
    add("990", 2201, "Eddy Curry", "1982-12-05", 0xe3286711);
    add("1007", 2207, "Joe Johnson", "1981-06-29", 0x823e9794);
    add("1015", 2225, "Tony Parker", "1982-05-17", 0x8cf3d712);
    add("1017", 2216, "Zach Randolph", "1981-07-16", 0xcf114ba5);
    add("1035", 893, "Michael Jordan", "1963-02-17", 0x22c2af75);
    add("1727", 2405, "Amar'e Stoudemire", "1982-11-16", 0xd77cc9cf);
    add("1975", 2546, "Carmelo Anthony", "1984-05-29", 0x50d550e3);
    add("1977", 2547, "Chris Bosh", "1984-03-24", 0x76eb2ef7);
    add("1987", 2548, "Dwyane Wade", "1982-01-17", 0xdc955dac);
    add("2166", 2571, "Leandro Barbosa", "1982-11-28", 0x768fa726);
    add("2334", 77142, "Magic Johnson", "1959-08-14", 0xee883f7d);
    add("2381", 2732, "Ben Gordon", "1983-04-04", 0xa14c126c);
    add("2384", 2730, "Dwight Howard", "1985-12-08", 0xf6ce095e);
    add("2394", 2755, "Kevin Martin", "1983-02-01", 0x1dc8913a);
    add("2411", 2746, "Josh Smith", "1985-12-05", 0x015aa851);
    add("2429", 2736, "Luol Deng", "1985-04-16", 0x1cfb4f87);
    add("3532", 1122, "Dominique Wilkins", "1960-01-12", 0x233dd699);
  }
}
