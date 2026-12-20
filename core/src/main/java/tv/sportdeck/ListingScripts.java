package tv.sportdeck;

/** Fixed reader scripts. Substitutions are single validated CSS identifiers. */
final class ListingScripts {
  private ListingScripts() {}

  static String rows(LiveRules rules) {
    return "(function(){return Array.from(document.querySelectorAll('#"
        + rules.token("loc-data-list")
        + " ul."
        + rules.token("item")
        + "')).slice(0,400).map(function(r){var value=function(css){var"
        + " n=r.querySelector(css);return n?n.textContent.trim().slice(0,64):''};var"
        + " a=Array.from(r.querySelectorAll('."
        + rules.token("lab_channel")
        + " a[href]')).find(function(a){return"
        + " a.hostname==='"
        + LiveSources.MATCH_HOST
        + "'});"
        + "return [value('."
        + rules.token("lab_events")
        + "'),value('."
        + rules.token("lab_time")
        + "'),value('."
        + rules.token("lab_team_home")
        + " ."
        + rules.token("name")
        + "'),"
        + "value('."
        + rules.token("lab_team_away")
        + " ."
        + rules.token("name")
        + "'),value('."
        + rules.token("lab_vs")
        + "'),a?a.href.slice(0,160):'']})})()";
  }

  static String links(LiveRules rules) {
    return "Array.from(document.querySelectorAll('."
        + rules.token("sub_channel")
        + " a')).filter(function(a){return"
        + " a.getClientRects().length&&a.target==='myplayer'&&a.href===location.href})";
  }

  static String menu(LiveRules rules) {
    return "[document.title,"
        + links(rules)
        + ".map(function(a){return a.textContent.trim().slice(0,40)})]";
  }

  static String selected(LiveRules rules) {
    return "classList.contains('" + rules.token("play") + "')";
  }

  static String active(LiveRules rules) {
    return links(rules)
        + ".filter(function(a){return a."
        + selected(rules)
        + "}).map(function(a){return a.textContent.trim()})";
  }
}
