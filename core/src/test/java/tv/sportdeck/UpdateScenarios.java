package tv.sportdeck;

import static tv.sportdeck.Deck.Key.*;
import static tv.sportdeck.UpdateState.Phase.*;

import java.io.*;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.*;

final class UpdateScenarios {
  private final String pkg = "tv.sportdeck.live";
  private final byte[] bytes = {1, 2, 3, 4};
  private KeyPair pair;
  private int count;

  private void check(boolean condition, String message) {
    if (!condition) throw new AssertionError(message);
    count++;
  }

  private byte[] sign(String body) throws Exception {
    Signature s = Signature.getInstance("SHA256withRSA");
    s.initSign(pair.getPrivate());
    s.update(body.getBytes(StandardCharsets.UTF_8));
    return (RuleFile.hex(s.sign()) + "\n" + body).getBytes(StandardCharsets.UTF_8);
  }

  int run() throws Exception {
    KeyPairGenerator gen = KeyPairGenerator.getInstance("RSA");
    gen.initialize(2048);
    pair = gen.generateKeyPair();
    String hash = RuleFile.hex(MessageDigest.getInstance("SHA-256").digest(bytes));
    String body =
        "SportDeck-APK-1\n"
            + pkg
            + "\n40\n0.14.0\n23\n4\n"
            + hash
            + "\n23456\n改进比赛页面和遥控器操作，支持下载进度、校验结果和取消操作。\n"
            + "Follow the download on TV and confirm installation with the remote.\n";
    byte[] data = sign(body);
    AppRelease r = AppRelease.verify(data, pair.getPublic());
    check(
        r != null && r.code == 40 && r.bytes == 4 && r.name.equals("0.14.0") && r.sdk == 23,
        "release fields");
    check(r.url().equals(RuleFeed.PROJECT + "/releases/assets/23456"), "fixed repository");
    check(AppRelease.verify(data) == null, "test key cannot sign production updates");
    data[data.length - 3] ^= 1;
    check(AppRelease.verify(data, pair.getPublic()) == null, "tamper");
    for (byte[] invalid : new byte[][] {null, {}, new byte[4097], {0, 10, 1}})
      check(AppRelease.verify(invalid, pair.getPublic()) == null, "invalid envelope");
    for (String invalid :
        new String[] {
          body + "\n",
          body.replace("23456", "https://example.org"),
          body.replace("0.14.0", "../other"),
          body.replace("40\n", "-1\n"),
          body.replace("23\n", "0\n"),
          body.replace("\n4\n", "\n67108865\n"),
          body.replace(hash, "ff"),
          body.replace("Follow", "\u202eFollow"),
          body.replace("SportDeck-APK-1", "SportDeck-APK-2"),
          body.trim()
        })
      check(AppRelease.verify(sign(invalid), pair.getPublic()) == null, "signed but malformed");
    byte[][] same = {{1}}, other = {{2}};
    check(r.matches(pkg, 39, r.name, 40, same, same), "matching APK");
    check(
        !r.matches(pkg, 40, r.name, 40, same, same) && !r.matches(pkg, 41, r.name, 40, same, same),
        "no downgrade");
    check(!r.matches(pkg + ".other", 39, r.name, 40, same, same), "package");
    check(
        !r.matches(pkg, 39, "1", 40, same, same) && !r.matches(pkg, 39, r.name, 41, same, same),
        "version");
    for (byte[][] bad : new byte[][][] {null, {}, {{}}, {{1}, {1}}, other})
      check(!r.matches(pkg, 39, r.name, 40, same, bad), "certificate");
    for (String blocked :
        new String[] {
          "http://github.com",
          "https://api.github.com.example.org",
          "https://example.org@github.com",
          "https://github.com:9999",
          "https://github.com/#fragment"
        }) check(!UpdateFeed.allowed(new URL(blocked)), "restricted redirect");
    check(
        UpdateFeed.allowed(new URL(r.url()))
            && UpdateFeed.allowed(new URL("https://release-assets.githubusercontent.com/download")),
        "stable hosts");
    check(
        UpdateFeed.mirror(r)
            .equals(RuleFeed.PROJECT + "/contents/packages/SportDeck-0.14.0.apk?ref=app-updates"),
        "versioned package mirror");
    transfer(r);
    navigation(r);
    return count;
  }

