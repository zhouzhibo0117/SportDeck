package tv.sportdeck;

import java.net.URI;
import java.util.*;
import java.util.regex.*;

/** Accept a live media list or one level of variants. Never fetch media while browsing. */
final class LivePlaylist {
  static final int MAX_CHILDREN = 6;
  private static final Pattern URI_ATTRIBUTE = Pattern.compile("(?:^|,)URI=\"([^\"]+)\"(?:,|$)");
  private static final Pattern BANDWIDTH =
      Pattern.compile("(?:^|,)BANDWIDTH=[1-9][0-9]{0,19}(?:,|$)");
  private static final Pattern DURATION = Pattern.compile("#EXTINF:[0-9]+(?:\\.[0-9]+)?,.*");
  private final URI base;
  private final Set<String> children = new LinkedHashSet<>();

  private LivePlaylist(String address) {
    base = URI.create(address);
  }

  static Set<String> parse(String address, String text) {
    if (!LiveSources.playlist(address) || text == null) return null;
    try {
      LivePlaylist list = new LivePlaylist(address);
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
        if (segment
            || variant
            || line.contains("URI=")
            || !BANDWIDTH.matcher(line.substring(line.indexOf(':') + 1)).find()) return false;
        variant = true;
      } else if (line.startsWith("#EXT-X-ENDLIST")
          || line.startsWith("#EXT-X-KEY")
          || line.startsWith("#EXT-X-SESSION-KEY")
          || line.startsWith("#EXT-X-DEFINE")
          || line.startsWith("#EXT-X-PLAYLIST-TYPE:VOD")) {
        return false;
      } else if (line.startsWith("#EXT") && line.contains("URI=")) {
        boolean map = line.startsWith("#EXT-X-MAP:");
        if (!map && !line.startsWith("#EXT-X-MEDIA:")) return false;
        Matcher attribute = URI_ATTRIBUTE.matcher(line.substring(line.indexOf(':') + 1));
        if (!attribute.find()
            || line.indexOf("URI=") != line.lastIndexOf("URI=")
            || !reference(attribute.group(1), !map)) return false;
      }
    }
    return !segment && !variant && media != master && (master || children.isEmpty());
  }

  private boolean reference(String value, boolean playlist) {
    if (value.startsWith("//") || value.indexOf('\\') >= 0 || value.length() > 7100) return false;
    URI reference = URI.create(value);
    if (reference.getRawPath() == null || reference.getRawPath().isEmpty()) return false;
    URI resolved = base.resolve(reference);
    if (!LiveSources.mediaHost(resolved)) return false;
    if (!playlist) return !resolved.getRawPath().endsWith(".m3u8");
    if (!LiveSources.playlist(resolved.toString())) return false;
    children.add(resolved.toString());
    return children.size() <= MAX_CHILDREN;
  }

  static boolean denied(int code) {
    return code == 401 || code == 403 || code == 407 || code == 429 || code == 451;
  }
}
