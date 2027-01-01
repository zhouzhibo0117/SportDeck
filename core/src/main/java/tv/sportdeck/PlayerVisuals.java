package tv.sportdeck;

/** The athlete, their award-season team and the selected season stay in separate columns. */
final class PlayerVisuals {
  private PlayerVisuals() {}

  // The adjacent column owns the shirt number, including while a portrait is loading.
  static boolean roster(Painter p, League league, Match.Player who, int x, float y, int size) {
    if (who.number.isEmpty()) {
      p.playerPortrait(league, who, x, y, size);
      return false;
    }
    p.disc(x, y, size * .5f, Painter.blend(p.card, p.blue, .10f));
    Painter.Portrait status = p.portrait(league, who, x, y, size);
    if (status != Painter.Portrait.READY) Icon.JERSEY.draw(p.s, x, y, size * .64f, p.muted);
    return status == Painter.Portrait.ABSENT || status == Painter.Portrait.FAILED;
  }

  static void winner(QuickMenu.Choice choice, Subject who) {
    if (who != null) {
      choice.player(who.league, who.player).team(who.team);
    }
    choice.visual = (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      if (who != null) {
        p.playerPortrait(who.league, who.player, x + 60, cy, 62);
        p.badge(who.team, x + 535, cy, 53);
        p.teamLabel(who.team.name(p.en), x + 581, cy, w - 805, 25, p.muted);
      }
      p.playerLabel(choice.label, x + 116, cy, who == null ? w - 342 : 375, 30, Surface.LEFT);
      p.right(choice.value, x + w - 63, cy, 153, 28, choice.current ? p.blue : p.ink);
      (choice.current ? Icon.CHECK : Icon.RIGHT)
          .draw(p.s, x + w - 33, cy, 26, active || choice.current ? p.blue : p.muted);
      return true;
    };
  }

  static SemanticRow archiveTeam(Match.Team team, String games, String position, int year) {
    return (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      boolean single = !team.id.contains("+");
      if (single) {
        p.badge(team, x + 65, cy, 60);
        p.teamLabel(team.name(p.en), x + 120, cy, w - 412, 29, p.ink);
      } else {
        String[] ids = team.id.split("[+]");
        float step = (w - 242) / ids.length;
        for (int i = 0; i < ids.length; i++) {
          Match.Team club = LeaderHistory.club(p.d.catalog, League.NBA, year, ids[i]);
          p.badge(club, x + 48 + i * step, cy, 53);
          p.teamLabel(club.name(p.en), x + 86 + i * step, cy, step - 93, 26, p.ink);
        }
      }
      p.right(position + "   " + p.t("出场 ", "GP ") + games, x + w - 31, cy, 253, 27, p.blue);
      return true;
    };
  }

  static SemanticRow archiveStat(String name, String rate, String total) {
    return (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      p.left(name, x + 34, cy, 308, 29, p.ink);
      p.s.line(x + 353, y + 17, x + 353, y + h - 17, 2, p.soft);
      if ("–".equals(total)) {
        p.left(p.t("该赛季未记录", "Not recorded for this season"), x + 403, cy, 558, 25, p.muted);
      } else {
        p.left(p.t("场均", "Per game"), x + 395, cy, 139, 24, p.muted);
        p.right(rate, x + 655, cy, 105, 30, p.blue);
        p.left(p.t("累计", "Totals"), x + 742, cy, 118, 24, p.muted);
        p.right(total, x + w - 36, cy, 127, 30, p.ink);
      }
      return true;
    };
  }

  static String category(String option, boolean en) {
    if (option.startsWith("PTS")) return en ? "Points" : "得分";
    if (option.startsWith("REB")) return en ? "Rebounds" : "篮板";
    if (option.startsWith("A")) return en ? "Assists" : "助攻";
    if (option.startsWith("SOG")) return en ? "Shots on target" : "射正";
    if (option.equals("TD")) return en ? "Triple-double" : "三双";
    return en ? "Goals" : "进球";
  }

  private static Icon targetIcon(String option) {
    if (option.startsWith("PTS")) return Icon.BASKETBALL;
    if (option.startsWith("REB")) return Icon.REBOUND;
    if (option.startsWith("A")) return Icon.PASS;
    if (option.startsWith("G")) return Icon.BALL;
    if (option.equals("TD")) return Icon.PODIUM;
    return Icon.TARGET;
  }

