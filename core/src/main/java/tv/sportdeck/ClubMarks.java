package tv.sportdeck;

import java.util.*;
import java.util.regex.*;

/** Only the reviewed football club, period and bytes may replace provider art. */
final class ClubMarks {
  private static final String ESPN = "https://a.espncdn.com/i/teamlogos/soccer/";
  private static final Pattern LOGO = Pattern.compile("500(-dark)?/(\\d{1,16})[.]png");
  private static final Map<String, String> years = new HashMap<>();
  private static final Map<String, String> drawings = new HashMap<>();
  private static final Map<String, String> digests = new HashMap<>();
  private static final Set<String> current = new HashSet<>();
  private static final Map<String, String> replacements = new HashMap<>();
  private static final Set<String> archived = new HashSet<>();

  static boolean championsOnly(String url) {
    return archived.contains(url);
  }

  private ClubMarks() {}

  // UEFA's 2026/27 entries use new designs. The ESPN snapshots still show the previous badges.
  static int replacementSince(String id) {
    return "7922".equals(id) || "20025".equals(id) ? 2027 : 0;
  }

  static String season(String id, int year) {
    int since = replacementSince(id);
    if (since != 0 && year > 0)
      return year < since ? ESPN + "500/" + id + ".png" : current(id);
    return years.get(id + "/" + year);
  }

  static String current(String id) {
    String replacement = replacements.get(id);
    if (replacement != null) return replacement;
    return current.contains(id) ? ESPN + "500/" + id + ".png" : "";
  }

  // Only distinct, checked provider variants. Keep dated and alternate artwork untouched.
  private static final Set<String> DARK =
      new HashSet<>(
          Arrays.asList(
              "111", "364", "367", "84", "119", "138", "318", "352", "372", "380", "2734", "2737",
              "3952", "21812", "393", "7135"));

  static String forDark(String id, String url) {
    if (("28".equals(id) && url.equals("https://a.espncdn.com/i/teamlogos/nba/500/tor.png"))
        || ("26".equals(id) && url.equals("https://a.espncdn.com/i/teamlogos/nba/500/utah.png"))
        || ("20".equals(id) && url.equals("https://a.espncdn.com/i/teamlogos/nba/500/phi.png")))
      return url.replace("/500/", "/500-dark/");
    return DARK.contains(id) && url.equals(ESPN + "500/" + id + ".png")
        ? ESPN + "500-dark/" + id + ".png"
        : url;
  }

  static String preferred(String id, String supplied) {
    String replacement = replacements.get(id);
    if (replacement != null && (ESPN + "500/" + id + ".png").equals(supplied)) return replacement;
    return supplied;
  }

  static boolean mapped(String url) {
    return drawings.containsKey(url);
  }

  static boolean matches(String url, String id) {
    String name = drawings.get(url);
    return name != null && (name.equals("club_" + id) || name.startsWith("club_" + id + "_"));
  }

  static String digest(String url) {
    return digests.get(url);
  }

  // Only named, compiled Android resources. URLs cannot supply arbitrary resource names.
  static String resource(String url) {
    String name = drawings.get(url);
    if (name != null) return name;
    if (url == null || !url.startsWith(ESPN)) return null;
    Matcher m = LOGO.matcher(url).region(ESPN.length(), url.length());
    return m.matches() && current.contains(m.group(2))
        ? "club_" + m.group(2) + (m.group(1) == null ? "" : "_dark")
        : null;
  }

