# AGENTS.md — Minis Launcher engineering guide

Short, factual guide for coding agents. Everything here was checked against the tree at
version **1.0.31 (versionCode 32)**. For the user-facing story read [`README.md`](README.md)
(and [`README.ru.md`](README.ru.md)); for the theme/font export contract read
[`docs/THEME_CONTRACT.md`](docs/THEME_CONTRACT.md); for the history read [`CHANGELOG.md`](CHANGELOG.md).

---

## 1. Identity

- **App name**: Minis Launcher (`app/src/main/res/values/strings.xml`).
- **Application ID**: `io.github.agaruppa.minislauncher`. Keep it stable across releases: installs
  update in place and the device's default launcher and Notification Access grant survive.
- **Version**: `versionName` / `versionCode` live in `app/build.gradle.kts` (today `1.0.31` / `32`).
- **Language of the UI copy**: `res/values/strings.xml` (English), `values-it`, `values-es`,
  `values-pt-rBR`, `values-ru`. Adding a language means a new `values-<tag>/strings.xml` with the
  same keys, `language_supported` set to `true`, and the locale in `localeFilters`
  (`app/build.gradle.kts`) — see [`translate-guide.md`](translate-guide.md).
- **F-Droid metadata**: `fastlane/metadata/android/{en-US,it-IT,ru-RU}/` — `title.txt` (≤30),
  `short_description.txt` (≤80), `full_description.txt` (≤4000) and `changelogs/<versionCode>.txt`.
- **Licence**: GPL-3.0 (`LICENSE`, `NOTICE`, `licenses/`). Fork of OpenLauncher.

## 2. Toolchain

| Item | Value |
| --- | --- |
| Gradle | 9.7.1 (wrapper) |
| Android Gradle Plugin | 9.3.2 |
| Kotlin | 2.4.10 (KSP 2.3.11, compose compiler plugin) |
| Compose BOM | 2026.08.00 |
| Room / Hilt | 2.8.4 / 2.60.1 |
| compileSdk / targetSdk / minSdk | 37 / 36 / 26 |
| JDK | **21** |

Build with JDK 21, for example:

```bash
JAVA_HOME="$HOME/tools/jdk-21.0.13.1+2/Contents/Home" \
ANDROID_HOME="$HOME/tools/android-sdk" \
./gradlew --no-daemon :app:testDebugUnitTest
```

`justfile` wraps the same Gradle tasks (`just test`, `just build`, `just build-release`,
`just release`, `just lint-fix`, `just bump <version>`); its `JAVA_HOME` / `ANDROID_HOME` defaults
are the Android Studio ones and can be overridden by the environment.

**AGP 9 rules**: never apply `org.jetbrains.kotlin.android`, never add a `kotlinOptions {}` block
(`compileOptions` drives the JVM target), keep `org.jetbrains.kotlin.plugin.compose` applied.

**Robolectric host**: the JVM unit tests are Robolectric-based and need a host with the Robolectric
native runtime — macOS (arm64/x86_64) or x86_64 Linux. On linux-aarch64 they fail at class load
with `java.lang.UnsatisfiedLinkError` (measured: 597 tests, 280 failed). Run the tests on the Mac
or on an x86_64 builder; `assembleRelease` builds fine on either.

## 3. Commands

| Task | Command |
| --- | --- |
| JVM unit tests (**626 tests, 0 failures** at 1.0.29) | `./gradlew --no-daemon :app:testDebugUnitTest` |
| Type check only | `./gradlew --no-daemon :app:compileDebugKotlin` |
| Android Lint | `./gradlew --no-daemon :app:lintDebug` |
| Debug APK | `./gradlew --no-daemon :app:assembleDebug` |
| R8 release APK (signed with `key.properties`) | `./gradlew --no-daemon :app:assembleRelease` |
| Play bundle | `./gradlew --no-daemon :app:bundleRelease` |
| Instrumented tests (device) | `./gradlew --no-daemon :app:connectedDebugAndroidTest` |

