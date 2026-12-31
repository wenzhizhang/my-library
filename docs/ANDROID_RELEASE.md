# Android Release

This repository uses one release tag namespace per product: Android releases are driven by
`android-v*` tags. Server + Web releases are not configured yet and are reserved for `v*` tags.

## One-time repository setup

Add these repository secrets under **Settings → Secrets and variables → Actions**:

| Secret | Value |
|---|---|
| `ANDROID_KEYSTORE_BASE64` | `base64 -w0 android/keystore/mylibrary-release.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | `storePassword` from `android/keystore.properties` |
| `ANDROID_KEY_ALIAS` | `keyAlias` from `android/keystore.properties` |
| `ANDROID_KEY_PASSWORD` | `keyPassword` from `android/keystore.properties` |

The workflow rejects the tag when these secrets are missing rather than publishing an unsigned or
debug APK.

## Publishing a release

1. Update `versionCode` and `versionName` in `android/app/build.gradle.kts`.
2. Commit and push the change.
3. Create and push the matching tag:

```bash
git tag android-vX.Y.Z
git push origin android-vX.Y.Z
```

The `Release Android` workflow runs unit tests, builds a signed release APK and creates the GitHub
Release with `mylibrary-android-X.Y.Z.apk` attached. `--latest=false` keeps the repository-wide
"Latest release" marker out of the Android track so a future Server + Web release can own it.
