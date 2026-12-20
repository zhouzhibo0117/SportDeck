# App updates

On 0.12.1 or earlier, install the [0.13.1 release](../../../releases/tag/v0.13.1) over the existing app using a USB drive or the TV’s transfer tool. From 0.13.0 onward, use the remote to check for updates. [Live playback rules](LIVE_RULES.md) update independently.

## On the TV

1. Select **Settings → About SportDeck → Updates & feedback** and press **OK**.
2. Review the version, size and release notes. Select **Download & install**.
3. If prompted, select **SportDeck** in the list of installation sources, allow it and return to the app. Check the selected name before pressing OK. Confirm the update in Android.

**Back** or **OK** cancels a check or transfer. Leaving the page or switching apps cancels an active transfer. App updates never run on a timer. An in-place install keeps settings and follows.

| Status | What to do |
| --- | --- |
| Up to date | The installed version code matches the signed release. |
| Newer version installed | Keep the local build. The stable channel has an older version code. |
| Update service unavailable | Check connectivity and try again. |
| Update verification failed | Check again. If it persists, verify the release files on another device. |
| Installation blocked | Check the TV's install policy. Use a USB drive or the TV transfer tool if available. |
| Not enough storage | Free storage for the downloaded file and Android's installation session. |

## Checks

The [stable channel](../../../tree/app-updates) holds a signed descriptor and a copy of the published APK. The app requests the descriptor from GitHub by repository ID. It can also resolve jsDelivr paths using GitHub repository metadata. Both paths require the same pinned public key.

The first line is a hex RSA signature over the exact remaining UTF-8 bytes, including the final LF. The signed lines contain the format identifier, package, version code, version name, minimum SDK, byte count, SHA-256, GitHub asset ID and two release notes. The signing key is separate from both the Android signing key and the playback rule key.

Only a higher compatible version code enables download. The TV first requests `packages/SportDeck-<version>.apk` on the update branch. On a transfer error it retries the GitHub release asset by ID. Both paths require HTTPS. A bad digest stops the update. Android reads the archive metadata and signing certificate before SportDeck writes an installation session. SportDeck checks the digest again while writing. The installer requests confirmation. Temporary APKs live in the private cache.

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

3. Check the version code, both release notes, the asset ID and the package digest. Update the download link in the branch README and publish it with the descriptor and package in one commit. Keep the public verification key unchanged.
4. Fetch the published descriptor and APK anonymously. Verify the signature and compare the APK to the release byte for byte. On a TV with the same version installed, check for **Up to date**. A previous compatible version should show **Download & install**.

The signing tool checks the APK certificate, release status, tag, asset name, size and digest. A release becomes available in the app when its descriptor is published.
