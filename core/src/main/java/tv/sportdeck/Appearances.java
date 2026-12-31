package tv.sportdeck;

import static tv.sportdeck.EspnFeed.*;

import java.util.*;
import org.json.JSONObject;

/** A box score may omit the bench. An absent line alone is never a DNP. */
final class Appearances {
  enum Status {
    PLAYED,
    UNUSED,
    UNLISTED,
    UNKNOWN;

    String label(boolean en) {
      switch (this) {
        case PLAYED:
          return en ? "Played" : "已出场";
        case UNUSED:
          return en ? "Unused" : "未上场";
        case UNLISTED:
          return en ? "Not listed" : "未进名单";
        default:
          return en ? "Unknown" : "出场未知";
      }
    }
  }

  private static final class Event {
    final String type, time;

    Event(String type, String time) {
      this.type = type;
      this.time = time;
    }
  }

  private final Map<String, Status> states = new HashMap<>();
  private final Map<String, List<Event>> events = new HashMap<>();
  private final Map<String, String> minutes = new HashMap<>();
  private boolean full;

  void record(JSONObject row, boolean played, boolean unused, String time) {
    String id = obj(row, "athlete").optString("id");
    if (id.isEmpty()) return;
    Status status =
        row.optBoolean("notInSquad") || row.optBoolean("inactive")
            ? Status.UNLISTED
            : played ? Status.PLAYED : unused ? Status.UNUSED : Status.UNKNOWN;
    if (states.containsKey(id) && states.get(id) != status) status = Status.UNKNOWN;
    states.put(id, status);
    if (played && time != null && time.matches("[0-9]{1,3}(:[0-5][0-9])?")) minutes.put(id, time);
  }

  void complete(JSONObject roster, int starters, int required) {
    full =
        starters == required
            && states.size() > required
            && (roster.optBoolean("complete") || roster.optBoolean("isComplete"));
  }

  Status status(String id) {
    if (states.containsKey(id)) return states.get(id);
    return full && !id.isEmpty() ? Status.UNLISTED : Status.UNKNOWN;
  }

  void incidents(List<JSONObject> entries, String team) {
    Set<String> seen = new HashSet<>();
    for (JSONObject e : entries) {
      if (team.isEmpty()
          || !team.equals(obj(e, "team").optString("id"))
          || e.optBoolean("shootout")
          || obj(e, "period").optInt("number") == 5) continue;
      String kind = obj(e, "type").optString("text");
      if (!kind.contains("Card")
          && !kind.contains("Goal")
          && !kind.startsWith("Penalty -")
          && !kind.equals("Shot On Target")) continue;
      String id = obj(first(e, "participants"), "athlete").optString("id");
      if (states.get(id) != Status.PLAYED) continue;
      String time = obj(e, "clock").optString("displayValue").replace("'", "′");
      if (FieldList.mark(time) < 0) continue;
      String key = e.optString("id", "");
      if (!key.isEmpty() && !seen.add(key)) continue;
      if (!events.containsKey(id)) events.put(id, new ArrayList<>());
      events.get(id).add(new Event(kind, time));
    }
  }

  static final class Fact {
    final String text, kind;
    final Icon icon;

    Fact(String text, String kind, Icon icon) {
      this.text = text;
      this.kind = kind;
      this.icon = icon;
    }
  }

  List<Fact> contribution(String id, FieldList f, boolean en) {
    List<Fact> items = new ArrayList<>();
    List<Event> list = events.get(id);
    boolean red = f != null && f.dismissed.contains(id);
    if (f != null && f.out.containsKey(id) && !red) {
      String label = en ? "Subbed off" : "被换下";
      items.add(new Fact(FieldList.minute(f.out.get(id)) + " " + label, "Substitution", Icon.DOWN));
    }
    if (f != null && f.in.containsKey(id) && f.in.get(id) > 0)
      items.add(new Fact(FieldList.minute(f.in.get(id)) + (en ? " Subbed on" : " 替补登场"),
          "Substitution", Icon.UP));
    if (list != null) {
      for (Event e : list) {
        if (e.type.startsWith("Shot") && list.size() > 1) continue;
        boolean dismissed = e.type.contains("Red Card") || e.type.contains("Second Yellow");
        Fact fact = new Fact(e.time + " " + EventNames.compact(e.type, en), e.type,
            EventNames.mark(e.type));
        if (dismissed) {
          items.add(0, fact);
          red = false;
        } else items.add(fact);
      }
    }
    if (red) items.add(0, new Fact(FieldList.minute(f.out.get(id)) +
        (en ? " Sent off" : " 罚下"), "Red Card", Icon.CARD));
    if (minutes.containsKey(id))
      items.add(new Fact(minutes.get(id) + (en ? " min" : " 分钟"), "", Icon.TIMER));
    return items;
  }
}
