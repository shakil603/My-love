# Signing key

✅ The signing key now lives ONLY in GitHub Secrets (`SIGNING_KEYSTORE`).
CI decodes it at build time; it is no longer stored in the repository.

To rebuild elsewhere, add these repository secrets:
- `SIGNING_KEYSTORE` — base64 of the PKCS12 keystore
- (optional) `KEYSTORE_PASSWORD`, `KEY_PASSWORD` — default "android"
