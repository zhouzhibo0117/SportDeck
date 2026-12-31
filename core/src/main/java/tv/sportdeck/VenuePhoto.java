package tv.sportdeck;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.*;

/** Source crops preserve the aspect ratio of short panoramas. */
final class VenuePhoto {
  static final int WIDTH = 1920, HEIGHT = 816;
  private static final Map<String, VenuePhoto> BY_KEY = new LinkedHashMap<>();
  private static final Map<String, VenuePhoto> BY_URL = new HashMap<>();
  final String key, url, digest;
  final int width, height, left, top, span, rows, displayHeight;

  private VenuePhoto(String key, String url, int width, int height,
      int left, int top, int span, String digest) {
    this.key = key;
    this.url = url;
    this.width = width;
    this.height = height;
    this.left = left;
    this.top = top;
    this.span = span;
    rows = Math.min(height - top, Math.round(span * (float) HEIGHT / WIDTH));
    displayHeight = Math.min(HEIGHT, Math.round(rows * (float) WIDTH / span));
    this.digest = digest;
  }

  static String source(League league, String id) {
    VenuePhoto photo = BY_KEY.get(league.sport() + "." + id);
    return photo == null ? "" : photo.url;
  }

  static VenuePhoto find(String url) {
    return BY_URL.get(url);
  }

  static Collection<VenuePhoto> all() {
    return Collections.unmodifiableCollection(BY_KEY.values());
  }

