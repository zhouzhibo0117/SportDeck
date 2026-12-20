package tv.sportdeck;

import java.io.*;
import java.security.*;
import java.util.*;

/** Bounded, atomic files. Access times are independent of the embedded expiry. */
public final class Disk {
  private final File dir;
  private final long budget;

  public Disk(File dir, long budget) {
    this.dir = dir;
    this.budget = budget;
  }

  private File file(String key) {
    try {
      byte[] hash = MessageDigest.getInstance("SHA-256").digest(key.getBytes("UTF-8"));
      StringBuilder b = new StringBuilder();
      for (byte x : hash) b.append(Integer.toHexString(256 + (x & 255)).substring(1));
      return new File(dir, b.toString());
    } catch (Exception impossible) {
      throw new AssertionError(impossible);
    }
  }

  public static final class Entry {
    public final long saved, expires;
    public final byte[] data;

    Entry(long saved, long expires, byte[] data) {
      this.saved = saved;
      this.expires = expires;
      this.data = data;
    }
  }

  public synchronized Entry get(String key, long now) {
    return read(key, now, false);
  }

  // Callers must validate expired responses with their origin before displaying them.
  synchronized Entry read(String key, long now, boolean forValidation) {
    File f = file(key);
    if (!f.isFile()) return null;
    try (DataInputStream in =
        new DataInputStream(new BufferedInputStream(new FileInputStream(f)))) {
      long saved = in.readLong(), expires = in.readLong();
      if ((!forValidation && now >= expires) || saved > now + 60000) {
        f.delete();
        return null;
      }
      byte[] data = Web.read(in, (int) Math.min(budget, 6 * 1024 * 1024));
      if (now - f.lastModified() > 60000) f.setLastModified(now);
      return new Entry(saved, expires, data);
    } catch (IOException e) {
      return null;
    }
  }

  public synchronized void put(String key, byte[] bytes, long now, long ttlSeconds) {
    if (ttlSeconds <= 0 || bytes.length + 16 > budget) return;
    if (!dir.exists() && !dir.mkdirs()) return;
    File f = file(key), tmp = new File(dir, f.getName() + ".tmp");
    try {
      try (DataOutputStream out =
          new DataOutputStream(new BufferedOutputStream(new FileOutputStream(tmp)))) {
        out.writeLong(now);
        out.writeLong(now + ttlSeconds * 1000);
        out.write(bytes);
      }
      if (!tmp.renameTo(f)) return;
      trim();
    } catch (IOException ignored) {
      /* The response can still be shown without disk space. */
    } finally {
      if (tmp.exists()) tmp.delete();
    }
  }

  synchronized void remove(String key) {
    file(key).delete();
  }

  public synchronized void trim() {
    File[] all = dir.listFiles();
    if (all == null) return;
    long sum = 0;
    for (File item : all) sum += item.length();
    if (sum <= budget) return;
    Arrays.sort(all, (a, b) -> Long.compare(a.lastModified(), b.lastModified()));
    for (File item : all) {
      if (sum <= budget) break;
      long size = item.length();
      if (item.delete()) sum -= size;
    }
  }

  public synchronized boolean clear() {
    File[] files = dir.listFiles();
    if (files == null) return !dir.exists();
    boolean ok = true;
    for (File f : files) if (f.isFile() && !f.delete() && f.exists()) ok = false;
    return ok;
  }

  public synchronized long used() {
    File[] all = dir.listFiles();
    long sum = 0;
    if (all == null) return dir.exists() ? -1 : 0;
    for (File f : all) if (f.isFile()) sum += f.length();
    return sum;
  }
}
