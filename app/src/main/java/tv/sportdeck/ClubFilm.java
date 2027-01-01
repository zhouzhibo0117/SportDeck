package tv.sportdeck;

import android.content.res.AssetManager;
import android.graphics.*;
import java.io.*;
import java.util.*;
import java.util.zip.InflaterInputStream;

/** Indexed vector display lists produced by tools/motion/compile.cjs. Local, read-only data. */
final class ClubFilm {
  final String team;
  private final byte[] data;
  private final Bitmap[] pieces;
  final int normal, score;
  private int pos;
  private final Path path = new Path();
  private final Paint ink = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Paint erase = new Paint();
  private final RectF oval = new RectF();
  private final PathMeasure ruler = new PathMeasure();
  private final Path section = new Path();
  private final float[] dash = new float[2];
  boolean vector = true;

  private ClubFilm(String id, Bitmap src, byte[] data) {
    team = id;
    this.data = data;
    normal = word();
    score = word();
    pieces = ClubLayers.prepare(id, src, next());
    ink.setStrokeCap(Paint.Cap.ROUND);
    ink.setStrokeJoin(Paint.Join.ROUND);
    erase.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
  }

  int bytes() {
    int total = data.length;
    if (pieces != null)
      for (Bitmap b : pieces) if (b != null) total += b.getAllocationByteCount();
    return total;
  }

  private static Map<String, int[]> index;

  private static synchronized Map<String, int[]> index(AssetManager assets) throws IOException {
    if (index != null) return index;
    Map<String, int[]> offsets = new LinkedHashMap<>();
    try (DataInputStream in = new DataInputStream(assets.open("clubs.motion"))) {
      if (in.readInt() != 0x53444331) throw new IOException("Club motion format");
      int count = in.readInt();
      if (count < 1 || count > 4096) throw new IOException("Club motion count");
      for (int i = 0; i < count; i++) {
        String id = Integer.toString(in.readInt());
        int offset = in.readInt(), length = in.readInt();
        if (offset < 8 + count * 12 || length <= 0 || length > 524288)
          throw new IOException("Club motion bounds");
        offsets.put(id, new int[] {offset, length});
      }
    }
    return index = Collections.unmodifiableMap(offsets);
  }

  static List<String> ids(AssetManager assets) throws IOException {
    return new ArrayList<>(index(assets).keySet());
  }

  static ClubFilm read(AssetManager assets, String id, Bitmap bitmap) throws IOException {
    int[] range = index(assets).get(id);
    if (range == null) return null;
    // The asset is uncompressed at the APK level. Seek straight to this club.
    byte[] compressed = new byte[range[1]];
    try (DataInputStream in =
        new DataInputStream(assets.open("clubs.motion", AssetManager.ACCESS_RANDOM))) {
      if (in.skipBytes(range[0]) != range[0]) throw new EOFException();
      in.readFully(compressed);
    }
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    try (InputStream in = new InflaterInputStream(new ByteArrayInputStream(compressed))) {
      byte[] buf = new byte[4096];
      for (int n; (n = in.read(buf)) != -1; ) {
        if (out.size() + n > 524288) throw new IOException("Club motion length");
        out.write(buf, 0, n);
      }
    }
    return new ClubFilm(id, bitmap, out.toByteArray());
  }

  private int next() { return data[pos++] & 255; }
  private int word() { return next() << 8 | next(); }
  private float number() { return (short) word() / 64f; }
  private int rgb() { return 0xff000000 | next() << 16 | next() << 8 | next(); }