  // A publisher can replace a photograph at the same URL. Check disk hits and fresh
  // responses on the decode worker before applying an image-specific viewport.
  boolean matches(byte[] bytes) {
    try {
      return digest.equals(RuleFile.hex(MessageDigest.getInstance("SHA-256").digest(bytes)));
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  boolean draw(Surface s) {
    return s.image(url, 0, 0, WIDTH, displayHeight, Surface.ImageFit.BACKDROP);
  }

  private static void add(String key, String url, int w, int h, int x, int y, int span, String sha) {
    VenuePhoto p = new VenuePhoto(key, url, w, h, x, y, span, sha);
    if (x < 0 || y < 0 || span <= 0 || x + span > w || p.rows <= 0
        || BY_KEY.put(key, p) != null || BY_URL.put(url, p) != null)
      throw new IllegalArgumentException(key);
  }

  private static final String STADIUM_DB = "https://stadiumdb.com/pictures/stadiums/";
  private static final String ESPN = "https://a.espncdn.com/i/venues/nba/day/";
  private static final String GUIDE = "https://www.stadiumguide.com/wp-content/uploads/";
  private static final String COMMONS = "https://upload.wikimedia.org/wikipedia/commons/";

  static {
    // Sport and venue ID, original, width and height, crop left, top and width, SHA-256.
    // American Airlines Center
    add("nba.516", ESPN + "516.jpg",
        1296, 729, 0, 370, 1296, "0d235ff421e1afb21594ae254a7a2367acc4a946bbddc51b8ec72d55b0c36957");
    // Frost Bank Center
    add("nba.780", ESPN + "780.jpg",
        1296, 729, 0, 228, 1296, "395b873136102dddaaba83238a96ff2db33887d3f8b6741b78293c4f07614e75");
    // Ball Arena
    add("nba.892", ESPN + "892.jpg",
        1296, 729, 0, 246, 1296, "4a0df3617f0581ecabe7a2506d371f8f4240c1455b22d9f852f5c8dca5291116");
    // Smoothie King Center
    add("nba.985", ESPN + "985.jpg",
        1296, 542, 0, 193, 1296, "f876dcda9a814fbd43551962e79f7f12cdb29b73225d42a2c285272478594ad6");
    // FedExForum
    add("nba.1392", ESPN + "1392.jpg",
        1296, 729, 0, 205, 1296, "ad419bbfc5cd48a2c049ae051a93e3d6deeb92b43f06be42137df401e2333efd");
    // Toyota Center (Houston)
    add("nba.1394", ESPN + "1394.jpg",
        1296, 729, 0, 296, 1296, "25a3649559ce9cbe74a84aa6da4ab653bd9b8a537869297c8bc45e2ce8240aa0");
    // Capital One Arena
    add("nba.1823", ESPN + "1823.jpg",
        1296, 729, 0, 271, 1296, "5c7aa6ced9277d4520ee19ca6696f770af996c5ab3b01c41b6b6cf81c876b1fd");
    // TD Garden
    add("nba.1824", ESPN + "1824.jpg",
        1296, 729, 0, 260, 1296, "f897cee1c1e95315489e39645b0c37991c1a04ab3e538dc1f2d20c07a8ae652c");
    // State Farm Arena
    add("nba.1827", ESPN + "1827.jpg",
        1296, 729, 0, 315, 1296, "630c427dcdb18d107c37624ddaa448d65f982446e8f5e7af858a6ee2e0f5ddf8");
    // Madison Square Garden
    add("nba.1830", ESPN + "1830.jpg",
        1296, 729, 0, 388, 1296, "aefc21aa8e70393106e517414299ef805700275cbecd597a0b808162c610d588");
    // Scotiabank Arena
    add("nba.1838", COMMONS + "b/bb/Toronto_Raptors_Court.jpg",
        1920, 1080, 0, 250, 1920, "a4111818c0f1aecc31d540b4a752b4a839bb252ce84463336eae1caaf922d559");
    // crypto.com Arena
    add("nba.1841", ESPN + "1841.jpg",
        1296, 542, 0, 0, 1296, "cbbfa38b091f7373250a62974247607e5a86a7225116b9e51ae6d00a5a37f329");
    // Xfinity Mobile Arena
    add("nba.1845", ESPN + "1845.jpg",
        1296, 729, 0, 264, 1296, "653830952ff2573d873ec5b97df6eb672fcbfe80519aa27121f1c739d1e78ea0");
    // United Center
    add("nba.1847", ESPN + "1847.jpg",
        1296, 729, 0, 309, 1296, "637a9ded2c707ce2c258ce8b8da5d08a51faeb8aa401b5764ce1bea2b6e64387");
    // Spectrum Center
    add("nba.1893", ESPN + "1893.jpg",
        1296, 729, 0, 178, 1296, "6a56ed475a557108ca6ad65094144c5cef6c292df58363397d6e8f182c7cbf29");
    // Mortgage Matchup Center
    add("nba.1949", ESPN + "1949.jpg",
        1296, 729, 0, 298, 1296, "4bbd7a341269670d7b92b64024eca6a078249fa481342a64a798433d7310a108");
    // Target Center
    add("nba.2029", ESPN + "2029.jpg",
        1296, 729, 0, 255, 1296, "527c56566e0e1e6b97382bf4f0c293ab583af80b7fb1c58ca467805f0b3193c8");
    // Gainbridge Fieldhouse
    add("nba.2183", ESPN + "2183.jpg",
        1296, 729, 0, 154, 1296, "059925e93bf29d640e2769527a51e205c87fb6d112514ff9309ba636c5fbeab1");
    // Paycom Center
    add("nba.2559", ESPN + "2559.jpg",
        1296, 729, 0, 283, 1296, "284c87e8c431319ca39ff246c6528a6f3cac5fabb102b2f0288702b7154ed9de");
    // Delta Center
    add("nba.3093", ESPN + "3093.jpg",
        1296, 729, 0, 185, 1296, "3a264c160f06305db65525762d8539f50723c15842941e515cbffa1e84d4ceb3");
    // Rocket Arena
    add("nba.3417", ESPN + "3417.jpg",
        1296, 729, 0, 263, 1296, "3c1c097106de958bb5018a6da89c89a4eb0fde27a1a88027c6a00f61b674a9a2");
    // Moda Center
    add("nba.3423", ESPN + "3423.jpg",
        1296, 729, 0, 232, 1296, "d51a2642e57a0fb3673d0f51c8b87a05aad796ca4d29a029b7ae583ede540ae3");
    // Kia Center
    add("nba.3432", ESPN + "3432.jpg",
        1296, 729, 0, 182, 1296, "956f90c90c7e1ad7a00312c8b59c09530f48ed075b6a6d9d356db7169b71ccce");
    // Kaseya Center
    add("nba.3438", ESPN + "3438.jpg",
        1296, 729, 0, 262, 1296, "8f71c539e75cab288056d7c400c6792185492c385a760a255f3ff05be86199ec");
    // Barclays Center
    add("nba.3559", ESPN + "3559.jpg",
        1296, 729, 0, 350, 1296, "6a724637735a4f5624a3049fc0840186e76787fafc7cf0eda2eef53589a208a5");
    // Golden 1 Center
    add("nba.5310", ESPN + "5310.jpg",
        1296, 729, 0, 332, 1296, "584d73e1ed66bd20c61dfd4bc6192bcdaaa1c1fd67d7c915dc24475682960367");
    // Little Caesars Arena
    add("nba.5404", ESPN + "5404.jpg",
        1296, 729, 0, 155, 1296, "6d4530024664132758cc28d7806a1ed12a53873cbf58fef7b4cad58cef11c7c4");
    // Fiserv Forum
    add("nba.5777", ESPN + "5777.jpg",
        1296, 729, 0, 290, 1296, "4d4d4d1d60f0ce9e3022e9dc5901295db157a17ceb12c82d3466e56b16363ce4");
    // Chase Center
    add("nba.6270", COMMONS + "thumb/6/69/San_Francisco_-_Chase_Center_002.jpg/3840px-San_Francisco_-_Chase_Center_002.jpg",
        3840, 2880, 0, 1218, 3840, "998288657ed57e80419c29d83318fa09396f6904f6527a25c5f61828d0c0995c");
    // Intuit Dome
    add("nba.10642", ESPN + "10642.jpg",
        1296, 542, 0, 90, 1296, "979e561fa7c1a61b044706f20d901f1dec66d646a66556b749279b5e8678424f");
    // San Siro
    add("soccer.26", GUIDE + "sansiro21-1.jpg",
        1400, 927, 0, 283, 1400, "7493bd5b75cc0880ce1d0f830c5928f8ea5ac245accb6211508476096ed7310b");
    // Estadio de la Cerámica
    add("soccer.55", GUIDE + "madrigal_top.jpg",
        1024, 640, 0, 95, 1024, "c7303af54e75882d2bec990d47fd411de38774fdfe19e157868d9ab2877d4fd1");
    // BayArena
    add("soccer.112", GUIDE + "bayarena_top2.jpg",
        1100, 751, 0, 264, 1100, "8a8346716ea01d472869f73feed86c8ccaa2835aced3db09a47db37ecc648053");
    // The City Ground
    add("soccer.131", GUIDE + "cityground_top.jpg",
        1100, 640, 34, 102, 985, "ae03a289b444da1f2f7fed58292d3160b5606335362426b7d4b0878e8794a7d4");
    // Selhurst Park
    add("soccer.135", GUIDE + "selhurstpark_top.jpg",
        1100, 640, 0, 124, 1100, "e70a6abceeddc73f226f46acda63b68241f9a380d6d53908e1c3c1b097457745");
    // Elland Road
    add("soccer.190", GUIDE + "ellandroad_top.jpg",
        1100, 640, 0, 120, 1100, "e1103f891af4a30eddc4b3f3573d9da0d5164e61b19e6ecdd1b4fd452576bf60");
    // Anfield
    add("soccer.192", GUIDE + "anfield_top.jpg",
        1100, 640, 0, 156, 1100, "c179bf89c8148fb5e3bdf77354620eb56a51fc0b005b2c8d10c1679ba87b6dcc");
    // Stadium of Light
    add("soccer.194", GUIDE + "stadiumoflight_top1.jpg",
        1100, 640, 0, 135, 1100, "782d2eec8b170181f1778272b49277f70ae37cc59fe757dc7faabc735f22ae63");
    // Portman Road
    add("soccer.257", GUIDE + "portmanroad3.jpg",
        1400, 1050, 0, 220, 1400, "47a3cd57d7dc245dab015a16ab96ad94f9239495d19289ab0842ee9e47846baa");
    // Craven Cottage
    add("soccer.279", GUIDE + "cravencottage_top.jpg",
        1100, 640, 0, 204, 1100, "2a7915079e8b2f40a984eb8de454044e74074fcdbdc446e2ecc3f6e27b67ad75");
    // BORUSSIA-PARK
    add("soccer.1541", GUIDE + "borussiapark_top_o.jpg",
        1100, 640, 0, 191, 1100, "b755dc12899694690f94347eb3d1f9c30019a95d09d9b870a9e46176c533aaaf");
    // Spotify Camp Nou
    add("soccer.1625", GUIDE + "campnou_top.jpg",
        1100, 640, 0, 225, 1100, "052004523891d3b63ea74c1d4b3a579fd79b79aaa7530c6905b9436f6bb61b8f");
    // Coventry Building Society Arena
    add("soccer.1680", GUIDE + "ricoh_top-1100x731.jpg",
        1100, 731, 0, 244, 1100, "be1f72ddbaac23268fe8836b35e6db113cb403c3487e90bd5a1dbf52096f2b9b");
    // Allianz Arena
    add("soccer.1935", GUIDE + "allianzmunich8.jpg",
        1400, 788, 0, 190, 1400, "4f3b9508af476181468974e9d4dc79df52278ba431fc67148a75f09b8d68ee59");
    // Emirates Stadium
    add("soccer.2267", GUIDE + "emirates_top.jpg",
        1100, 640, 0, 177, 1100, "a36ce0d56915e51e9072308e36c3db5ca5ac9ad86fdbad419f3dbd8bcdf81d42");
    // Parc des Princes
    add("soccer.2271", GUIDE + "parcdesprinces_top.jpg",
        1100, 640, 0, 144, 1100, "f0069e288d06991eb7ec20fea7611ab88ecd8277a80cb74243617ec51d3579d7");
    // Roazhon Park
    add("soccer.2323", GUIDE + "roazhon_top.jpg",
        1100, 640, 0, 147, 1100, "5fbb8da458ec6eab7b86cf905e92ec393dd127aa5b08e2ecda6b473a82c004d1");
    // Stade du Moustoir - Yves Allainmat
    add("soccer.2332", GUIDE + "yvesallainmat_top-1100x757.jpg",
        1100, 757, 0, 214, 1100, "3b4ee68e2483de147996e303c26d18122f72f0aec92ccfe98a1e03a5a9c614a4");
    // Estadio La Cartuja
    add("soccer.2781", GUIDE + "cartuja_top.jpg",
        1100, 640, 0, 128, 1100, "29c0ed242def4044fbcf8bdb4433c064a1c61fefb347b131c35a842576dd55c2");
    // Stade Raymond Kopa
    add("soccer.3369", COMMONS + "d/da/SCOHAC.JPG",
        2048, 1536, 0, 180, 2048, "943abf8cac5f245ebd7b965127601315c1c451becb3be0a29eb6d057ea4f4078");
    // PreZero Arena
    add("soccer.3697", "https://www.stadiumguide.com/wp-content/gallery/rheinneckararena/rheinneckararena1.jpg",
        800, 450, 0, 90, 800, "f18789ba191cd7334c7ee0203811dc57fbb77c928bef00af67fa039528aff046");
    // Home Deluxe Arena
    add("soccer.3845", GUIDE + "benteler_top-1100x714.jpg",
        1100, 714, 0, 224, 1100, "1eb0297924b9d70f69b66ab3ab400124f4b8d853943228905f8d9dd8d5d1d250");
    // RheinEnergieStadion
    add("soccer.3857", GUIDE + "rheinenergie_top.jpg",
        1100, 640, 0, 177, 1100, "0d72893252cc17466e3a9b3de1f279ca200404290778e3a64f1382919fd60d04");
    // Etihad Stadium
    add("soccer.4036", GUIDE + "etihad_top.jpg",
        1100, 640, 0, 157, 1100, "2d81f8569f34d4f1f0bacc101f8d3d3a680bab42f0e1d101ab77d281833e6746");
    // Estadio Coliseum
    add("soccer.4154", GUIDE + "coliseum_top1.jpg",
        1100, 640, 0, 193, 1100, "474f1ef30ef50352f6bb4306dc90b0514d881b9a79f2fc886b6015fa17639851");
    // Red Bull Arena
    add("soccer.4237", "https://www.stadiumguide.com/wp-content/gallery/zentralstadion/zentralstadion1.jpg",
        800, 283, 0, 44, 800, "a5f36a13584f4b39e653ac9e1a4067f4619abaf420ddd66adac7d8698493ae80");
    // New Balance Arena
    add("soccer.4253", STADIUM_DB + "ita/gewiss_stadium/gewiss_stadium13.jpg",
        1605, 1000, 0, 198, 1605, "73a18b38229ef3b488c82a03a47332b9c844380c4c81fd04363dfb7bb8de112a");
    // MEWA ARENA
    add("soccer.4450", GUIDE + "mewa_top-1100x735.jpg",
        1100, 735, 0, 220, 1100, "4699a1b6bce09a7b58fbc699e5a9cea95b564b85b7a0b3b404301f7399535792");
    // Stade Francis-Le Blé
    add("soccer.4618", GUIDE + "francisleble_top-1100x669.jpg",
        1100, 669, 0, 162, 1100, "0d50a4eeaabd2d1d38aa05f0b65b1d53ed3cd0ea9a62b78d786e5cac10d4bd3b");
    // Estadio de Vallecas
    add("soccer.4645", GUIDE + "vallecas_top.jpg",
        1100, 640, 0, 174, 1100, "5839c459ec0b47da2c5fd88edb48fc75001b9928e8894798dbd48c63a0b3df5f");
    // MetLife Stadium
    add("soccer.4727", STADIUM_DB + "usa/meadowlands_stadium/meadowlands_stadium17.jpg",
        1400, 943, 211, 335, 1160, "a7233e1a047ec801adae74b0a3eba1b6e4527594cdb67e477da451b5fd7190a6");
    // Stade Océane
    add("soccer.4844", STADIUM_DB + "fra/stade_oceane/stade_oceane18.jpg",
        1334, 1000, 0, 308, 1334, "6cf256ae5c9a2aa0d77a9cd79a27370ce266d67948f4c2549bd7f7a08b419ca1");
    // Mapei Stadium
    add("soccer.5275", STADIUM_DB + "ita/stadio_giglio/stadio_giglio24.jpg",
        1600, 352, 0, 0, 1600, "dad81c08883699c6a29cf8a9acb26974b53b25a77af6632808d042553d9edebe");
    // Allianz Riviera
    add("soccer.5324", GUIDE + "allianzriviera_top.jpg",
        1100, 640, 0, 177, 1100, "0af568d244265eb59e63efdaf3d2498a2131736a3472cfe65e68950c12081256");
    // Giuseppe Sinigaglia
    add("soccer.5934", STADIUM_DB + "ita/stadio_giuseppe_sinigaglia/stadio_giuseppe_sinigaglia30.jpg",
        1778, 1000, 0, 220, 1778, "12179ad23345661aa8b8bf3261e1e4c17d7b94a71d64184c3fa2cc8a1a648303");
    // Vitality Stadium
    add("soccer.6020", GUIDE + "deancourt_top.jpg",
        1100, 529, 0, 57, 1100, "ed79464b022daf7a7fe3bd8494aa74b122d999bcbfb100b82df6b8b507c94cb4");
    // Groupama Stadium
    add("soccer.6499", "https://olvallee.twic.pics/wp-content/themes/olvalleetheme/assets/images/stadium-inside.jpg",
        1000, 667, 0, 222, 1000, "cd363e0e3b92f2f2efa62b265ab0c911cdcbd08b1476cf19156cac5a9f9f0ff3");
    // Puskás Aréna
    add("soccer.8121", "https://editorial.uefa.com/resources/02a9-2198c07fc2a5-41d4a13d4dff-1000/format/wide1/paris_saint-germain_v_arsenal_fc_-_uefa_champions_league_final_2026.jpeg",
        988, 556, 0, 139, 988, "9f217751643031a94638186f66f0cc596055c69b51b48a322f44f18d6361821e");
    // WWK Arena
    add("soccer.9608", GUIDE + "augsburg_top-1-1100x679.jpg",
        1100, 679, 0, 172, 1100, "6b218d3d964317a1d92c99ceecceb3d028207fae87678036242f8d136e49db0f");
    // MHPArena
    add("soccer.9656", GUIDE + "mercedesstut_top-1100x746.jpg",
        1100, 746, 0, 248, 1100, "9397db1871f5668d05675e23fafabe0afb528904d14acc3050b87a46dfbf525f");
    // Gtech Community Stadium
    add("soccer.9658", STADIUM_DB + "eng/brentford_community_stadium/brentford_community_stadium05.jpg",
        1920, 1279, 0, 369, 1920, "9a662b4e4c7f12f549f6b5cb0f05629ad7729d9cd25f80438649e399911513dd");
    // Mestalla Stadium
    add("soccer.9659", GUIDE + "mestalla_top.jpg",
        1100, 640, 0, 213, 1100, "6cdd2ca4a55e01466715df84cefd6e4b6577d9f55127d1d2c1514c8e3e6e01af");
    // Estadi Ciutat de València
    add("soccer.10018", GUIDE + "ciutat_top-1100x740.jpg",
        1100, 740, 0, 123, 1100, "1779f3c2605f6192c18a3d851e5687e5ecbdc09808a4f12c99629794cfa5f2f8");
    // Weserstadion
    add("soccer.10021", "https://www.stadiumguide.com/wp-content/gallery/weserstadion/weserstadion3.jpg",
        800, 600, 0, 157, 800, "eae8ac7d3f1b6d1d124922b27d26447729d1d6af59067a07fc1b8d75c95b6c6c");
    // Mendizorrotza
    add("soccer.10022", GUIDE + "mendizorroza_top.jpg",
        1100, 640, 0, 90, 1100, "108763a61a17fc8e8ec4082ae6aab1521a3d61110cc679a2a6f3462d0672c79a");
    // Signal Iduna Park
    add("soccer.10344", "https://www.stadiumguide.com/wp-content/gallery/signaliduna/signaliduna13.jpg",
        1100, 619, 0, 131, 1100, "fe7fd3535bec9a56a41e6bca795cb59686b625bb66b50764a4d88d68747edf94");
    // American Express Stadium
    add("soccer.10378", GUIDE + "amex_top.jpg",
        1100, 640, 0, 115, 1100, "d691da131cb8cbee09a742ad884ebc62452f106ceaf00c8e60cd6b6ea156dc3e");
    // Olimpico
    add("soccer.10409", GUIDE + "olimpico_top.jpg",
        1100, 640, 0, 144, 1100, "a86d5db3572efba5769cb83bbe8bf364d1b03bd9e7c082bbd35375188e45aa87");
    // Stadio Benito Stirpe
    add("soccer.10439", STADIUM_DB + "ita/stadio_benito_stirpe/stadio_benito_stirpe15.jpg",
        1333, 1000, 0, 262, 1333, "0efe98af2b133ac434c88f48a5b367190fea61db40fefd92d3fc4d4af4847418");
    // Ennio Tardini
    add("soccer.10548", GUIDE + "enniotardini_top.jpg",
        1100, 640, 0, 120, 1100, "2694d0b9d1e37a14e72755c058ddb38d12965c086e83867e2044eacb8fe0e585");
    // Riazor
    add("soccer.10626", GUIDE + "riazor_top.jpg",
        1100, 395, 0, 41, 1100, "06b67f70d572714db6891122c049702af1c2de2365a4824bd5b8e87880236339");
    // Balaidos
    add("soccer.10627", GUIDE + "balaidos_top1.jpg",
        1100, 680, 0, 160, 1100, "e73f6204a37fa9512aba3772fb55e3708626fcd0e991d434c71467370b265d6f");
    // Ramón Sánchez Pizjuán Stadium
    add("soccer.10628", GUIDE + "ramonsanchez_top.jpg",
        1725, 640, 0, 93, 1725, "5a862136693db1eaa758c74d5cac61143facb95acc41b38e6c23e2ea332138c6");
    // El Sadar
    add("soccer.10629", GUIDE + "sadar_top-1-1100x655.jpg",
        1100, 655, 0, 138, 1100, "d5bf03df6a1c8fa9f718e4185e8fd343da22a68c8336bbd9f076d416a7e20e9d");
    // Santiago Bernabéu
    add("soccer.10630", GUIDE + "bernabeu_top1-1100x761.jpg",
        1100, 761, 0, 247, 1100, "15399a73f63d1d921c563232b52fa8586cf284cd585243597c10899b0beb2ead");
    // Reale Arena
    add("soccer.10631", GUIDE + "realearena_top-1100x711.jpg",
        1100, 711, 0, 160, 1100, "26a27bf1ba1d320a93d821c8116fb578f0ced1d112b21b5158385788044e8949");
    // Riyadh Air Metropolitano
    add("soccer.10633", GUIDE + "wanda_top2.jpg",
        1100, 640, 0, 191, 1100, "cfc530edee6c08468957f77dfb65ed46cb59f90d0bd430bd0e53160a63f548cc");
    // La Rosaleda
    add("soccer.10638", STADIUM_DB + "esp/la_rosaleda/la_rosaleda29.jpg",
        1600, 1200, 0, 240, 1600, "66b07b220c27e75204c346f98d3b634a394d383ace30aaece8235dc936237a24");
    // Stadio Pier Luigi Penzo
    add("soccer.10688", STADIUM_DB + "ita/stadio_pierluigi_penzo/stadio_pierluigi_penzo15.jpg",
        1600, 1200, 0, 340, 1600, "31fb01d4a39bc40fe5f590c3cee1a24e672ecbbf42c8100cfffe3ad9e812b75a");
    // Stadio Luigi Ferraris
    add("soccer.10689", GUIDE + "luigi5.jpg",
        1400, 1050, 0, 118, 1400, "dc5eab128ff81bfb5debe8c9c19431c09663180e214d12aee7edc1d82013f41e");
    // Stadio Olimpico Grande Torino
    add("soccer.10716", GUIDE + "olimpicoditorino.jpg",
        1100, 640, 0, 186, 1100, "ef011e8ae3f84eef52d9df331995c4304694865976ff6d897190413a60b3e473");
    // Stadio Diego Armando Maradona
    add("soccer.10717", GUIDE + "sanpaolo_top1.jpg",
        1100, 640, 0, 80, 1100, "0d1c11134b2344ebf084c5501225efec1d17e23b2df45b045502950422d6f214");
    // Stadio Artemio Franchi
    add("soccer.10720", GUIDE + "artemio_top1-1100x619.jpg",
        1100, 619, 0, 133, 1100, "d27542826127a50d9ada9dce0449e0545ea7b3610863bc46abd384d8cd5a0ca9");
    // Via Del Mare
    add("soccer.10721", GUIDE + "viadelmare_top.jpg",
        800, 600, 0, 121, 800, "ee3c50f268f63bf53e84b18786d2ce56e32d98455c47311045a1883f72f71bcf");
  }
}
