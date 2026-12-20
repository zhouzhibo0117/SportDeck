# SportDeck stable updates

The TV reads [stable-v1.txt](stable-v1.txt) on request and verifies it against the app's pinned key. The numeric asset ID points to a signed APK in GitHub Releases. The final two lines contain the Chinese and English release notes.

Verify the descriptor with OpenSSL on Linux.

```sh
head -n 1 stable-v1.txt | xxd -r -p > signature.bin
tail -n +2 stable-v1.txt | openssl dgst -sha256 -verify public.pem -signature signature.bin
```
