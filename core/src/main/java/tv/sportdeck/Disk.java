package tv.sportdeck;

import java.io.*;
import java.security.*;
import java.util.*;

/** Bounded, atomic files. Access times are independent of the embedded expiry. */
public final class Disk {
  private final File dir;
  private final long budget;
  private static final char[] HEX = "0123456789abcdef".toCharArray();
  // One owner per directory. Recount on first write, explicit measurement and eviction.
  private long bytesOnDisk = -1;

  public Disk(File dir, long budget) {
    this.dir = dir;
    this.budget = budget;
  }

  private File file(String key) {
    try {
      byte[] hash = MessageDigest.getInstance("SHA-256").digest(key.getBytes("UTF-8"));
      char[] name = new char[hash.length * 2];
      int i = 0;
      for (byte x : hash) {
        name[i++] = HEX[(x & 255) >>> 4];
        name[i++] = HEX[x & 15];
      }
      return new File(dir, new String(name));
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
        delete(f);
        return null;
      }
      long length = f.length() - 16;
      if (length < 0 || length > Math.min(budget, 6 * 1024 * 1024)) return null;
      byte[] data = new byte[(int) length];
      in.readFully(data);
      if (Thread.currentThread().isInterrupted()) return null;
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
      long old = f.length();
      if (!tmp.renameTo(f)) return;
      if (bytesOnDisk >= 0) bytesOnDisk += bytes.length + 16L - old;
      if (bytesOnDisk < 0 || bytesOnDisk > budget) trim(f);
    } catch (IOException ignored) {
      /* The response can still be shown without disk space. */
    } finally {
      if (tmp.exists()) tmp.delete();
    }
  }

  synchronized void remove(String key) {
    delete(file(key));
  }

  private void delete(File f) {
    long size = f.length();
    if (f.delete() && bytesOnDisk >= 0) bytesOnDisk -= size;
  }

  public synchronized void trim() {
    trim(null);
  }

  private void trim(File justWritten) {
    File[] all = dir.listFiles();
    if (all == null) {
      bytesOnDisk = dir.exists() ? -1 : 0;
      return;
    }
    bytesOnDisk = 0;
    for (File item : all) bytesOnDisk += item.length();
    if (bytesOnDisk <= budget) return;
    // Snapshot access times once. Leave some headroom to avoid a full sort on each new logo.
    Map<File, Long> access = new HashMap<>();
    for (File item : all)
      access.put(item, item.equals(justWritten) ? Long.MAX_VALUE : item.lastModified());
    Arrays.sort(all, (a, b) -> Long.compare(access.get(a), access.get(b)));
    for (int i = 0; i < all.length; i++) {
      if (bytesOnDisk <= budget - budget / 20 || (i == all.length - 1 && bytesOnDisk <= budget))
        break;
      delete(all[i]);
    }
  }

  public synchronized boolean clear() {
    File[] files = dir.listFiles();
    bytesOnDisk = -1;
    if (files == null) return !dir.exists();
    boolean ok = true;
    for (File f : files) if (f.isFile() && !f.delete() && f.exists()) ok = false;
    if (ok) bytesOnDisk = 0;
    return ok;
  }

  public synchronized long used() {
    File[] all = dir.listFiles();
    long sum = 0;
    if (all == null) return bytesOnDisk = dir.exists() ? -1 : 0;
    for (File f : all) if (f.isFile()) sum += f.length();
    bytesOnDisk = sum;
    return bytesOnDisk;
  }
}
