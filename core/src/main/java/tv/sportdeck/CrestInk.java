package tv.sportdeck;

import java.security.*;
import java.util.*;

/** Apply a reviewed contrast palette only to its original PNG. Never recolour a new design. */
final class CrestInk {
  private static final Map<String, CrestInk> INKS = new HashMap<>();

  static {
    INKS.put(
        "https://kassiesa.net/uefa/clubs/images/Olimpi-Rustavi.png",
        new CrestInk(
            "5629333a24ad0d6f9dff3879dfe2f532cb94776bf4ead6cea42755528b17dc68",
            0x1b2b7f,
            0x84a8ff,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/177.png",
        new CrestInk(
            "fc06a53af406740de1ba0103dfb5b90cba705a0feb281367211b959656c9082b",
            0x731013,
            0xff8790,
            0));
    INKS.put(
        "https://img.uefa.com/imgml/TP/teams/logos/700x700/52349.png",
        new CrestInk(
            "2d830433f0ce90db988080a3350133a685b603ab529ca90b3f7648292f8aaebf",
            0x003a62,
            0x7dceff,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/2573.png",
        new CrestInk(
            "c18b949ebfe15fbdbba5b13ba9feb0119f92cc7efbbb16f072283bc8c484cc76",
            0x00004b,
            0x9baeff,
            0));
    INKS.put(
        "https://kassiesa.net/uefa/clubs/images/Petrzalka-Bratislava%402.-old-logo.png",
        new CrestInk(
            "c9f2ab6cc1a0238fd79d6b27247bfc8cfe0e3d9325f5af8ae290b987fcd1702e",
            0x272425,
            0xd0d9e2,
            37));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/3243.png",
        new CrestInk(
            "49d3506b05792934f16681abb6a7aacb152d8056d10fb2114f0f4e8cbe279c32",
            0xeb0000,
            0xff696d,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/334.png",
        new CrestInk(
            "be48c68dbb1873af82f2523cae6bf0982179f3554706d0b3e40a42b4b001f67f",
            0x2452a7,
            0x91bcff,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/358.png",
        new CrestInk(
            "7367263148cc4e8ce4a40e9097cddfbbb7fa22031084443fed86f941ef80585d",
            0x003876,
            0x75b7ff,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/391.png",
        new CrestInk(
            "cbedaa4f2fccf52919ac813951fa693ef6cadfa5a7f93131692dcf8f64dd1cda",
            0x083a81,
            0x89bdff,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/394.png",
        new CrestInk(
            "6d5ad6705de480b664a4e1f09479eb06fe4517fec8b34cea917ea283f0744a43",
            0x0a183c,
            0x96c5fc,
            0));
  }

  final String hash;
  private final int from, to;
  private final float radius;

  private CrestInk(String digest, int from, int to, int radius) {
    this.hash = digest;
    this.from = from;
    this.to = to;
    this.radius = radius / 100f;
  }

  static boolean adjust(String url) {
    return find(url) != null
        || HistoricalTeams.allowed(url)
        || SeasonMarks.allowed(url) && !SeasonMarks.vector(url)
        || ClubMarks.digest(url) != null;
  }

  static CrestInk find(String url) {
    return INKS.get(url);
  }

  boolean matches(byte[] bytes) {
    try {
      return hash.equals(RuleFile.hex(MessageDigest.getInstance("SHA-256").digest(bytes)));
    } catch (NoSuchAlgorithmException unavailable) {
      return false;
    }
  }

  void apply(int[] pixels, int w, int h) {
    for (int i = 0; i < pixels.length; i++) {
      int pixel = pixels[i];
      if ((pixel >>> 24) == 0) continue;
      if (radius > 0 && Math.hypot((i % w) / (double) w - .5, (i / w) / (double) h - .5) < radius)
        continue;
      int delta = 0;
      for (int shift = 0; shift <= 16; shift += 8)
        delta = Math.max(delta, Math.abs(((pixel >> shift) & 255) - ((from >> shift) & 255)));
      if (delta >= 84) continue;
      int adjusted = pixel & 0xff000000;
      for (int shift = 0; shift <= 16; shift += 8)
        adjusted |=
            ((((pixel >> shift) & 255) * delta + ((to >> shift) & 255) * (84 - delta) + 42) / 84)
                << shift;
      pixels[i] = adjusted;
    }
  }
}
