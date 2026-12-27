package tv.sportdeck;

import java.io.*;
import java.security.*;
import java.util.*;

/**
 * The saved key is always the original franchise code and year. Only reviewed bytes can replace its
 * artwork. The reference is not a preview when a reviewed edition exists.
 */
final class SeasonMarks {
  private SeasonMarks() {}

  static final String HORNETS = "https://cdn.worldvectorlogo.com/logos/new-orleans-hornets.svg";

  private static final class Catalog {
    static final Map<String, String> sources = new HashMap<>(), hashes = new HashMap<>();
    static final Map<String, String> night = new HashMap<>(), designs = new HashMap<>();

    static void dark(String code, int start, int end, String url, String hash) {
      hashes.put(url, hash);
      for (int year = start; year <= end; year++) night.put(code + "-" + year, url);
    }

    static {
      dark(
          "CHI",
          1967,
          2026,
          "https://cdn.nba.com/logos/nba/1610612741/global/D/logo.svg",
          "af76ea3655616419cef22e7712447b92415941f7a13535bf23ba882aeef8d8bd");
      dark(
          "GSW",
          2020,
          2026,
          "https://cdn.nba.com/logos/nba/1610612744/global/D/logo.svg",
          "ff531861aaf7887c536b4955a6258ea782e412c84988cb1261b0f4bde27d593f");
      dark(
          "MEM",
          2018,
          2026,
          "https://cdn.nba.com/logos/nba/1610612763/global/D/logo.svg",
          "c8f6ece64ffcb93fe86a244504913fb22eec77cc3a123cc0ee30a6c9918180f6");
      dark(
          "MIA",
          2000,
          2026,
          "https://cdn.nba.com/logos/nba/1610612748/global/D/logo.svg",
          "2de9cfbd3b7fa83acc49e4db00e4aa3b1ca1f5293c9107f319933a39e1283a0e");
      dark(
          "NOP",
          2024,
          2026,
          "https://cdn.nba.com/logos/nba/1610612740/global/D/logo.svg",
          "47f23ead782f2b09c7a8c620532b4f273d2d2383607e44727d75d41545d10c71");
      dark(
          "OKC",
          2009,
          2026,
          "https://cdn.nba.com/logos/nba/1610612760/global/D/logo.svg",
          "a428b6da0aa24724983430634cd23c273212b863e10af1e6f6812340092de5f1");
      dark(
          "POR",
          2018,
          2026,
          "https://cdn.nba.com/logos/nba/1610612757/global/D/logo.svg",
          "17c2e2db282b4b5a01fa96e9b098042738ba40dcd541bad4266a07d3ed536eca");
      dark(
          "SAS",
          2018,
          2026,
          "https://cdn.nba.com/logos/nba/1610612759/global/D/logo.svg",
          "55cd2f4bc10e40ff5b5d84e6ef3affd083cc1c2b160fdabf83edea0c603d7fe5");
      dark(
          "UTA",
          2026,
          2026,
          "https://cdn.nba.com/logos/nba/1610612762/global/D/logo.svg",
          "739f7390391806ce20a615992cef163f397764759a9012b8bf5ae28f8b4dfaaf");
      for (String line : ART) {
        String[] f = line.split(",");
        hashes.put(f[3], f[4]);
        designs.put(f[3], f[0] + f[1]);
        for (int y = Integer.parseInt(f[1]); y <= Integer.parseInt(f[2]); y++)
          sources.put(f[0] + "-" + y, f[3]);
      }
    }
  }

  // These URL identities are pinned to the reviewed artwork in Web and LogoCache.
  static String design(String url) {
    String key = Catalog.designs.get(url);
    return key == null ? "" : key;
  }

  static String preferred(String original) {
    if (!HistoricalTeams.allowed(original)) return null;
    return Catalog.sources.get(original.substring(original.length() - 12, original.length() - 4));
  }

  // Pick a single candidate before reading either cache. Never race the small white-page
  // thumbnail against a reviewed transparent mark, including on a cold or failing connection.
  static String source(
      String reference, boolean dark, java.util.function.Predicate<String> failed) {
    String night = dark ? night(reference) : null;
    if (night != null && !failed.test(night)) return night;
    String standard = preferred(reference);
    return standard != null ? standard : reference;
  }

  // A year-specific key stays stable even when a remote PNG is replaced or expires.
  static String resource(String url) {
    String flag = FootballCrests.flagAsset(url);
    if (flag != null) return flag;
    String mark = CompetitionMarks.resource(url);
    if (mark != null) return mark;
    if (!HistoricalTeams.allowed(url)) return ClubMarks.resource(url);
    return "nba_"
        + url.substring(url.length() - 12, url.length() - 4)
            .replace('-', '_')
            .toLowerCase(Locale.US);
  }

  static String night(String original) {
    if (!HistoricalTeams.allowed(original)) return null;
    return Catalog.night.get(original.substring(original.length() - 12, original.length() - 4));
  }

  static boolean vector(String url) {
    return url != null
        && (url.startsWith("https://cdn.nba.com/logos/nba/") || HORNETS.equals(url))
        && Catalog.hashes.containsKey(url);
  }

