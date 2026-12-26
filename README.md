# SupTo Gallery

SupTo Gallery is a personal Android photo and video gallery built with Kotlin and Jetpack Compose.

## Features

- Browse device photos and videos through Android MediaStore.
- Photos, Albums, Search, and Favourites views.
- Album previews and item counts.
- Full-screen photo viewer with swipe navigation and pinch-to-zoom.
- Save favourites locally on the device.
- Share photos and videos with Android's share chooser.
- Open videos in an installed video player and photos in an installed editor.
- Native Android splash screen and a branded loading state.
- Refresh media automatically when the app resumes, including after permission changes.
- Supports Android 6.0 (API 23) and newer.
- Supports Android 13+ separate photo/video permissions and Android 14+ selected-media access.
- Reads MediaStore content on an IO dispatcher to keep the interface responsive.

## Build APKs

1. Open the project in Android Studio, or push to `main` to run GitHub Actions.
2. The workflow runs Gradle tests and builds both Debug and Release APK variants.
3. Download the `supto-gallery-apks` artifact from a successful workflow run and extract the ZIP.

The Debug APK is installable for testing. The Release APK is signed only after the private signing secrets below are configured; otherwise it is generated as an unsigned APK.

## One-time private release signing setup

A release keystore must remain private and must be backed up. Do not commit it to this public repository.

Add these four repository secrets in **Settings → Secrets and variables → Actions**:

- `SUPTO_RELEASE_KEYSTORE_BASE64`: the keystore file encoded as one Base64 line.
- `SUPTO_RELEASE_STORE_PASSWORD`: keystore password.
- `SUPTO_RELEASE_KEY_ALIAS`: key alias.
- `SUPTO_RELEASE_KEY_PASSWORD`: private-key password.

On Linux/macOS, produce the Base64 value with:

```sh
base64 < SupTo-Gallery-release.jks | tr -d '\n'
```

After saving the secrets, run the **Android Build** workflow. The artifact will contain `app-release.apk` (signed) and `app-debug.apk`.

Keep at least two secure backups of the keystore and its passwords. Losing the key can prevent installing future updates over the existing app.

## App details

- Application ID: `com.supto.gallery`
- Version: `1.2.0`
- Version code: `4`
- Minimum Android version: Android 6.0 (API 23)
- Target SDK: 36 (Android 16)
- Distribution: direct APK installation; no Play Store workflow is configured.
