package tv.sportdeck;

import java.awt.Font;
import java.awt.font.FontRenderContext;
import java.awt.font.TextAttribute;
import java.awt.font.TextLayout;
import java.io.File;
import java.text.AttributedString;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Java2D uses the packaged faces for Latin text and a host font for missing glyphs. */
final class DesktopText {
  private static final Map<TypeStyle, Font> faces = new EnumMap<>(TypeStyle.class);
  private final Font normal, bold;
  private final Map<String, TextLayout> cache =
      new LinkedHashMap<String, TextLayout>(256, .75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, TextLayout> entry) {
          return size() > 1024;
        }
      };

  DesktopText() throws Exception {
    normal = fallback("SD_FONT", Font.PLAIN);
    bold = fallback("SD_BOLD", Font.BOLD);
    synchronized (faces) {
      for (TypeStyle role : TypeStyle.values()) {
        if (!faces.containsKey(role)) {
          File file = new File("app/src/main/assets", role.asset);
          faces.put(role, Font.createFont(Font.TRUETYPE_FONT, file));
        }
      }
    }
  }

  private static Font fallback(String key, int style) throws Exception {
    String path = System.getenv(key);
    return path == null
        ? new Font("SansSerif", style, 24)
        : Font.createFont(Font.TRUETYPE_FONT, new File(path));
  }

  TextLayout layout(String text, float size, boolean strong, FontRenderContext context) {
    TypeStyle role = TypeStyle.of(text, size, strong);
    String key = role.name() + ":" + size + ":" + text;
    TextLayout result = cache.get(key);
    if (result != null) return result;
    Font font = faces.get(role).deriveFont(size);
    int missing = font.canDisplayUpTo(text);
    if (missing < 0) result = new TextLayout(text, font, context);
    else {
      Font system = (strong ? bold : normal).deriveFont(size);
      AttributedString runs = new AttributedString(text);
      runs.addAttribute(TextAttribute.FONT, font);
      for (int i = missing; i < text.length(); ) {
        int cp = text.codePointAt(i);
        int next = i + Character.charCount(cp);
        if (!font.canDisplay(cp)) runs.addAttribute(TextAttribute.FONT, system, i, next);
        i = next;
      }
      result = new TextLayout(runs.getIterator(), context);
    }
    cache.put(key, result);
    return result;
  }
}
