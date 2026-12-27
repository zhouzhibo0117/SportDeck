# App updates

These instructions apply to the public app. The [local Beta](BETA.md) uses a separate signing identity and package name. It accepts manual APK upgrades and has no action for checking the stable channel.

On 0.12.1 or earlier, install the [1.0.0 release](../../../releases/tag/v1.0.0) over the existing app using a USB drive or the TV’s transfer tool. From 0.13.0 onward, use the remote to check for updates. [Live playback rules](LIVE_RULES.md) update independently.

## On the TV

1. On 1.1.0 and later, choose the update action in **Settings**. On earlier builds, select **Settings → About SportDeck → Updates & feedback** and press **OK**.
2. Review the version, size and release notes. Select **Download & install**.
3. If prompted, select **SportDeck** in the list of installation sources, allow it and return to the app. Check the selected name before pressing OK. Confirm the update in Android.

On the 1.1.2 candidate, **Back** or **OK** pauses a download. Press **OK** to resume. Leaving stops the active request. Check again to reuse the same partial download if Android has kept the private cache. A new signed target gets a separate file. **Back** cancels a check or disarms the LAN receiver. App updates never run on a timer. An in-place install keeps settings and follows. Versions through 1.1.1 need a one-time upgrade before the new controls work.

| Status | What to do |
| --- | --- |
| Up to date | The installed version code matches the signed release. |
| Latest version unconfirmed | A signed copy was available. The service could not confirm which version is newest. Retry later. |
| LAN transfer stopped | Check both devices are on the same trusted network. Choose Receive again and use the new code. |
| Update syncing | A signed manifest differs from the published APK. Wait a moment and check again. |
| Newer version installed | Keep the local build. The stable channel has an older version code. |
| Update service unavailable | Check connectivity and try again. |
| Update verification failed | Check again. If it persists, verify the release files on another device. |
| Installation blocked | Check whether the device allows SportDeck to install apps. |
| Not enough storage | Free storage for the downloaded file and Android's installation session. |

## Transfer from a computer

1. On a computer, get the signed `stable-v1.txt` and the matching `packages/SportDeck-<version>.apk` from the [update channel](../../../tree/app-updates). Keep both files unchanged. The PC can get them in advance.
2. On the TV, choose **Settings → About SportDeck → Updates & feedback** and press **Right**. A private IPv4 address, port and one-time code appear for up to two minutes.
3. On the same trusted LAN, use Python 3.8+ and [the sender](../tools/tv_send.py). Replace both placeholders. Enter the code only when prompted.

```sh
python3 tools/tv_send.py HOST:PORT stable-v1.txt SportDeck-VERSION.apk
```

4. Choose **Install update** and approve the Android prompt. The receiver opens only on request. It closes after accepting one signed descriptor, after five failed pairings, on leaving or at expiry. To resume after interruption, pair again with the same files.

The local protocol carries public release files and the temporary code in cleartext. Use a trusted network without client isolation. The code limits unwanted connections. The TV checks the signed descriptor, package, higher version, Android compatibility, exact length, SHA-256 and the installed app's signing certificate. A successful computer transfer only confirms file delivery. The TV must still approve and install the update.

## Checks

The [stable channel](../../../tree/app-updates) holds a signed descriptor and a copy of the published APK. The TV requests the descriptor from GitHub by repository ID. All copies must verify with the same pinned public key.

Versions 0.13.0 and 0.13.1 can fall back to jsDelivr branch URLs. A cached copy may still describe the previous release. If the TV and the [latest release](../../../releases/latest) disagree, check again later or use the release APK.

From **0.13.2** through **1.1.1**, the TV checks the latest stable tag and the APK asset ID, size and SHA-256. A missing or outdated primary descriptor triggers a lookup of the `app-updates` commit. Both fallback URLs include that commit ID. A valid older manifest cannot confirm **Up to date**. A signature failure stops the check.

The first line is a hex RSA signature over the exact remaining UTF-8 bytes, including the final LF. The signed lines contain the format identifier, package, version code, version name, minimum SDK, byte count, SHA-256, GitHub asset ID and two release notes. The signing key is separate from both the Android signing key and the playback rule key.

Only a higher compatible version code enables download. From 1.1.2, the TV checks the release API and the signed channel via GitHub Contents, Raw and jsDelivr concurrently. If the release responds, its identity must match. A lagging branch also triggers a commit-specific check. When the API is unavailable, a valid signed copy can offer a higher build. An older or equal snapshot alone cannot establish **Up to date**.