Results: `app/build/outputs/apk/release/app-release.apk`, `app/build/test-results/testDebugUnitTest/`.
Signing: `key.properties` (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`) — never commit
it, never copy its values into a report; without it the release build is unsigned unless `-PdebugSignRelease=true` is passed.
Release APK at 1.0.29 (versionCode 30): **5 605 968 bytes (5.6 MB)**, sha256 `b4451ebd8d759ba47706625b916257bc72973020ae16ee5d39d069ed1ee64fce`, one `classes.dex`, no `com.google.android.gms` in it.

## 4. Source layout

```text
app/src/main/java/io/github/agaruppa/minislauncher/
├── MainActivity.kt            # single Activity, NavHost ("home", "settings")
├── MinisLauncherApp.kt        # Hilt Application, onTrimMemory -> AppIconCache
├── di/                        # Hilt modules (Room DB, DAOs, DataStore PrefsRepository)
├── data/
│   ├── backup/                # versioned JSON backup/restore through the system file picker
│   ├── calendar/, category/   # day timeline and Home categories
│   ├── contacts/              # opt-in READ_CONTACTS names for Search, memory only
│   ├── db/                    # Room database (v9) + DAOs + migrations
│   ├── media/                 # active MediaSession tracker for the bottom player
│   ├── model/                 # AppInfo, AppIndex, favorites, shortcuts, search models
│   ├── notification/          # ephemeral in-memory notification summaries
│   ├── repository/            # AppRepository, HomeShortcutRepository, PrefsRepository (DataStore)
│   ├── weather/               # Open-Meteo line under the date; LocationManager, no Google Play Services
│   └── widget/                # widget carousel plumbing
├── service/                   # MediaNotificationListener (NotificationListenerService)
├── theme/                     # ThemeExportProvider, ThemeSnapshot, FontSnapshot, ThemeExportContract
├── ui/
│   ├── home/                  # HomeScreen, HomeViewModel, AlphabetOverlay, SearchOverlay, sheets
│   ├── components/            # wave rail, app rows, inline notifications, clock header, media widget
│   ├── settings/              # SettingsScreen (4-category hub)
│   └── theme/                 # palette, colour schemes, typography, text colour choices
└── util/                      # AppIconCache, IconPackManager, AppLauncher, calculator, extensions
app/src/test/java/…            # 86 Robolectric/JUnit test files, 626 tests
docs/                          # THEME_CONTRACT.md, play-store-checklist.md, privacy policy, screenshots
fastlane/metadata/android/     # F-Droid/Play metadata: en-US, it-IT, ru-RU
```

## 5. Invariants worth keeping

1. **No Google Play Services**: the launcher has no `com.google.android.gms` dependency. Location for
   the weather line comes from `android.location.LocationManager` (last known fix of
   GPS/NETWORK/PASSIVE, then one one-shot request), guarded by `ACCESS_COARSE_LOCATION`.
   Keep it that way — check `./gradlew :app:dependencies` before adding a Google artifact.
2. **Theme and font export is read-only**: `io.github.agaruppa.minislauncher.theme` is
   `exported="true"` **without** a permission (the readers are the owner's own apps), answers only
   `query`/`openFile`, and throws on `insert`/`update`/`delete`. `openFile` accepts `"r"` only.
   The contract — URIs, columns, compatibility rules, `notifyChange`, local checks — is
   [`docs/THEME_CONTRACT.md`](docs/THEME_CONTRACT.md). Never change a column's name, type or order;
   append new columns at the end only.
3. **`ThemeExportProvider` never blocks**: `onCreate` starts collectors that park the current
   `ThemeSnapshot` and `ResolvedFont` in `AtomicReference`s; `query`, `getType` and `openFile` answer
   from those. No `runBlocking` on a binder thread — a first query before the first emission gets a
   documented default (the default scheme, the system font).
4. **Icons**: metadata only in `AppInfo`/`AppRepository`, rasters made at the requested size inside
   `AppIconCache`, warm-up via `AppIconCache.prewarmAll` **after** the first frame (see
   `PREWARM_DRAWER_DELAY_MS` in `HomeScreen.kt`), never on the cold-start path.
5. **No `material-icons-extended`**: icons are small XML vectors in `app/src/main/res/drawable/`.
6. **No full-screen offscreen FBOs**: no `CompositingStrategy.Offscreen` + `BlendMode.DstIn` on
   full-screen `LazyColumn` layers; use per-row alpha in `graphicsLayer`.
7. **Work profile / Private Space**: key apps and favourites as `"$packageName|$userSerialNumber"`;
   Private Space apps are never persisted (no favourites, history, recent installs, backups) and
   need `ACCESS_HIDDEN_PROFILES`.
8. **Notifications stay in memory**: `MediaNotificationListener` and the notification store write
   nothing to disk; never grant Notification Access over adb.
9. **Backups** go through the system file picker only; a new persisted setting must be added to the
   backup allow-list or deliberately left out.
10. **Database**: Room v9. Any schema change needs an explicit `Migration` plus a Robolectric
    migration test.

## 6. Release checklist

1. `CHANGELOG.md`: promote `## [Unreleased]` to `## [<versionName>] - YYYY-MM-DD` in the existing
   style (bold lead sentence, then **Added** / **Changed** / **Fixed** / **Tests**).
2. Bump `versionCode` (+1) and `versionName` in `app/build.gradle.kts` (`just bump <versionName>`).
3. Add `fastlane/metadata/android/{en-US,it-IT,ru-RU}/changelogs/<versionCode>.txt`.
4. `:app:testDebugUnitTest` (all green, record the count) and `:app:assembleRelease`.
5. Commit as `Bump version to <versionName> (versionCode <code>)`, tag `v<versionName>` on the
   release commit. Pushing the tag publishes the GitHub release and updates the F-Droid repo.
6. Keep the working tree clean: `*.bak-*` and `.backups/` are in `.gitignore` and must never be
   committed.
