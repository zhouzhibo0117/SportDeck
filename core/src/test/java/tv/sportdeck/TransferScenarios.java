package tv.sportdeck;

import java.io.*;
import java.net.*;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.*;
import java.util.concurrent.atomic.*;

/** Deterministic transfer fixtures. All traffic stays in memory or on loopback. */
final class TransferScenarios {
  private int count;
  private static final UpdateTransfer.Listener NONE = (pct, speed, left, delta, total) -> {};

  private void check(boolean ok, String reason) {
    if (!ok) throw new AssertionError(reason);
    count++;
  }

  private static UpdateTransfer.Response response(int status, byte[] body, String range) {
    return new UpdateTransfer.Response(
        status, body.length, range, new ByteArrayInputStream(body), () -> {});
  }

  int run(
      AppRelease r,
      byte[] bytes,
      byte[] signed,
      UpdateChannel.Verifier verify,
      byte[] meta,
      AppRelease bigger,
      byte[] large)
      throws Exception {
    UpdateRoutes.Result snapshot =
        UpdateRoutes.check(
            new UpdateFeed(),
            (path, accept) -> {
              if (path.startsWith(UpdateRoutes.CDN)) return signed;
              throw new IOException("API unavailable");
            },
            verify);
    check(
        snapshot.release.sha256.equals(r.sha256) && !snapshot.confirmed,
        "signed fallback independent of API");
    UpdateRoutes.Result current =
        UpdateRoutes.check(
            new UpdateFeed(),
            (path, accept) -> {
              if (path.equals(UpdateChannel.LATEST)) return meta;
              if (path.startsWith(UpdateRoutes.RAW)) return signed;
              throw new IOException();
            },
            verify);
    check(current.confirmed && current.release.code == r.code, "API matches alternate signature");
    try {
      UpdateRoutes.check(new UpdateFeed(), (path, accept) -> new byte[0], verify);
      throw new AssertionError("invalid descriptor");
    } catch (UpdateFeed.Invalid bad) {
      count++;
    }
    try {
      UpdateRoutes.check(
          new UpdateFeed(),
          (path, accept) -> {
            if (path.equals(UpdateChannel.LATEST))
              return new String(meta, "UTF-8").replace("23456", "34567").getBytes("UTF-8");
            if (path.equals(UpdateFeed.MANIFEST)) return signed;
            throw new IOException();
          },
          verify);
      throw new AssertionError("mismatched publication");
    } catch (UpdateChannel.Pending pending) {
      count++;
    }
    for (String wrong :
        new String[] {"bytes 0-1/4", "bytes 2-3/5", "bytes 2-2/4", null, "bytes 2-3/*"}) {
      try {
        response(206, new byte[2], wrong).start(2, 4);
        throw new AssertionError("bad range");
      } catch (UpdateFeed.Invalid bad) {
        count++;
      }
    }
    File folder = Files.createTempDirectory("update-transfer").toFile();
    File file = new File(folder, "partial.apk"), source = new File(folder, "base.apk");
    try {
      Files.write(file.toPath(), new byte[] {1, 2});
      AtomicInteger requested = new AtomicInteger(-1);
      new UpdateTransfer(
              new UpdateFeed(),
              (path, offset) -> {
                requested.set(offset);
                return response(206, new byte[] {3, 4}, "bytes 2-3/4");
              })
          .download(r, file, null, NONE);
      check(
          requested.get() == 2 && Arrays.equals(Files.readAllBytes(file.toPath()), bytes),
          "resume from cache");
      new UpdateTransfer(
              new UpdateFeed(),
              (path, offset) -> {
                throw new AssertionError("online");
              })
          .download(r, file, null, NONE);
      check(file.length() == 4, "signed file works offline");
      Files.write(file.toPath(), new byte[] {9, 9});
      new UpdateTransfer(new UpdateFeed(), (path, offset) -> response(200, bytes, null))
          .download(r, file, null, NONE);
      check(
          Arrays.equals(Files.readAllBytes(file.toPath()), bytes),
          "200 restarts instead of appending");
      Files.write(file.toPath(), new byte[] {1, 2});
      try {
        new UpdateTransfer(
                new UpdateFeed(),
                (path, offset) -> {
                  throw new IOException();
                })
            .download(r, file, null, NONE);
        throw new AssertionError("offline");
      } catch (IOException e) {
        check(file.length() == 2, "keep progress offline");
      }
      try {
        new UpdateTransfer(new UpdateFeed(), (path, offset) -> response(200, new byte[4], null))
            .download(r, file, null, NONE);
        throw new AssertionError("corrupt APK");
      } catch (UpdateFeed.Invalid bad) {
        check(!file.exists(), "discard wrong hash");
      }
      UpdateFeed first = new UpdateFeed();
      try {
        new UpdateTransfer(first, (path, offset) -> response(200, large, null))
            .download(
                bigger,
                file,
                null,
                (pct, speed, eta, delta, total) -> {
                  if (pct > 0) first.cancel();
                });
        throw new AssertionError("cancel not observed");
      } catch (InterruptedIOException cancelled) {
        check(file.length() > 0 && file.length() < large.length, "keeps partial after pause");
      }
      new UpdateTransfer(
              new UpdateFeed(),
              (path, offset) ->
                  response(
                      206,
                      Arrays.copyOfRange(large, offset, large.length),
                      "bytes " + offset + "-" + (large.length - 1) + "/" + large.length))
          .download(bigger, file, null, NONE);
      check(Arrays.equals(large, Files.readAllBytes(file.toPath())), "resume after recreation");
      Files.write(source.toPath(), large);
      file.delete();
      String base = UpdateDelta.hash(new UpdateFeed(), source);
      ByteArrayOutputStream raw = new ByteArrayOutputStream();
      DataOutputStream data = new DataOutputStream(raw);
      data.writeInt(0x53445531);
      data.write(RuleFile.decode(base));
      data.write(RuleFile.decode(bigger.sha256));
      data.writeInt(0);
      data.writeInt(large.length - 1);
      data.writeInt(-1);
      data.writeInt(1);
      data.write(large[large.length - 1]);
      byte[] patch = raw.toByteArray();
      AtomicBoolean compact = new AtomicBoolean();
      AtomicInteger fullRequests = new AtomicInteger();
      new UpdateTransfer(
              new UpdateFeed(),
              (path, offset) -> {
                if (!path.delta) {
                  fullRequests.incrementAndGet();
                  return response(200, large, null);
                }
                return response(200, patch, null);
              })
          .download(bigger, file, source, (pct, speed, eta, delta, total) -> compact.set(delta));
      check(
          compact.get() && Arrays.equals(large, Files.readAllBytes(file.toPath())),
          "copy literal recipe");
      check(fullRequests.get() == 0, "valid patch must never start any full APK transfer");
      check(
          UpdateRoutes.packages(bigger, base).size() == 3
              && UpdateRoutes.packages(bigger, base).get(0).url.contains("/contents/patches/"),
          "API, Raw and release delta routes");
      file.delete();
      Files.write(UpdateTransfer.patch(file).toPath(), Arrays.copyOf(patch, 48));
      new UpdateTransfer(
              new UpdateFeed(),
              (path, offset) -> {
                if (!path.delta || offset != 48) throw new IOException();
                return response(
                    206,
                    Arrays.copyOfRange(patch, offset, patch.length),
                    "bytes 48-" + (patch.length - 1) + "/" + patch.length);
              })
          .download(bigger, file, source, NONE);
      check(
          Arrays.equals(large, Files.readAllBytes(file.toPath()))
              && !UpdateTransfer.patch(file).exists(),
          "resume delta and clear cache");
      for (int index : new int[] {0, 5, 36, 68, 72, 80, 84}) {
        byte[] wrong = patch.clone();
        wrong[index] ^= 64;
        try {
          UpdateDelta.apply(
              new UpdateFeed(),
              source,
              base,
              new ByteArrayInputStream(wrong),
              wrong.length,
              file,
              bigger);
          throw new AssertionError("bad patch " + index);
        } catch (IOException expected) {
          count++;
        }
      }
      file.delete();
      new UpdateTransfer(
              new UpdateFeed(),
              (path, offset) -> response(200, path.delta ? new byte[100] : large, null))
          .download(bigger, file, source, NONE);
      check(
          Arrays.equals(large, Files.readAllBytes(file.toPath())),
          "bad delta falls back to complete file");
      check(Arrays.equals(large, Files.readAllBytes(source.toPath())), "source unchanged");
      lan(r, bytes, signed, verify, file);
    } finally {
      for (File child : folder.listFiles()) child.delete();
      folder.delete();
    }
    return count;
  }

