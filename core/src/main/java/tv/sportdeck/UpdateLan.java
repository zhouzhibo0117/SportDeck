package tv.sportdeck;

import java.io.*;
import java.net.*;
import java.security.SecureRandom;
import java.util.*;

/**
 * One foreground, user-armed LAN transfer. A pairing code only gates access. Authority comes from
 * the pinned update key and Android signer.
 */
final class UpdateLan {
  static final int WINDOW_SECONDS = 120;

  interface Receiver {
    void listening(String address, String code);

    File accept(AppRelease release) throws IOException;
  }

  private static InetAddress local() throws IOException {
    Enumeration<NetworkInterface> all = NetworkInterface.getNetworkInterfaces();
    while (all != null && all.hasMoreElements()) {
      NetworkInterface device = all.nextElement();
      if (!device.isUp() || device.isLoopback() || device.isPointToPoint()) continue;
      for (Enumeration<InetAddress> list = device.getInetAddresses(); list.hasMoreElements(); ) {
        InetAddress address = list.nextElement();
        if (address instanceof Inet4Address && address.isSiteLocalAddress()) return address;
      }
    }
    throw new IOException("No LAN connection");
  }

  private volatile ServerSocket server;
  private volatile Socket client;
  private volatile boolean stopped;

  void close() {
    stopped = true;
    Socket current = client;
    ServerSocket listener = server;
    try {
      if (listener != null) listener.close();
    } catch (IOException ignored) {
    }
    try {
      if (current != null) current.close();
    } catch (IOException ignored) {
    }
  }

  void receive(UpdateFeed job, Receiver receiver, UpdateTransfer.Listener progress)
      throws IOException {
    receive(job, receiver, progress, local(), AppRelease::verify);
  }

  void receive(
      UpdateFeed job,
      Receiver receiver,
      UpdateTransfer.Listener progress,
      InetAddress address,
      UpdateChannel.Verifier verifier)
      throws IOException {
    String pin = String.format(Locale.ROOT, "%08d", new SecureRandom().nextInt(100000000));
    try (ServerSocket socket = new ServerSocket(0, 1, address)) {
      server = socket;
      if (stopped) throw new InterruptedIOException();
      receiver.listening(address.getHostAddress() + ":" + socket.getLocalPort(), pin);
      long end = System.nanoTime() + WINDOW_SECONDS * 1_000_000_000L;
      int attempts = 0;
      while (!stopped && attempts < 5 && System.nanoTime() < end) {
        job.check();
        socket.setSoTimeout((int) Math.max(1, (end - System.nanoTime()) / 1000000L));
        try (Socket remote = socket.accept()) {
          client = remote;
          if (stopped) throw new InterruptedIOException();
          attempts++;
          if (!remote.getInetAddress().isSiteLocalAddress()
              && !remote.getInetAddress().isLoopbackAddress()) continue;
          remote.setSoTimeout(4000);
          DataInputStream in = new DataInputStream(remote.getInputStream());
          DataOutputStream out = new DataOutputStream(remote.getOutputStream());
          AppRelease release;
          try {
            if (in.readInt() != 0x53444c31 || in.readInt() != Integer.parseInt(pin)) continue;
            int size = in.readInt();
            if (size <= 0 || size > AppRelease.LIMIT) continue;
            byte[] bytes = new byte[size];
            in.readFully(bytes);
            release = verifier.verify(bytes);
            if (release == null
                || !"tv.sportdeck.live".equals(release.packageName)
                || System.nanoTime() >= end) continue;
          } catch (IOException invalid) {
            continue;
          }
          job.check();
          File target = receiver.accept(release);
          socket.close();
          remote.setSoTimeout(15000);
          if (target.length() > release.bytes && !target.delete()) throw new IOException();
          int sent = (int) target.length();
          out.writeInt(sent);
          out.flush();
          UpdateTransfer.Meter meter =
              new UpdateTransfer.Meter(progress, sent, release.bytes, false);
          try (OutputStream file = new BufferedOutputStream(new FileOutputStream(target, true))) {
            byte[] buf = new byte[32768];
            while (sent < release.bytes) {
              job.check();
              int n = in.read(buf, 0, Math.min(buf.length, release.bytes - sent));
              if (n < 0) throw new EOFException();
              file.write(buf, 0, n);
              sent += n;
              meter.tick(sent);
            }
          }
          if (!UpdateDelta.hash(job, target).equals(release.sha256)) {
            target.delete();
            throw new UpdateFeed.Invalid();
          }
          try {
            out.writeInt(0x4f4b4159);
            out.flush();
          } catch (IOException lostAck) {
          }
          return;
        }
      }
      throw new IOException("Transfer closed");
    } finally {
      close();
    }
  }
}
