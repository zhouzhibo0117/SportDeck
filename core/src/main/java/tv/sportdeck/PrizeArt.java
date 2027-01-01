package tv.sportdeck;

import java.util.*;

/**
 * Actual award editions, independent of the caption, the winner and the language. Years are season
 * ends. A missing edition has no artwork. See docs/PRIZES.md.
 */
enum PrizeArt {
  BUNDESLIGA(
      new Edition(League.BUNDESLIGA, AwardType.TITLE, 1964, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/0o56hs1684416407.png/small",
      "801fd624339306e8f83d2897eef179d6e3f499335d3977308f527baa35d31dae"),
  NBA(
      new Edition(League.NBA, AwardType.TITLE, 2022, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/797rbc1696441106.png/small",
      "fa5330040ba2974f7fa16cb72f2813d1224b7753e5ba9876bdce763623fb5594"),
  NBA_CLASSIC(
      new Edition(League.NBA, AwardType.TITLE, 1977, 2021),
      "https://image.pngaaa.com/370/930370.png",
      "02c25aa16eab05658e11501ca68ec03b540868a646c2f1297f013d625f1dce77"),
  PREMIER(
      new Edition(League.PREMIER, AwardType.TITLE, 1993, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/9a6kw51689108793.png/small",
      "165c8acde32796d6d0b45ca8679c0ab94c792900aa6e01e023af9e7321a99559"),
  PREMIER_DIVISION_ONE(
      new Edition(League.PREMIER, AwardType.TITLE, 1891, 1992),
      "https://r2.thesportsdb.com/images/media/honour/trophy/2kfjrk1738243974.png/small",
      "56cba7a671e5c1f86277ad3fa4c19586b8cf271ca2a79d51c89c7df1c6eb8706"),
  SERIE_A(
      new Edition(League.SERIE_A, AwardType.TITLE, 1961, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/83l94y1684416466.png/small",
      "5c7fa84f0eda0dcdff8cdceba4c1d2bb76ab6491fd62d202915d01f2ac80dd1b"),
  LIGA(
      new Edition(League.LIGA, AwardType.TITLE, 2017, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/vc2z6q1684416521.png/small",
      "9ea27a440098b628cb3d270393fc5b218881d8a8e8a80f3aae888ae54fe72c7c"),
  LIGUE_1_HEXAGOAL(
      new Edition(League.LIGUE_1, AwardType.TITLE, 2007, 2024),
      "https://r2.thesportsdb.com/images/media/league/trophy/ygfgeq1684416349.png/small",
      "a2eedae794bab51ef839f0ea2d6a0089c36ddfd357f01c6d8d7b9b1a8706acc3"),
  LIGUE_1(
      new Edition(League.LIGUE_1, AwardType.TITLE, 2025, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/z3itnw1798264266.png/small",
      "64093211bb3c792a8e62c018506039d6368c9bbd2a7fc7f522d3012ff0dc6d8b"),
  CHAMPIONS(
      new Edition(League.CHAMPIONS, AwardType.TITLE, 1967, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/31y13d1747884950.png/small",
      "65bd88ea7df8739a2a0bde6edecafb8f86e0159b996e1b95e7b73aaba1c17601"),
  WORLD(
      new Edition(League.WORLD, AwardType.TITLE, 1974, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/mmyv4f1724782185.png/small",
      "f3dfd73079d326a8383e256ca5241e77746063292dcda43713166d557fdab99e"),
  EURO(
      new Edition(League.EURO, AwardType.TITLE, 2008, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/zaomgo1549535961.png/small",
      "50896d48642b28085480cd3bd1b86008d0c932a85f8cba2928acaf83a83e643c"),
  EUROPA(
      new Edition(League.EUROPA, AwardType.TITLE, 1972, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/czo8tz1747884321.png/small",
      "9be44ce6512691d3f43613d0915dbdd6b7e0c24238c6d21e62278753baa316f6"),
  CONFERENCE(
      new Edition(League.CONFERENCE, AwardType.TITLE, 2022, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/qukw571747885494.png/small",
      "55fa21daa3a545a9254146f89e760db6aa5112e321cbe0eef45f9c91a44b944e"),
  NATIONS(
      new Edition(League.NATIONS, AwardType.TITLE, 2019, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/df61si1702273359.png/small",
      "43ee9f12fd297879d98285954193352f9a6389311d3859101725f1b3e44d380b"),
  FA_CUP(
      new Edition(League.FA_CUP, AwardType.TITLE, 1911, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/a7r8r71777395539.png/small",
      "a52fd0bb6856eac5049b8ee94e88d39b6e257b7f2a991cdb847a3195da271a84"),
  EFL_CUP(
      new Edition(League.EFL_CUP, AwardType.TITLE, 1961, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/e7m3po1709025137.png/small",
      "42621548f528799bbf4b4dbe21afabbceb0c5314d8c6e123bfe267c246a0560e"),
  COPA(
      new Edition(League.COPA, AwardType.TITLE, 1977, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/skezda1544978155.png/small",
      "e9ee44d984f511ef2a4bc766fa0a3c8ad020604e696b6c7096be217b01028fda"),
  POKAL(
      new Edition(League.POKAL, AwardType.TITLE, 1965, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/ndkh4l1689575720.png/small",
      "b548429cdcd6d672ff4882520e5593f27803225a343aa741ea25b7d76835892e"),
  COPPA(
      new Edition(League.COPPA, AwardType.TITLE, 1960, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/6pewpq1701383911.png/small",
      "d1943ca88f9de172dcf80a2056eb0cd41d128ba4bc49bf824ad67394bf4cae5d"),
  COUPE(
      new Edition(League.COUPE, AwardType.TITLE, 1918, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/ge50231779493990.png/small",
      "d425c9acf6b3e03af9f653c7d068788e23fbde2fc3a109ad54184ee57c32c2f8"),
  ASIAN(
      new Edition(League.ASIAN, AwardType.TITLE, 2019, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/9zysg71701099946.png/small",
      "92f8337408cc55d5bbf8f978061b1274fcca9c1640e4ba7450a2e77ae51cb149"),
  CLUB_WORLD(
      new Edition(League.CLUB_WORLD, AwardType.TITLE, 2025, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/j4j1kb1750014290.png/small",
      "6ad8d9205e566f71a812fb2b2a13dc47e7818344fb3864177a894c9a410a886f"),
  CLUB_WORLD_CLASSIC(
      new Edition(League.CLUB_WORLD, AwardType.TITLE, 2005, 2024),
      "https://www.thesportsdb.com/images/icons/honours/FIFA_Club_World_Cup-trophy.png",
      "69a5fe3d47f29a8061756dff24df85bfd21746e20271dc1f0d50ab9b5cac09e7"),
  MLS(
      new Edition(League.MLS, AwardType.TITLE, 2008, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/k50lm81684415987.png/small",
      "216d5fe23f9649c7e8be6646692f2ff40ea035bac33f1fa610da010502942732"),
  AMERICAS_CLASSIC(
      new Edition(League.AMERICAS, AwardType.TITLE, 1917, 9999),
      "https://www.thesportsdb.com/images/icons/honours/Copa_America-trophy.png",
      "d2def6466c95f12c82e67c7758b401a57d9d7fa0e18f29c51c6fc3659b942367"),
  CHAMPIONSHIP(
      new Edition(League.CHAMPIONSHIP, AwardType.TITLE, 2005, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/dl1l3m1688629871.png/small",
      "c6274d605779523e75a0f76a57b25df65c09d8dbab8d6275d0538214f30cf8ff"),
  SEGUNDA(
      new Edition(League.SEGUNDA, AwardType.TITLE, 2023, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/nh2xon1709099775.png/small",
      "b5090013c8d495c9185cf087c4aa93f9bf929777a389d165da2bd7e102b6795f"),
  BUNDESLIGA_2(
      new Edition(League.BUNDESLIGA_2, AwardType.TITLE, 2009, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/7rvmlk1703070285.png/small",
      "02b12a2f7ef697b5def225e7a978b9e1df86e6fcddceed7b9b19c74806aa6a07"),
  LIGUE_2(
      new Edition(League.LIGUE_2, AwardType.TITLE, 2025, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/04okx61798265048.png/small",
      "38b8bd285f2674e3630c88cc48f77c67221daba0692128f45d64c14bc6ffb474"),
  SERIE_B(
      new Edition(League.SERIE_B, AwardType.TITLE, 2026, 9999),
      "https://r2.thesportsdb.com/images/media/league/trophy/2xmgql1778366833.png/small",
      "09da2f211f613f37b7afd52015a5cf3bb6368953d1f57974ca690282a4d89518"),
  NBA_MVP(
      new Edition(League.NBA, AwardType.MVP, 2023, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/q6avhd1671016853.png/small",
      "d373fb6bae6aea727c5e4abec2867fead0c2d4bf4e1c5a3404485bd02d8e68bf"),
  NBA_DEF(
      new Edition(League.NBA, AwardType.DEF, 2023, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/iu5wke1671017331.png/small",
      "0ebea136305143a8811f651f474c2dda97eff751806a5294b40e847aee098879"),
  NBA_ROY(
      new Edition(League.NBA, AwardType.ROY, 2023, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/rdzale1671017095.png/small",
      "3d7170732e3d19279ea1d2fcc56e70672bc48ecfd4ccac0428ea028c4f2faf65"),
  NBA_SIX(
      new Edition(League.NBA, AwardType.SIX, 2023, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/8i9aiw1671016981.png/small",
      "285816c37b001d012e5fe353dead1658d0c9ea7f858bca85e9e0014309e24e15"),
  NBA_MIP(
      new Edition(League.NBA, AwardType.MIP, 2023, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/smquu11671017203.png/small",
      "468c94c20c792f434a8824368cc6b3f920fcc605c72b55a6d0bf799f337d8ea8"),
  NBA_CLUTCH(
      new Edition(League.NBA, AwardType.CLUTCH, 2023, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/7863tm1671018690.png/small",
      "838094cb1c54bb7652027372e60f21a0102b1d5bccb27365f8a7a061eb0690d9"),
  NBA_COACH(
      new Edition(League.NBA, AwardType.COACH, 2023, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/gqlgy71674405006.png/small",
      "4f17ed721f22752ae44d60f349d43546a503d1aed017b2c63dea6b0568983796"),
  NBA_FMVP(
      new Edition(League.NBA, AwardType.FMVP, 2022, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/wv49ei1655536555.png/small",
      "6df7902d0ce2a2061317cb99465c6c42aa560ac7df692ac4afe97ad65ce09076"),
  NBA_STAR(
      new Edition(League.NBA, AwardType.STAR, 2022, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/f2osci1650478095.png/small",
      "1bfd56249b79a620db090f68a074fdd7fa9da45b24ed8bcd669eb492b9bee4e9"),
  NBA_EAST(
      new Edition(League.NBA, AwardType.EAST, 2022, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/pjqn0z1659116228.png/small",
      "038768a6fab66deecc30b777e421c701447fe1530395a5f075214dffc292e490"),
  NBA_WEST(
      new Edition(League.NBA, AwardType.WEST, 2022, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/6cbktz1659115827.png/small",
      "509ffbab18bd1481e932cd6f2cece3cca85f74f998ea426c62d4804235229777"),
  NBA_CUP(
      new Edition(League.NBA, AwardType.CUP, 2024, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/z7uutl1702318999.png/small",
      "12bde79eba388d3796721b61d0579856eb73124b49a3509dd57e60ced36bffa0"),
  NBA_ALL1(
      new Edition(League.NBA, AwardType.ALL1, 1987, 1998),
      "https://r2.thesportsdb.com/images/media/honour/trophy/v6snjh1650477873.png/small",
      "cb25fa3433bfd011a64d086e717034f2990b883941350db75c74d593689818b9"),
  PREMIER_BOOT(
      new Edition(League.PREMIER, AwardType.BOOT, 2017, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/vtauyn1650830753.png/small",
      "be70dd583837ad6730d1e36d0ba4a5ca9ad191c266296cbc1e470cba8a442782"),
  PREMIER_GLOVE(
      new Edition(League.PREMIER, AwardType.GLOVE, 2017, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/h344s41684770621.png/small",
      "a75c45c869fdaef94974950a97dc36ecf947f96ec30b26f98ecd4f55ebed04a0"),
  PREMIER_BEST(
      new Edition(League.PREMIER, AwardType.BEST, 2017, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/yr0h1k1651311135.png/small",
      "b87d24b5a24c95019848b1566d25cd8d93057cddbf602c5aecafdd17123c1d6c"),
  PREMIER_YOUNG(
      new Edition(League.PREMIER, AwardType.YOUNG, 2020, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/uhk3jb1716134689.png/small",
      "2881415167ce9bd1411496d2901f59d199be5216eb8b5d1ac2da791b5d7fc0e7"),
  LIGA_BEST(
      new Edition(League.LIGA, AwardType.BEST, 2024, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/jbtfyn1724957758.png/small",
      "ef4ad1b33514d546cfca373c729a48e7be733ab9ff7822da22e73621e6783a9c"),
  WORLD_BALL(
      new Edition(League.WORLD, AwardType.BALL, 2014, 2022),
      "https://r2.thesportsdb.com/images/media/honour/trophy/e203aj1692538535.png/small",
      "94dd50858a5a01edd4435b938cb7c948ee431fdecc0911cd2f97b18442e4ed89"),
  WORLD_BOOT(
      new Edition(League.WORLD, AwardType.BOOT, 2018, 2018),
      "https://r2.thesportsdb.com/images/media/honour/trophy/35yj9g1662051560.png/small",
      "afe4506ce0687bf0f37f5bde322f31c46f01889515e4ca266398ff3036fb0180"),
  WORLD_GLOVE(
      new Edition(League.WORLD, AwardType.GLOVE, 2022, 2022),
      "https://r2.thesportsdb.com/images/media/honour/trophy/l4jz0t1671719181.png/small",
      "08ac9ed19b0c4fdfc4974bf811c39f814a2bd565257f253d96a255a028eb5a32"),
  WORLD_YOUNG(
      new Edition(League.WORLD, AwardType.YOUNG, 2018, 2022),
      "https://r2.thesportsdb.com/images/media/honour/trophy/26wchf1671720923.png/small",
      "a4c1f0c7a761642492a2ec741da993b45f7f8f4bce4d996e8ef38f3ff5aa1560"),
  LIGUE_1_BEST(
      new Edition(League.LIGUE_1, AwardType.BEST, 2024, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/9wsnn91717170490.png/small",
      "8fe7c566d0146f26af5a700e8c2cccaa27e89df2d179c18b2269e2a4f3df3b45"),
  BUNDESLIGA_SCORER(
      new Edition(League.BUNDESLIGA, AwardType.SCORER, 1966, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/wcksmy1650829541.png/small",
      "6a5c3b4c24c246724f23965ba93981cb3be5bae9389e517d3248082ec860084f"),
  BUNDESLIGA_BEST(
      new Edition(League.BUNDESLIGA, AwardType.BEST, 2020, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/6ihgfk1660744402.png/small",
      "f9ae451e0edf498a124d090fb7189806d4bd078ed08acd2c1aee2f61d6c83b94"),
  SERIE_A_SCORER(
      new Edition(League.SERIE_A, AwardType.SCORER, 2020, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/ntytkn1651311827.png/small",
      "15df3463485b4e6f00fcbbf3d5c745976a0d17508d6b1f003c25c8dda14502f5"),
  CHAMPIONS_BEST(
      new Edition(League.CHAMPIONS, AwardType.BEST, 2022, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/nfhhj61660745943.png/small",
      "9ea55925a704e830fd38b4d84865ef86cec8d8e0fd1158422f4ad36eb3ae56c7"),
  CHAMPIONS_YOUNG(
      new Edition(League.CHAMPIONS, AwardType.YOUNG, 2022, 2025),
      "https://r2.thesportsdb.com/images/media/honour/trophy/u3hq411715867138.png/small",
      "803f3612a3c67471d16977f9838484b954e119b0579ea25639057a6b581e9939"),
  EURO_BEST(
      new Edition(League.EURO, AwardType.BEST, 2024, 2024),
      "https://r2.thesportsdb.com/images/media/honour/trophy/daghme1721053720.png/small",
      "06a279f92f8abd272d50c238fab7c8825ecfa4cfb5ce3519e1346e5416e9a369"),
  EURO_YOUNG(
      new Edition(League.EURO, AwardType.YOUNG, 2024, 2024),
      "https://r2.thesportsdb.com/images/media/honour/trophy/wr6d011721053907.png/small",
      "aa5c484ebf78a11d51b5e55a57358d7fd8439e999c3a44ccb1f835f4a9bb0720"),
  EURO_BOOT(
      new Edition(League.EURO, AwardType.BOOT, 2024, 2024),
      "https://r2.thesportsdb.com/images/media/honour/trophy/fgk2361721053240.png/small",
      "19a46602a065c17aac04c5ee92a715be69f9d035b6353aa332a8ec5e36514608"),
  EUROPA_BEST(
      new Edition(League.EUROPA, AwardType.BEST, 2023, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/7b8ea01699192075.png/small",
      "d015a021809a2394b0c0ed9a94e49db423edf0b58fb72f7bc6a0559cbc845c6f"),
  CONFERENCE_BEST(
      new Edition(League.CONFERENCE, AwardType.BEST, 2025, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/3vk3ac1748592567.png/small",
      "7195e1e04c4c9eefd5acc2ec726a24b939ee0e483cd89dbc01983aab15662c5e"),
  MLS_BOOT(
      new Edition(League.MLS, AwardType.BOOT, 2019, 9999),
      "https://r2.thesportsdb.com/images/media/honour/trophy/fcxg231661590079.png/small",
      "c2149ad1b6c0d169522722a34904bb10adc5bcf19e0a7e83721bd60b3c97243c"),
  NBA_MVP_CLASSIC(
      new Edition(League.NBA, AwardType.MVP, 1986, 2022),
      "https://www.pngkey.com/png/full/175-1756849_nba-mvp-trophy-png.png",
      "4d9c9c239ea3a3ae4314dab1ff952a703f751d75fc35ca97d3b0c91256a0278a"),
  NAISMITH(
      "https://r2.thesportsdb.com/images/media/honour/trophy/ef4oan1666810980.png/small",
      "e1d21bf7c52213e65e14455c6c5c298528fcd40868081e1cdaf1ac0fb4b61b28"),
  BALLON(
      "https://www.thesportsdb.com/images/icons/honours/FIFA_Ballon_d_Or-trophy.png",
      "919e25b7999f88782aaedb2df670761e281013476c202e70e436e2891433c221"),
  SUPER(
      "https://www.thesportsdb.com/images/icons/honours/UEFA_Super_Cup-trophy.png",
      "39f5e2b29f1be8b1b0f4a311c245ad588baec2a2aeb5e936e9ffe77b2f37152d"),
  SHIELD(
      "https://r2.thesportsdb.com/images/media/honour/trophy/b8dncd1650834238.png/small",
      "c5b5dca8146030da1c266fd7399836b360975c842307386d466499b07109eff5");

  private static final class Edition {
    final League league;
    final AwardType kind;
    final int from, through;

    Edition(League league, AwardType kind, int from, int through) {
      this.league = league;
      this.kind = kind;
      this.from = from;
      this.through = through;
    }
  }

  private final Edition edition;
  final String url, digest, resource;
  private static final Map<String, PrizeArt> urls = new HashMap<>();
  private static final Map<League, List<PrizeArt>> competitions = new EnumMap<>(League.class);

  static {
    for (PrizeArt p : values()) {
      if (urls.put(p.url, p) != null) throw new IllegalStateException(p.name());
      Edition e = p.edition;
      if (e == null) continue;
      List<PrizeArt> list = competitions.get(e.league);
      if (list == null) {
        list = new ArrayList<>();
        competitions.put(e.league, list);
      }
      for (PrizeArt earlier : list) {
        Edition old = earlier.edition;
        if (old.kind == e.kind && old.from <= e.through && e.from <= old.through)
          throw new IllegalStateException("Overlapping editions " + p.name());
      }
      list.add(p);
    }
  }

  PrizeArt(String url, String digest) {
    this(null, url, digest);
  }

  PrizeArt(Edition edition, String url, String digest) {
    this.edition = edition;
    this.url = url;
    this.digest = digest;
    this.resource = "prize_" + name().toLowerCase(Locale.ROOT);
  }

  static PrizeArt lookup(String url) {
    return urls.get(url);
  }

  static String image(League l, AwardType type, int year) {
    List<PrizeArt> list = competitions.get(l);
    if (list == null || year < 1) return "";
    // The centenary competition used a different trophy.
    if (l == League.AMERICAS && type == AwardType.TITLE && year == 2016) return "";
    if (l == League.EFL_CUP && type == AwardType.TITLE && year >= 1982 && year <= 1990) return "";
    // The 1987/88 second team received the same basketball on a wooden base.
    if (l == League.NBA && type == AwardType.ALL2 && year == 1988) return NBA_ALL1.url;
    for (PrizeArt p : list) {
      Edition e = p.edition;
      if (e.kind == type && e.from <= year && year <= e.through) return p.url;
    }
    return "";
  }

  static int edition(String years) {
    String end = HonourList.year(years);
    return end.isEmpty() ? 0 : Integer.parseInt(end);
  }
}