  private void lan(
      AppRelease release, byte[] bytes, byte[] signed, UpdateChannel.Verifier verify, File file)
      throws Exception {
    Files.write(file.toPath(), new byte[] {1});
    ExecutorService io = Executors.newSingleThreadExecutor();
    UpdateLan server = new UpdateLan();
    InetAddress loop = InetAddress.getByName("127.0.0.1");
    BlockingQueue<int[]> address = new ArrayBlockingQueue<>(1);
    try {
      Future<?> future =
          io.submit(
              () -> {
                server.receive(
                    new UpdateFeed(),
                    new UpdateLan.Receiver() {
                      public void listening(String host, String key) {
                        address.add(
                            new int[] {
                              Integer.parseInt(host.split(":")[1]), Integer.parseInt(key)
                            });
                      }

                      public File accept(AppRelease next) throws IOException {
                        if (!next.sha256.equals(release.sha256)) throw new IOException();
                        return file;
                      }
                    },
                    NONE,
                    loop,
                    verify);
                return null;
              });
      int[] pair = address.poll(3, TimeUnit.SECONDS);
      if (pair == null) {
        future.get(1, TimeUnit.SECONDS);
        throw new AssertionError("Loopback listener not ready");
      }
      for (int i = 0; i < 3; i++)
        try (Socket peer = new Socket(loop, pair[0])) {
          peer.setSoTimeout(3000);
          DataOutputStream out = new DataOutputStream(peer.getOutputStream());
          DataInputStream in = new DataInputStream(peer.getInputStream());
          byte[] manifest = signed.clone();
          if (i == 1) manifest[12] ^= 1;
          ByteArrayOutputStream frame = new ByteArrayOutputStream();
          DataOutputStream start = new DataOutputStream(frame);
          start.writeInt(0x53444c31);
          start.writeInt(pair[1] + (i == 0 ? 1 : 0));
          start.writeInt(manifest.length);
          start.write(manifest);
          out.write(frame.toByteArray());
          out.flush();
          if (i < 2) {
            try {
              check(in.read() < 0, "reject code or signature");
            } catch (SocketException closed) {
              count++;
            }
            check(file.length() == 1, "no writes without authentication");
            continue;
          }
          check(in.readInt() == 1, "LAN resume");
          out.write(bytes, 1, 3);
          out.flush();
          check(in.readInt() == 0x4f4b4159, "LAN acknowledged after SHA");
        }
      future.get(3, TimeUnit.SECONDS);
      check(Arrays.equals(Files.readAllBytes(file.toPath()), bytes), "LAN full bytes");
    } finally {
      server.close();
      io.shutdownNow();
    }
  }
}