The TV first tests matching delta routes using the installed APK digest. Only if the patch is unavailable or cannot be applied does it try full APK routes. Within each group, it compares the first 16 KiB and keeps the working stream. The client validates the exact returned byte range before appending, restarts on a full response and retries a stalled route. The network read timeout is 15 seconds. There is no fixed wall-clock cutoff for a progressing body. Progress and speed refer to bytes in the chosen full or delta file.

An optional SDU1 recipe copies unchanged compressed bytes from the read-only installed APK and supplies remaining bytes literally. Source and destination SHA-256, offsets, output length, recipe size and record count are bounded. A faulty recipe falls back to a full APK. Only the complete APK matching the signed descriptor can reach the installer. Android reads the archive metadata and signing certificate before SportDeck writes an installation session. SportDeck checks the digest again while writing. The installer requests confirmation. Temporary APKs live in the private cache. Closing the system dialog may return focus to SportDeck during an Android scan. The client waits for the installation result and leaves committed sessions under system control.

## Publish an update

1. Publish a stable release and [verify its files](DEVELOPMENT.md#release-checklist). Keep the manifest key outside the checkout.
2. Fetch the public release metadata. Set `VERSION` to the version without the leading v and `CHANNEL` to a separate checkout of the update branch. The script uses OpenSSL, aapt2 and apksigner.

```sh
METADATA=$(mktemp)
curl -fsSL "https://api.github.com/repositories/1503335811/releases/tags/v$VERSION" -o "$METADATA"
python3 tools/app_updates.py "dist/SportDeck-$VERSION.apk" "$METADATA" \
  --key "$UPDATE_KEY" --output "$CHANNEL/stable-v1.txt" \
  --zh "$NOTES_ZH" --en "$NOTES_EN"
mkdir -p "$CHANNEL/packages"
cp "dist/SportDeck-$VERSION.apk" "$CHANNEL/packages/"
```

The signing tool automatically compares the new artifact with the three latest earlier versions in the channel's `packages/` folder. It emits only smaller recipes within the client limits and replays every output byte before writing the descriptor. The recipe filename contains the original APK digest. Rebuilding an old version from source can change this digest. Always keep the actual released APKs. For an additional version pair, run the generator directly.

```sh
python3 tools/update_delta.py "$PREVIOUS_APK" "dist/SportDeck-$VERSION.apk" \
  --output-dir "$CHANNEL/patches"
```

Commit all generated recipes in `patches/` alongside the channel update. It may also be attached to the release under its exact name. If the recipe exceeds the size or instruction limit, the generator skips it. The first 1.1.1 → 1.1.2 transition is a test pair. The 1.1.1 client only understands full APKs.

3. Check the version code, both release notes, the asset ID and the package digest. Update the download link in the branch README and publish it with the descriptor and package in one commit. Keep the public verification key unchanged.
4. Review the [channel checks](#channel-checks) and test on the Android TV emulator. The published version should show **Up to date**. A previous compatible version should show **Download & install**.

The signing tool checks the APK certificate, release status, tag, asset name, size and digest. A release becomes available in the app when its descriptor is published.

## Channel checks

[Update channel](../../../actions/workflows/updates.yml) runs when a stable GitHub release is published. It waits up to about 15 minutes for the signed channel commit to match the release. It reads public files without credentials and uses the TV's verifier. Signing keys stay off the runner.

| Route | Check |
| --- | --- |
| GitHub Contents, `app-updates` branch | Exact signed bytes from the verified commit |
| jsDelivr branch URL | Same signed bytes as GitHub |
| Fastly branch URL used by 0.13.0 and 0.13.1 | Warning only on a mismatch or connection failure |
| jsDelivr and GitHub Raw by commit | Same bytes at both pinned URLs |
| Update branch APK and GitHub release asset | Each download matches the signed size and SHA-256 |

The workflow requests a [jsDelivr purge](https://www.jsdelivr.com/tools/purge) for the branch manifest only. It checks the original URLs without cache-busting parameters. The legacy Fastly URL is checked once per run. The six required routes retry after 10, 30, 60 and 120 seconds. Any remaining failure on those routes fails the job. The final check confirms that the release and branch still point to the verified files.

A daily window check at 01:37 UTC runs a read-only follow-up for the latest release when it is 12–36 hours old. The follow-up samples the runner's network. Other regions may see different cache entries.

- Run `python3 tools/harness.py updates` to sample the public routes from another network. Use the [desktop setup](DEVELOPMENT.md#sdk-harness).
- To refresh and recheck after a late channel push, select **Actions → Update channel → Run workflow** on `main`, or run `python3 tools/harness.py updates --refresh`.
- If only the old Fastly alias lags, keep the signed files in place. [jsDelivr identifies this host as a test endpoint](https://github.com/jsdelivr/jsdelivr/issues/18656). Current playback rules have their own update path.
