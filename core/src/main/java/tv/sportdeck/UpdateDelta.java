package tv.sportdeck;

import java.io.*;
import java.security.*;

/**
 * Bounded copy/literal recipe. No extracted paths or executable patch commands. The installed APK
 * is opened read-only. The full output still needs the signed APK digest.
 */
final class UpdateDelta {
  static final int LIMIT = 16 * 1024 * 1024;

  static String hash(UpdateFeed job, File file) throws IOException {
    try (InputStream in = new FileInputStream(file)) {
      MessageDigest hash = MessageDigest.getInstance("SHA-256");
      byte[] block = new byte[65536];
      for (int n; (n = in.read(block)) != -1; ) {
        job.check();
        hash.update(block, 0, n);
      }
      return RuleFile.hex(hash.digest());
    } catch (NoSuchAlgorithmException impossible) {
      throw new AssertionError(impossible);
    }
  }

  static void apply(
      UpdateFeed job,
      File original,
      String base,
      InputStream patch,
      int length,
      File output,
      AppRelease release)
      throws IOException {
    if (length < 76 || length > LIMIT || length >= release.bytes || original.equals(output))
      throw new UpdateFeed.Invalid();
    DataInputStream data = new DataInputStream(new BufferedInputStream(patch, 32768));
    byte[] src = new byte[32], dest = new byte[32];
    if (data.readInt() != 0x53445531) throw new UpdateFeed.Invalid();
    data.readFully(src);
    data.readFully(dest);
    if (!RuleFile.hex(src).equals(base) || !RuleFile.hex(dest).equals(release.sha256))
      throw new UpdateFeed.Invalid();
    byte[] block = new byte[65536];
    int remaining = release.bytes, consumed = 68, records = 0;
    try (RandomAccessFile file = new RandomAccessFile(original, "r");
        OutputStream out = new BufferedOutputStream(new FileOutputStream(output), 65536)) {
      while (remaining > 0) {
        job.check();
        if (++records > 16384 || consumed > length - 8) throw new UpdateFeed.Invalid();
        int offset = data.readInt(), size = data.readInt();
        consumed += 8;
        if (offset < -1 || size <= 0 || size > remaining) throw new UpdateFeed.Invalid();
        if (offset < 0) {
          if (size > length - consumed) throw new UpdateFeed.Invalid();
        } else {
          if (offset > file.length() - size) throw new UpdateFeed.Invalid();
          file.seek(offset);
        }
        remaining -= size;
        while (size > 0) {
          job.check();
          int n = Math.min(block.length, size);
          if (offset < 0) {
            data.readFully(block, 0, n);
            consumed += n;
          } else file.readFully(block, 0, n);
          out.write(block, 0, n);
          size -= n;
        }
      }
      if (consumed != length || data.read() != -1) throw new UpdateFeed.Invalid();
    }
    if (!hash(job, output).equals(release.sha256)) throw new UpdateFeed.Invalid();
  }
}