  static SemanticAside targetAside(Subject who, String option, int value) {
    return p -> {
      p.centered(targetIcon(option), category(option, p.en), 413, 410, 544, 30, p.blue);
      p.playerPortrait(who.league, who.player, 413, 552, 177);
      if (who.team != null) p.badgeBesidePortrait(who.team, 413, 552, 89, 65);
      p.playerLabel(who.player.en, 413, 698, 559, 33, Surface.CENTER);
      if (who.team != null) {
        Match.Team team = who.team;
        String club = team.name(p.en);
        if (!p.en && p.d.catalog != null && !team.former && club.equals(team.en)) {
          String key = who.league.sport() + "." + team.id;
          if (team.en.equals(p.d.catalog.get(key, 2, ""))) club = p.d.catalog.get(key, 1, club);
        }
        p.left(who.league.compact(p.en), 163, 773, 168, 24, p.muted);
        p.right(club, 663, 773, 321, 24, p.muted);
      }
      int required = Milestone.required(option);
      String target = "TD".equals(option) ? p.t("三项上双", "Triple-double")
          : category(option, p.en) + "   " + required;
      p.s.box(151, 812, 524, 70, 20, Painter.alpha(p.blue, 29));
      p.mid(value < 0 ? target : target + "    ·    " + value + " / " + required,
          413, 847, 484, 30, p.blue);
      return true;
    };
  }

  static SemanticRow target(String option, boolean first, boolean tracking,
      boolean replacing, int value) {
    int limit = Milestone.required(option);
    return (p, x, y, w, h, active) -> {
      float cy = y + h / 2;
      int tint = tracking ? p.blue : p.ink;
      if (first || active) targetIcon(option).draw(p.s, x + 60, cy, 43, p.blue);
      else {
        p.s.line(x + 60, y + 13, x + 60, cy, 3, p.muted);
        p.s.line(x + 60, cy, x + 84, cy, 3, p.muted);
      }
      p.left(category(option, p.en), x + 106, cy, 230, 28, first || active ? tint : p.muted);
      String goal = "TD".equals(option) ? p.t("三项上双", "3 × 10+") : "" + limit;
      p.mid(goal, x + 390, cy, 145, "TD".equals(option) ? 25 : 39, tint);
      if (value >= 0) {
        String gap = value >= limit ? p.t("已达成", "Reached")
            : p.t("还差 " + (limit - value), (limit - value) + " to go");
        p.left(value + " / " + limit, x + 500, cy - 12, 118, 23, p.ink);
        p.right(gap, x + 784, cy - 12, 145, 23, p.blue);
        p.s.box(x + 500, cy + 14, 284, 8, 4, p.soft);
        if (value > 0) p.s.box(x + 500, cy + 14, 284f * Math.min(value, limit) / limit, 8, 4, p.blue);
      } else if (active) {
        p.mid(p.t("暂无本场数据", "No game stats yet"), x + 641, cy, 292, 24, p.muted);
      }
      float check = active && value >= limit && p.d.studio.screen != null
          && p.d.studio.screen.subject != null ? p.cue(60,p.d.studio.screen.subject.key + "/" + option + "/" + tracking,590,false) : 1;
      if (tracking) {
        float to = x+w-197;
        if (check < 1 && p.previousCue(60).endsWith("/"+option+"/false")) {
          float u = CueInk.part(check,0,.12f)*(1-CueInk.part(check,.61f,.77f));
          float q = CueInk.unit((check-.08f)/.59f);
          float dx = CueInk.lerp(x+783,to-4,q), dy=cy+17-11*q-136*q*(1-q);
          Icon ball = p.d.studio.screen.subject.league.basketball() ? Icon.BASKETBALL : Icon.BALL;
          if (u>0) ball.draw(p.s,dx,dy,20*u,p.blue);
          if (check>.63f) {
            p.s.clip(to-16,cy-16,32*CueInk.part(check,.63f,.91f),32);
            Icon.CHECK.draw(p.s,to,cy,32,p.blue);
            p.s.restoreClip();
          }
        } else Icon.CHECK.draw(p.s,to,cy,32,p.blue);
      }
      if (active || tracking)
        p.right(tracking ? active ? p.t("取消追踪", "Stop tracking") : p.t("追踪中", "Tracking")
            : replacing ? p.t("更换目标", "Switch target") : p.t("设为目标", "Set target"),
            x + w - 27, cy, 149, 24, tint);
      return true;
    };
  }
}
