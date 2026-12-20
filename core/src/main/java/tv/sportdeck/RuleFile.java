package tv.sportdeck;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.security.spec.X509EncodedKeySpec;
import java.util.Arrays;

/**
 * One bounded file. The signature covers the exact bytes from the version header to the final LF.
 */
final class RuleFile {
  static final int LIMIT = 32768;
  private static final String PUBLIC_KEY =
      "308201a2300d06092a864886f70d01010105000382018f003082018a02820181008d64e905dc0fdc9f80f9d9"
          + "0bbb1d7151ba633092571396ffa7d6e7bd94a395d471ed6ce2a9cf58882c6979b8f44c50798dc12abec26ccc"
          + "281664eeb620ecbf72b4f0a80d7e3431d6d429164525a8acf525bae7dc8c702d58d475e4518ee9e192a3eb83"
          + "67a13413b563dc4718c9b4b34bfb67257e35fa14497d29bcd04c9193d267662273c75bae4c3fa2e6d24e344c"
          + "b274b3aa98427d52b1afbc750f75507a2916e0e5ab9b9f9082069aa9fdf8c4644f1b52dd212a9345c7b1dc57"
          + "abf575af88341ffd4cb4b634e295cc942fdfa71285ab4e34727a02d1b61b48246d5b290f0b9154243bb8fbce"
          + "3408e8308d46cdee05107cdfe0635e66658a434cf3d0508fc59679611266aa30a4cd662be29d81094acee95e"
          + "d179a2437b57112b7091d8f650fe6cf2b174a56ab8e50194517dd7d7afb455c28c2ae0990fc6afa2fce88be5"
          + "8b70203b6a791132cbc0e635fa2c34f6f620be62210360c5e827790163939d7fd9e25c66d4e91369be55be10"
          + "e0dcc45e3b4fde7280c8c4479ce35352ae50f0f2910203010001";
  final String encoded, digest;
  final LiveRules rules;

  private RuleFile(String encoded, String digest, LiveRules rules) {
    this.encoded = encoded;
    this.digest = digest;
    this.rules = rules;
  }

  static RuleFile verify(byte[] bytes, long now) {
    try {
      PublicKey key =
          KeyFactory.getInstance("RSA").generatePublic(new X509EncodedKeySpec(decode(PUBLIC_KEY)));
      return verify(bytes, now, key);
    } catch (GeneralSecurityException invalid) {
      return null;
    }
  }

  static RuleFile verify(byte[] bytes, long now, PublicKey key) {
    if (bytes == null || bytes.length > LIMIT || bytes.length < 2) return null;
    try {
      String text = new String(bytes, StandardCharsets.UTF_8);
      int split = text.indexOf('\n');
      if (split < 1 || split > 1024 || !Arrays.equals(bytes, text.getBytes(StandardCharsets.UTF_8)))
        return null;
      Signature verifier = Signature.getInstance("SHA256withRSA");
      verifier.initVerify(key);
      verifier.update(bytes, split + 1, bytes.length - split - 1);
      if (!verifier.verify(decode(text.substring(0, split)))) return null;
      LiveRules rules = LiveRules.parse(text.substring(split + 1), now);
      return new RuleFile(
          hex(bytes), hex(MessageDigest.getInstance("SHA-256").digest(bytes)), rules);
    } catch (GeneralSecurityException | IllegalArgumentException invalid) {
      return null;
    }
  }

  static String hex(byte[] bytes) {
    StringBuilder text = new StringBuilder(bytes.length * 2);
    for (byte b : bytes)
      text.append(Character.forDigit((b & 255) >> 4, 16)).append(Character.forDigit(b & 15, 16));
    return text.toString();
  }

  // Store the exact signed bytes as a single ASCII value. XML whitespace cannot change it.
  static byte[] decode(String text) {
    if (!text.matches("[0-9a-f]+") || text.length() % 2 != 0) throw new IllegalArgumentException();
    byte[] bytes = new byte[text.length() / 2];
    for (int i = 0; i < bytes.length; i++) {
      int high = Character.digit(text.charAt(2 * i), 16);
      int low = Character.digit(text.charAt(2 * i + 1), 16);
      bytes[i] = (byte) ((high << 4) | low);
    }
    return bytes;
  }
}
