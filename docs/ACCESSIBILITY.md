# Accessibility on Android TV

SportDeck supports Android TV 6.0 and later. Use the directional pad, **OK** and **Back**. An outline marks focus. From the main score, press **Up** and move to the gear to open **Settings**.

## Motion and reading order

Score corrections include text and a signed change. Screen reader focus follows the same control as the visible highlight when a verified play button appears. A date selected in Results is spoken as the chosen date. Missing seasons leave gaps and player awards have separate labels from team titles. The player preserves its three-second score window when animation is disabled. On systems below Android 10 the companion scores use an overlay.

## Adjust the display

| To change | Choose |
| --- | --- |
| Page and focus animations | **Visual effects → Less Motion** |
| Translucent panels and motion | **Visual effects → Solid** |
| Brightness of the interface | **Appearance → Light**, **Dark** or **System** |
| Automatic game changes | In **Auto Director**, select the pause control or press **Play/Pause**. Select **Spotlight** under **Home layout** to stay on one game. |

Select **Settings → Ranking text → Large** to show six rows per page. Standard shows eight. The [Latin fonts](SOURCES.md#typefaces) ship with the app. Chinese uses the system font. Names can wrap to two lines, keeping accented letters together. On short displays, the search dialog drops its heading to keep both buttons above the keyboard.

In Full mode the live status and Watch live icons pulse together every 2.8 seconds. Only changed score digits roll. The clock contracts on a confirmed finish. Stale games use a warning mark. Less Motion and Solid keep the icons static. Pause Auto Director separately to stop rotation. If Android's animator duration scale is zero, SportDeck also suppresses animations and pauses automatic rotation on resume.

The Home filter uses a funnel icon. Its fill changes with the filter state. The picker lists the selected competitions. Maps center on a known city without a fixed marker. Less Motion, Solid and a zero Android animation scale skip camera movement. Solid keeps cards opaque.

The icon and caption at the lower right fade together after one second. With animation disabled they disappear at the one-second mark. Page counts, playback state, delayed stats and the lower-left key guide remain visible.

## Controls and limits

On a keyboard, use the arrow keys, **Enter** and **Escape**. **Space** maps to Play/Pause. The [remote guide](REMOTE.md) lists shortcuts for results, rankings and game details.

**About SportDeck** exposes each topic, page content and Back as virtual controls. Multi-page topics also expose Next. The QR label reads “GitHub. SportDeck.”

The [physical TV checks](../../../blob/v1.1.2/docs/VERIFICATION.md#functional-checks) covered navigation and both themes. TalkBack and switch access have not been verified on a TV.

[Report an accessibility problem](../../../issues/new?template=bug_report.yml) in English or Chinese. Include the screen, key sequence, display settings and any assistive technology involved.
