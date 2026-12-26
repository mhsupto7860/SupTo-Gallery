# SupTo Gallery

SupTo Gallery is an Android photo and video gallery built with Kotlin and Jetpack Compose.

## Features

- Browse device photos and videos through Android MediaStore.
- Photos, Albums, Search, and Favourite views.
- Album previews and item counts.
- Full-screen photo viewer with swipe navigation and pinch-to-zoom.
- Save favourites locally on the device.
- Share photos and videos with Android's share chooser.
- Open videos in an installed video player and photos in an installed editor.
- Supports Android 6.0 (API 23) and newer.
- Supports Android 13+ separate photo/video permissions and Android 14+ selected-media access.
- Reads MediaStore content on an IO dispatcher to keep the interface responsive.

## Build a debug APK

1. Open the project in Android Studio.
2. Allow Gradle to sync.
3. Run 'gradle assembleDebug', or push to 'main' to start the Android Build workflow.
4. Download the 'supto-gallery-debug' artifact from the successful workflow run and extract the ZIP.

The APK is generated at app/build/outputs/apk/debug/app-debug.apk.

## Release signing

The GitHub workflow produces a debug APK for testing. A distributable release APK or Play Store AAB must be signed with the owner's release keystore. Keep that keystore and its passwords private; never commit them to this repository.

## App details

- Application ID: com.supto.gallery
- Version: 1.1.1
- Minimum Android version: Android 6.0 (API 23)
- Target SDK: 36 (Android 16)
