package tv.sportdeck;

import java.security.*;
import java.util.*;

/** Apply a reviewed contrast palette only to its original PNG. Never recolour a new design. */
final class CrestInk {
  private static final Map<String, CrestInk> INKS = new HashMap<>();

  static {
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/6175.png",
        new CrestInk(
            "d6c4aba2497448854e86c871f05c1ef30d7e0c126f0c7b5957e8547ccf24d0ed",
            0x231f20,
            0xe0dcdd,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/7830.png",
        new CrestInk(
            "c9d0e84b68a5ea956218625df7d001b69d951b2916163676a28bc61b1cba4ca7",
            0x213d79,
            0x8daff8,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/858.png",
        new CrestInk(
            "94955e0434adf1f936b59cd65cfafc54eee62bc1beb5b4b6c914e362425c458b",
            0x7a003c,
            0xff80b2,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/11551.png",
        new CrestInk(
            "a66974767b7dd652d19e1cbc3259ec641ecf3721ff3f3ca9649fba8b8e9218a6",
            0x282b63,
            0xa1a7f2,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/2719.png",
        new CrestInk(
            "37670347c1ea989aa60a2990b87ad367eedaacd781d3a4ec060b2f3f90cc56ee",
            0x1c449c,
            0x86afff,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/3132.png",
        new CrestInk(
            "72d0b0a397f71201957e01e46cba881fec5a0c930adad743ceebc9347830e61a",
            0x0a236c,
            0x8cb1ff,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/929.png",
        new CrestInk(
            "1dac9af31c678b9007ec289398a02c354f66776e3fe78827495057db55e45e98",
            0x0028f0,
            0x7099ff,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/6764.png",
        new CrestInk(
            "f9a08524f70c6b3f46dafca57f84fc7811560e346754d9368485621e5b8b3a62",
            0x231f20,
            0xf0eced,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/133.png",
        new CrestInk(
            "f938aab67187c8f154ad5da75cd41867bc92b5b4c0fbd9de0ac758df42d560a1",
            0x0b59a4,
            0x62adff,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/909.png",
        new CrestInk(
            "5ad3a672cb52e435e5b59783a38c6daf4ae484f850998f9c3e1c2fcf8fb24584",
            0x446ba4,
            0x77a9ed,
            0));
    INKS.put(
        "https://r2.thesportsdb.com/images/media/team/badge/aa42641684131255.png",
        new CrestInk(
            "1508f16d90d205a236c5db1b3ffa400a4353f51d82b9f4fcc3d8f99c942b40c8",
            0x841637,
            0xb13e5a,
            0));
    INKS.put(
        "https://a.espncdn.com/i/teamlogos/soccer/500/435.png",
        new CrestInk(
            "d644407d34986696dd3525f7c2bfec09bfb9a8104b88810a032993d52d7b18ab",
            0xed1c24,
            0xff4a50,
            0));
    INKS.put(
        "https://img.uefa.com/imgml/TP/teams/logos/700x700/51152.png",
        new CrestInk(
            "aa8c886b1388f824b294deef090f6e1d22921ab325472314e0308c7580ea2c97",
            0x404041,
            0xc9d0d8,
            0));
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
        || SeasonMarks.HORNETS.equals(url)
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
