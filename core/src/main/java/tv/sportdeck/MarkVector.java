package tv.sportdeck;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.regex.*;

/**
 * Only byte-pinned NBA variants. Read flat geometry and solid paints directly, without an XML
 * engine, external references, scripting, or general SVG support.
 */
final class MarkVector {
  interface Drawing {
    void size(float w, float h);

    VectorPath.Sink begin();

    void paint(int color, float width, boolean evenOdd);
  }

  private MarkVector() {}

  private static final Pattern STYLE = Pattern.compile("[.](st[0-9]+)\\s*\\{([^}]+)\\}");
  private static final Pattern SHAPE = Pattern.compile("<(path|polygon|rect)\\s+([^>]+)>");
  private static final Pattern FIELD = Pattern.compile("(\\w+)=\"([^\"]*)\"");
  private static final Pattern NUMBER =
      Pattern.compile("-?(?:[0-9]+(?:[.][0-9]*)?|[.][0-9]+)(?:[eE][+-]?[0-9]+)?");

  static void draw(String url, byte[] data, boolean dark, Drawing canvas) throws IOException {
    if (!SeasonMarks.vector(url)) throw new IOException("Unexpected vector");
    SeasonMarks.verify(url, data);
    String svg = new String(data, StandardCharsets.UTF_8);
    int start = svg.indexOf("viewBox=\"") + 9;
    String[] box = svg.substring(start, svg.indexOf('"', start)).split(" ");
    canvas.size(Float.parseFloat(box[2]), Float.parseFloat(box[3]));
    Map<String, String> styles = new HashMap<>();
    Matcher style = STYLE.matcher(svg);
    while (style.find()) styles.put(style.group(1), style.group(2).replaceAll("\\s+", ""));
    boolean hornets = SeasonMarks.HORNETS.equals(url);
    int layer = -1;
    Matcher shape = SHAPE.matcher(svg);
    while (shape.find()) {
      Map<String, String> values = new HashMap<>();
      Matcher attr = FIELD.matcher(shape.group(2));
      while (attr.find()) values.put(attr.group(1), attr.group(2));
      if (hornets) {
        // These indices belong exclusively to the verified 2003–08 SVG. Skip its
        // white page and, on dark surfaces, the two wordmark backing shapes.
        layer++;
        if (layer == 0 || dark && (layer == 1 || layer == 3)) continue;
        new Curve(values.get("d")).plot(canvas.begin());
        canvas.paint(hornetsInk(layer, dark), 0, true);
        continue;
      }
      String css = values.containsKey("class") ? styles.get(values.get("class")) : "fill:#000000;";
      boolean stroke = css.contains("stroke:#");
      if (css.contains("fill:none") && !stroke) continue;
      String hex = css.contains("#") ? css.substring(css.indexOf('#') + 1).split(";")[0] : "000000";
      if (hex.equals("fff")) hex = "ffffff";
      int color = 0xff000000 | Integer.parseInt(hex, 16);
      float width = stroke ? Float.parseFloat(css.split("stroke-width:")[1].split(";")[0]) : 0;
      VectorPath.Sink pen = canvas.begin();
      switch (shape.group(1)) {
        case "rect":
          float x = Float.parseFloat(values.get("x")), y = Float.parseFloat(values.get("y"));
          float w = Float.parseFloat(values.get("width")),
              h = Float.parseFloat(values.get("height"));
          pen.move(x, y);
          pen.line(x + w, y);
          pen.line(x + w, y + h);
          pen.line(x, y + h);
          pen.close();
          break;
        case "polygon":
          new Curve("M" + values.get("points") + "Z").plot(pen);
          break;
        default:
          new Curve(values.get("d")).plot(pen);
      }
      canvas.paint(color, width, css.contains("fill-rule:evenodd"));
    }
  }

  // Match the reviewed print and display palettes in beta_trim and beta_night.
  static int hornetsInk(int layer, boolean dark) {
    if (layer == 2 || layer == 29) return dark ? 0xffffffff : 0xff00778b;
    if (layer == 1 || layer == 3 || layer == 13 || layer == 15 || layer == 21) return 0xff280071;
    if (layer == 7 || layer == 14 || layer == 17 || layer >= 22 && layer <= 25) return 0xff00778b;
    if (layer >= 9 && layer <= 11 || layer == 28) return 0xffffc72c;
    if (layer == 4 || layer == 16 || layer == 20 || layer == 27) return 0xff000000;
    return 0xffffffff;
  }

