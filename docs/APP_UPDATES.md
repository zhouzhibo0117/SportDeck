# App updates

Requires SportDeck 0.13.0 or later. Install the first build with a USB drive or the TV's transfer tool. Older versions only update [live playback rules](LIVE_RULES.md).

## On the TV

1. Select **Settings → About SportDeck → Updates & feedback** and press **OK**.
2. Review the version, size and release notes. Select **Download & install**.
3. If prompted, allow installs from SportDeck and return to the app. Confirm the update in Android.

**Back** or **OK** cancels a check or transfer. Leaving the page or switching apps cancels an active transfer. App updates never run on a timer. An in-place install keeps settings and follows.

| Status | What to do |
| --- | --- |
| Newer version installed | Keep the local build. The stable channel has an older version code. |
| Update service unavailable | Check connectivity and try again. |
| Update verification failed | Check again. If it persists, verify the release files on another device. |
| Installation blocked | Check the TV's install policy. Use a USB drive or the TV transfer tool if available. |
| Not enough storage | Free storage for the downloaded file and Android's installation session. |

## Checks

The [stable channel](../../../tree/app-updates) holds a signed descriptor and a copy of the published APK. The app requests the descriptor from GitHub by repository ID. It can also resolve jsDelivr paths using GitHub repository metadata. Both paths require the same pinned public key.

The first line is a hex RSA signature over the exact remaining UTF-8 bytes, including the final LF. The signed lines contain the format identifier, package, version code, version name, minimum SDK, byte count, SHA-256, GitHub asset ID and two release notes. The signing key is separate from both the Android signing key and the playback rule key.

Only a higher compatible version code enables download. The TV first tries the versioned package on the update branch, then the release asset on transfer failure. Both paths require HTTPS. A bad digest stops the update. Android reads the archive metadata and signing certificate before SportDeck writes an installation session. SportDeck checks the digest again while writing. The installer requests confirmation. Temporary APKs live in the private cache.

## Publish an update

1. Publish a stable release and [verify its files](DEVELOPMENT.md#release-checklist). Keep the manifest key outside the checkout.
2. Fetch the public release metadata. Set `VERSION` to the version without the leading v and `CHANNEL` to a separate checkout of the update branch. The script uses OpenSSL, aapt2 and apksigner.

```sh
curl -fsSL "https://api.github.com/repositories/1503335811/releases/tags/v$VERSION" -o "${TMPDIR:-/tmp}/release.json"
python3 tools/app_updates.py "dist/SportDeck-$VERSION.apk" "${TMPDIR:-/tmp}/release.json" \
  --key "$UPDATE_KEY" --output "$CHANNEL/stable-v1.txt" \
  --zh "$NOTES_ZH" --en "$NOTES_EN"
mkdir -p "$CHANNEL/packages"
cp "dist/SportDeck-$VERSION.apk" "$CHANNEL/packages/"
```

3. Review the notes and publish the descriptor and its matching package in one commit on `app-updates`. Keep the public verification key unchanged. Verify both public files against the release, then check from a TV running the previous version.

The signing tool checks the APK certificate, release status, tag, asset name, size and digest. A release becomes available in the app when its descriptor is published.
