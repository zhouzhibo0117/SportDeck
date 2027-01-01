# Remote guide

[SportDeck](../README.md) · [Quick reference in Chinese](../README.zh-CN.md)

The directional pad, **OK** and **Back** cover every main task. The highlight shows which control will receive the next key.

Lower-right captions show for one second and fade over 250 ms. The remote guide stays at the lower left. The page count appears beside profile tabs, the playback icon beside the replay clock and **Stats delayed** beside the game tabs when an earlier snapshot is still on screen.

## SportDeck 1.2.2

Pause on a game, standings row or calendar date for its short transition. In full-screen playback use **Left** for the statistics sheet, **Left** again for player rows and **Back** to return. Animations do not add a key or delay the selection. [Less Motion](#motion-and-data) applies separately from the team logo switch.

## SportDeck 1.2.1

- During [live video](#live-video), press **Left** in full screen for team stats and game details. Press **Left** again to browse individual players on either team. **Right** from full screen opens other games.
- Rest on a game card to see both crests move once. To disable just these animations, open [Settings → Team logo animations](#motion-and-data).

## SportDeck 1.2.0

- In **Games**, the day grid starts on Monday. Select **Full month** separately. The centred day stays fixed. The top-right badge counts loaded games and a star identifies followed games. The director progress bar shows when the next switch is due. When placing a game in multiview, the miniature highlights the destination and any slot being swapped.
- During video playback, **Up** opens the feed chooser. The left column keeps source identifiers in place. Focus a feed for measured start time, if available. Press **Down** for the competition badge, both crests and the score. The strip expands when you adjust the delay. A delayed score can stay blank until a suitable sample arrives.
- In **Parallel matchday**, the preview distinguishes the fictional demo from games you choose. With a protected game, scoring marks and the next scorer disappear. **Left/Right** move one minute instead of seeking a scoring event.
- In **Following**, use the filter controls above saved items. In **Discover**, the watched action can be undone. On a player’s season table, check the grouping and the per-game or totals heading before comparing splits.
- In a match, open **Insights** for a brief lower-right hint. Press **OK** at any time on the rates page for the full definitions. The lineup time picker can jump to the previous or next recorded change.
- Select a **Turning points** entry and press **OK** to open the scoring log. In **Scoring plays**, move **Up** or **Down** through individual scores. The first row of a group carries the team crest. The clock stays in the same column even when two free throws share the same time.

## Navigation and focus

- The outline follows the next keypress. A tinted tab and a short line mark the current page when focus is elsewhere. The line follows tab changes unless motion is reduced.
- The magnifying glass stays beside the logo when Layout and Filter disappear on other tabs. From **Games**, press **Left** once for Filter, twice for Layout or three times for Search. Press **OK** on the magnifying glass to open Search. **Back** returns to the button. A second **Back** restores the active tab. Moving right through Layout and Filter to Games keeps the schedule open if you were viewing it.
- From the main game, press **Up** to focus **Games**. The shortcuts work without a hint row. Press **Down** for Schedule, **Up** again for Search or **OK** for Spotlight. Hold Left or Right to move the outline across tabs to Settings. Release to show the current section or press **OK** immediately to activate the focused control. Game Center and Settings open on confirmation.
- In a player ranking, the focused column and footer count the remaining **Right** presses. The season and current basis stay visible while you read rows. **Back** restores the filters. From the player name press **Right** for the team and **Right** again to open the menu on **Compare players**. **OK** adds this player. Repeat for the second player. **Back** closes the menu on the same team cell without adding anyone.
- After the first selection, the player's name and **Pick one more** stay in the lower right through page changes and full rankings. On another row, **Compare with** names the first player and previews both names. **Clear** names the player it removes and leaves the cursor in place. Repeating the same player or switching competitions opens a separate choice.
- Player comparisons keep the raw values and show differences for matching rows. Read each signed value from the named player's perspective. The selected category appears first. A tie has no sign. A missing value, a failed load or a mismatched season suppresses the summary.
- Match the colours in two-team charts to the team labels. Similar colours trigger an alternate colour or a change of lightness. The NBA visiting team appears first. On a shot chart, the green dot counts a make and the pink cross counts a miss. Counts include only shots with coordinates in the selected range. A new NBA shot is marked at its recorded location. A ring closes around a make and a cross marks a miss.
- A score correction stays for 2.5 seconds. A close finish, extra time, overtime or a shootout can mark the live status. Hidden, delayed and stale scores suppress the extra emphasis. The main game shows the last known update time when available.
- Selecting a club or national team in the profile leaves the season summary in place. The summary names a team only when the season and team can be matched to one entry. An award symbol fills the slot if an image is missing.

## SportDeck 1.1.0

In Data, choose LaLiga, Players and Barcelona. Open Pedri to see the season above five labelled numbers. Down selects a team spell. Right moves to national teams. Back returns to the overview, then to the same roster. For a historical badge, use NBA, 2006/07, Teams and New Orleans/Oklahoma City. In Honours, select a grouped award to compare its editions.

See [artwork coverage](PRIZES.md) for trophies and [emulator checks](EMULATOR_QA.md) for reproducible examples.

For the Jordan example, open Data → NBA → 1984/85 → Awards → Rookie of the Year. Move to Honours and press OK on the tab for By honour. Move down to All-NBA First Team and press OK to browse all ten years. Choose a year to return to that entry on the timeline.

| Start here | What to try |
| --- | --- |
| Games, with the featured game focused | Press Up twice for Find. Choose a team and shirt number to find a player. From any main tab, Up opens Find. |
| Games | Press OK on the featured game to read its details. From the Games tab use Down for the schedule. From a later page of the multi-game layout, Back moves to the tabs and OK restores your selection. |
| Data → NBA → Steals | From the category bar, press Up and OK. The check mark shows the applied season. Move across years, confirm to change or press Back to cancel. On an early empty table, OK jumps to the first season with that statistic. |
| Data → Awards → Award list | Select an award to jump to the first recipient for the season. The count includes ties. |
| Schedule time bar | Open a viewing night. A night starts at 18:00 local time and ends at noon the next day. Channel keys switch nights. The current-time action returns to live games first. |
| Schedule game | Press Right to hide scores, choose a delay, open analysis, follow the game or pin it. Missing snapshots stay hidden while the delay fills. A video provider can still show scores in its own stream. |
| Full-screen video | Use Right for other games, then confirm a switch. Up and Down reach sources and scores. Only one video plays. |
| NBA player ranking | From each name press Right, Right, OK to compare two players. Left opens the usual tools when it is free of column navigation. Switch seasons from the comparison. Press Down on the last row to continue a longer list. |
| Team or player profile | Move up from the overview to inspect an earlier era or change career scope. Open a grouped title and choose the year for available finals, brackets and rosters. Menu can return to the originating game. |
| Following, Discover and Game Center | Open the catch-up report when available. Try a themed collection and the four-team final-day simulation. The demo uses fictional teams and leaves the previous selection intact. |
| Settings | The version and update action are on the first level. Beta opens manual installation instructions. The stable channel stays separate. |

## Motion and data

The destination row responds immediately. Repeated input cancels old transitions. **Settings → Visual effects → Less Motion** or **Solid** keeps labels, numbers and focus available without motion. Disabling the system animator duration scale also suppresses these effects.

**Settings → Team logo animations** controls the crests independently and starts enabled. Rest on a card for 200 ms. The second crest starts 100 ms later. A fast scroll cancels a pending play. Selecting the same card again within the page keeps it still. Team and match details give the artwork more time. In Discover, search, Following and rankings, pause on the team or focus the team column. Adding a team to Following gives it a star.

Only a clean live change can trigger a score cue. Close NBA updates for the same team share a 3.8-second cooldown. A confirmed win, advancement or championship can play once for the recipient. Hidden or delayed scores, replays and historical marks remain still. Missing artwork keeps its usual fallback.

- The Games time bar controls one list. A selected day or month limits it to that local interval. **This week** returns to the local Monday–Sunday range.
- From a football formation, select a shirt, exit player selection with **Back** and press **Down** for the roster. In **Match center**, choose a five-minute interval for its recorded shots. With ordered penalty data, step through attempts with **Up** and **Down**.
- In NBA **Insights**, press **Down** twice for a scoring breakdown. **OK** swaps the reference team. The page requires both box scores to reconcile with the game. The time and order of free throws are preserved.
- During [live video](#live-video), **Left** and **Right** move the open feed list to either edge or adjust the delay while the score strip shows delay controls. Close these controls to open a side panel.
- Feed verification can leave the current picture playing. After decoder replacement the old feed is marked previous until a new first frame arrives. **Down** shows the timed score with its data timestamp. The data may lead the video.

## Top bar

**Left** and **Right** move between **Games**, **Discover**, **Data** and **Following**. With Games selected, press **Down** for the schedule or **OK** for the featured game. **Down** on Following opens shortcuts to follow management, updates and any pending recap. **OK** enters the game list. **OK** on an empty list opens Find or Manage follows.

**Game Center** is a separate button immediately right of Following. Press **OK** or **Down** to open it. Choose Find, Manage follows, Edit multiview, Updates, Auto Director or Parallel matchday. Press **Up** from the first row for the current match when available. A schedule row also has a **Right** shortcut. Layout, filter and settings wait for **OK**.

**Back** steps out of the current selection. From a game it returns to the focused row, then the competition rail. Another **Back** returns to the Games tab or the date search’s originating view. At the top level, **Back** returns to Home. On Home it releases the tab bar before exiting.

## Games, Discover and Data

- Choose **Data → Awards** for the selected competition. **Left** goes to an earlier recorded season and **Right** to a later one. **Up** from the first row opens the controls. Use **OK** on the year for a direct jump. The filter offers categories represented in this edition. **Champions** opens the original cross-season archive. **Back** restores the previous selection and leaves the rankings season unchanged.
- **OK** opens the team, a verified athlete or a historical award card. On that card, choose a recorded year and press **OK** for the club. To compare recipients, open the category filter and choose **Past winners**. A history icon indicates a list of winners across years. **Channel up/down** pages through long lineups. An empty season keeps the year selector focused.
- In a team opened from historical standings, Teams, Awards or Champions, press **Left** from Overview for the selected squad. The NBA list contains regular-season appearances including traded players. Football uses the competition roster for that edition. **OK** opens the player with the matching season highlighted when available.

- **Games** orders all match states by local kickoff. Press **Down** from the tab for This week, Previous, Next, Go to date and Search. Press **OK** on the tab for the featured game. On the time bar, channel buttons change the week, day or month. **Down** from a period control opens its matches or, when empty, the competition rail.
- **Discover** opens on a classic. Press **Up** for Shuffle, Related games, In form or a sport filter. Channel buttons step through picks. Below the game, open a team or player with **OK**. The current selection survives returning from details.
- **Data** opens on Search with the active table visible. **Left** selects the competition rail. **Right** reaches Teams, Players, Season, By date and the available competition actions. **Down** from Search or Season chooses the current category. **Left/Right** switches statistics and **Down** enters rows. **Up** from a category returns to Season. **Back** from a category returns to Search.
- On an empty current category, **OK** opens the season picker. For a missing past ranking, **OK** can open **More stats** to choose another category or year. For a verified Club World Cup edition with no group standings, **OK** opens the same edition’s draw. After a failed request, **OK** retries the query.
- **Teams** is one **Right** from Search. Press **OK**, then **Up/Down** to preview each squad. Press **OK** on a team to open its profile or **Right** to select a player. From the player list, **Left** returns to the team column. The channel keys page either list.
- **Players** is two **Right** presses from Search. **OK** opens the competition directory. From a player press **Right** for the surname filter, then **Right** again for position. Choose **All** to clear a filter. A third action appears for remaining teams or missing records. **OK** opens the selected player's profile. **Back** restores the row and filters. Changing teams clears the filters.
- **Full** expands the current team or player table. From a category, press **Up**, move to the last action on the top row, then press **Down → OK**. **Up** from the first record opens list filters. Move one record vertically or change pages with **Left/Right** or the channel buttons. **Back** from a profile restores the record. Closing the full list returns to its corresponding page.
- A Search key delivered to the app from a main tab opens Data search. From a game or data search try **NBA 2016**, **Premier League 2011/12**, **202501** or **2025-06-23**. A single year refers to the ending year for split-season rankings and the local calendar year for individual classic games.
- The separate Beta app updates only from another signed Beta APK. Use the public SportDeck icon for stable updates.

## Home

| Task | Controls |
| --- | --- |
| Open the current game | Select **Game Details** and press **OK**. |
| Change games | Press **Down** for the score strip, then **Left** or **Right**. From Spotlight, channel buttons move directly between games. |
| Reach the top bar | Press **Up** from the main score or top row. From the strip, press **Up** once to return to the main score, then again for navigation. |
| Search | From the main score, press **Up** twice. **Up → Left → Left → Left → OK** also opens Search via the magnifying glass. |
| Filter Home | From the main score, press **Up → Left → OK** to open the funnel. Toggle entries with **OK**. Changes save immediately. **Back** restores focus to the funnel. Press **Down** for games. |
| Change layout | Press **Up → Left → Left → OK** from the main score. Pick **Spotlight**, **Multiview** or **Auto Director**. |
| Pin games | Open **Home layout → Customize multiview**. Choose a layout, assign games to slots and select **Show multiview**. Leave a slot on **Auto** to fill it from the schedule. |
| Pause rotation | In **Auto Director**, select the pause button or use **Play/Pause**. Choose 8, 15 or 30 seconds in **Home layout → Rotation interval**. **Smart rotation** can hold a close finish. |

Home starts with all competitions enabled (29). After **Clear selection**, press **OK** again on **Undo** within five seconds to restore the previous set. Editing the selection or leaving the picker ends the undo window. If the selection has no games, press **OK** on Home to edit it.

The filter applies to Spotlight, the score strip, Multiview and Auto Director. Hidden pins return when you reselect their competitions. Games, Data and Following keep their full lists.

The board lists live games by kickoff time, then upcoming games, then the latest finishes. Other statuses come last. Spotlight keeps the game you picked through score updates. Smart rotation can hold a close game and favors live games you track.

**Back** leaves a selection before closing its page. At the root of Home, **Back** exits. **Menu** opens settings on the main pages, closes settings when open and goes back inside Center. Use the gear after leaving a profile or row selection.

### Settings and temporary layouts

Use the gear to change the language, appearance, effects, image cache, live rules or ranking text. Move across appearance and effects to preview a sample. **OK** saves the selection and **Back** discards a preview. The current choice keeps its check mark while you browse.

In the three-game layout, press **OK** on a smaller game and choose **Swap with main game**. The game stays selected. Opening the wall from Center leaves the saved Home layout unchanged. When all selected competitions are quiet, **Right** opens the full schedule without changing the filter.

### About SportDeck

Open the last row in **Settings**.

| Key | Action |
| --- | --- |
| Up or Down | Select a topic and open its first page |
| Left or Right | Cycle through pages in the topic |
| OK | Advance within a multi-page topic |
| OK in Updates & feedback | Check for a release, accept an update, pause a download or resume |
| Right on the idle update page | Show the address, pairing code and two-minute countdown for a signed APK from a computer |
| Back during a check or LAN transfer | Stop the operation and close any listening socket |
| Back while downloading | Pause and keep the downloaded bytes in private cache |
| Back | Return to page one, the About row, then the previous screen |

**Overview** lists the installed version, Android version and live rules. Press **Right** for **What’s new**. **Service status** counts synced, waiting and failed competitions. Move right to review up to eight competitions per page, with failures first and timestamps in local time.

**Remote guide**, **Privacy & storage** and **Credits & licence** work offline. In **Updates & feedback**, press OK to [check for an app update](APP_UPDATES.md). If **Update syncing** appears, wait a few minutes and check again. Scan the project code for **Releases** or **Issues**.

## Live video

**Settings → Live TV** shows the rule version, verification time and latest attempt. **Check for rule updates** works with automatic checks off. Confirm **Restore** twice to load the built-in rules and disable automatic updates. Back cancels a pending confirmation.

While SportDeck [checks feeds](SOURCES.md#live-video), **Right** moves from **Game Details** to **Star**. **Watch live** appears between them when a feed is ready. If you already selected **Star**, focus stays there.

- In Spotlight or Auto Director, move **Right** from **Game Details** to **Watch live**. From a score tile, open the game and use the toolbar above the teams.
- Press **OK** to watch. SportDeck checks Chinese feeds first and looks for 1080p. The overlay reports the decoded frame size. An HD label alone does not establish resolution.
- During playback, press **Up** to open the feed list. Use **Up** or **Down** to choose a feed, then **OK** to switch. A play or pause symbol identifies the current feed. **Previous** marks a released feed until the new picture arrives. Pause to see elapsed time. **Verified** means a playlist passed the check. **Unchecked** feeds are checked individually after focus settles. For more than seven feeds the scrollbar shows the visible range. Your choice takes precedence over automatic quality selection.
- Press **Left** from full screen to open one column beside the video. **Up** and **Down** switch between team stats and game details. **Right** or **Back** closes the panel.
- Press **Left** again from either page for player stats. Use **Up** and **Down** to choose a player and **Left** or **Right** to switch teams. **Back** restores the team stats or details page you came from. Press **Back** again for full screen. Playback continues on all three pages. **OK** or **Play/Pause** pauses or resumes the video.
- The left panel uses a first initial, a dot and the surname (`L.James`) in the roster, selected player and events. Single names stay intact. Only names that still overflow get an ellipsis. Screen readers use full names.
- NBA player stats include minutes, points, rebounds, assists, steals, blocks, turnovers, fouls, plus/minus and makes/attempts for field goals, three-pointers and free throws. Football player stats include goals, assists, shots, shots on target, fouls drawn and committed, yellow and red cards, and saves.
- A dash (–) marks a missing value. Available match details remain visible if stats are missing. Player stats stay hidden while the score is protected or the app is waiting for delayed data. The broadcast itself may show the score.
- Press **Right** from full screen to see up to two other games beside the video. The panel gives priority to pinned games, then live games from Home. Each card shows the two teams and their score or start time. **Up** and **Down** select a card. **Back**, **Left** or **Right** closes the panel.
- When a card offers **Switch** or **Previous**, press **OK** to check for a live feed. **Back** cancels the check and leaves the panel open. If the check fails, the current game stays on screen. Press **OK** on **Retry** to check again.
- In full screen, **OK** pauses or resumes. With the other games panel open, use the **Play/Pause** key. If the video is still paused when you close the panel, the pause timer returns. Losing audio focus cancels a pending switch and pauses playback. Leaving the app ends playback.
- From full screen, press **Down** to show the current score for three seconds. Scores can arrive ahead of video. While the delay controls are visible, **Left** reduces the delay by one second and **Right** adds one second, within a range of 0–120 seconds. Wait for the strip to disappear before opening either side panel.
- **Back** closes the feed list, cancels a pending feed check or requests the previous feed if the new decoder is waiting for its first frame. From full screen, **Back** returns to the board.
- With the picker open, use **Left** and **Right** to move the panel. Resolutions belong to the current game and appear after a decoded frame. When a feed is missing, the focused row counts down to the next retry. **OK** leaves the picture and the list in place until the countdown expires. **Back** closes the list. A long pause reduces the overlay.

Labels such as **Chinese HD Q⑤** and **Chinese HD M⑥** identify individual feeds. The numbers can change between games. If a new feed fails its initial check, the player keeps the current feed. [Live playback tests](../../../blob/v1.1.2/docs/VERIFICATION.md#081-checks)

## Find a game or player

Kickoff times follow the TV’s time zone. The first row for each day and the first row of each page show the date. In day view, completed games show their local kickoff. Week ranges crossing New Year show both years.

Press **Left** on a competition list to jump to a group. **OK** on a competition retries a failed request. If the selected period is empty and another known game is available, **OK** jumps to its week. **Right** on an empty list returns to the time controls.

The NBA comes first, followed by football leagues, international club competitions, domestic cups and national teams. Data carries over the selected competition from Games.

The map waits for focus to settle during fast scrolling, then centers on the selected game’s host city when known. Select a team or player in rankings, a lineup or a box score to zoom in on the team’s city. The same location follows you into the profile. When the team or venue cannot be identified, the map stays at the competition scale.

| Section | Controls |
| --- | --- |
| Games → Competition | Select a competition to hide repeated league names. **Right** or **OK** enters the match list. Press either again for details. **Left** returns to competitions. |
| Games → Go to date | Pick the year and month, then a day or **Full month**. The competition rail and list remain in place. The adjacent buttons now step by day or month. |
| Data → Table | **Down** from Search selects the category. Press **Down** again to select a row, then **OK** for its profile. Channel keys move one page while a row is selected. In a player ranking, **Right** selects the team and **Left** returns to the player. |
| Center → Search | Choose **Find a name or date**. Enter a team, competition, player name, month (`YYYYMM`) or date (`YYYYMMDD`). Pick a competition for date searches. **Tonight** covers loaded games from 18:00 to noon the next day in the TV's time zone. |
| Profiles | Use **Left** and **Right** for **Overview**, **Seasons**, **Honours** and, for a team, **Squad**. On **Overview**, press **OK** for **Follow** and other actions. The yellow button toggles a follow directly from the profile. |

### Per game and totals

- **Data** — On an NBA player category, press **OK** to switch between per-game and cumulative leader lists. Press **Down** to select the first visible row. The portrait and player name share one focus target.
- **Full** — From the first player, move **Up** to the statistic, then **Right** to the per-game or totals control. **OK** switches basis. From the first team, move **Up** and twice **Right** for team scoring when the feed contains totals.
- **Profile → Seasons** — Press **OK** for the basis and trend menu. The summary at the bottom of NBA player records covers the regular-season career. The percentage column stays a percentage in both modes.

### Brackets

Brackets cover the NBA, MLS and 17 football tournaments. Search for **NBA 2007** or **EURO 1968** to open a draw by year. NBA playoff draws reach 1983/84. A **Score only** entry has no linked game detail. Select a competition and season in **Data**, then open **Playoffs**, **Bracket** or **Rounds**. From a category, press **Up → Right → Right → OK** in competitions with a draw. Qualifying competitions and the 1950 World Cup open directly by round. Move vertically to see all ties in dense rounds. Match Center opens a draw at the selected game when available.

| Task | Remote |
| --- | --- |
| Follow a team | **Up/Down** moves within a round. **Left/Right** follows the draw. Both conferences advance toward the middle. Move past the first round at either edge for play-ins or wild cards. |
| Read the score | The lower strip shows full team names, the series or aggregate score and any shootout. Blue marks the advancing side. Gold marks a confirmed champion. |
| Inspect a matchup | Press **OK** for every game, replay or leg, then **OK** on a game for details. **Back** restores the game, then the selected matchup. |
| Switch seasons | On the tree use **Channel Up** for the previous season and **Channel Down** for the next. Alternatively, press **Up** above the first card and choose a season. |
| Browse a round | Select **Rounds** or **Results** in the tree header. In these lists use **Left/Right** for seasons and the channel buttons for pages. Within a round or series, **Left/Right** pages through games. |

### Reading a game

NBA matchups follow the visitor-at-host order used in [NBA game titles](https://statsdmz.nba.com/pdfs/20250410/20250410_ATLBKN_book.pdf). Visitors appear on the left or on top. Above zero on the lead chart means the visiting team is ahead. Football puts the home team first. Venue names keep their Latin spelling in either language.

In a game, press **Up** from the first tab to select the left team, then **Right** for the right team. Press **OK** to open the selected profile. In a picker the outline follows the remote. A check indicates the active choice. Press **Back** to dismiss the picker.

### Team and player archives

- In a team’s **Seasons**, press **OK → Choose years**. Select a block of up to five seasons. European club leagues use the opening year and the NBA uses the closing year. **All loaded seasons** combines records fetched during this visit.
- From the player overview, **Right** or **Down** enters available team history. Move vertically to select a team. **OK** opens linked profiles. **Back** returns to the same row, then to Overview. Press **Right** through the remaining columns for Seasons, or **Left** from Overview for Honours. Several date ranges can share one team. A team without a verified route remains visible.
- In a football player’s **Seasons**, press **OK** to switch between available club, national team and unclassified records. Charts follow that choice. **Back** closes a chart or menu before leaving the profile.
- Focus **Honours** on a team or player and press **OK** to switch **Timeline** and **By honour**. **Down** enters the list, **Up/Down** selects a record, and **CH +/−** moves by a page. **OK** on a timeline row shows the other wins that year. **OK** on a group reveals the years behind its count. Select a year to return to that record. **Back** closes the detail list, returns to the tab, then leaves the profile. On 1.0.0, **OK** opens the existing competition or year picker.

**Settings → Ranking text** defaults to eight rows. Choose **Large** for six. On the standings category, press **OK** to choose a group or conference when available. Move with **Up/Down** and commit with **OK**. On large tables, press **Left** on a selected team or player name to switch columns. If you are on the player’s team, return to the player first. Select a team row, then press **Right** for nearby teams. **Down** and **Up** cross page boundaries while keeping the selected column.

In Search, choose a recent item, edit a query or pick a day with the direction pad. **More dates** opens the year, month and day grids. Numeric month and date searches still work.

When **Following** has no games, press **OK** on the tab once. If you follow nobody yet, Find opens. If you already follow a competition, team or player, Manage follows opens. **Back** returns to the tab. From the first row of games, press **Up** for the shortcuts. Game Center also offers these tools. Player names keep their original spelling and accents in both languages.

## Game Center

**Center** opens on **Search**. Use the arrows to move across the six shortcuts. Press **Up** from the top row for **Match center** when a game is available. Press **Up** again for the top bar. **Back** returns to the previous screen. With no game selected, **Up** goes straight to the top bar.

## Inside a game

**Left** and **Right** switch tabs. **Down** advances through available pages. From a lineup or box score, press **OK** to select a player, then **OK** again to open the profile. **Back** clears the selection.

Press **Up** to reach the toolbar. In **Insights** and **Box Score**, move back through earlier pages to reach the toolbar. The two team badges open profiles. The star saves the game. Choose the tool next to the star for **Match center**. Use **Set default** on the right to open future games on the current tab.

- **Football** — From **Tactics**, press **OK** to move between starters on the pitch. Hold focus for the full name and position. **Back** clears the selection. **Down** from the tab opens the roster. In **Shots by interval**, move down to filter by five-minute interval. **Right** switches to shootout attempts when available.
- **NBA** — In **Overview**, press **OK**, use **Left** or **Right** to pick a period, then press **Back** to leave period selection. You can also press **Channel +/−** to move between the full game and periods. The marker shows the last available scoring play in that period. On a **Box Score** player page, select a row with **OK**, then use **Right** for shooting splits or **Left** for basic stats. In **Scoring by period**, use **Left** and **Right** for individual scores, clutch plays, periods and runs. In **Lineups and on/off**, switch between five-player groups and individual differentials.
- **Player focus** — From a player's **Overview**, press **OK** and select **Player focus**. Set a target for the game and follow the player for foreground alerts.

In **Box Score**, press **OK** on a team summary to jump to either roster. While selecting an NBA player, **Right** shows shooting and **Left** returns to basic stats.

In the shot chart, **OK** opens the available period and player filters. Only shots with verified team, player, period and compatible box-score totals enter player filters. In the football lineup, **Down** changes to list view. The selection follows the same starter between views.

In Match center, select a scoring play to compare its score with the final result. Use **Left** and **Right** to browse periods, clutch plays and runs. The preview compares rest and roster availability. When reported, team status lists appear side by side.

## Parallel matchday

In **Games**, open a finished game and choose **Match center → Add to parallel day**. Repeat for up to four games. Each needs a scoring timeline that agrees with the final score.

Open **Game Center → Parallel matchday → Start together**. **OK** plays or pauses, **Left** and **Right** step through scores, and **Up** resets the clock. With only football games selected, **Down** toggles a temporary points table. Shootouts are reviewed separately.

On the shared timeline each game has its own track. **Left** and **Right** visit every scoring record, including free throws with identical clocks. The preview names the next scorer's team. If a game is protected, the preview hides that cue and the scoring markers. **Left** and **Right** then move one minute at a time. Simulated standings cover only the selected football games. Equal records are marked as tied.
