# Accessibility on Android TV

SportDeck supports Android TV 6.0 and later. You can follow a game with the directional pad, **OK** and **Back**. A highlighted outline shows the current selection. From the main score, press **Up** and move to the gear to open **Settings**.

## Adjust the display

| To change | Choose |
| --- | --- |
| Page and focus animations | **Visual effects → Less Motion** |
| Translucent panels and motion | **Visual effects → Solid** |
| Brightness of the interface | **Appearance → Light**, **Dark** or **System** |
| Automatic game changes | In **Auto Director**, select the pause control or press **Play/Pause**. Select **Spotlight** under **Home layout** to stay on one game. |

In Full mode the live status and Watch live icons pulse together every 2.8 seconds. Scores and clock text stay still. Stale games use a warning mark. Less Motion and Solid keep the icons static. Pause Auto Director separately to stop rotation. If Android's animator duration scale is zero, SportDeck also suppresses animations and pauses automatic rotation on resume.

The Home filter uses a funnel icon. Its fill changes with the filter state. The picker lists the selected competitions. Maps center on a known city without a fixed marker. Less Motion, Solid and a zero Android animation scale skip camera movement. Solid keeps cards opaque.

The icon and caption at the lower right fade together after one second. With animation disabled they disappear at the one-second mark. Page counts, playback state, delayed stats and the lower-left key guide remain visible.

## Controls and limits

On a keyboard, use the arrow keys, **Enter** and **Escape**. **Space** maps to Play/Pause. The [remote guide](REMOTE.md) lists shortcuts for results, rankings and game details.

The main board exposes one Android accessibility description. It includes the current game, score or start time, status and, where available, the focused action. Cards and chart points do not have individual screen reader controls. Text scales with the TV layout. There is no separate font size setting.

The [TCL Q9L Pro checks](VERIFICATION.md#tcl-q9l-pro) covered navigation and both themes. TalkBack and switch access have not been verified on a TV.

[Report an accessibility problem](https://github.com/zhouzhibo0117/SportDeck/issues/new?template=bug_report.yml) in English or Chinese. Include the screen, key sequence, display settings and any assistive technology involved.
