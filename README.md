<!-- SupTo Gallery repository overview -->
<p align="center">
  <img src="assets/supto-gallery-banner.svg" alt="SupTo Gallery — Your memories, beautifully organized" width="100%">
</p>

<p align="center">
  <strong>A clean, personal Android gallery for the photos and videos on your device.</strong>
</p>

<p align="center">
  <a href="https://github.com/mhsupto7860/SupTo-Gallery/actions/workflows/android.yml"><img src="https://github.com/mhsupto7860/SupTo-Gallery/actions/workflows/android.yml/badge.svg" alt="Android Build"></a>
  <img src="https://img.shields.io/badge/Platform-Android-3DDC84?logo=android&logoColor=white" alt="Android">
  <img src="https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white" alt="Kotlin 2.2.10">
  <img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?logo=jetpackcompose&logoColor=white" alt="Jetpack Compose">
  <img src="https://img.shields.io/badge/Min%20SDK-23-informational" alt="Minimum SDK 23">
  <img src="https://img.shields.io/badge/Version-1.2.0-blue" alt="Version 1.2.0">
</p>

---

## Overview

**SupTo Gallery** is a local-first Android photo and video gallery built with **Kotlin** and **Jetpack Compose**. It provides a focused way to browse device media, organize albums, find files, and keep favourite memories close.

The project is designed for direct APK installation and personal use. No Play Store publishing workflow is included.

## Features

| Feature | Description |
| --- | --- |
| **Photos & videos** | Browse images and videos indexed by Android MediaStore. |
| **Albums** | Explore albums with previews and media counts. |
| **Search** | Find media by filename or album name. |
| **Favourites** | Save favourite items locally on the device. |
| **Full-screen viewer** | Swipe between media items and zoom photos with pinch gestures. |
| **Sharing** | Share photos and videos using Android's system share chooser. |
| **Open with** | Open photos in an installed editor and videos in an installed player. |
| **Refresh** | Refresh media when the app returns to the foreground or permissions change. |
| **Modern interface** | Material 3 UI, dark theme, and native Android splash screen. |

## Compatibility

- **Minimum Android version:** Android 6.0 (API 23)
- **Target SDK:** 36
- **Application ID:** `com.supto.gallery`
- **Current app version:** `1.2.0` (version code `4`)

The app uses the appropriate media access permissions for supported Android versions, including Android 13+ image/video permissions and Android 14+ selected-photo access.

## Download an APK

Every push to `main` and every manual workflow dispatch runs the **Android Build** workflow.

1. Open [GitHub Actions](https://github.com/mhsupto7860/SupTo-Gallery/actions/workflows/android.yml).
2. Select the latest successful **Android Build** run.
3. Open **Artifacts** and download `supto-gallery-apks`.
4. Extract the ZIP and choose the APK you need.

| APK | Purpose |
| --- | --- |
| `app-debug.apk` | Debug build, signed with the Android debug key; suitable for installing and testing. |
| `app-release.apk` | Signed release build; produced after release-signing secrets are configured. |
| `app-release-unsigned.apk` | Unsigned release build; produced when release signing is not configured. |

> **Note:** You do not need release-signing secrets to build or use the Debug APK. GitHub Actions artifacts are retained for 30 days.

## Build locally

### Requirements

- Android Studio with Android SDK Platform 36
- JDK 17
- Gradle 8.11.1

### Build commands

From the repository root, run:

```bash
gradle --no-daemon testDebugUnitTest assembleDebug
```

To build both APK variants:

```bash
gradle --no-daemon testDebugUnitTest assembleDebug assembleRelease
```

Build outputs are written under `app/build/outputs/apk/`.

For private release signing, see the [Release signing guide](docs/RELEASING.md). Signing credentials and keystore files must never be committed to this repository.

## Technology stack

- **Language:** Kotlin 2.2.10
- **UI:** Jetpack Compose and Material 3
- **Android Gradle Plugin:** 8.10.0
- **Media access:** Android MediaStore
- **Image loading:** Coil
- **Local favourites:** Android SharedPreferences
- **Automation:** GitHub Actions

## Project structure

```text
SupTo-Gallery/
├── .github/
│   ├── ISSUE_TEMPLATE/       # Bug and feature request forms
│   ├── workflows/            # Android build workflow
│   └── pull_request_template.md
├── app/
│   └── src/main/
│       ├── java/com/supto/gallery/
│       │   └── MainActivity.kt
│       └── res/              # App icon and theme resources
├── assets/                   # Repository branding
├── docs/                     # Development and release guides
├── .editorconfig
├── .gitignore
├── CONTRIBUTING.md
└── README.md
```

## Privacy

SupTo Gallery reads media through Android's MediaStore and stores favourites locally on the device. The current app manifest does not request the Internet permission. Media access is controlled by Android's runtime permission system.

## Contributing

Suggestions and focused improvements are welcome. Please read [CONTRIBUTING.md](CONTRIBUTING.md) before opening an issue or pull request.

---

<p align="center">
  <sub>Made with care for everyday memories.</sub>
</p>
