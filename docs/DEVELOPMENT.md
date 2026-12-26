# Development Guide

This guide covers the local development setup and the automated build process for SupTo Gallery.

## Prerequisites

| Tool | Version |
| --- | --- |
| JDK | 17 |
| Gradle | 8.11.1 |
| Android Gradle Plugin | 8.10.0 |
| Android SDK Platform | 36 |
| Kotlin | 2.2.10 |

Install the Android SDK Platform 36 and the Android build tools from Android Studio's SDK Manager.

## Get the source

```bash
git clone https://github.com/mhsupto7860/SupTo-Gallery.git
cd SupTo-Gallery
```

Open the project directory in Android Studio. Ensure the Gradle JDK is set to JDK 17 and use Gradle 8.11.1 for command-line builds.

## Build and test

Run the unit-test task and build the Debug APK:

```bash
gradle --no-daemon testDebugUnitTest assembleDebug
```

Build both Debug and Release variants:

```bash
gradle --no-daemon testDebugUnitTest assembleDebug assembleRelease
```

The resulting APKs are located in:

```text
app/build/outputs/apk/debug/
app/build/outputs/apk/release/
```

Without release-signing credentials, Gradle produces `app-release-unsigned.apk`. The Debug APK remains available for normal testing.

## Automated builds

The workflow at `.github/workflows/android.yml`:

- Runs on pushes to `main` and manual dispatches.
- Uses Ubuntu and JDK 17.
- Runs `testDebugUnitTest`.
- Builds Debug and Release APKs.
- Verifies the expected APK output.
- Uploads APKs as the `supto-gallery-apks` artifact for 30 days.

See [GitHub Actions](https://github.com/mhsupto7860/SupTo-Gallery/actions/workflows/android.yml) for build history and downloadable artifacts.

## Code orientation

The current application entry point and Compose UI are in:

`app/src/main/java/com/supto/gallery/MainActivity.kt`

The Android manifest, app icon, and theme resources are under:

`app/src/main/`

Keep changes focused, preserve existing permission handling across Android versions, and avoid introducing unnecessary network or account requirements into this personal gallery app.
