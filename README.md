# SportDeck Live TV rules

SportDeck 0.9.0 and later can check this branch independently of the Android release cycle. The TV verifies every update locally. A match still needs an eligible live channel and a compatible playlist.

- [Current update](rules-v1.txt) contains a hex signature on line one and the exact signed UTF-8 payload below it.
- [Readable rules](rules.txt) contain the same payload with LF line endings.
- [Public verification key](public.pem) corresponds to the key pinned in the app. Use an independently trusted copy of that key when verifying outside the app.

This branch contains no streams, credentials, scripts or Android binaries. The revision is independent of the application version.

## Verify a download

Run these commands in a temporary directory with the downloaded update and trusted public key.

```sh
head -n 1 rules-v1.txt | xxd -r -p > signature.bin
tail -n +2 rules-v1.txt > payload.txt
openssl dgst -sha256 -verify public.pem -signature signature.bin payload.txt
```

[SportDeck application](https://github.com/zhouzhibo0117/SportDeck)