  static boolean allowed(String url) {
    return url != null
        && (url.startsWith("https://i.ibb.co/")
            || url.startsWith("https://i.imgur.com/")
            || vector(url)
            || url.startsWith("https://a.espncdn.com/i/teamlogos/nba/500/")
                && url.endsWith("?v=20261226"))
        && Catalog.hashes.containsKey(url);
  }

  static void verify(String url, byte[] data) throws IOException {
    PrizeArt prize = PrizeArt.lookup(url);
    String expected = prize == null ? ClubMarks.digest(url) : prize.digest;
    if (expected == null) {
      if (!allowed(url)) return;
      expected = Catalog.hashes.get(url);
    }
    try {
      if (!expected.equals(RuleFile.hex(MessageDigest.getInstance("SHA-256").digest(data))))
        throw new Web.MissingImage();
    } catch (NoSuchAlgorithmException e) {
      throw new IOException(e);
    }
  }

  // Code, first and last closing years, PNG, reviewed SHA-256. See docs/SOURCES.md.
  private static final String[] ART = {
    "ATL,1969,1969,https://i.ibb.co/MR2WyQ2/atl1969.png,ae45033428b5badd77a22307e87afbec4abcdc0c3d40b432180167a04eb2d84f",
    "ATL,1973,1995,https://i.imgur.com/3cWQdf2.png,ee66af4ba6223e779860cc46d64861352fdd5a1db42dc12dcf9993584bff647a",
    "ATL,1996,2007,https://i.ibb.co/gZqcz36/atl1996.png,15cf6680329b311480d4e9ab34d193248eac751df28891209f6d68e2871925ac",
    "ATL,2008,2015,https://i.imgur.com/ZNYnFOt.png,6b29eeaaf471940497464a03e827772f1f77c6e1f581dc071ad44521d45205b2",
    "ATL,2016,2020,https://i.ibb.co/cwqs7TY/atl2016.png,7d35cc7d75ba296d84625a9a4f8c669fcf116f3c04ab45e76dc414ae8a631cb0",
    "ATL,2021,2026,https://i.imgur.com/i1TZWrw.png,e67c9841a033dda34a3ff97a9b51bd79a3fd4b92604c4d5531530d59213907bc",
    "BAL,1964,1968,https://i.ibb.co/stZp3cS/bal1964.png,83fe407df0053a2ea637a1749493a99a62cf9cd8d057e4e8d0eb8f301772be8d",
    "BAL,1970,1971,https://i.ibb.co/T0Nn64p/bal1971.png,f2f97aa396a782b5a7f194b64d2c1f6347f57884a53f41ffc0790ea5fdb4ea06",
    "BAL,1972,1972,https://i.ibb.co/KxwrBLb/bal1972.png,52f27c0e048ac4cefbf899d77c30fc33bc2cbd5b32274891e28ac69e5c3a8ab2",
    "BAL,1973,1973,https://i.ibb.co/bLPHZxK/bal1973.png,fe864174eefb049b8beef46c2fcd10d50c6838c3547c4390f2c31e566f638e61",
    "BOS,1947,1950,https://i.imgur.com/H94UWlD.png,2c04d9ad98ffecd9db676eab864d7ac0e9e7b4b00a703cbeb03a9ca1eb7781fd",
    "BOS,1951,1960,https://i.ibb.co/d5T2N2m/bos1951.png,183b6cfff291dd5e8c6198e7e25003862a31c96acec7a13122face1633d303f4",
    "BOS,1961,1968,https://i.ibb.co/gMJ6fCK/bos1961.png,60e001c252602489c213218c986e03e3e8db0f2d67dc9060b099dc03395c5ddd",
    "BOS,1969,1976,https://i.imgur.com/FfbLfgd.png,a7906c76a71a5f93b92f498fe3fe95bf0e6b9b1d2a6fd913c8885127795b9623",
    "BOS,1977,1996,https://i.ibb.co/sv4n0CR/bos1977.png,51d2a7a7ba10acb9dbab25648f872a9f40a28c2f6250c60703dd4eb9f825e68d",
    "BOS,1997,2026,https://i.ibb.co/FVBSdzj/bos1997.png,d9815831469558eb42a62d9e318295b67c1a0a5ddf89664e2f51d5a44a67252c",
    "BRK,2013,2026,https://i.imgur.com/lDrufi8.png,ce46a6130561108f9b44f3515a72ff4f5f69928d3a3e6a5170a2ed7461445897",
    "BUF,1971,1971,https://i.imgur.com/cNE59IX.png,bd5f87f70be9244411c0e7a92a30a0f3446933a7dc08c33c117ad8b9e7f78059",
    "BUF,1972,1973,https://i.imgur.com/WUMBZkx.png,663d080c54a71f3b52327ff0f63e51a0996d9acfaa7516b449f007e8340aeb60",
    "BUF,1974,1978,https://i.ibb.co/9vWHPt1/buf1972.png,bf9ef81ee05728578707628608bc12a24c7bdea5c5912042bca631d7c0bfa6ce",
    "CAP,1974,1974,https://i.ibb.co/dJBRT3H/cap.png,963a5a50a8a0f8db0692d942f86e7f40a6c7625253db46ea30d23f793c9e2318",
    "CHA,2005,2007,https://i.ibb.co/sbwBPkc/cha2005.png,6bd7afae46595beafbc066f6c6fba627a460b78770a231637d31d029076d4032",
    "CHA,2008,2012,https://i.ibb.co/bgT3MdP/cha2009.png,17703db4c09734996a977da6596cb1bcda3d2b1cb87319ac75ffa42621269d96",
    "CHA,2013,2014,https://i.ibb.co/HHXZy5v/cha2013.png,1328498c780cdec2190e3aefe2fd618aa38d7385ff307d6d030e0fccbfa63104",
    "CHH,1989,2002,https://i.ibb.co/fMPCZQD/chh1990.png,b2ca66a6c19dbbe7bfe69b4cf61a222677edca125b3d48d5480afae644dec1e8",
    "CHI,1967,2026,https://i.imgur.com/Nulx9UE.png,ea268c9da10b915d82fd6bf6954160037bf08e782d1b9b58dbb6d3946c145c47",
    "CHO,2015,2026,https://i.ibb.co/1b4hp0F/cho.png,ca41da66641211370e49c0b52119ea4fb8f953596c2ddfc12c41d5dc52a7e30b",
    "CHP,1962,1962,https://i.imgur.com/CirXlth.png,a3e8384622fa3d7a89a29e83dd6f8f70b9cf673fb021cf8a588c429ecb3e4f07",
    "CHZ,1963,1963,https://i.ibb.co/NYM5kpR/chz.png,a50b31ec85e7c9442f2965f032604709a16f791858a13ff9000612e9cb4e410b",
    "CIN,1958,1971,https://i.ibb.co/ZcvBVdB/cin1959.png,deecc5977f67dc6e72289e1a164797e814ad3257f39988e74447b7f1ee514d4c",
    "CIN,1972,1972,https://i.ibb.co/s23zvPt/cin1972.png,90ffe841e837e55631c651844618ce2b87023e59368802e5f5fbbcf81db6fc1c",
    "CLE,1971,1983,https://i.ibb.co/jwrfQzF/cle1971.png,fbc33c9a694a58e24c759af001b590b9d266b821ca7094826b05b9cb5bd0b7bf",
    "CLE,1984,1994,https://i.ibb.co/z7zvmQx/cle1984.png,2b433cf9ef236c86c4a19fff9458019a7c75e705a353001e5f1b36f0b1eaa9fd",
    "CLE,1995,2003,https://i.ibb.co/z6z89y0/cle1995.png,411c1be0371cb2de2b503daefb70cc565921353799ef5a2eca6a23d9e3d7f197",
    "CLE,2004,2010,https://i.ibb.co/K9bDndh/cle2004.png,a9e6154b27c38387d48358e5d292d21041c7029540730d8d6fbfb16adbd2dd78",
    "CLE,2011,2017,https://i.ibb.co/5hBpjT7/cle2011.png,778d866b0ad92141bc0a7d9188aa9890132adb59f8d9e2c684899390a5831360",
    "CLE,2018,2022,https://i.ibb.co/b3sKtb1/cle2018.png,fb93243faf50a89a055a0b02eb4f059d5bebdf0d7f85439a3ddf65a0f8f84ded",
    "CLE,2023,2026,https://i.imgur.com/9xq1vir.png,52b7aeb0a71093faa7ef2cd40d042c2d48ed90809c58d0aad5dc67adbdb5fbfe",
    "DAL,1981,1993,https://i.imgur.com/onl5325.png,9cfe56626a363d4cd89a3107ab7835ae2194ed247e98e3911c93054797739ec8",
    "DAL,1994,2001,https://i.imgur.com/3gFYWmc.png,aab08e35feeb68abd43cfe711ddaf02aa467c0e7dff46242815106ebb04fc06c",
    "DAL,2002,2017,https://i.ibb.co/kmfrYFC/dal2002.png,ee1c479f3960db353e8d0b48d349247d5801ccbe61bbc18a681d6859a85ea24f",
    "DAL,2018,2026,https://i.imgur.com/OGDsVKN.png,402e88ce03831ecea199a5a7ffd466369c1649836bdf54afcb2968bfbd992fd2",
    "DEN,1977,1981,https://i.ibb.co/9VGgW5L/den1977.png,746b58fb32d15889f26719bc26dbb655eae7f4f053075b1f5b423d66c9817b72",
    "DEN,1982,1993,https://i.ibb.co/PZW4zFn/den1982.png,c7164210b330a076c6e5baee4d90ebba1eb5e7b1ee4a0c1d4c9d048ccacca17c",
    "DEN,1994,2003,https://i.ibb.co/8XM9VgV/den1994.png,343a0c3db20db3188ff182ae760e2185c96a6c59e2fea058fca430db61fc2826",
    "DEN,2004,2008,https://i.ibb.co/3d6t9tv/den2004.png,24aee8b56d53966fb051e22a65ead5f647513bd1328f762be2bec8f9e0b5c43c",
    "DEN,2009,2018,https://i.ibb.co/yNyk75c/den2009.png,1d540c2b3ec4cb37b6c4c903a7d1e4b2ac0efced4c91315ef0d91f1239e5b919",
    "DEN,2019,2026,https://i.ibb.co/Qv0PSf2/den2019.png,02739e1d04c9c550842b3ef8d4f1617a6eb5ce9770ece191ab1b898888704116",
    "DET,1958,1971,https://i.ibb.co/q7yyk1z/det1958.png,4e14cbd296e75a94fe4aafe028bdf4b1abbb3bded832418cdf6a63c094a7e300",
    "DET,1972,1975,https://i.ibb.co/dPNQXmC/det1972.png,f7e25888b958ccda58a7a43699d7535bca7a179cdd6ec06710e9e8e85927b076",
    "DET,1976,1979,https://i.imgur.com/Pm213ow.png,d69a5db02fe20df50c8222c8077440ba5443ed9d3f9439f94493c1242acc02fb",
    "DET,1980,1996,https://i.ibb.co/CwMRLbn/det1980.png,1609928aceaa938d3fe4ba3a6a940a85c7bd5efda9ef0cb9619c99f7d3da653d",
    "DET,1997,2001,https://i.ibb.co/f1cc1CT/det1997.png,8dd9530c9fcbef524e54e3c364324aadbe771d25e67124352f7bf4044d1c562b",
    "DET,2002,2005,https://i.ibb.co/0cmFqkq/det2002.png,411fbbeecb2ad9f6353b44849a26bdf965b7651cfb6ad8fb2dcd048ff8a87c83",
    "DET,2006,2017,https://i.ibb.co/FJ8yCLC/det2006.png,1cac02f63dfc58945dc45fa41e0c2da47ef587016724d2c6080c23adf05dc6a3",
    "DET,2018,2026,https://i.ibb.co/0VbJpVJ/det2018.png,3a0ba37fcf5ae9300177cbb7a078b8e3e08b4e3cc811631b0392928388065cca",
    "GSW,1976,1997,https://i.ibb.co/M6mjPDF/gsw1976.png,0667a869d16d291e2a1d891c463c42cde293b205a0d1809bedfba40a041d3fca",
    "GSW,1998,2010,https://i.ibb.co/BjtThbQ/gsw1998.png,c918570f6ec715db99c6244f466ac991584f3ae48ed3003a83831dbc01a3c9fb",
    "GSW,2011,2019,https://i.ibb.co/V9wRMC1/gsw2011.png,35c2e398b3312e801c14bfda44f1e92a54e6bd544ba2c90805b53518045345f0",
    "GSW,2020,2026,https://i.imgur.com/lPL67qh.png,329e56472dab72b15ded4b602b30fa4046e6038df5f533bd884b28a89c2f0728",
    "HOU,1972,1972,https://i.ibb.co/CBf9Y3y/hou1972.png,31dbf0fb67dca052c2006ccdd12e89938550605c0dead29196bb12a221a69fde",
    "HOU,1973,1995,https://i.ibb.co/86TvtNF/hou1973.png,0b8c9c4d2615f21aa9b88b05e67c455abf824ac1c1f6b0f3c6a1b6c01508a4aa",
    "HOU,1996,2003,https://i.ibb.co/1KvsR4Z/hou1996.png,b7bce32b9dad6eaa719fc5a2b6cd8d56d8b47f7f4a74dc08156de7fa435545ea",
    "HOU,2004,2019,https://i.imgur.com/xKSlvFo.png,0253dfb6bc1ba3ee6d18104e5d3b2498ccb7017680e01a56a45ba10438ae6db0",
    "HOU,2020,2026,https://i.ibb.co/vVMFz5t/hou2020.png,cffb03a313e85d14c9351adbd0fc7bad77764852b4ac9462710de4c97bdf6c30",
    "IND,1977,1990,https://i.ibb.co/tb138QC/ind1977.png,da334d5d31d7b2ae22f331cac47ea31cfdf0fd3842015160734224eb6316543a",
    "IND,1991,2005,https://i.imgur.com/bga5d2C.png,037faacd6570aac633a17c32881e35383847af211647674fcfb5447aeb19d1b6",
    "IND,2006,2017,https://i.imgur.com/EzI4oZC.png,ac7a2ce89b0fb5624956a280d91b6a471dfb7ceaf22bdeb8b02b7a1567a2beac",
    "IND,2018,2026,https://i.ibb.co/5cZHSvM/ind2018.png,5f951fa531cc395c5cfe16dca39b83f6ffc05abf92a9cd50de6485afeb36d6f5",
    "KCK,1976,1985,https://i.imgur.com/PwatZHe.png,2d764871a1a5a6b6a5c043a8b1d6aea01ece53e4390bbefa366662960a93f162",
    "KCO,1973,1975,https://i.ibb.co/6R0gpp9/kco.png,4c70e610652b2399533247d394f7d89e64384ff41e2d3c37e31a9bfa0af72a75",
    "LAC,1985,2010,https://i.ibb.co/fYdKZCH/lac1985.png,0c5cf94c63e14254b0a42501712eb37c476a22e8ff28b3076b064e19ea0cb1ba",
    "LAC,2011,2015,https://i.ibb.co/gm7B3vm/lac2011.png,f51a3130908358d8ed7580a4242fd21263ea45f00c4c1d809f7f8cb74b214306",
    "LAC,2016,2024,https://i.imgur.com/3WRLhVA.png,16a719eae534388460f7b11953785427c384ca8fd65762e0011a5ebae273e80f",
    "LAC,2025,2026,https://i.imgur.com/3M071Cv.png,1585fb9cf0d922b98bf5c078f93000974e6430a5d7b974c7addbb4e896f83c80",
    "LAL,1972,1975,https://i.imgur.com/5rcKfie.png,94d4b69ec9b13266fb70f3499205cb70828a78a119ea8cb80b4ba5dec0fcefc1",
    "LAL,1976,1999,https://i.ibb.co/c3yDsF6/lal1977.png,97baf5e438b46a7fbaa46e66681ad1b0a8b26ed5028a8e83a07c44f7ade9bb21",
    "LAL,2000,2023,https://i.ibb.co/TbMMKSd/lal2002.png,b77a121da54059365d518256736c2b94914b269e3f763830cc95c8a71d82e4a4",
    "LAL,2024,2026,https://a.espncdn.com/i/teamlogos/nba/500/lal.png?v=20261226,82fda3df51058c5aad8a52123868f43959017be0c39c886e9aefbb77e6c69c89",
    "MEM,2002,2004,https://i.imgur.com/gbHjNgx.png,30dd2b607c2fa5615798a09e970aaeacd29585bcfd073e1639acee31df8d88bc",
    "MEM,2005,2017,https://i.ibb.co/XFm2tGN/mem2005.png,0629e02ec775d9aaa2dd63f866fbb36c827faf0661be267f5889d6eb0e9c1bf6",
    "MEM,2018,2026,https://i.imgur.com/8A1a3zw.png,9cdfffd6cf1bb33fe188379e7c1ec6761321c1a5fd46562bd7cf59acfc7811da",
    "MIA,1989,1999,https://i.ibb.co/kMSb1dp/mia1988.png,583650816317a22520e5d09847c9a5711a35ae4dc775abd1cac7669d3d4e3797",
    "MIA,2000,2026,https://i.imgur.com/GpjJXPd.png,201558f4efda36c303b60a6fe21fc87df0a05be6c8082e9f95b81b4d1f9ba006",
    "MIL,1969,1993,https://i.ibb.co/fMW90hT/mil1969.png,839054b69560e1e6b7913cdc22afbbb19f998198b3aff2ec9e8d8e924a6d1c3d",
    "MIL,1994,2006,https://i.ibb.co/XFg1hCx/mil1994.png,2b1fda3fc300dd7593db639ba84e1657ee3e57766f45c9ef8046edaa719e3e53",
    "MIL,2007,2015,https://i.ibb.co/m5w3zh8/mil2007.png,ff92b96cead0d412970835412539a862b77fcc8f4a52387c3f654a1f5a4f1720",
    "MIL,2016,2026,https://i.ibb.co/Mp15xCq/mil2016.png,8285fe969bda3e4eb9c338c0f995cabece035d185ea889c28ffe4b1480046560",
    "MIN,1990,1996,https://i.ibb.co/hHTjzFC/min1990.png,97ab4b01336b5cf56be831bfb4e3540549e961887be99c8e4f783bc8c0e25fa4",
    "MIN,1997,2008,https://i.ibb.co/d2WPVf0/min1997.png,b4f437ac4645e0a15bc127b986a7b8e2c2321c5b7987700a4a25112f8c6e13e2",
    "MIN,2009,2017,https://i.ibb.co/540CTMm/min2009.png,836dcd9d53cfd58bf7e63cc40d39c2c52676de23921df73f39dbd8dd03bf89fb",
    "MIN,2018,2026,https://i.ibb.co/bdsJhCM/min2018.png,fe5af1f30716e03c4f29cdd7f981c8ba864ac1f86c1d5f56ff841fd6433b2cbb",
    "MNL,1949,1960,https://i.ibb.co/sCMnkxb/mnl.png,919a0c37c5898c1f600b77ca078b8cc769ee43782861972b9a4164530f26a7e6",
    "NJN,1978,1978,https://i.ibb.co/ydXvVFX/njn1978.png,28b4d30b9d53572c1d41f66c075fefc467c5634101f403db171335e233f10cdb",
    "NJN,1979,1990,https://i.ibb.co/TYsP79C/njn1979.png,74892bd42cd23daa4c469e46acea9e6420af3ba043cb3aebffc134d0916d4134",
    "NJN,1991,1997,https://i.ibb.co/wJBbVCD/njn1991.png,658f12c6348be855eb4dfce7561179ed23d4f2f5ec83fa4bcd45dfd9380b2fdf",
    "NJN,1998,2012,https://i.ibb.co/dfNzgn0/njn1998.png,9c25bf69734fe1fe31c853e26a60c063644648ca6da80057707780f7789b76c1",
    "NOH,2003,2005,"
        + HORNETS
        + ",60c68072775db06c320d975f34960fb798429e3416bbbafd89d2899316fded75",
    "NOH,2008,2008,"
        + HORNETS
        + ",60c68072775db06c320d975f34960fb798429e3416bbbafd89d2899316fded75",
    "NOK,2006,2007,"
        + HORNETS
        + ",60c68072775db06c320d975f34960fb798429e3416bbbafd89d2899316fded75",
    "NOH,2009,2013,https://i.ibb.co/LPJKL4V/noh2009.png,6c84ddc2227e7c5a14b22b5ef86141ee72af1b783795f739304e38cc2d36bfea",
    "NOJ,1975,1979,https://i.ibb.co/894qpF7/noj.png,9d49cbe222d6ddfe15820183616cb167447b29dbdc39b70071de9cb09a3db50b",
    "NOP,2014,2023,https://i.imgur.com/vB0C6GZ.png,de8db6dd68419949b9131a4df2f59f0f2f98b62dd2c8ec3372be93c123093a9c",
    "NOP,2024,2026,https://i.imgur.com/eUddr3j.png,19ee018cec73dae566452e6a53743a175ed317a36c84eee3a0a65e8e9c6e0a51",
    "NYK,1947,1964,https://i.ibb.co/9ny8pH1/nyk1947.png,ef2d49022d28693c4de32064c7f6b2c6c01d46def36eba2fb9835caad0c3bf42",
    "NYK,1965,1979,https://i.ibb.co/ZLKtfyk/nyk1965.png,f970020e7badd7b96ed8f5cd36bbc1e962ffdde4fda7d58037a54f95ac50c04b",
    "NYK,1980,1983,https://i.ibb.co/dkdkD2S/nyk1980.png,31d96f285a1f2d022826c60fade91921cf3c990d9ac84f1f4b25314e2e0a5c3f",
    "NYK,1984,1989,https://i.ibb.co/gVNfJzh/nyk1984.png,2634b28968b5b6478cfd72783bcd5e0ac6435cbec440b65f7dcb501647e450a5",
    "NYK,1990,1992,https://i.ibb.co/vY5Ssnn/nyk1990.png,f769a4399fc56d1926eea729d2fa1b57c9918b3e5d139026780d601642e7de0b",
    "NYK,1993,1995,https://i.ibb.co/3TRkM4t/nyk1993.png,315aecf9c56ad647c3e04f08bcada87cd3bb25b1eb35805b8f246658e07bdda3",
    "NYK,1996,2011,https://i.ibb.co/WtghM23/nyk1996.png,72c0855c8f8b6ffad0c1750ed1591dca8f78eae23186dc1ad64975ea93af70cb",
    "NYK,2012,2026,https://a.espncdn.com/i/teamlogos/nba/500/ny.png?v=20261226,35d2cc3780d172d427ed9bec8300bdcb91dd1065a3e1b6b015d46bb065ea35f5",
    "NYN,1977,1977,https://i.ibb.co/3TJRd0b/nyn.png,ba08106462ed2d4cb4dcb18979bfeb62c0d7e500b17aacff2bfb9aa4143668ee",
    "OKC,2009,2026,https://i.imgur.com/fsQiSlP.png,2734d7fdb0e2c2bc1976f1efdd6cafac220b832c96c1da2807fc728eaec2528c",
    "ORL,1990,2000,https://i.ibb.co/3Wyz1TD/orl1990.png,82c1597e91908125e698a8b0d7aaac2f9996c971fb0f8117d85919d3f82d686c",
    "ORL,2001,2010,https://i.ibb.co/DC5Jbx6/orl2001.png,8013547a508dff888c06999fb03b28b26c25a468cca9c1026d37f0eb724d26f3",
    "ORL,2011,2025,https://i.imgur.com/H7YpO5e.png,1d197dcb97f7348078bec8fb21c507cd2ca7bc61e88640cefc61eb8852b2c754",
    "ORL,2026,2026,https://i.imgur.com/Nqh5vW8.png,4d013eb14e6520c88595734bc07dc1e10fd1728f204d5ebc9358d5930cd5d70d",
    "PHI,1964,1977,https://i.imgur.com/RFOQQ7d.png,8b648d2916bab9b148bc16e6504448e7a4b28d78baf63f7c260cb7ea25ffd685",
    "PHI,1978,1997,https://i.ibb.co/pPyzvT6/phi1977.png,73b0bf1504db6d7de0232bf1b889e0daafbee02571f0bd5188e9619bca1ea987",
    "PHI,1998,2009,https://i.ibb.co/gtn83VM/phi1998.png,f0a0a5ac4e87306d58fc9dfadf7da464e2767184d3bfff52ba3b86780cfcdf3c",
    "PHI,2010,2015,https://i.ibb.co/74k5HBY/phi2010.png,eae03b053d249b00f11fff4ed19c4f54d2af6b22fb91ac04d1ca73ffeb297274",
    "PHI,2016,2026,https://i.ibb.co/R2g6nkB/phi2016.png,3a335aed66abab610353bd52b40ff62c3beb6c4e45f07f827fb16e060de123de",
    "PHO,1969,1992,https://i.imgur.com/MWnKsW8.png,9722e218593d18932db9356c796c2828ea43854b0cad52b965cae4a902dc34ba",
    "PHO,1993,2000,https://i.ibb.co/n1QPYt5/pho1993.png,f82ed49e0f744662305784eeaa949fe49180fc863ff88b93db9541079a88b047",
    "PHO,2001,2013,https://i.ibb.co/my7pwcK/pho2001.png,ffb49d41c148ed3c162fecb5415c14f97f09ef4f707cf78b9d42c6183998ae05",
    "PHO,2014,2026,https://i.imgur.com/hyi60nj.png,9bc2e774662244a9ce9cdf7fcc348f0eb9427d3854fbf12e4de9ec04f85b7679",
    "PHW,1947,1951,https://i.ibb.co/68j9rbL/phw1947.png,77ebafc57f2ca1bc12408ecfc9efb5e0e027697e71cf6ff9f10a6fcbadcf3d3c",
    "PHW,1952,1962,https://i.ibb.co/DRkCH3D/phw1952.png,394d75a0c40e91ba65a29cd0bd75296e9caa262570da19fba9f2340642a6a705",
    "POR,1971,1990,https://i.imgur.com/MTiHNr2.png,fa2ddb167dba5d3ba71e58065554822388ed570e0322fe41ff612c36e7af9167",
    "POR,1991,2002,https://i.imgur.com/cHa0VSB.png,5a15fdd29524c7bcc1a76e0fde5d85c89e6d542b1613eea37e4a42292b6f5440",
    "POR,2003,2003,https://i.imgur.com/704NUce.png,74a199a47ab3827996630d78966743466d78da165806f460617ab822cd88687b",
    "POR,2004,2004,https://i.ibb.co/N6zFdkL/por2004.png,09c0961f5ba00e7cf5f68af893dedd6f876a969b4ce6d6f6dd2e9c5a2ce4b3a7",
    "POR,2005,2017,https://i.ibb.co/VxPZw3V/por2005.png,974af468cd8ca0696e5ef2c534752d0aca40b0115926a13985ab9b5a3043fb27",
    "POR,2018,2026,https://i.imgur.com/IfjmjFJ.png,89bb6ac092f26a9efc72afc0a53a79b52f7b3a789411284475f190bc6c2fc964",
    "ROC,1949,1957,https://i.ibb.co/ZX11FkD/roc.png,fc98b822d1798652dee347bb72c73115c0d9f5859c6c9e1e27b2bb7a883f9022",
    "SAC,1986,1994,https://i.imgur.com/Hyf98Du.png,e5ba2d6f6a03633f18124fe56ea24eaf49d9f933ae44c856538e59e8c4464286",
    "SAC,1995,2016,https://i.ibb.co/rpKvJh9/sac1995.png,d7808965ad2e60821b91c6aa3c3dd3de9c99c0556e0f6a3e34f52a3facfc8fd3",
    "SAC,2017,2026,https://a.espncdn.com/i/teamlogos/nba/500/sac.png?v=20261226,38728eaaf98d73d00363ee570601d64a4caa7fe2590fb0df5afb1b9129d6e20b",
    "SAS,1977,1989,https://i.imgur.com/nmTndNU.png,73e255ec5f11dc6bcde405be53f79e76b8dfa4849438ad8df3fcd3b432744048",
    "SAS,1990,2002,https://i.ibb.co/YZWsVDJ/sas1990.png,b11c16ad44cfdbcdc195763803d4375101274083ffcb77f597725108352a5fd0",
    "SAS,2003,2017,https://i.ibb.co/QcZsVCs/sas2003.png,4b2d784ffcbb73fd2fbbc22df51944a0418e4a8cc1fb40a0ef86d65f171eec43",
    "SAS,2018,2026,https://i.imgur.com/yXLRt2y.png,3dbb88f6bc03750aca63ddc0c4454f624d6cb33079a83c8b484718f5d566c5e7",
    "SDC,1979,1982,https://i.ibb.co/k8ZhR6c/sdc1979.png,ab0d429c5016f1d254fc3f4c089a3027098e21dadb8aa2e52910280592bfa711",
    "SDC,1983,1984,https://i.ibb.co/8xxcf9q/sdc1983.png,3171c981aa8f32f429cbb373ce50ef487e7baaa2f80141a01fa9b3fba8e84b52",
    "SDR,1968,1971,https://i.ibb.co/MN7W3J6/sdr.png,32e1b750005d90fa3ba8afa7786dd65142742552806fa4383186cf11d13ce80f",
    "SEA,1968,1970,https://i.imgur.com/GahKo8c.png,cecc5425e2064563cd42671f53277fa0109c887d4af406487d52e75da20998d3",
    "SEA,1971,1971,https://i.ibb.co/sJds3Zb/sea1971.png,e5ff2ff3805cc417d5d4b0a160a55076eff85b274fdb0e9be1218e0afee0a825",
    "SEA,1972,1975,https://i.ibb.co/2vY4PPQ/sea1972.png,e17d742558988fd19d526923b29f624241c53979ec4b5083c697e43ab75c372c",
    "SEA,1976,1995,https://i.ibb.co/pZSZFzM/sea1976.png,f482d13adf7f71525a5e6b82b367a0b1e417e35efb772e67ef7e758cba0b0d2f",
    "SEA,1996,2001,https://i.imgur.com/8OiARMs.png,0903019682c18f600f44ce6f8928900c2e21eb2e61749c2e2922e781b3cf17d6",
    "SEA,2002,2008,https://i.ibb.co/GRhRGpp/sea2002.png,2e18dc865d148af4ee38d932978c95d7cb70e235a634af257ab25116a7a116ed",
    "SFW,1963,1970,https://i.ibb.co/K5K5tH4/sfw1963.png,d19d1e653acac069a84074fc49856cb0969db5d4eb84666138c4687b4bd0f71d",
    "SFW,1971,1971,https://i.ibb.co/GxbnWwL/sfw1971.png,97597981931f0bca49f993373be37016f6af2a20b7609a1f7a80e5c153a64b78",
    "STL,1956,1957,https://i.ibb.co/Cv1Vvvr/stl1956.png,d8010d3e150446d73da46e37c77fe8a91f25b3b0c8dcb8331a10daea30232630",
    "STL,1958,1968,https://i.ibb.co/mSz49hh/stl1958.png,8412d127405d3d2c9b5629b0e6ecc468854cd277420b4bf9af90beb888bb55d6",
    "SYR,1950,1963,https://i.ibb.co/Vjq68Gy/syr.png,4279288550e2abb758dfd8fab1d51379a0c307437b328b4bd5580fd2e0b7d481",
    "TOR,1996,2008,https://i.ibb.co/4SYfcv3/tor1996.png,e4b0f1dba498bcdec2b4b8037de28050877a7c948e674b40968141e5e938ef4a",
    "TOR,2009,2015,https://i.ibb.co/RD42Krp/tor2009.png,23912c91297e24f21c435689498bbba1273833f2d55a3854d9103c5433adda05",
    "TOR,2016,2020,https://i.ibb.co/7XtpXhq/tor2016.png,51e181a8b8724701b1adc59b53ec371a711396cb5e4b755cb9a1d81b18ae818a",
    "TOR,2021,2026,https://i.ibb.co/mvkjqL1/tor2021.png,45894cdc77440f9947dcee61ed0719a40ee66f08ca4579fa14929c5691f8b1a2",
    "UTA,1980,1996,https://i.imgur.com/Lu0cdvQ.png,7798658a32ded2cd83f500a52a6a0ba2b37be78179b071fa2bddd8f271b3797b",
    "UTA,1997,2004,https://i.ibb.co/qn3Wff2/uta1997.png,179f17ec37466d4e25bb98b87d873f4a4ab7e94e2d9b83ff169307f9eb447f35",
    "UTA,2005,2010,https://i.ibb.co/bQRz6R6/uta2005.png,866537908a25134bf783be96dedc357a1a9ac032bf2382a84a6dfd84ff041eee",
    "UTA,2011,2016,https://i.ibb.co/PgF77W8/uta2011.png,cf5fb14e910b571d6ccd8e9dbf4dd00825cfbc64d8bd16373cff733ed561fb23",
    "UTA,2017,2022,https://i.imgur.com/H3ZIR44.png,db6286a2c3c5b0581db6a0f1bab0eccbd1ee180cb0260f4c9f5af0e8eea0e3e7",
    "UTA,2023,2026,https://i.imgur.com/jWkcCCN.png,93b4bb3cd111e05493eda5b615119574943304d3e0209652f71d3e432799e249",
    "VAN,1996,2001,https://i.ibb.co/zh9PzyJ/van.png,13119d8b1e9735c3370fc3f139beae4c9a58b5f262b5d24ffc6917d1c998bb69",
    "WAS,1998,2007,https://i.imgur.com/g7DHfj1.png,695eb9e67caea6a75323b607cbbf0e49f8e8407bd4e04547b912ea2660333528",
    "WAS,2008,2011,https://i.imgur.com/uxcYCDH.png,ad9146e3e12adb852425cf1875c41a5feea13585445fa182b50092dd36523d86",
    "WAS,2012,2015,https://i.imgur.com/tO4KVj9.png,e3afe7248ffbf93fc037e26dbb355960eb697a3a99df7d80e0d32ed408de31e9",
    "WAS,2016,2026,https://i.ibb.co/K6rZgm4/was2016.png,42486c8aa6de4cdb8ec9dcb6d364e959bcf4670edbef8e63a57f10b5bc13fa0a",
    "WSB,1975,1987,https://i.imgur.com/o1eJEIi.png,d6fe42e1b3f5c14d59769591a52b4f90b17c1822bfe38e53ff0eccb8d1880c0b",
    "WSB,1988,1997,https://i.imgur.com/jo3NUCO.png,af8111744590be6e819ce22831533a8863dfd5626e33c0677eead34c4176f602",
  };
}
