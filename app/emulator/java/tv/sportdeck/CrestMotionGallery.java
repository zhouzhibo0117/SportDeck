package tv.sportdeck;

import android.content.Context;
import android.graphics.*;
import java.nio.file.Files;
import java.util.*;

/** Exercise the installed current-season art and motion tracks on a software canvas. */
final class CrestMotionGallery {
  private static final int NBA = 30, CLUBS = 457, COLUMNS = 5, PAGE = 50;
  private static final int CELL_W = 284, CELL_H = 130;
  private static final float[] PHASES = {0, .32f, .49f, .66f, 1};
  private final EmulatorSuite suite;
  private final Context context;
  private final CrestGallery screens;
  private final CrestResources resources;
  private final CrestArt art = new CrestArt();
  private final Paint label = new Paint(Paint.ANTI_ALIAS_FLAG);
  private final Set<String> bundled = new HashSet<>();
  private final Map<String, String> providers = new HashMap<>();
  private final Map<String, String> clubsByResource = new HashMap<>();
  private int frames;

  CrestMotionGallery(EmulatorSuite suite, String folder) {
    this.suite = suite;
    context = suite.getTargetContext();
    screens = folder.isEmpty() ? null : new CrestGallery(suite, folder);
    resources = new CrestResources(context);
    label.setTextSize(13);
  }

  int run() throws Exception {
    Catalog names = TestData.catalog();
    List<String> clubs = ClubFilm.ids(context.getAssets());
    if (clubs.size() != CLUBS || new HashSet<>(clubs).size() != CLUBS)
      throw new AssertionError("Expected " + CLUBS + " distinct football tracks");
    for (String line : Files.readAllLines(TestData.root.resolve("tools/beta_crests.tsv"))) {
      String[] fields = line.split("\t");
      // Current packaged ESPN marks may have no separate provider snapshot.
      if (fields[0].startsWith("club_")) clubsByResource.put("crest_" + fields[0], fields[3]);
    }
    for (String line : Files.readAllLines(TestData.root.resolve("tools/beta_night.tsv")))
      bundled.add("crest_" + line.split("\t")[0] + "_night");
    for (String line : Files.readAllLines(TestData.root.resolve("tools/crest_sources.tsv"))) {
      String[] fields = line.split("\t");
      String key = "snapshot_" + fields[0];
      providers.put(fields[2], key);
      bundled.add(key);
      if (!fields[3].equals("-")) bundled.add(key + "_night");
    }

    Panel large = new Panel(92, 108);
    Panel small = new Panel(49, 62);
    try {
      for (boolean dark : new boolean[] {true, false}) {
        for (int at = 0; at < NBA + CLUBS; at += PAGE) {
          int count = Math.min(PAGE, NBA + CLUBS - at);
          Bitmap sheet = null;
          Canvas page = null;
          if (screens != null) {
            int rows = (count + COLUMNS - 1) / COLUMNS;
            sheet = Bitmap.createBitmap(COLUMNS * CELL_W, rows * CELL_H, Bitmap.Config.ARGB_8888);
            page = new Canvas(sheet);
            page.drawColor(dark ? 0xff091638 : 0xfff3f6fb);
            label.setColor(dark ? 0xffd6dff4 : 0xff182433);
          }
          try {
            for (int i = 0; i < count; i++) {
              int position = at + i;
              boolean nba = position < NBA;
              String id = nba ? Integer.toString(position + 1) : clubs.get(position - NBA);
              League league = nba ? League.NBA : League.PREMIER;
              String key = league.sport() + "." + id;
              String url = nba ? names.badge(league, id, "") : names.clubBadge(league, id);
              Match.Team team =
                  Subject.team(id, names.get(key, 2, ""), names.get(key, 1, ""),
                      names.code(league, id, ""), url);
              if (!CrestTimeline.supported(names, league, team, 0))
                throw new AssertionError("Unsupported current crest " + key + " " + url);
              if (dark) url = ClubMarks.forDark(id, url);
              int resource = verifySource(names, team, nba, url, dark);
              // Both slots use the same 128 px decode on the live board.
              Bitmap b = resources.render(resource, 128);
              try {
                ClubFilm film = nba ? null : ClubFilm.read(context.getAssets(), id, b);
                if (!nba && film == null) throw new AssertionError("Missing track " + key);
                Artwork fit = BadgeBitmap.measure(b);
                int x = i % COLUMNS * CELL_W, y = i / COLUMNS * CELL_H;
                String name = key + (dark ? " dark" : " light");
                // The small focus and score variants have separate encoded tracks.
                large.check(b, fit, film, id, nba, dark, CrestTimeline.Cue.FOCUS,
                    name, page, x + 108, y);
                small.check(b, fit, film, id, nba, dark, CrestTimeline.Cue.FOCUS,
                    name, page, x + 216, y);
                small.check(b, fit, film, id, nba, dark, CrestTimeline.Cue.SCORE,
                    name, page, x + 216, y + 64);
                if (page != null)
                  page.drawText(key + "  " + team.abbr, x + 6, y + 122, label);
              } finally {
                b.recycle();
              }
            }
            if (sheet != null)
              screens.save(sheet, "motion-" + (dark ? "dark-" : "light-") + at / PAGE);
          } finally {
            if (sheet != null) sheet.recycle();
          }
        }
      }
    } finally {
      large.recycle();
      small.recycle();
    }
    suite.report.append("Crest motion, 30 NBA and 457 football teams in both themes. ")
        .append("Original, focus (92), upper focus / lower score (49). Frames checked ")
        .append(frames).append('\n');
    return frames;
  }