  private Path shape() {
    path.rewind();
    path.setFillType(Path.FillType.WINDING);
    for (int n = next(); n > 0; n--) {
      int command = next();
      switch (command) {
        case 1: path.moveTo(number(), number()); break;
        case 2: path.lineTo(number(), number()); break;
        case 3: path.quadTo(number(), number(), number(), number()); break;
        case 4: path.cubicTo(number(), number(), number(), number(), number(), number()); break;
        case 5: path.close(); break;
        case 6:
          float x = number(), y = number();
          path.addRect(x, y, x + number(), y + number(), Path.Direction.CW);
          break;
        case 7: case 8:
          float cx = number(), cy = number(), rx = number(), ry = number();
          oval.set(cx - rx, cy - ry, cx + rx, cy + ry);
          if (command == 7) path.addOval(oval, Path.Direction.CW);
          else arc(cx, cy);
          break;
        default: throw new IllegalArgumentException("Unknown club path");
      }
    }
    return path;
  }

  private final Matrix rotate = new Matrix();

  private void arc(float x, float y) {
    float angle = (float) Math.toDegrees(number());
    float start = (float) Math.toDegrees(number()), sweep = (float) Math.toDegrees(number());
    if (angle == 0) path.arcTo(oval, start, sweep, path.isEmpty());
    else {
      section.rewind();
      section.arcTo(oval, start, sweep, true);
      rotate.setRotate(angle, x, y);
      path.addPath(section, rotate);
    }
  }

  private void paint(CrestArt a) {
    int alpha = next();
    ink.setShader(null);
    switch (next()) {
      case 0: ink.setColor(rgb()); break;
      case 1:
        int day = rgb(), night = rgb();
        ink.setColor(a.dark ? night : day);
        break;
      case 2: ink.setColor(a.sample(number(), number())); break;
      case 3:
        float x = number(), y = number(), radius = Math.max(.01f, number());
        int col = rgb();
        ink.setShader(new RadialGradient(x, y, radius, col, col & 0xffffff, Shader.TileMode.CLAMP));
        break;
      case 4:
        ink.setShader(new LinearGradient(number(), number(), number(), number(),
            rgb(), rgb() & 0xffffff, Shader.TileMode.CLAMP));
        break;
      default: throw new IllegalArgumentException("Unknown crest ink");
    }
    ink.setAlpha(alpha);
  }

  private void stroke(CrestArt a, int op) {
    ink.setStyle(op == 10 ? Paint.Style.FILL : Paint.Style.STROKE);
    if (op != 10) ink.setStrokeWidth(Math.max(.01f, number()));
    if (op == 12) {
      dash[0] = (short) word() / 16f;
      dash[1] = (short) word() / 16f;
    }
    paint(a);
    Path draw = shape();
    if (op == 12) {
      ruler.setPath(draw, false);
      section.rewind();
      do {
        ruler.getSegment(Math.max(0, -dash[1]), dash[0] - dash[1], section, true);
      } while (ruler.nextContour());
      draw = section;
    }
    a.c.drawPath(draw, ink);
  }

  void draw(CrestArt a) {
    int count = a.hit ? 30 : a.small ? 36 : 60;
    int first = a.hit ? 96 : a.small ? 60 : 0;
    pos = 5 + 4 * (first + Math.min(count - 1, (int) (a.t * count)));
    pos = word() << 16 | word();
    Canvas c = a.c;
    for (;;) {
      int op = next();
      switch (op) {
        case 0: return;
        case 1: c.save(); break;
        case 2: c.restore(); break;
        case 3: c.translate(number(), number()); break;
        case 4: c.rotate((float) Math.toDegrees((short) word() / 4096f)); break;
        case 5: c.scale((short) word() / 512f, (short) word() / 512f); break;
        case 6:
          int mode = next(), piece = mode & 15;
          c.save();
          if (mode >= 16) c.scale(1 / 3f, 1 / 3f);
          a.layer(piece == 0 ? a.bitmap : pieces[piece], next());
          c.restore();
          break;
        case 7:
          float x = number(), y = number();
          c.drawRect(x, y, x + number(), y + number(), erase);
          break;
        case 8: case 9:
          Path mask = shape();
          if (op == 9) mask.setFillType(Path.FillType.EVEN_ODD);
          c.clipPath(mask);
          break;
        case 10: case 11: case 12: stroke(a, op); break;
        default: throw new IllegalArgumentException("Unknown club motion");
      }
    }
  }
}
