<div align="center">

<img src="docs/icon.png" width="128" alt="Pawchive icon" />

# Pawchive for Android

**A fast, unofficial Android client for [pawchive.pw](https://pawchive.pw), built with Material 3 Expressive.**
Recent posts, creators, popular, tags, DMs and hash lookup, with in-app video and audio and one-tap downloads. No ads, no tracking.

[![Latest release](https://img.shields.io/github/v/release/visiuun/pawchive-android?style=flat-square&label=download&color=e0764f)](https://github.com/visiuun/pawchive-android/releases/latest)
[![Android 7.0+](https://img.shields.io/badge/Android-7.0%2B-3ddc84?style=flat-square&logo=android&logoColor=white)](#compatibility)
[![License: CC BY-NC 4.0](https://img.shields.io/badge/license-CC%20BY--NC%204.0-lightgrey?style=flat-square)](LICENSE)
[![Build](https://img.shields.io/github/actions/workflow/status/visiuun/pawchive-android/build.yml?style=flat-square)](https://github.com/visiuun/pawchive-android/actions)

<img src="docs/screenshots/hero.png" alt="Pawchive: search, creator page, post, video player and settings" width="100%" />

### [⬇ Download the latest APK](https://github.com/visiuun/pawchive-android/releases/latest)

</div>

> [!IMPORTANT]
> Pawchive archives content from creator platforms, and much of it is **adult (18+) content**. This app is an unofficial client and is not affiliated with pawchive.pw. The screenshots here only show safe-for-work posts (donghua episodes and podcasts).

---

## Quick start

1. **Install** the APK from the [latest release](https://github.com/visiuun/pawchive-android/releases/latest).
2. **Browse**: **Home** shows the newest posts. **Explore** has search, popular posts, tags, random picks, DMs and hash lookup.
3. **Find a creator**: open **Creators** and search the full index by name, filter by Patreon, Fanbox or Discord, and sort by popularity or recent updates.
4. **Open a post**: tap a card. Videos and audio play in the app, images open full screen with pinch to zoom.
5. **Keep things**: tap ⤓ on a file, or **Download all** for the whole post. Log in (optional) to favorite posts and creators.

### Search examples

| Type this | To get |
|---|---|
| `Episódio` in **Search posts** | posts whose title, text or file names match |
| a creator's name in **Creators** | their profile, posts, tags and announcements |
| a tag in **Explore → Tags** | every post with that tag |
| a file's SHA-256 in **Hash lookup** | every post that contains that exact file |
| a `pawchive.pw` link | opens straight in the app (posts, creators, search) |

## The app

<table>
  <tr>
    <td><img src="docs/screenshots/app-search.png" alt="Search results" /></td>
    <td><img src="docs/screenshots/app-creator.png" alt="Creator page with tabs" /></td>
    <td><img src="docs/screenshots/app-post.png" alt="Post with a streamed video" /></td>
    <td><img src="docs/screenshots/app-player.png" alt="In-app video player" /></td>
  </tr>
  <tr align="center">
    <td>Search</td>
    <td>Creator</td>
    <td>Post</td>
    <td>Player</td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/app-viewer.png" alt="Full-screen image viewer" /></td>
    <td><img src="docs/screenshots/app-explore.png" alt="Explore" /></td>
    <td><img src="docs/screenshots/app-creators.png" alt="Creator index with search and filters" /></td>
    <td><img src="docs/screenshots/app-settings.png" alt="Settings" /></td>
  </tr>
  <tr align="center">
    <td>Viewer</td>
    <td>Explore</td>
    <td>Creators</td>
    <td>Settings</td>
  </tr>
</table>

- **Everything on pawchive.pw**: recent posts, full-text search, popular posts by **day, week or month**, the tag index, archived **DMs**, a random post or creator, and **hash lookup**
- **The whole creator index** (about 100,000 creators), searchable instantly and cached on your phone, with filters for **Patreon, Fanbox and Discord** and sorting by popularity, recently updated, recently added or name
- **Creator pages** with their posts, a search inside them, tags, announcements, DMs, **fancards** and linked accounts
- **Videos and audio play in the app**: mp4, webm, mov and mkv, **streamed (HLS) videos** with quality switching and subtitles, and audio files like mp3, wav and flac
- **Full-screen image viewer**: swipe through a post's images, pinch and double-tap to zoom. Big originals show a preview right away while the full file loads
- **Download** one file or **everything in a post** in one tap, straight to `Downloads/Pawchive`, named `[artist] - filename_pawchive.ext`. Archives, PSDs and other files download too
- **Comments and revisions** on posts, and **flag a post for re-import** if it's broken or outdated
- **Log in** (optional) to favorite posts and creators, synced with your pawchive.pw account
- **New post notifications**: get told when a favorite creator posts, checked in the background every 15 minutes to once a day
- **Tag filters**: hide posts with certain tags, or only show posts that have them. **Blur thumbnails** until you open a post
- **Open links** from the browser: a pawchive.pw post, creator or search link opens that page in the app
- **Automatic updates** straight from this repository's releases
- **Make it yours**: Material 3 Expressive design with Google Sans Flex, light, dark and **OLED black**, your **wallpaper colours** (Material You), and a grid of 1 to 4 columns or a list

## Install

1. Open the **[latest release](https://github.com/visiuun/pawchive-android/releases/latest)** on your phone and download `Pawchive-x.y.z.apk`.
2. Open the downloaded file. If Android asks, allow your browser or file manager to **install unknown apps**.
3. Tap **Install**.

### Updates

The app checks this repository's **Releases** when it starts (at most every 6 hours) and offers new versions in a dialog with what's new. Tap **Update** and Android asks you to confirm the install. The first time, Android asks you to allow Pawchive to install apps. You can turn automatic checks off or check by hand in *Settings → Updates*.

Coming from version 1.1.0 or older? Install the latest APK by hand once. Updates come through the app from then on.

## Privacy

- **No ads, analytics or trackers.** Settings, the creator index cache and downloads stay on your phone.
- The app only talks to **pawchive.pw** and its file servers. Logging in is optional; your session is kept on your phone and only sent to pawchive.pw.
- Downloads go through Android's own download manager.
- New post notifications are off until you turn them on, and only check your own favorites.
- The update check is a single anonymous request to the public GitHub API, and can be turned off.

## Compatibility

| | |
|---|---|
| **Android** | 7.0 (API 24) and newer, tested up to Android 16 |
| **Devices** | Phones, tablets and foldables |
| **APK** | One universal APK for every CPU type |
| **Google services** | Not needed |

## Build it yourself

You need a **JDK 17 or newer**. Everything else (Gradle, the Android Gradle Plugin, every library and the required Android SDK platform) is downloaded automatically on the first build.

```bash
git clone https://github.com/visiuun/pawchive-android.git
cd pawchive-android
./gradlew assembleRelease        # Windows: gradlew.bat assembleRelease
```

The APK ends up in `app/build/outputs/apk/release/`. Or open the folder in **Android Studio** and press *Run*. `./gradlew testDebugUnitTest` runs the unit tests.

If you don't already have the Android SDK, install [Android Studio](https://developer.android.com/studio) or the command-line tools once and point `ANDROID_HOME` (or `sdk.dir` in `local.properties`) at it.

<details>
<summary><b>Signing your own release builds</b></summary>

Without a key, release builds are signed with the debug key, which is fine for trying things out. To sign with your own key, create `keystore.properties` in the project root (it is git-ignored):

```properties
storeFile=keystore/release.jks
storePassword=your-store-password
keyAlias=your-alias
keyPassword=your-key-password
```

Or set the environment variables `SIGNING_STORE_FILE`, `SIGNING_STORE_PASSWORD`, `SIGNING_KEY_ALIAS` and `SIGNING_KEY_PASSWORD`.

Android only installs an update over an existing app if both are signed with the same key, so builds you sign yourself can't update the official release, and vice versa.

</details>

<details>
<summary><b>Project structure</b></summary>

```
app/src/main/java/pw/pawchive/app/
├── data/   pawchive.pw API client (JSON API plus the HTML-only pages), file URLs,
│           downloads, session and cookies, settings, new post notifications, self-update
└── ui/     Jetpack Compose screens: home, explore, creators, creator, post, viewer,
    │       video player, search, popular, tags, DMs, hash lookup, favorites, settings
    ├── components/   post grid, pill navigation, settings rows, shape badges, menus, HTML text
    └── theme/        colour schemes and Google Sans Flex typography
```

Built with Kotlin, Jetpack Compose and Material 3 Expressive, plus [Coil](https://coil-kt.github.io/coil/) for images, [Telephoto](https://github.com/saket/telephoto) for zooming, [Media3 ExoPlayer](https://developer.android.com/media/media3) for video and audio, [OkHttp](https://square.github.io/okhttp/), [jsoup](https://jsoup.org/) and [WorkManager](https://developer.android.com/topic/libraries/architecture/workmanager).

</details>

## Contributing

Bug reports, ideas and pull requests are welcome. Please [open an issue](https://github.com/visiuun/pawchive-android/issues) first for larger changes. If a post or file doesn't load, an issue with the post link helps a lot.

## Credits

- Posts and files come from pawchive.pw and belong to their creators. Please support the creators you like.
- Font: **Google Sans Flex** (SIL Open Font License, included in the app).
- Shapes, motion and colour from Google's **Material 3 Expressive**. Design shared with **[Expressive Booru](https://github.com/visiuun/expressive-booru)**.

## License

**[CC BY-NC 4.0](LICENSE)**: you're free to use, change, fork and share this project for anything **non-commercial**, as long as you **credit it** with "Pawchive for Android by visiuun" and a link to this repository, and say what you changed. Commercial use of any kind (selling it, paywalls, ads) is not allowed.

© 2026 visiuun
