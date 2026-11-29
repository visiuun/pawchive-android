<div align="center">

# Pawchive for Android

**An unofficial Android client for [pawchive.pw](https://pawchive.pw), built with Material 3 Expressive.**

[![Latest release](https://img.shields.io/github/v/release/visiuun/pawchive-android?style=flat-square&label=download&color=8f4b2e)](https://github.com/visiuun/pawchive-android/releases/latest)
[![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3ddc84?style=flat-square&logo=android&logoColor=white)](#building)
[![Build](https://img.shields.io/github/actions/workflow/status/visiuun/pawchive-android/build.yml?style=flat-square)](https://github.com/visiuun/pawchive-android/actions)

### [⬇ Download the latest APK](https://github.com/visiuun/pawchive-android/releases/latest)

</div>

> [!IMPORTANT]
> Pawchive archives creator content, and much of it is **adult (18+)**. This is an unofficial client and is not affiliated with pawchive.pw.

## Features

- **Browse**: recent posts, popular (day / week / month), tags, random post or creator, DMs, hash lookup
- **Creators**: the full creator index with search, service filter and sorting; profiles with tags, announcements, fancards and linked accounts
- **Posts**: in-app video and audio player (progressive and HLS), zoomable full-size image viewer, comments and revisions
- **Downloads**: one file or the whole post, saved to `Downloads/Pawchive` as `[artist] - filename_pawchive.ext`
- **Account**: log in to sync favorites, plus optional background notifications for new posts from favorite creators
- **Look & feel**: floating pill navigation, Google Sans Flex, Material You dynamic colour, OLED black, grid or list layout, tag filters

## Building

Requires JDK 17+ and the Android SDK.

```sh
./gradlew assembleDebug        # debug build
./gradlew testDebugUnitTest    # unit tests
./gradlew assembleRelease      # release build
```

Release builds are signed with the key described in a git-ignored `keystore.properties`
(`storeFile`, `storePassword`, `keyAlias`, `keyPassword`), or the `SIGNING_*` environment
variables. Without either, they fall back to the debug key.

## Credits

- Design language shared with [Expressive Booru](https://github.com/visiuun/expressive-booru)
- [Google Sans Flex](https://github.com/googlefonts/googlesans-flex), SIL Open Font License 1.1 (`app/src/main/assets/licenses`)