  // ESPN id, first and last competition year, reviewed PNG and digest.
  private static final String[] ART = {
    "182,1998,2019,https://assets.logocdn.com/images/sports/mls/1998/chicago-fire-soccer-club@3x.png,80337694b90d594ea88928233801fe1578a09107a5c4f9fb21d1546787efee94",
    "182,2020,2021,https://assets.logocdn.com/images/sports/mls/2020/chicago-fire-football-club@3x.png,d1a00a89df48c709a6441e8393c73bb93790453ffcad1b9a46a95510f811da7b",
    "183,1996,2014,https://assets.logocdn.com/images/sports/mls/1996/columbus-crew-soccer-club@3x.png,e74c8e8f17516d8c3f8e3b98cc09af57b6f68b64c891bc29aab43c3b022cdb15",
    "183,2015,2020,https://assets.logocdn.com/images/sports/mls/2015/columbus-crew-soccer-club@3x.png,2a2082f4cc4b5921a11d719406464096ee749a301be2044862fd9ecb2bfe7a4d",
    "184,1996,1999,https://assets.logocdn.com/images/sports/mls/1996/colorado-rapids@3x.png,7febaf28796b7df8331939bf22b28d86e3b4a01f13ae2d99cb1fd3c75288a76e",
    "184,2000,2006,https://assets.logocdn.com/images/sports/mls/2000/colorado-rapids@3x.png,6fb37684f07137a438173251056ea153ad24aec6fef67b63df9b842c903c4d59",
    "187,1996,2002,https://assets.logocdn.com/images/sports/mls/1996/la-galaxy@3x.png,cb9bfddc5cb321971d7bb6cc2b93e34cee321f2db72c9b78dbc0ac290eb99304",
    "187,2003,2006,https://assets.logocdn.com/images/sports/mls/2003/la-galaxy@3x.png,0d713bd0f8ac06ebdc2e4599c364501ce9b15de3fe370257d2fd118d1c5eaf80",
    "189,1996,2021,https://assets.logocdn.com/images/sports/mls/1996/new-england-revolution@3x.png,052f7f24944ce53aef4593d4930ad175caa3aaf4a8a765de18dde857f4172ffc",
    "190,1996,1997,https://assets.logocdn.com/images/sports/mls/1996/new-york-new-jersey-metrostars@3x.png,22baee9d087cdf5e0213bee0aa9b6f949a461066f3957a6720e69a3f5d109b5f",
    "190,1998,2005,https://assets.logocdn.com/images/sports/mls/1998/metrostars@3x.png,f10e23aaff596b2a5899cf6af667f9b13088c7f13ec8749d95fb1104c907aab7",
    "190,2006,2007,https://assets.logocdn.com/images/sports/mls/2006/new-york-red-bulls@3x.png,e5ed4bbe31bfe3cd3271abdb1ca66394b41ac13e56cff596973c3b36e0b8e212",
    "191,1996,1999,https://assets.logocdn.com/images/sports/mls/1996/san-jose-clash@3x.png,fc8d1ea2d693809ed1a7d8d13d3940939a86a087a4c459601db6461178a4ad33",
    "191,2000,2007,https://assets.logocdn.com/images/sports/mls/2000/san-jose-earthquakes@3x.png,4ae5b6962acdf89ded1700acf004ec0ae13d0f40f9954f6d225ad81718ba6331",
    "191,2008,2013,https://assets.logocdn.com/images/sports/mls/2008/san-jose-earthquakes@3x.png,41c1faabc1c039ca3bb0f3c29c77d33c33830d709006115bd62e80dc6b1875d8",
    "193,1996,1997,https://assets.logocdn.com/images/sports/mls/1996/dc-united@3x.png,ed3853e15b2ef0887600f494636290308f8bf5b4ec936fc4386947208605ea1d",
    "193,1998,2015,https://assets.logocdn.com/images/sports/mls/1998/dc-united@3x.png,867a7879d799aaecda1e2cb92c5404d112bfe339829880c9e20ace8c47bf7019",
    "4771,2005,2009,https://assets.logocdn.com/images/sports/mls/2005/real-salt-lake@3x.png,b77116184f882630553a9eff179c371e093e21321d97ae42e0eba48a717f9738",
    "6077,2006,2020,https://assets.logocdn.com/images/sports/mls/2006/houston-dynamo@3x.png,8f77279980af51f06e247f251ec5f62425761dc2b9325972352cb1afc2ceaf4c",
    "9723,2011,2014,https://assets.logocdn.com/images/sports/mls/2011/portland-timbers@3x.png,bcc8df737d79f0a70b6d65751cc367beed1e23668ae1f2ea1bbf1dd0700b2269",
    "9723,2015,2016,https://assets.logocdn.com/images/sports/mls/2015/portland-timbers@3x.png,053fbe44518576365e394c00e4db333c3404c2d264f758a924d2e750fde80321",
    "9723,2017,2018,https://assets.logocdn.com/images/sports/mls/2017/portland-timbers@3x.png,053fbe44518576365e394c00e4db333c3404c2d264f758a924d2e750fde80321",
    "9726,2009,2023,https://assets.logocdn.com/images/sports/mls/2009/seattle-sounders-fc@3x.png,8d030613ba97d20e9cf2f004a136510c30172e3993d5333a7fa4dd8c0d7337a4",
    "10739,2010,2017,https://assets.logocdn.com/images/sports/mls/2010/philadelphia-union@3x.png,5a9e6ce1a25c424d931c3b0558edbde69608ef352b1584c07a48c343a69c15f6",
    "382,1982,1997,https://i.logos-download.com/5467/32029-s640-08595670d04cf88b29dc7810802b6aee.png/Manchester_City_FC_Logo_1981-s640.png,4417c5764bbadd675cb8a9bec61473a20ff2123375621892f299b7d76de9766d",
    "382,1998,2016,https://i.logos-download.com/5467/32028-s640-b620ea3c4b4888e5cae54f17df6ce6bd.png/Manchester_City_FC_Logo_1997-s640.png,b41713447f2a90c41e4519965922cee1123ae99ccdcf6b346022ec016b9075ef",
    "110,2000,2007,https://i.logos-download.com/6175/32115-s640-0fa92c014352803163f17aad58e75d19.png/Inter_Milan_Logo_1999-s640.png,a71b762401b056f819c6447b5e4c8db312e3620c8b13ad4db3a0daf3ad87f603",
    "110,2008,2014,https://i.logos-download.com/6175/32114-s640-eb903de3a7301df1e301cd309973c03b.png/Inter_Milan_Logo_2007-s640.png,e970a9a126fd55b15ff68344470e3e6f0bdf416de01cfbe2d4605ac95321f016",
    "110,2015,2021,https://i.logos-download.com/6175/32113-s640-3560eee2f548d8f334163c8a6573ae11.png/Inter_Milan_Logo_2014-s640.png,fd5c400f3ae616046bf108d6867c259c668f49c189989eff357dc44d43672a16",
    "111,1990,2004,https://i.logos-download.com/6171/32122-s640-3154be065aa3ab2554809f6c333fa237.png/Juventus_FC_Logo_1989-s640.png,e7c4999afe92aad8a65fa6e7f9507858442da35f24e8a5cfdd4e6fb7590f1304",
    "111,2005,2017,https://i.logos-download.com/6171/32121-s640-0c026fc869542a1a399b875a9d425151.png/Juventus_FC_Logo_2004-s640.png,3d7c3d146aa56828fba2fa8b8431edb16225d2053ba6cf199a11496124618c06",
    "111,2018,2020,https://i.logos-download.com/6171/32120-s640-1934c8bc4dc069fb6671844a90208bda.png/Juventus_FC_Logo_2017-s640.png,30162c04c63d68cf3a53ab4e2e4322532511d76e2018d55fbec1c35e96e95a17",
    "363,1987,1995,https://i.logos-download.com/5491/32065-s640-b6cf8cf054e56776f66878161c7696cf.png/Chelsea_FC_Logo_1986-s640.png,da2d1c1e2485abc0803505bcf978016ecb48a2c447fac8eeea14856a76a4e419",
    "363,1996,1997,https://i.logos-download.com/5491/32064-s640-3af6af1e6e2e43120bc773845278e1ec.png/Chelsea_FC_Logo_1995-s640.png,e29186e892dd1a66d86720ce8303992d169821b28ede73cf622294407561e994",
    "363,1998,1999,https://i.logos-download.com/5491/32063-s640-bd65e4f6c84246a180c01688c0892847.png/Chelsea_FC_Logo_1997-s640.png,6318cdbc699fa79d13c1b8276fac13c8de30b8e028aedcf3959245b4f5d73b74",
    "363,2000,2003,https://i.logos-download.com/5491/32062-s640-3d7b5525c8fb15ee550c36096bdafbe6.png/Chelsea_FC_Logo_1999-s640.png,ba2b4e0d7220588fbe7642bec60261b2c6a1d4235711d19c926e6da3ba945e14",
    "363,2004,2005,https://i.logos-download.com/5491/32061-s640-5247dc3aeb0964ee5138573e594ded12.png/Chelsea_FC_Logo_2003-s640.png,fb456db6f5ac15709c07245c9bb7e9c7f79ee0d3fe5d84db1d65b3b86fec9a00",
    "363,2006,2006,https://i.logos-download.com/5491/32060-s640-77cf6a461fe99d3eab3ec2f0f55b8ea0.png/Chelsea_FC_Logo_2005-s640.png,03bf0e14054c136b08bac308e31b1632762e0c3378becad96390bea70e11289b",
    "104,1998,2013,https://i.logos-download.com/6167/32130-s640-1a401934157b9ab712e7e4f877c205db.png/AS_Roma_Logo_1997-s640.png,44fc3193d76212e191c2c40895d104a956245c25a297350a2d3c969cb79e623c",
    "104,2014,2016,https://i.logos-download.com/6167/32129-s640-6ec495b9c495edfbb526f03a44778646.png/AS_Roma_Logo_2013-s640.png,c7b4dea3321d41ead6903757dcc5a72e35410c8797832d8b7e282bc187d7836f",
    "1068,2018,2024,https://i.logos-download.com/5616/32070-s640-c0d746f2a32496737f18dd19fad4cf4a.png/Atl%C3%A9tico_Madrid_Logo_2017-s640.png,a59b649cbfa424faefdd37d12709b8c3730e4af063bdc79729333aa035747192",
    "83,1979,2002,https://i.logos-download.com/5632/32102-s640-947bca60aa8911d495f939119777856c.png/FC_Barcelona_Logo_1975-s640.png,10116bd01f217e8fa21996bfd1a86239a7042366b683928ecf7b5145608e87f3",
    "86,1998,2001,https://i.logos-download.com/5636/32103-s640-d223cc6a557503db5a6895034678b98e.png/Real_Madrid_CF_Logo_1997-s640.png,e97926640062a2aaeab040d0251687369c6736a03704f45885c888ad00371cc4",
    "185,1996,2004,crest:club_185_1996,-",
    "186,1996,1996,https://assets.logocdn.com/images/sports/mls/1996/kansas-city-wiz@3x.png,102cae58bd02ee758148b8cdc42bd9321cc3fe42d4ad1e778ddf2dbbe00a3718",
    "186,1997,2006,https://assets.logocdn.com/images/sports/mls/1997/kansas-city-wizards@3x.png,8569eafa9203ee57db1bd23172d2722541c184f500e2ffb109679e7bdd63ad2d",
    "186,2007,2010,https://assets.logocdn.com/images/sports/mls/2007/kansas-city-wizards@3x.png,23156f0f242a4b025b01d7b7ee19b292fe791e2231014fdcc7156d9fe905ba62",
    "9720,2012,2020,https://assets.logocdn.com/images/sports/mls/2012/montreal-impact@3x.png,a789ff1a2c32d8bd82e27cd12430795f28a9add7b30e82401883cff5e29520b4",
    "9720,2021,2022,https://assets.logocdn.com/images/sports/mls/2021/club-de-foot-montreal@3x.png,2029130a7cef7cd39c3dbf8bf89386c251d02ec7044c60a47063650c7dc1c67d",
  };

