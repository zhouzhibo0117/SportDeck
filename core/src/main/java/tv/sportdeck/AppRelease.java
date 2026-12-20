package tv.sportdeck;

import java.nio.*;
import java.nio.charset.*;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;

/** The signed fields identify one GitHub asset. No URL or redirect comes from release notes. */
final class AppRelease {
  static final int LIMIT = 4096;
  private static final String KEY =
      "308201a2300d06092a864886f70d01010105000382018f003082018a0282018100b89c1a35c57f876a8e48928b"
          + "0046fc86bafa506712ef469720581137a2581deac7d85a0a810e1f9af44e2a11c31c2729ad1f5f14d76ff2d0db"
          + "d9615656308e2cf467eeb2729cb00744bcf07bc407e93c8cd426633759cb0288804c946051b836d2e07ea5c6f8"
          + "ee7e122522406af90ad2a82fb9c5459d8c0ba291019e7fcda257f1cce3763adcb4c435c36422820ecd7c731117"
          + "59beb3a22fe68c5bf3143025fb1cf89af5ea6e61fdfe7c0a278e4df84343ebb5bdbced3958b29be3f06961c99f"
          + "e1a9fd98dae5a1ab010274f5168f81ebbb5c7d2e7493f260825edf4eab7384c33d18879f3d263555eaef202b60"
          + "07effc97c270d25133805b1b688e1b9543a3a3506e013dd887009e20d917537644293c9a38656cbb6cab2e1a72"
          + "dc2d058d79c60c4dc46a7b7725b3cb7a9feec3c4310822ee7e33285f77fd9efd2544dd7325f7b2a0434201ad5b"
          + "76aa6c86cc05f4de27607f6eb8bdccc91a9765f743cdc3f95b9d9727a9a3bd2bcaaf6a7029086b0e51bbd838f9"
          + "cd9f6cc71fa305294bea78eb0203010001";
  final int code, sdk, bytes;
  final String packageName, name, sha256, asset, zh, en;

  private AppRelease(String[] lines) {
    if (lines.length != 11
        || !lines[0].equals("SportDeck-APK-1")
        || !lines[10].isEmpty()
        || !lines[1].matches("[a-z][a-z0-9]*(\\.[a-z][a-z0-9]*)+")
        || !lines[3].matches("[0-9]{1,4}\\.[0-9]{1,4}\\.[0-9]{1,4}")
        || !lines[6].matches("[a-f0-9]{64}")
        || !lines[7].matches("[1-9][0-9]{0,17}")) throw new IllegalArgumentException();
    packageName = lines[1];
    code = number(lines[2], 2100000000);
    name = lines[3];
    sdk = number(lines[4], 999);
    bytes = number(lines[5], 64 * 1024 * 1024);
    sha256 = lines[6];
    asset = lines[7];
    zh = note(lines[8], 44);
    en = note(lines[9], 80);
  }

  private static int number(String digits, int max) {
    if (!digits.matches("[1-9][0-9]{0,9}")) throw new IllegalArgumentException();
    int n = Integer.parseInt(digits);
    if (n > max) throw new IllegalArgumentException();
    return n;
  }

  private static String note(String value, int limit) {
    if (value.trim().isEmpty()
        || value.length() > limit
        || value.matches("(?s).*[\\p{Cc}\\p{Cf}].*")) throw new IllegalArgumentException();
    return value;
  }

  static AppRelease verify(byte[] data) {
    try {
      PublicKey key =
          KeyFactory.getInstance("RSA")
              .generatePublic(new X509EncodedKeySpec(RuleFile.decode(KEY)));
      return verify(data, key);
    } catch (GeneralSecurityException | IllegalArgumentException invalid) {
      return null;
    }
  }

  static AppRelease verify(byte[] data, PublicKey key) {
    if (data == null || data.length > LIMIT) return null;
    int end = 0;
    while (end < data.length && data[end] != '\n') end++;
    if (end >= data.length || end > 1024) return null;
    try {
      byte[] signature = RuleFile.decode(new String(data, 0, end, StandardCharsets.US_ASCII));
      Signature verifier = Signature.getInstance("SHA256withRSA");
      verifier.initVerify(key);
      verifier.update(data, end + 1, data.length - end - 1);
      if (!verifier.verify(signature)) return null;
      String body =
          StandardCharsets.UTF_8
              .newDecoder()
              .decode(ByteBuffer.wrap(data, end + 1, data.length - end - 1))
              .toString();
      return new AppRelease(body.split("\n", -1));
    } catch (GeneralSecurityException
        | CharacterCodingException
        | IllegalArgumentException invalid) {
      return null;
    }
  }

  String url() {
    return RuleFeed.PROJECT + "/releases/assets/" + asset;
  }

  boolean matches(
      String pkg,
      long installed,
      String apkName,
      long apkCode,
      byte[][] current,
      byte[][] candidate) {
    return packageName.equals(pkg)
        && code > installed
        && code == apkCode
        && name.equals(apkName)
        && current != null
        && candidate != null
        && current.length == 1
        && candidate.length == 1
        && current[0] != null
        && current[0].length > 0
        && MessageDigest.isEqual(current[0], candidate[0]);
  }
}
