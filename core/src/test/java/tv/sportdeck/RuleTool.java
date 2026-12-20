package tv.sportdeck;

import java.nio.file.*;
import java.util.Arrays;

/** Desktop verification uses the same key, parser and HTTP client as the TV. */
public final class RuleTool {
  public static void main(String[] args) throws Exception {
    byte[] bytes = Files.readAllBytes(Paths.get(args[0]));
    RuleFile file = RuleFile.verify(bytes, System.currentTimeMillis());
    if (file == null) throw new IllegalArgumentException("Rules failed verification");
    java.util.Map<String, Object> cache = new java.util.HashMap<>();
    cache.put("current", file.encoded);
    cache.put("version", file.rules.version);
    cache.put("digest", file.digest);
    RuleState restored = RuleState.load(cache, System.currentTimeMillis());
    if (restored.current == null || !restored.current.digest.equals(file.digest))
      throw new IllegalStateException("Saved package failed verification");
    System.out.println("v" + file.rules.version + "  SHA-256 " + file.digest);
    if (args.length == 1) return;
    int failures = 0;
    String[] mirrors =
        RuleFeed.mirrors(RuleFeed.download(new LiveRead.Request(), RuleFeed.PROJECT));
    if (mirrors.length != 2) throw new IllegalStateException("Missing project metadata");
    for (String address : new String[] {RuleFeed.GITHUB, mirrors[0], mirrors[1]}) {
      try {
        byte[] fetched = RuleFeed.download(new LiveRead.Request(), address);
        if (!Arrays.equals(bytes, fetched)) throw new IllegalStateException("different bytes");
        System.out.println("Verified " + new java.net.URL(address).getHost());
      } catch (Exception error) {
        failures++;
        System.err.println(
            new java.net.URL(address).getHost() + "  " + error.getClass().getSimpleName());
      }
    }
    if (failures > 0) throw new IllegalStateException("Check each rule mirror");
  }
}
