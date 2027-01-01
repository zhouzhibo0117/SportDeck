# SportDeck stable updates

The TV reads [stable-v1.txt](stable-v1.txt) on request and verifies it against the app's pinned key. The numeric asset ID points to a signed APK in GitHub Releases. The final two lines contain the Chinese and English release notes.

Verify the descriptor with OpenSSL on Linux.

```sh
head -n 1 stable-v1.txt | xxd -r -p > signature.bin
tail -n +2 stable-v1.txt | openssl dgst -sha256 -verify public.pem -signature signature.bin
```

[SportDeck 1.2.1](packages/SportDeck-1.2.1.apk) is a byte-for-byte copy of the published APK for TVs that cannot reach the release asset host. Both routes use the same signed size, SHA-256 and Android signing certificate.

[Delta files](patches/) are optional downloads for clients running SportDeck 1.1.2 or later. The source APK digest in the filename must match the installed file. For 1.2.1 the three delta bases are 1.2.0, 1.1.4 and 1.1.3. Older installations download the full APK. Always confirm installation on the TV.