  // Replacements for exact ESPN images with a superseded design, white corners or low resolution.
  private static final String[] REPLACEMENTS = {
    "7922,https://img.uefa.com/imgml/TP/teams/logos/700x700/62169.png,8140df600cb7f6f730cf4d5f967d5744533cd35ec5d4555e8a214ac092020df7",
    "20025,https://img.uefa.com/imgml/TP/teams/logos/700x700/2605905.png,000e0712310ca155ab08859f2ea7bd7674f674bb866f3f8e18ecca1a64cdb7b8",
    "22439,https://a.espncdn.com/guid/181b12e8-1cad-3b77-82d2-2820f9e97375/logos/default.png,fa4932508b4d49d6de7310ca353bafc139474e98a6cc1f72d6d055a36a962acd",
    "2712,https://img.uefa.com/imgml/TP/teams/logos/700x700/50086.png,3e0cc7b42a0129dce48c3b3cd222115c75fe4d9ec05c11ab37d2e5971c893bc1",
    "5252,https://img.uefa.com/imgml/TP/teams/logos/700x700/52803.png,e006263be3bc36840c39dff4d50326185c05fde352607d91a26c6fd340df0494",
    "6733,https://img.uefa.com/imgml/TP/teams/logos/700x700/79973.png,a324ffb3d6ffa700eced31fdcfbc52f2da2baff911a90ce783f910ff6a798271",
    "303,https://r2.thesportsdb.com/images/media/team/badge/uqwwxr1424032561.png,c1209d01c7a38eb02b620e18ae0742085ffdc20a7f12e18b19aed7973d4629eb",
    "11121,https://r2.thesportsdb.com/images/media/team/badge/bu9ngq1537723817.png,f023a384cac04ee92cf31a22c3586e05ada0a7a32bdb813c71276d02d73f0290",
    "322,https://r2.thesportsdb.com/images/media/team/badge/dtkfer1796789181.png,f15d68c137fb9e542a208036aa970c63616e7a28291ebde8269d5c83b361c6e4",
    "353,https://r2.thesportsdb.com/images/media/team/badge/aa42641684131255.png,1508f16d90d205a236c5db1b3ffa400a4353f51d82b9f4fcc3d8f99c942b40c8",
    "5413,https://r2.thesportsdb.com/images/media/team/badge/tuxusx1447590509.png,d6cba74b9a4650097066c17cdba587bee9e2484f2005c819a5d40b815b8f28a4",
    "4492,https://r2.thesportsdb.com/images/media/team/badge/tpytry1447591259.png,cade75bcd4699e396d4c15f1264cc14cdc5de118a73376207b9103673630a26a",
    "304,https://r2.thesportsdb.com/images/media/team/badge/c1fpes1761709071.png,453bda8cf3264ddb7a1b3d9f8c0062e46f660a8ae7069bbe165f7f7403023d1c",
    "180,https://r2.thesportsdb.com/images/media/team/badge/b8k77w1766625501.png,d520c0ddd1601a1c457168996b63b6392d9731731c34411bc739913012d5372b",
    "354,https://r2.thesportsdb.com/images/media/team/badge/xvvprq1447530980.png,6e10f272073482a4b8b5e12f719d4b013558e05fc820a0c94c914ff70dc59926",
    "2594,https://r2.thesportsdb.com/images/media/team/badge/a9hv3n1689632800.png,7cfc1af1c0d49ddf1d3f886a1535f3109b660e499e62d59328a5678aa6000732",
  };

