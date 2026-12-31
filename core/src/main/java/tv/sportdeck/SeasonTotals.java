package tv.sportdeck;

import static tv.sportdeck.Archive.*;

import java.util.*;
import org.json.JSONObject;

/** Preserve team splits underneath one season. Incomplete inputs never create rates or counts. */
final class SeasonTotals {
  private SeasonTotals() {}

  static String period(JSONObject row) {
    String start = field(row, "startDate"), end = field(row, "endDate");
    start = validDay(start);
    end = validDay(end);
    if (start.isEmpty() || end.isEmpty() || start.compareTo(end) > 0) return "";
    return start + " – " + end;
  }

  private static String validDay(String input) {
    if (!input.matches("[0-9]{4}-[0-9]{2}-[0-9]{2}(T.*)?")) return "";
    return Profile.isoDate(
        input.substring(8, 10) + "/" + input.substring(5, 7) + "/" + input.substring(0, 4));
  }

  static int number(String raw) {
    return raw != null && raw.matches("[0-9]{1,7}") ? Integer.parseInt(raw) : -1;
  }

  static Season copy(Season row, String[] cells) {
    Season result =
        new Season(
            row.year,
            row.label,
            row.team,
            row.zh,
            row.competition,
            cells,
            row.complete,
            row.active,
            row.side);
    result.parts = row.parts;
    result.teamId = row.teamId;
    result.period = row.period;
    result.made = row.made;
    result.attempted = row.attempted;
    result.combined = row.combined;
    return result;
  }

  static void combine(List<Season> rows, boolean nba) {
    Map<String, List<Season>> groups = new LinkedHashMap<>();
    for (Season row : rows) {
      String key = row.year + "/" + row.competition + "/" + row.side;
      if (row.competition.isEmpty() || row.side == Side.OTHER) key += "/" + groups.size();
      if (!groups.containsKey(key)) groups.put(key, new ArrayList<>());
      groups.get(key).add(row);
    }
    rows.clear();
    for (List<Season> group : groups.values()) {
      Season sample = group.get(0);
      if (group.size() == 1 && !sample.combined) {
        rows.add(sample);
        continue;
      }
      List<Season> parts = new ArrayList<>();
      Set<String> ids = new HashSet<>();
      Season supplied = null;
      boolean ambiguous = false;
      int combined = 0;
      for (Season item : group) {
        if (item.combined) {
          supplied = item;
          combined++;
        } else {
          if (!item.teamId.matches("[1-9][0-9]{0,15}") || !ids.add(item.teamId)) ambiguous = true;
          parts.add(item);
        }
      }
      if (combined != 1) supplied = null;
      Side side = sample.side;
      String[] display =
          supplied != null ? supplied.values : ambiguous ? unavailable() : sum(parts, nba, false);
      Season full =
          new Season(
              sample.year,
              sample.label,
              "Multiple teams",
              "多队合计",
              sample.competition,
              display,
              false,
              false,
              side);
      full.combined = true;
      full.parts = parts;
      if (nba) {
        boolean complete = !ambiguous && !parts.isEmpty();
        if (supplied != null) {
          full.made = supplied.made;
          full.attempted = supplied.attempted;
          if (supplied.cumulative != null) full.cumulative = copy(full, supplied.cumulative.values);
          // Only substitute measures from complete splits agreeing with the provider's sample.
          int gp = number(display[0]);
          complete &= gp >= 0 && gp == number(sum(parts, true, true)[0]);
        }
        if (complete) {
          if (full.made < 0 || full.attempted < full.made) {
            full.made = attempts(parts, true);
            full.attempted = attempts(parts, false);
          }
          if (full.cumulative == null) {
            String[] total = sum(parts, true, true);
            for (int i = 2; i < 7; i++)
              if (!total[i].equals("–")) {
                full.cumulative = copy(full, total);
                break;
              }
          }
        }
        if (full.made >= 0 && full.attempted > 0 && full.made <= full.attempted) {
          String percentage = String.format(Locale.US, "%.1f", 100d * full.made / full.attempted);
          full.values[7] = percentage;
          if (full.cumulative != null) full.cumulative.values[7] = percentage;
        }
      }
      rows.add(full);
    }
  }

