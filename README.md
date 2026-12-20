# SportDeck stable updates

The TV reads [stable-v1.txt](stable-v1.txt) on request and verifies it against the app's pinned key. The numeric asset ID points to a signed APK in GitHub Releases. The final two lines contain the Chinese and English release notes.

Verify the descriptor with OpenSSL on Linux.

```sh
head -n 1 stable-v1.txt | xxd -r -p > signature.bin
tail -n +2 stable-v1.txt | openssl dgst -sha256 -verify public.pem -signature signature.bin
```

[SportDeck 0.13.2](packages/SportDeck-0.13.2.apk) is a byte-for-byte copy of the published APK for TVs that cannot reach the release asset host. Both routes use the same signed size, SHA-256 and Android signing certificate.