  private void transfer(AppRelease r) throws Exception {
    UpdateFeed job = new UpdateFeed();
    List<Integer> progress = new ArrayList<>();
    ByteArrayOutputStream dest = new ByteArrayOutputStream();
    job.copy(new ByteArrayInputStream(bytes), dest, r.bytes, r.sha256, progress::add);
    check(
        Arrays.equals(dest.toByteArray(), bytes) && progress.equals(Collections.singletonList(100)),
        "complete transfer");
    for (byte[] bad : new byte[][] {{1, 2}, {1, 2, 4, 3}, {1, 2, 3, 4, 5}}) {
      try {
        job.copy(new ByteArrayInputStream(bad), dest, r.bytes, r.sha256, null);
        throw new AssertionError("invalid package");
      } catch (UpdateFeed.Invalid expected) {
        count++;
      }
    }
    job.cancel();
    try {
      job.copy(new ByteArrayInputStream(bytes), dest, r.bytes, r.sha256, null);
      throw new AssertionError("cancel");
    } catch (InterruptedIOException expected) {
      count++;
    }
  }

  private void navigation(AppRelease r) throws Exception {
    UpdateState state = new UpdateState();
    for (int code = 39; code <= 41; code++) {
      state.leave();
      state.press();
      state.checked(state.generation(), r, pkg, code, 34);
      check(
          state.phase() == (code == 39 ? AVAILABLE : code == 40 ? CURRENT : AHEAD),
          "version ordering");
    }
    state.press();
    state.checked(state.generation(), r, pkg, 39, 22);
    check(state.phase() == INCOMPATIBLE, "min SDK");
    state.press();
    state.checked(state.generation(), r, pkg + ".debug", 39, 34);
    check(state.phase() == INVALID, "another app");
    for (boolean english : new boolean[] {false, true})
      for (int theme : new int[] {1, 2}) {
        Deck d = new Deck(new Boards());
        d.english = english;
        d.appearance = theme;
        d.reduceMotion = true;
        d.about.installed("0.13.0-very-long-local-development-version");
        d.about.open();
        for (int i = 1; i < About.TOPICS.length; i++) d.input(DOWN, 0);
        UpdateState u = d.about.update;
        check(u.phase() == IDLE, "no automatic check");
        d.input(OK, 0);
        int stale = u.generation();
        d.input(BACK, 0);
        check(u.phase() == CANCELLED && d.about.isOpen(), "Back cancels first");
        d.input(OK, 0);
        u.checked(stale, r, pkg, 39, 34);
        check(u.phase() == CHECKING, "late check ignored");
        u.checked(u.generation(), r, pkg, 39, 34);
        check(
            u.phase() == AVAILABLE && u.command(d).equals(english ? "Download & install" : "下载并安装"),
            "offer");
        d.input(OK, 0);
        int request = u.generation();
        u.percent(request, 64);
        u.percent(request, 12);
        check(u.phase() == DOWNLOADING && u.progress() == 64, "monotonic progress");
        DesktopSurface surface = new DesktopSurface();
        try {
          for (UpdateState.Phase phase : UpdateState.Phase.values()) {
            u.set(request, phase);
            surface.labels.clear();
            new DeckPainter(surface, d, 0).draw();
            surface.textBounds.check(153, 973);
            check(
                surface.focusCount == 1 && surface.labels.contains(u.title(d)),
                "update view " + phase);
            check(AboutContent.current(d).spoken().contains(u.detail(d)), "update speech");
            if (phase == CURRENT || phase == AHEAD) {
              String value = d.tr("公开版 ", "Public release ") + r.name;
              check(u.detail(d).equals(value) && surface.labels.contains(value), "public version name");
              check(!AboutContent.current(d).spoken().contains("(40)"), "no spoken build code");
            }
          }
        } finally {
          surface.g.dispose();
        }
        u.set(request, DOWNLOADING);
        d.input(OK, 0);
        u.set(request, INSTALLING);
        check(u.phase() == CANCELLED, "late install suppressed");
        d.input(OK, 0);
        int old = u.generation();
        d.input(UP, 0);
        u.checked(old, r, pkg, 39, 34);
        check(u.phase() == IDLE, "leave cancels");
      }
  }
}