  private static String[] unavailable() {
    String[] values = new String[8];
    Arrays.fill(values, "–");
    return values;
  }

  private static int attempts(List<Season> parts, boolean made) {
    int sum = 0;
    for (Season row : parts) {
      if (row.made < 0 || row.attempted < row.made) return -1;
      sum += made ? row.made : row.attempted;
    }
    return sum;
  }

  static String[] sum(List<Season> rows, boolean nba, boolean totals) {
    String[] out = unavailable();
    if (rows.isEmpty()) return out;
    for (int i = 0; i < (nba ? 7 : 8); i++) {
      int sum = 0;
      for (Season row : rows) {
        Season source = nba && i > 0 ? row.cumulative : row;
        int n = source == null || source.values.length <= i ? -1 : number(source.values[i]);
        if (n < 0) {
          sum = -1;
          break;
        }
        sum += n;
      }
      if (sum < 0) continue;
      if (!nba || totals || i == 0) out[i] = "" + sum;
      else if (i > 1 && number(out[0]) > 0)
        out[i] = String.format(Locale.US, "%.1f", (double) sum / number(out[0]));
    }
    if (nba) {
      int made = attempts(rows, true), attempted = attempts(rows, false);
      if (made >= 0 && attempted > 0)
        out[7] = String.format(Locale.US, "%.1f", 100d * made / attempted);
    }
    return out;
  }

  static void choices(Deck d, Directory.Entry e) {
    boolean any = false;
    for (Season row : e.records()) if (row.combined) any = true;
    if (!any) return;
    d.menu.add(
        Icon.TABLE,
        d.tr("季中转队 · 分队明细", "Mid-season moves · Team splits"),
        () -> {
          d.menu.start(Icon.TABLE, d.tr("选择赛季", "Select season"));
          for (Season row : e.records()) {
            if (!row.combined) continue;
            d.menu
                .add(row.label + CareerVisuals.suffix(row.competition, d.english), () -> splits(d, e, row))
                .value(
                    row.parts.isEmpty()
                        ? d.tr("仅全季", "Season only")
                        : row.parts.size() + d.tr(" 队", " teams"));
          }
        });
  }

  private static void splits(Deck d, Directory.Entry e, Season row) {
    String season = e.league.basketball() && row.year > 0
        ? RankingSeason.label(e.league, row.year) : row.label;
    d.menu.start(Icon.TABLE, season + d.tr(" · 分队明细 · ", " · Team splits · ")
        + CareerVisuals.basis(d, e));
    d.menu.readOnly = true;
    addRow(d, e, row, true);
    for (Season part : row.parts) addRow(d, e, part, false);
    if (row.parts.isEmpty()) d.menu.add(d.tr("暂无分队统计", "No team splits available"), () -> {});
  }

  private static void addRow(Deck d, Directory.Entry e, Season row, boolean summary) {
    String name = summary ? d.tr("全季", "Full season") : (d.english ? row.team : row.zh);
    String detail = summary ? CareerVisuals.basis(d, e)
        : row.period.isEmpty() ? d.tr("日期未提供", "Dates unreported") : row.period;
    Season source = e.totals && e.hasTotals() && !summary ? row.cumulative : row;
    String[] labels = RecordPainter.labels(d, e);
    StringBuilder values = new StringBuilder();
    for (int i = 0; i < labels.length; i++)
      values
          .append(labels[i])
          .append(" ")
          .append(source == null || i >= source.values.length ? "–" : source.values[i])
          .append("   ");
    QuickMenu.Choice item = d.menu.add(name + " · " + detail, () -> {}).detail(values.toString().trim());
    item.visual = CareerVisuals.split(name, detail, CareerVisuals.club(d.catalog, e, row),
        labels, source, summary);
  }
}