  // The pinned artwork uses circular arcs only. Split at quarter turns so
  // tight turns and shallow arcs can use the same cubic path sink on every API.
  static void arc(
      VectorPath.Sink out,
      double x,
      double y,
      double r,
      boolean large,
      boolean sweep,
      float endX,
      float endY) {
    double dx = endX - x, dy = endY - y, length = Math.hypot(dx, dy);
    if (length == 0) return;
    double offset = Math.sqrt(Math.max(0, r * r / (length * length) - 0.25));
    if (large == sweep) offset = -offset;
    double ox = x + dx / 2 - dy * offset, oy = y + dy / 2 + dx * offset;
    double start = Math.atan2(y - oy, x - ox);
    double angle = Math.atan2(endY - oy, endX - ox) - start;
    if (sweep && angle < 0) angle += 2 * Math.PI;
    if (!sweep && angle > 0) angle -= 2 * Math.PI;
    int count = Math.max(1, (int) Math.ceil(Math.abs(angle) / (Math.PI / 2)));
    double step = angle / count, k = 4.0 / 3 * Math.tan(step / 4);
    r = Math.max(r, length / 2);
    for (int i = 1; i <= count; i++) {
      double nx = i == count ? endX : ox + r * Math.cos(start + step * i);
      double ny = i == count ? endY : oy + r * Math.sin(start + step * i);
      out.cubic(
          (float) (x - k * (y - oy)),
          (float) (y + k * (x - ox)),
          (float) (nx + k * (ny - oy)),
          (float) (ny - k * (nx - ox)),
          (float) nx,
          (float) ny);
      x = nx;
      y = ny;
    }
  }

  private static final class Curve {
    private final String path;
    private final Matcher numbers;
    private int pos;

    Curve(String path) {
      this.path = path;
      numbers = NUMBER.matcher(path);
    }

    private boolean more() {
      while (pos < path.length()
          && (path.charAt(pos) == ',' || Character.isWhitespace(path.charAt(pos)))) pos++;
      return pos < path.length();
    }

    private float next(float base) {
      if (!more() || !numbers.region(pos, path.length()).lookingAt())
        throw new IllegalArgumentException();
      pos = numbers.end();
      return base + Float.parseFloat(numbers.group());
    }

    void plot(VectorPath.Sink out) {
      float x = 0, y = 0, mx = 0, my = 0, cx = 0, cy = 0;
      char op = 0;
      boolean curve = false;
      while (more()) {
        if (Character.isLetter(path.charAt(pos))) op = path.charAt(pos++);
        boolean rel = Character.isLowerCase(op);
        float bx = rel ? x : 0, by = rel ? y : 0;
        char cmd = Character.toUpperCase(op);
        switch (cmd) {
          case 'M':
            out.move(mx = x = next(bx), my = y = next(by));
            op = rel ? 'l' : 'L';
            break;
          case 'H':
            out.line(x = next(bx), y);
            break;
          case 'V':
            out.line(x, y = next(by));
            break;
          case 'L':
            out.line(x = next(bx), y = next(by));
            break;
          case 'A':
            float r = next(0);
            if (r <= 0 || r != next(0) || next(0) != 0) throw new IllegalArgumentException();
            boolean large = next(0) == 1, sweep = next(0) == 1;
            float endX = next(bx), endY = next(by);
            arc(out, x, y, r, large, sweep, endX, endY);
            x = endX;
            y = endY;
            break;
          case 'C':
          case 'S':
            float a = cmd == 'C' ? next(bx) : curve ? 2 * x - cx : x;
            float b = cmd == 'C' ? next(by) : curve ? 2 * y - cy : y;
            cx = next(bx);
            cy = next(by);
            x = next(bx);
            y = next(by);
            out.cubic(a, b, cx, cy, x, y);
            break;
          case 'Z':
            out.close();
            x = mx;
            y = my;
            op = 0;
            break;
          default:
            throw new IllegalArgumentException();
        }
        curve = cmd == 'C' || cmd == 'S';
      }
    }
  }
}