  // Champions League archives often omit logos altogether. Each row binds a provider ID,
  // the reviewed editions (closing year), PNG source and checksum. See docs/SOURCES.md.
  private static final String[] ARCHIVE = {
    "487,2006,https://img.uefa.com/imgml/TP/teams/logos/700x700/52802.png,2e5eedc812e457fd3ce22e28ea8d93d7381f2c839ad0d5bef1e391ee01294eb0",
    "503,2005 2006"
        + " 2007,https://img.uefa.com/imgml/TP/teams/logos/700x700/60403.png,f1ceb88e7e542d7927dbca343f53565d466a02cb4e8bde0e1a008e1b16415d94",
    "513,2003,https://img.uefa.com/imgml/TP/teams/logos/700x700/62131.png,eead652fdc2602f4eeebdf2bf680259790b95a2b93d80acbd7922e3096a0f94a",
    "515,2006,https://img.uefa.com/imgml/TP/teams/logos/700x700/50049.png,b419483b1227dc20244c468e5bedc42ae51770714c89bb150312e7f0fe2b24d5",
    "515,2003 2009"
        + " 2011,https://kassiesa.net/uefa/clubs/images/Dinamo-Tirana.png,3155b97a3b070c179baedc063c6b09d60c8226efb86602993c046c25e50f46d7",
    "527,2004"
        + " 2006,https://img.uefa.com/imgml/TP/teams/logos/700x700/2608297.png,f657f82a887f12da2cfc6429adba2632d9016a5836cd36fb006c11c393212ef8",
    "532,2006 2007 2008 2010 2011 2013"
        + " 2015,https://img.uefa.com/imgml/TP/teams/logos/700x700/52958.png,4159e72c30d6573480a5010ec3f0ab6ff2619423403ec19dede05a9eace4a236",
    "536,2007,https://img.uefa.com/imgml/TP/teams/logos/700x700/59012.png,6780e414c4574169f12f1de1719f86663f675e9cbc74e689b3910e21711bfecd",
    "543,2004 2005"
        + " 2006,https://img.uefa.com/imgml/TP/teams/logos/700x700/50141.png,94c0058b7cde45744efb790173b4bf507081f1f22a8f210731da6032a3d2f2fb",
    "565,2003 2004"
        + " 2005,https://img.uefa.com/imgml/TP/teams/logos/700x700/51152.png,aa8c886b1388f824b294deef090f6e1d22921ab325472314e0308c7580ea2c97",
    "569,2003,https://img.uefa.com/imgml/TP/teams/logos/700x700/50135.png,926f5112ed51e3934da87fba12ee41bec87f06796fdf26f70090a2e946e8886b",
    "600,2015,https://img.uefa.com/imgml/TP/teams/logos/700x700/50158.png,e13d4109dd6ceb61d1e31cd9c97146409dcd79f50c9e0c4fb0b56b3f480277ee",
    "610,2003 2005 2006"
        + " 2012,https://img.uefa.com/imgml/TP/teams/logos/700x700/57479.png,12e4228e69a4c8f51f165d5db010c6a375a1e1f8dff7626216eddedc0c3a69f8",
    "621,2003,https://img.uefa.com/imgml/TP/teams/logos/700x700/53069.png,1ca115ffc7bbf1ef013123061120f894c1ea5f73cbabb0f3a5be329c766afb9e",
    "1037,2011,https://kassiesa.net/uefa/clubs/images/Hapoel-Tel-Aviv.png,8879546536c43f38fb104b98d34170e8fb23246872eb5dfd7d2161f3d3b3d021",
    "1051,2003,https://img.uefa.com/imgml/TP/teams/logos/700x700/57468.png,6d31234550169c0ead241ad39e2c8fcbdd6c20edcd89fc5f8fec26cdbfd50118",
    "2498,2003,https://img.uefa.com/imgml/TP/teams/logos/700x700/64182.png,2d2f58ebe0b20106c69617f85f0a84326aa2e12edd9f60b414466bedbde2ee10",
    "2507,2003"
        + " 2008,https://img.uefa.com/imgml/TP/teams/logos/700x700/79963.png,33fb9b643500d3faa930ff704ee86d63d401411603620e09cd2f1b415807dcab",
    "2508,2003 2008"
        + " 2009,https://img.uefa.com/imgml/TP/teams/logos/700x700/52349.png,2d830433f0ce90db988080a3350133a685b603ab529ca90b3f7648292f8aaebf",
    "2509,2003,https://img.uefa.com/imgml/TP/teams/logos/700x700/52996.png,98221c685f075f822c7b4c504a98c1ebcaf30a2a8e336b221417fd2b8af2850c",
    "2511,2003 2004 2005 2006 2008"
        + " 2009,https://img.uefa.com/imgml/TP/teams/logos/700x700/60577.png,890707f979a1253d9db447052178e01d6a411ad99e291efd7be5fa8b2b285bc4",
    "2531,2007,https://img.uefa.com/imgml/TP/teams/logos/700x700/70208.png,fbfcb8846760ad4939d73f699c70332a4505c0189874ff9bf84211b33a1c780a",
    "2535,2005"
        + " 2008,https://img.uefa.com/imgml/TP/teams/logos/700x700/62170.png,bd910039221ef52fd3a9bb6adb519ee00c44c4c10cc99a397f8e85ad4be7d7ef",
    "2696,2004,https://img.uefa.com/imgml/TP/teams/logos/700x700/77877.png,36ae7f2c97f8af9449b6457f350120b19a1cfe6890329ebd5690df2cea94ee66",
    "2705,2007,https://img.uefa.com/imgml/TP/teams/logos/700x700/64470.png,b52aeb659153b0fffac507f1c36aba60e5db7c6183602f658db1f5aaafba52a3",
    "2709,2014,https://img.uefa.com/imgml/TP/teams/logos/700x700/59877.png,38d776b0d2cba066069ad7dac1a9390f3d8f289c7f2d7a8c88edf67dedc27d4e",
    "2725,2006"
        + " 2009,https://kassiesa.net/uefa/clubs/images/Petrzalka-Bratislava%402.-old-logo.png,c9f2ab6cc1a0238fd79d6b27247bfc8cfe0e3d9325f5af8ae290b987fcd1702e",
    "2729,2004"
        + " 2009,https://img.uefa.com/imgml/TP/teams/logos/700x700/52815.png,f2fb60e7e8fa36914bf939f5dc996d5a9a0046a0ff22bc4854124a9bc3f9351a",
    "2931,2005"
        + " 2010,https://img.uefa.com/imgml/TP/teams/logos/700x700/64330.png,6aa3d603a9729e33872c4941ad0c9344c0702b4c7b2f8c3817bd681d78db406d",
    "2932,2005"
        + " 2010,https://upload.wikimedia.org/wikipedia/en/6/69/Rhyl_FC_Logo.png,b12aabe6bdfc2686728045b8674b88b717bcdb9a47c0e02aae8972f2d00173b5",
    "2933,2005"
        + " 2011,https://img.uefa.com/imgml/TP/teams/logos/700x700/50059.png,ed0c5da8051f4364b48bb59b60f617e8ff6c2bf31a3cf05dc2d980b192480e20",
    "2943,2009,https://img.uefa.com/imgml/TP/teams/logos/700x700/77882.png,32b17ded7c793a696cef862e74a807f642113abad4c33d6d8ebc48d7506bf735",
    "2948,2008,https://img.uefa.com/imgml/TP/teams/logos/700x700/79948.png,fe46e958fc5bc21f00dc39ee6480f50a139278e03ef1d65a6c40757eb97d67d8",
    "2959,2005,https://img.uefa.com/imgml/TP/teams/logos/700x700/51886.png,3b903ced37a8ac084b772b14f23d8adeca0062eb67384775015dffb8e0cd97b9",
    "4100,2008,https://img.uefa.com/imgml/TP/teams/logos/700x700/53007.png,02a3ef80f1a0077e82bf69bd70b7277037d379722f41e999b8fc19c83993e27a",
    "5245,2007,https://img.uefa.com/imgml/TP/teams/logos/700x700/50048.png,d3681c5d6658a0bf68d09261fe88ae234cad212735d9fa7b6934042d117ad6d0",
    "6734,2007"
        + " 2010,https://img.uefa.com/imgml/TP/teams/logos/700x700/68201.png,e63d34731a4d13f4148704fcef37b16c1eb2c6aaddf53e04618c5d1d730e98b6",
    "6737,2008,https://img.uefa.com/imgml/TP/teams/logos/700x700/78063.png,f0043ed58259c219a90dd90ca979fda3e7b61c66a30c6cea2965ead80beaa347",
    "6739,2008"
        + " 2009,https://img.uefa.com/imgml/TP/teams/logos/700x700/64511.png,d4741ab809aaad4dbb0f5c582d5fec852c3b593b7ed94947c79c883a33c4e970",
    "6747,2010,https://img.uefa.com/imgml/TP/teams/logos/700x700/64395.png,a2e2d28dd9a83e1547e5218e278e9e5087e59785d34fb1cef80b2a0eed9f2d2f",
    "6759,2007,https://img.uefa.com/imgml/TP/teams/logos/700x700/64319.png,ec46eee2c56d08e37ac6391d7a90c5ecfd24b8ef3abc2b99206001c8b48bb322",
    "6913,2010"
        + " 2011,https://img.uefa.com/imgml/TP/teams/logos/700x700/92507.png,c5aa29a4aaed461234c16a299d856855dd10a538d1df1324944f4f7bcafdd3d2",
    "6948,2012,https://img.uefa.com/imgml/TP/teams/logos/700x700/50104.png,da3d2ba8c75dc3c6acbf3caa1c707ca6029941cd094408723be6f0d540c80bd7",
    "7949,2016,https://img.uefa.com/imgml/TP/teams/logos/700x700/52308.png,57096b43a12e6814c923578e9493d0c0f31ea48af65c9925512936a6d22d394e",
    "8083,2014,https://img.uefa.com/imgml/TP/teams/logos/700x700/52287.png,8e37f9b5acf5cfecf60f89f007dba64aac6cf6b563ba6581af260fd27b969e1e",
    "8085,2010,https://img.uefa.com/imgml/TP/teams/logos/700x700/53031.png,75a9cb235cc652a243b299447cd98c1d707aed0089235892acd4d8d91c98b156",
    "8160,2010,https://img.uefa.com/imgml/TP/teams/logos/700x700/64161.png,2599a7690a8fa70188541dab28d1fe0872dcd336660b3533a6f86424891b04f3",
    "8258,2009"
        + " 2011,https://kassiesa.net/uefa/clubs/images/Inter-Baku%403.-old-logo.png,6f2c4b1f9f9210fa2143eec831d173eea6358875e718ebeb3a978fe1a0c076e9",
    "8327,2013,https://img.uefa.com/imgml/TP/teams/logos/700x700/2600291.png,7be138beb2d26d9318120e6922a06d9f6c7b0bdacf991954fd34ca34c91f7061",
    "8357,2013"
        + " 2015,https://img.uefa.com/imgml/TP/teams/logos/700x700/52800.png,018aa88190e5aa02e51c8090e04a4515655e897c8847a545eae374557b93dc06",
    "8575,2013"
        + " 2014,https://img.uefa.com/imgml/TP/teams/logos/700x700/75986.png,4bd4986e10041b9286bc4f4674440cc393006647cfea407038f42e1179095a87",
    "9659,2013,https://img.uefa.com/imgml/TP/teams/logos/700x700/52655.png,02edaf65ebe41caef5fbcf6d0f40a3fd27ba74ffd0e02e264cf58fc54ecc6e75",
    "9784,2011,https://img.uefa.com/imgml/TP/teams/logos/700x700/69617.png,45a285ade31e0d1064b7223bfe78c0c6cc0f7d0315dfb2320d4c2b412e063937",
    "11175,2011,https://img.uefa.com/imgml/TP/teams/logos/700x700/52695.png,f67969afb5bc9bac0127d0cf7ee327bffdb8e2fa38629f2ea421ea149f4b0465",
    "11439,2014"
        + " 2016,https://img.uefa.com/imgml/TP/teams/logos/700x700/7607.png,611c7d1b43d0e7a30e3ca8df244fcfcc7c6ca269805b0722df839d9a9820c3b9",
    "11440,2016,https://img.uefa.com/imgml/TP/teams/logos/700x700/2600714.png,ff358dc23e1c841e4e201555103af2d87bd639a666d501f52d7c6ec71b5ef4bd",
    "11497,2008"
        + " 2011,https://kassiesa.net/uefa/clubs/images/Olimpi-Rustavi.png,5629333a24ad0d6f9dff3879dfe2f532cb94776bf4ead6cea42755528b17dc68",
    "12353,2018,https://img.uefa.com/imgml/TP/teams/logos/700x700/59884.png,5fd4f8147a2e351f91470ab3d50649befaeaf2f753d76a5a2be53760e04dce4f",
    "13256,2015,https://img.uefa.com/imgml/TP/teams/logos/700x700/2602334.png,f87974824898ca02db1f163efb437fa58455492fff29aadc045de1058e3c5458",
    "17497,2015,https://img.uefa.com/imgml/TP/teams/logos/700x700/2605572.png,864ce8a48843a588eab1168e227dffb7ebdda2470844406679cbee627dd4aafe",
    "17503,2018,https://img.uefa.com/imgml/TP/teams/logos/700x700/2606416.png,3ec5c08410e09a69b22461017eaa7ad9e2131884358a89afd079e82d7710b716",
    "17507,2016,https://img.uefa.com/imgml/TP/teams/logos/700x700/64507.png,a29bef6a1cddf09dbcce7285f1ba241bd0aa550e132cb978d55708cd09e232d4",
    "18750,2018,https://img.uefa.com/imgml/TP/teams/logos/700x700/2608283.png,431490c093ed50420655fb6c1d3eb2752f72b38acef050fdccf55eb0862f9533",
  };

