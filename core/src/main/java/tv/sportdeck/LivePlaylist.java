package tv.sportdeck;

import java.net.URI;
import java.util.*;
import java.util.regex.*;

/** HLS manifest inspection, limited to one level of variants. */
final class LivePlaylist {
  static final int MAX_CHILDREN = 6;
  private static final Pattern ATTRIBUTE =
      Pattern.compile("([A-Z0-9-]+)=(\"[^\"]*\"|[^\"\\s,]+)(?:,|$)");
  private static final Pattern DURATION = Pattern.compile("#EXTINF:[0-9]+(?:\\.[0-9]+)?,.*");
  private final URI base;
  private final Set<String> children = new LinkedHashSet<>();

  private final LiveRules rules;

  private LivePlaylist(String address, LiveRules rules) {
    this.rules = rules;
    base = URI.create(address);
  }

  static Set<String> parse(String address, String text) {
    return parse(address, text, LiveRules.BUNDLED);
  }

  static Set<String> parse(String address, String text, LiveRules rules) {
    if (!LiveSources.playlist(address, true, rules) || text == null) return null;
    try {
      LivePlaylist list = new LivePlaylist(address, rules);
      return list.valid(text) ? list.children : null;
    } catch (IllegalArgumentException invalid) {
      return null;
    }
  }

  private boolean valid(String text) {
    String[] lines = text.split("\\r?\\n");
    if (lines.length < 3 || !lines[0].equals("#EXTM3U")) return false;
    boolean segment = false, variant = false, media = false, master = false;
    for (int i = 1; i < lines.length; i++) {
      String line = lines[i].trim();
      if (line.isEmpty()) continue;
      if (!line.startsWith("#")) {
        if ((!segment && !variant) || !reference(line, variant)) return false;
        media |= segment;
        master |= variant;
        segment = variant = false;
      } else if (line.startsWith("#EXTINF:")) {
        if (segment || variant || !DURATION.matcher(line).matches()) return false;
        segment = true;
      } else if (line.startsWith("#EXT-X-STREAM-INF:")) {
        if (segment || variant) return false;
        Map<String, String> fields = attributes(line);
        if (fields.containsKey("URI") || !bitrate(fields.get("BANDWIDTH"))) return false;
        variant = true;
      } else if (line.startsWith("#EXT-X-ENDLIST")
          || line.startsWith("#EXT-X-KEY")
          || line.startsWith("#EXT-X-SESSION-KEY")
          || line.startsWith("#EXT-X-DEFINE")
          || line.startsWith("#EXT-X-PLAYLIST-TYPE:VOD")) {
        return false;
      } else if (line.startsWith("#EXT-X-MAP:") || line.startsWith("#EXT-X-MEDIA:")) {
        boolean map = line.startsWith("#EXT-X-MAP:");
        String uri = attributes(line).get("URI");
        if (uri == null && !map) continue;
        if (uri == null
            || !uri.startsWith("\"")
            || !reference(uri.substring(1, uri.length() - 1), !map)) return false;
      } else if (line.startsWith("#EXT") && line.contains("URI=")) return false;
    }
    return !segment && !variant && media != master && (master || children.isEmpty());
  }

  // Commas inside quoted CODECS and group names do not separate attributes.
  private static Map<String, String> attributes(String line) {
    Map<String, String> fields = new HashMap<>();
    Matcher item = ATTRIBUTE.matcher(line);
    int i = line.indexOf(':') + 1;
    if (i == line.length() || line.endsWith(",")) throw new IllegalArgumentException();
    while (i < line.length()) {
      item.region(i, line.length());
      if (!item.lookingAt() || fields.put(item.group(1), item.group(2)) != null)
        throw new IllegalArgumentException();
      i = item.end();
    }
    return fields;
  }

  private static boolean bitrate(String value) {
    if (value == null || !value.matches("[0-9]{1,20}")) return false;
    return !value.matches("0+")
        && (value.length() < 20 || value.compareTo("18446744073709551615") <= 0);
  }

  private boolean reference(String value, boolean playlist) {
    if (value.startsWith("//") || value.indexOf('\\') >= 0 || value.length() > 7100) return false;
    URI reference = URI.create(value);
    if (reference.getRawPath() == null || reference.getRawPath().isEmpty()) return false;
    URI resolved = base.resolve(reference);
    if (!playlist)
      return LiveSources.mediaHost(resolved, base.getHost().equals(resolved.getHost()), rules)
          && !resolved.getRawPath().endsWith(".m3u8");
    if (!LiveSources.playlist(resolved.toString(), true, rules)) return false;
    children.add(resolved.toString());
    return children.size() <= MAX_CHILDREN;
  }

  static boolean denied(int code) {
    return code == 401 || code == 403 || code == 407 || code == 429 || code == 451;
  }
}
