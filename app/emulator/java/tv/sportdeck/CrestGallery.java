package tv.sportdeck;

import android.content.Context;
import android.graphics.*;
import android.util.TypedValue;
import java.io.*;
import java.nio.file.Files;
import java.util.*;

/** Render the installed resources, including season aliases, with the same fit as match headers. */
final class CrestGallery {
  private final EmulatorSuite suite;
  private final Context context;
  private final CrestResources resources;
  private final String folder;
  private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
  private int aliases;

  CrestGallery(EmulatorSuite suite, String folder) {
    this.suite = suite;
    this.folder = folder;
    context = suite.getTargetContext();
    resources = new CrestResources(context);
  }

  int run() throws Exception {
    List<String> names = new ArrayList<>();
    Set<String> night = new HashSet<>();
    for (String line : Files.readAllLines(TestData.root.resolve("tools/beta_night.tsv")))
      night.add(line.split("\t")[0]);
    for (String line : Files.readAllLines(TestData.root.resolve("tools/beta_crests.tsv"))) {
      String[] fields = line.split("\t");
      String key = fields[0];
      names.add(key);
      if (!key.startsWith("nba_")) continue;
      for (boolean dark : new boolean[] {false, true}) {
        int expected = asset(key, dark && night.contains(key));
        int start = Integer.parseInt(key.substring(8)), end = Integer.parseInt(fields[1]);
        for (int y = start; y <= end; y++) {
          String id = key.substring(4, 7).toUpperCase(Locale.US) + "-" + y;
          String url = "https://cdn.ssref.net/req/202412290/tlogo/bbr/" + id + ".png";
          int value = resources.index.id(url, dark);
          if (value == 0 || resolve(value) != resolve(expected))
            throw new AssertionError("Wrong edition " + id + " night=" + dark);
          aliases++;
        }
      }
    }
    suite.report.append("resolved seasons and themes ").append(aliases).append("\n");
    names.sort(Comparator.comparing(n -> n.startsWith("nba_") ? "0" + n : "1" + n));
    for (boolean dark : new boolean[] {true, false}) {
      for (int at = 0; at < names.size(); at += 80) {
        Bitmap sheet =
            Bitmap.createBitmap(
                2160, 164 * Math.min(8, (names.size() - at + 9) / 10), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(sheet);
        canvas.drawColor(dark ? 0xff091638 : 0xfff3f6fb);
        paint.setColor(dark ? 0xffd6dff4 : 0xff182433);
        paint.setTextSize(15);
        for (int i = at; i < Math.min(at + 80, names.size()); i++) {
          String key = names.get(i);
          boolean alt = dark && night.contains(key);
          int id = asset(key, alt);
          int x = (i - at) % 10 * 216, y = (i - at) / 10 * 164;
          draw(canvas, id, 512, x + 79, y + 67, 146, 126);
          draw(canvas, id, 128, x + 183, y + 67, 40, 40);
          canvas.drawText(key + (alt ? "  *" : ""), x + 9, y + 149, paint);
        }
        save(sheet, (dark ? "night" : "day") + "-" + at / 80);
        sheet.recycle();
      }
    }
    verifyHornets();
    return names.size() * 4 + (context.getPackageName().endsWith(".beta") ? trophies() : 0);
  }

  // Coordinates in the reviewed 300-unit view box. Test actual Android alpha,
  // since a fill matched to one panel can look transparent in a contact sheet.
  private void verifyHornets() {
    for (boolean dark : new boolean[] {true, false}) {
      for (String key : new String[] {"nba_noh_2003", "nba_nok_2006", "nba_noh_2008"}) {
        Bitmap b = resources.render(asset(key, dark), 512);
        for (int[] point :
            new int[][] {{119, 45}, {148, 45}, {214, 62}, {98, 231}, {130, 231}, {186, 151}})
          pixel(b, key, point[0], point[1], false);
        for (int[] point : new int[][] {{91, 124}, {194, 124}, {236, 177}, {115, 48}})
          pixel(b, key, point[0], point[1], true);
        b.recycle();
      }
      Bitmap b = resources.render(asset("nba_chh_1989", dark), 512);
      pixel(b, "Charlotte", 110, 244, false);
      pixel(b, "Charlotte", 80, 124, true);
      b.recycle();
    }
    suite.report.append("Hornets transparent counters and retained paint passed in both themes\n");
  }

  private void pixel(Bitmap b, String key, int x, int y, boolean paint) {
    int a = Color.alpha(b.getPixel(x * b.getWidth() / 300, y * b.getHeight() / 300));
    if (paint ? a < 200 : a > 25) throw new AssertionError(key + " alpha " + x + "," + y + "=" + a);
  }

  private int trophies() throws Exception {
    List<String> lines = Files.readAllLines(TestData.root.resolve("tools/beta_prizes.tsv"));
    for (boolean dark : new boolean[] {true, false}) {
      Bitmap sheet =
          Bitmap.createBitmap(2000, 152 * ((lines.size() + 9) / 10), Bitmap.Config.ARGB_8888);
      Canvas c = new Canvas(sheet);
      c.drawColor(dark ? 0xff091638 : 0xfff3f6fb);
      paint.setColor(dark ? 0xffd6dff4 : 0xff182433);
      paint.setTextSize(12);
      for (int i = 0; i < lines.size(); i++) {
        String[] row = lines.get(i).split("\t");
        int id = resources.index.id(row[2], dark);
        if (id == 0 || !context.getResources().getResourceEntryName(id).equals(row[0]))
          throw new AssertionError(row[0]);
        int x = i % 10 * 200, y = i / 10 * 152;
        draw(c, id, 512, x + 72, y + 66, 131, 120);
        draw(c, id, 128, x + 167, y + 64, 46, 46);
        c.drawText(row[0].substring(6), x + 9, y + 143, paint);
      }
      save(sheet, dark ? "prizes-dark" : "prizes-light");
      sheet.recycle();
    }
    suite
        .report
        .append("award editions ")
        .append(lines.size())
        .append(" at two sizes and both themes\n");
    return lines.size() * 4;
  }

  private int resolve(int id) {
    TypedValue out = new TypedValue();
    context.getResources().getValue(id, out, true);
    return out.resourceId;
  }

  private int asset(String key, boolean night) {
    String name = "crest_" + key + (night ? "_night" : "");
    int value = context.getResources().getIdentifier(name, "drawable", context.getPackageName());
    if (value == 0) throw new AssertionError(name);
    return value;
  }

  private void draw(Canvas canvas, int id, int pixels, float x, float y, float w, float h) {
    Bitmap b = resources.render(id, pixels);
    Artwork art = BadgeBitmap.measure(b);
    float scale = art.scale(w, h);
    x += art.offsetX * scale;
    y += art.offsetY * scale;
    float dx = scale * b.getWidth() / 2, dy = scale * b.getHeight() / 2;
    canvas.drawBitmap(b, null, new RectF(x - dx, y - dy, x + dx, y + dy), paint);
    b.recycle();
  }

  void save(Bitmap sheet, String name) throws IOException {
    if (folder.isEmpty()) return;
    File dir = new File(context.getExternalCacheDir(), folder);
    if (!dir.isDirectory() && !dir.mkdir()) throw new IOException("Crest directory");
    try (OutputStream out = new FileOutputStream(new File(dir, name + ".png"))) {
      if (!sheet.compress(Bitmap.CompressFormat.PNG, 100, out)) throw new IOException(name);
    }
    suite.report.append("screen ").append(name).append("\n");
  }
}
