# SportDeck Beta history

These checks cover private builds of `tv.sportdeck.live.beta`. The Beta app had its own settings, cache and signing key. For current controls and test procedures, see the [remote guide](REMOTE.md) and [emulator checklist](EMULATOR_QA.md).

## Viewer Beta

**1.1.3, builds 20–28.** See [navigation and rendering](VERIFICATION.md#113-private-builds) for the design changes, TV measurements and coverage limits.

**1.1.0, builds 13–19.** The [first build](../../../blob/v1.1.2/docs/VERIFICATION.md#110-beta1-local-checks) used a 66-item test plan. The [TV upgrade](../../../blob/v1.1.2/docs/VERIFICATION.md#beta-4-tv-checks) covered builds 16 to 17. [Beta 5](../../../blob/v1.1.2/docs/VERIFICATION.md#beta-5-emulator-checks) and [Beta 6](../../../blob/v1.1.2/docs/VERIFICATION.md#beta-6-emulator-checks) have separate emulator results.

- From the featured game, press **Up** twice to search by team and jersey number. On the **Games** tab, press **Down** for the schedule or **OK** for the featured game.
- Open the 2011/12 NBA scoring leaders. Compare two players, open a profile and press **Back**. Switch from averages to totals and check the ranking order.
- Open Michael Jordan’s profile from the 1984/85 NBA Rookie of the Year award. Group honors by award. The All-NBA First Team entry should list ten seasons in one row.

The historical audit covered 2,331 queries. Of these, 2,095 returned records, 140 did not apply and 96 queries about assists remained unresolved. A returned record can still have missing rows.

## Design Beta

**0.16.0.** [Beta 9](../../../blob/v1.1.2/docs/VERIFICATION.md#beta-9) covered season data and ranking filters. [Beta 11](../../../blob/v1.1.2/docs/VERIFICATION.md#beta-11) covered navigation and playback.

- Search for `NBA 2016`. Check that the results include the 2015/16 season and Game 7 of the Finals. Open a game and press **Back** to check focus.
- Open Leicester City’s 2015/16 title and find Jamie Vardy in that season’s squad. Historical rosters may omit players who made no appearances.
- Hold **Left** or **Right** across the tabs. Release to check the selected section. When a stream is available, pause, resume and switch sources. Return to the same game.

## Original records

The [v1.1.2 source tree](../../../tree/v1.1.2) preserves the full walkthrough and the 66-item plan. In a checkout with the tag, run either command.

```sh
git show v1.1.2:docs/BETA.md
git show v1.1.2:docs/BETA_110.md
```