  static {
    Collections.addAll(
        current,
        "83 85 86 89 90 93 94 98 99 102 103 104 105 107 109 110 111 112 114 124 125 131 132 133 134 137 138 139 142 148 159 160 165 166 167 174 176 185 186 243 256 257 268 359 360 361 362 363 364 367 375 382 432 433 435 436 437 440 442 443 493 494 521 570 597 909 989 1068 1895 1929 1963 2250 2256 2290 2497 2528 2533 2722 2790 2980 3611 3746 5807 6997 9720 9812 10414 11420 22281"
            .split(" "));
    Collections.addAll(
        current, "84 119 177 318 334 352 358 372 380 391 394 2573 2734 2737 3243 3952".split(" "));
    Collections.addAll(
        current, "182 183 184 187 189 190 191 193 4771 6077 9723 9726 10739".split(" "));
    for (String line : ART) {
      String[] row = line.split(",");
      String url = row[3];
      for (int y = Integer.parseInt(row[1]); y <= Integer.parseInt(row[2]); y++)
        years.put(row[0] + "/" + y, url);
      drawings.put(url, "club_" + row[0] + "_" + row[1]);
      if (!row[4].equals("-")) digests.put(url, row[4]);
    }
    for (String line : REPLACEMENTS) {
      String[] row = line.split(",");
      replacements.put(row[0], row[1]);
      // Keep the previous ESPN URL bound to its own snapshot in CrestIndex.
      if (replacementSince(row[0]) == 0) current.add(row[0]);
      drawings.put(row[1], "club_" + row[0]);
      digests.put(row[1], row[2]);
    }
    for (String line : ARCHIVE) {
      String[] row = line.split(","), editions = row[1].split(" ");
      for (String year : editions) years.put(row[0] + "/" + year, row[2]);
      drawings.put(row[2], "club_" + row[0] + "_" + editions[0]);
      archived.add(row[2]);
      digests.put(row[2], row[3]);
    }
  }
}