  // Resolve the expected name independently of the APK index. A missing provider variant
  // must not be hidden by falling back to a different drawable or by an unrelated team ID.
  private int verifySource(Catalog names, Match.Team team, boolean nba, String url, boolean dark) {
    String provider = providers.get(url);
    String id = team.id;
    String suffix = url.contains("/500-dark/") ? "_dark" : "";
    String crest = "crest_club_" + id + suffix;
    if (nba) {
      String slug = names.get("nba." + id, 3, "");
      if (!("snapshot_nba_" + slug + suffix).equals(provider))
        throw new AssertionError("Wrong NBA source " + id + " " + url);
    } else if (!url.equals(clubsByResource.get(crest))
        && !("snapshot_soccer_" + id + suffix).equals(provider)
        && !(provider != null && url.equals(names.footballBadge(id)))) {
      throw new AssertionError("Wrong club source " + id + " " + url);
    }
    String expected = !nba && clubsByResource.containsKey(crest) ? crest : provider;
    if (dark && bundled.contains(expected + "_night")) expected += "_night";
    int actual = resources.index.id(url, dark);
    if (actual == 0 || !context.getResources().getResourceEntryName(actual).equals(expected))
      throw new AssertionError("Expected " + expected + " for " + url + " dark=" + dark);
    return actual;
  }

  private final class Panel {
    final int slot, edge;
    final Bitmap frame, reference;
    final Canvas canvas, original;
    final RectF dst = new RectF();
    final Paint filter = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.FILTER_BITMAP_FLAG);
    final int[] start, pixels, best;

    Panel(int slot, int edge) {
      this.slot = slot;
      this.edge = edge;
      frame = Bitmap.createBitmap(edge, edge, Bitmap.Config.ARGB_8888);
      reference = Bitmap.createBitmap(edge, edge, Bitmap.Config.ARGB_8888);
      canvas = new Canvas(frame);
      original = new Canvas(reference);
      start = new int[edge * edge];
      pixels = new int[start.length];
      best = screens == null ? null : new int[start.length];
    }

    void check(Bitmap b, Artwork fit, ClubFilm film, String id, boolean nba, boolean dark,
        CrestTimeline.Cue cue, String name, Canvas page, int x, int y) {
      float scale = fit.scale(slot, slot);
      float cx = edge / 2f + fit.offsetX * scale, cy = edge / 2f + fit.offsetY * scale;
      float dx = b.getWidth() * scale / 2, dy = b.getHeight() * scale / 2;
      dst.set(cx - dx, cy - dy, cx + dx, cy + dy);
      reference.eraseColor(Color.TRANSPARENT);
      original.drawBitmap(b, null, dst, filter);
      reference.getPixels(start, 0, edge, 0, 0, edge, edge);
      int visible = 0;
      for (int pixel : start) if (Color.alpha(pixel) >= 32) visible++;
      if (visible < 16) throw new AssertionError("Empty artwork " + name);
      if (page != null && slot == 92) page.drawBitmap(reference, x - edge, y, null);
      String variant = name + " " + cue + " " + slot;
      CrestTimeline.Play play = new CrestTimeline.Play(cue, id, id, nba, 0);
      int peak = 0;
      for (float t : PHASES) {
        frame.eraseColor(Color.TRANSPARENT);
        art.render(canvas, b, dst, slot, slot, play, film, dark, t);
        frames++;
        if (t == 0 || t == 1) {
          if (!frame.sameAs(reference))
            throw new AssertionError("Static mismatch " + variant + " phase=" + t);
          continue;
        }
        frame.getPixels(pixels, 0, edge, 0, 0, edge, edge);
        int delta = 0, ink = 0;
        for (int i = 0; i < pixels.length; i++) {
          int a = start[i], p = pixels[i];
          if (Color.alpha(p) >= 32) ink++;
          if (a == p || Math.max(Color.alpha(a), Color.alpha(p)) < 32) continue;
          if (Math.abs(Color.alpha(a) - Color.alpha(p)) > 16
              || Math.abs(Color.red(a) - Color.red(p)) + Math.abs(Color.green(a) - Color.green(p))
                  + Math.abs(Color.blue(a) - Color.blue(p)) > 48) delta++;
        }
        if (ink < visible / 3)
          throw new AssertionError("Missing crest " + variant + " phase=" + t);
        if (delta > peak) {
          peak = delta;
          if (best != null) System.arraycopy(pixels, 0, best, 0, pixels.length);
        }
      }
      if (peak < 2) throw new AssertionError("No motion " + variant);
      if (page != null) {
        frame.setPixels(best, 0, edge, 0, 0, edge, edge);
        page.drawBitmap(frame, x, y, null);
      }
    }

    void recycle() {
      reference.recycle();
      frame.recycle();
    }
  }
}
