# Remote guide

[SportDeck](../README.md) · [Quick reference in Chinese](../README.zh-CN.md#遥控器速查)

The directional pad, **OK** and **Back** cover every main task. The highlight shows which control will receive the next key.

Lower-right captions show for one second and fade over 250 ms. The remote guide stays at the lower left. The page count appears beside profile tabs, the playback icon beside the replay clock and **Stats delayed** beside the game tabs when an earlier snapshot is still on screen.

## Motion and data

The destination row responds immediately. Repeated input cancels old transitions. **Settings → Visual effects → Less Motion** or **Solid** keeps labels, numbers and focus available without motion. Disabling the system animator duration scale also suppresses these effects.

- In **Results**, select a date to filter finished games by the local calendar day. **View day** enters the filtered rows. Select **Whole week** or press **Back** from the date bar to restore that same week, even on an empty day. **Latest seven days** jumps to the most recent week.
- From a football formation, select a shirt, exit player selection with **Back** and press **Down** for the roster. In **Match center**, choose a five-minute interval for its recorded shots. With ordered penalty data, step through attempts with **Up** and **Down**.
- In NBA **Insights**, press **Down** twice for a scoring breakdown. **OK** swaps the reference team. The page requires both box scores to reconcile with the game. The time and order of free throws are preserved.
- During playback, **Left** or **Right** with the picker closed toggles other scores. The panel prioritizes pinned games and then live ones from Home. **Back** closes the panel before returning to the board. Opening the picker restores edge docking on the horizontal keys.
- Feed verification can leave the current picture playing. After decoder replacement the old feed is marked previous until a new first frame arrives. **Down** shows the timed score with its data timestamp. The data may lead the video.

## Top bar

**Left** and **Right** switch pages as you move between Home, Schedule, Results, Rankings, Following and Center. Focus stays on the tab. **Down** or **OK** enters the page. On Following, **Down** visits management and alerts first. **OK** goes directly to games. Layout, filter and settings wait for **OK**.

**Back** steps out of the current selection. From a schedule row it returns to competitions, then to the Schedule tab. From a result it visits the week selector before the league list. At the top level, **Back** returns to Home. On Home it releases the tab bar before exiting.

## Home

| Task | Controls |
| --- | --- |
| Open the current game | Select **Game Details** and press **OK**. |
| Change games | Press **Down** for the score strip, then **Left** or **Right**. From Spotlight, channel buttons move directly between games. |
| Reach the top bar | Press **Up** from the main score or top row. From the strip, press **Up** once to return to the main score, then again for navigation. |
| Filter Home | From the main score, press **Up → Left → OK** to open the funnel. Toggle entries with **OK**. Changes save immediately. **Back** restores focus to the funnel. Press **Down** for games. |
| Change layout | Press **Up → Left → Left → OK** from the main score. Pick **Spotlight**, **Multiview** or **Auto Director**. |
| Pin games | Open **Home layout → Customize multiview**. Choose a layout, assign games to slots and select **Show multiview**. Leave a slot on **Auto** to fill it from the schedule. |
| Pause rotation | In **Auto Director**, select the pause button or use **Play/Pause**. Choose 8, 15 or 30 seconds in **Home layout → Rotation interval**. **Smart rotation** can hold a close finish. |

Home starts with all 24 competitions. After **Clear selection**, press **OK** again on **Undo** within five seconds to restore the previous set. Editing the selection or leaving the picker ends the undo window. If the selection has no games, press **OK** on Home to edit it.

The filter applies to Spotlight, the score strip, Multiview and Auto Director. Hidden pins return when you reselect their competitions. Schedule, Results, Rankings and Following keep their full lists.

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
| OK in Updates & feedback | Check for a release, download an offered update or cancel a transfer |
| Back during a check or download | Cancel and stay on the update page |
| Back | Return to page one, the About row, then the previous screen |

**Overview** lists the installed version, Android version and live rules. **Service status** shows eight competitions per page in local time. A cached timestamp marks the last successful update.

**Remote guide**, **Privacy & storage** and **Credits & licence** work offline. In **Updates & feedback**, press OK to [check for an app update](APP_UPDATES.md). If **Update syncing** appears, wait a few minutes and check again. Scan the project code for **Releases** or **Issues**.

## Live video

**Settings → Live TV** shows the rule version, verification time and latest attempt. **Check for rule updates** works with automatic checks off. Confirm **Restore** twice to load the built-in rules and disable automatic updates. Back cancels a pending confirmation.

While SportDeck [checks feeds](SOURCES.md#live-video), **Right** moves from **Game Details** to **Star**. **Watch live** appears between them when a feed is ready. If you already selected **Star**, focus stays there.

- In Spotlight or Auto Director, move **Right** from **Game Details** to **Watch live**. From a score tile, open the game and use the toolbar above the teams.
- Press **OK** to watch. SportDeck checks Chinese feeds first and looks for 1080p. The overlay reports the decoded frame size. An HD label alone does not establish resolution.
- During playback, press **Up** to open the feed list. Use **Up** or **Down** to choose a feed, then **OK** to switch. A play or pause symbol identifies the current feed. **Previous** marks a released feed until the new picture arrives. Pause to see elapsed time. **Verified** means a playlist passed the check. **Unchecked** feeds are checked individually after focus settles. For more than seven feeds the scrollbar shows the visible range. Your choice takes precedence over automatic quality selection.
- **Back** closes the picker, cancels a pending check or requests the previous feed if the new decoder is waiting for its first frame. With the picker closed, **OK** pauses or resumes. **Back** closes companion scores first, then returns to the board. Losing audio focus cancels a pending switch and pauses playback. Press **OK** to resume. Leaving the app ends playback.
- Press **Down** with the picker closed to see this game's score and data time for three seconds. Scores can arrive ahead of video.
- With the picker open, use **Left** and **Right** to move the panel. Resolutions belong to the current game and appear after a decoded frame. When a feed is missing, the focused row counts down to the next retry. **OK** leaves the picture and the list in place until the countdown expires. **Back** closes the list. A long pause reduces the overlay.

Labels such as **Chinese HD Q⑤** and **Chinese HD M⑥** identify individual feeds. The numbers can change between games. If a new feed fails its initial check, the player keeps the current feed. [Live playback tests](VERIFICATION.md#081-checks)

## Find a game or player

Kickoff times follow the TV’s time zone. Schedule shows the weekday at the start of each day. A calendar badge marks the first result of each day and repeats at the top of a new page. The week selector shows both years when a week spans New Year’s Day.

Press **Left** on a competition list to jump to a group. In Results, press **Right** on a game for the latest seven days or the date grid. On the week selector, **OK** opens the date menu and **Down** moves to the games. If a request failed, **OK** retries it.

The NBA comes first, followed by football leagues, international club competitions, domestic cups and national teams. Results and Rankings open on the competition you were viewing.

The map waits for focus to settle during fast scrolling, then centers on the selected game’s host city when known. Select a team or player in rankings, a lineup or a box score to zoom in on the team’s city. The same location follows you into the profile. When the team or venue cannot be identified, the map stays at the competition scale.

| Section | Controls |
| --- | --- |
| Schedule | Select a competition to hide repeated league names. **Right** or **OK** enters the match list. Press either again for details. **Left** returns to competitions. |
| Results | Choose a competition and press **Right**. On the date selector press **Left** for the previous week, **Right** to return or a channel button to jump four weeks. From the latest week **Right** opens the bracket shortcuts for supported competitions. Press **Down** to pick a game and **OK** to open it. |
| Rankings | Press **Right** to choose a category, then **Down** to browse pages. Where rows are selectable, press **OK**, choose a row and confirm. Channel keys move one page while a row is selected. In a player ranking, **Right** selects the team and **Left** returns to the player. |
| Center → Search | Choose **Find a name or date**. Enter a team, competition, player name, month (`YYYYMM`) or date (`YYYYMMDD`). Pick a competition for date searches. **Tonight** covers loaded games from 18:00 to noon the next day in the TV's time zone. |
| Profiles | Use **Left** and **Right** for **Overview**, **Seasons**, **Honours** and, for a team, **Squad**. On **Overview**, press **OK** for **Follow** and other actions. The yellow button toggles a follow directly from the profile. |

### Brackets

Brackets cover the NBA, MLS and 17 football tournaments. From a competition in **Rankings**, press **Right → Right → OK**. **Bracket** follows the first category. In **Results**, the latest week has **Bracket**, **Season** and **Rounds** beside it. On older weeks press **OK** on the dates to open the same shortcuts. Match Center opens a draw at the selected game when available.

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
- In **Honours**, press **OK** to choose a competition for a team or a year for a player. Select a result to jump to its page.

**Settings → Ranking text** defaults to eight rows. Choose **Large** for six. On a grouped table, press **Right** to choose a group or conference. Move with **Up/Down** and commit with **OK**. Large tables also offer extra columns. Select a team row, then press **Right** for nearby teams. **Down** and **Up** cross page boundaries while keeping the selected column.

In Search, choose a recent item, edit a query or pick a day with the direction pad. **More dates** opens the year, month and day grids. Numeric month and date searches still work.

With no saved games, press **OK** on **Following** to start a search. From the first row of **Following**, press **Up** for **Following** and **Game alerts**. Center also offers these tools. Player names keep their original spelling and accents in both languages.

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

In **Results**, open a finished game and choose **Match center → Add to parallel day**. Repeat for up to four games. Each needs a scoring timeline that agrees with the final score.

Open **Center → Parallel matchday → Start together**. **OK** plays or pauses, **Left** and **Right** step through scores, and **Up** resets the clock. With only football games selected, **Down** toggles a temporary points table. Shootouts are reviewed separately.

On the shared timeline each game has its own track. **Left** and **Right** visit every scoring record, including free throws with identical clocks. The preview names the next scorer's team. Simulated standings cover only the selected football games. Equal records are marked as tied.
