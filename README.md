English | [Русский](README.ru.md)

<p align="center">
  <img src="docs/icon.png" width="96" height="96" alt="Minis Launcher icon" />
</p>

<h1 align="center">Minis Launcher</h1>

<p align="center">
  Minimalist, fast Android launcher built with Kotlin and Jetpack Compose<br />
  <sub>Vertical app list · Dynamic wave A–Z rail · Ranked fuzzy search · Widgets, folders &amp; notifications · Bottom media dock</sub>
</p>

<p align="center">
  <a href="https://github.com/agaruppa/minis-launcher/releases/latest"><img src="https://img.shields.io/github/v/release/agaruppa/minis-launcher?label=Release&color=111111" alt="Latest Release" /></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPL--3.0-blue.svg" alt="License: GPL-3.0" /></a>
  <img src="https://img.shields.io/badge/Android-8.0%2B-3DDC84" alt="Android 8.0+" />
</p>

> **Not in the official F-Droid store**
>
> These apps are free and non-commercial — I only wanted to share them. They are not in the official F-Droid catalog: it requires at least six months of public development, and I'm not playing that game. I will not submit them again. They are distributed only from my repository: install from there if you want them, or just move on.
>
> Add the repository: https://agaruppa.github.io/fdroid/

## Download

Grab the signed APK from [GitHub Releases](https://github.com/agaruppa/minis-launcher/releases/latest):

```text
https://github.com/agaruppa/minis-launcher/releases/latest
```

Also available from our own F-Droid repository: <https://agaruppa.github.io/fdroid/repo>

The release page also carries the SHA-256 checksum. Install the APK, then pick **Minis Launcher** as your system Home app (Settings → Apps → Default apps → Home app).

> [!NOTE]
> Minis Launcher installs as its own package (`io.github.agaruppa.minislauncher`) next to other launchers. Settings, favorites and folders are not migrated automatically: export a backup from the old launcher (Settings → Backup → Export) and import it in Minis Launcher (Settings → Backup → Import).

> [!NOTE]
> Notification Access is optional and only used for the bottom media player and privacy-first in-memory notification badges (no analytics, zero disk persistence).

## Screenshots

<table>
  <tr>
    <td align="center"><img src="docs/screenshots/home.png" width="240" alt="Home screen: clock, weather, hub chips and category list" /><br /><sub><b>Home</b></sub></td>
    <td align="center"><img src="docs/screenshots/folder-card.png" width="240" alt="Folder card open over the home screen" /><br /><sub><b>Folder card</b></sub></td>
    <td align="center"><img src="docs/screenshots/settings.png" width="240" alt="Settings" /><br /><sub><b>Settings</b></sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/timeline.png" width="180" alt="Daily timeline & calendar view" /><br /><sub><b>Timeline</b></sub></td>
    <td align="center"><img src="docs/screenshots/drawer.png" width="180" alt="A–Z drawer and alphabet rail" /><br /><sub><b>A–Z Drawer</b></sub></td>
    <td align="center"><img src="docs/screenshots/profiles.png" width="180" alt="Work and Private Space sections in the drawer" /><br /><sub><b>Work &amp; Private</b></sub></td>
    <td align="center"><img src="docs/screenshots/search.png" width="180" alt="Ranked fuzzy search" /><br /><sub><b>Fuzzy Search</b></sub></td>
  </tr>
</table>

---

## Features

- **Vertical app list & wave A–Z rail** — one-handed edge scrubbing with a GPU wave arc, letter bubble and haptic ticks, adjustable rail height, left-hand mode, recently installed list and full Android edge Back gesture support.
- **Instant fuzzy search** — diacritic-aware prefix, initials and subsequence search with Last result, Frequent searches, app shortcuts, a built-in calculator, opt-in contacts search and web search handoff to your browser.
- **Widgets & glance** — swipeable Android widget carousel (optional monochrome styling), customizable clock styles and custom `.ttf`/`.otf` fonts, calendar & to-do timeline, bottom media dock.
- **Folders, favorites & shortcuts** — vertical favorites, folders with category icons, pinned app shortcuts, per-app icon overrides and custom labels.
- **Notifications** — optional count-only badges and expandable inline notifications, kept in memory only.
- **Icons & theming** — built-in minimalist Outline icon pack, external icon pack (`appfilter.xml`) support, light/dark/system themes.
- **Work Profile & Private Space** — dedicated sections at the bottom of the list with monochrome badges and zero persistence for Private Space apps.
- **Gestures** — configurable horizontal swipes, swipe up for search, optional double-tap to lock, hidden apps revealed on exact search match. A swipe down on Home does **not** open the notification shade: the system shade still opens from the status bar strip at the very top of the screen, while downward drags below it belong to the launcher list and simply spring back.
- **Local backup & restore** — export and restore settings, favorites, folders and to-dos through the system file picker with automatic Work Profile remapping.
- **Lightweight, private & multilingual** — R8-minified APK, no ads, no analytics, full English, Italian, Spanish, Portuguese (Brazil) and Russian localization.

---

## Building

Requires **JDK 21** and the **Android SDK** (`compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`) — point `JAVA_HOME` at your JDK 21 and `ANDROID_HOME` (or `sdk.dir` in `local.properties`) at your Android SDK.

```bash
git clone https://github.com/agaruppa/minis-launcher.git
cd minis-launcher

# Unit tests (JVM)
./gradlew testDebugUnitTest

# Release APK (R8-minified, resource-shrunk)
# Uses key.properties if present, otherwise the local debug keystore
./gradlew assembleRelease
```

The signed APK lands in `app/build/outputs/apk/release/`.

---

## Tech Stack

| Layer | Technology |
|---|---|
| UI | Jetpack Compose · Material 3 · GPU `graphicsLayer` animations |
| Architecture | Single-Activity MVVM · `StateFlow` · `HomeViewModel` state machine |
| Persistence | Room (favorites, search history, to-dos, folders, shortcuts) · DataStore Preferences |
| DI | Hilt · KSP |
| Navigation | Navigation Compose (`home`, `settings`) |
| Toolchain | Kotlin · AGP · Gradle · JDK 21 (JVM target 21) |
| Testing | JUnit 4 · MockK · Robolectric · Coroutines Test · Room Testing |

---

## License

Licensed under the [GNU General Public License v3.0](LICENSE). See [`NOTICE`](NOTICE) for the fork notice.

## Credits

- **Alessio Bonfiglio** — [OpenLauncher](https://github.com/bonfiglioalessio/openLauncher), the GPL-3.0 project this launcher is forked from.
- **Yoann Katchourine** — [yLauncher](https://github.com/ykatchou/ylauncher), the base OpenLauncher grew out of.
- **agaruppa** — Minis Launcher fork: package rename, vertical list, wave A–Z rail, fuzzy search, folders, widgets, notifications, icon packs.

Inspired by Niagara Launcher (design inspiration only; this project is not affiliated with it).
