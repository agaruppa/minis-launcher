# Changelog

All notable changes to **OpenLauncher** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

---

## [Unreleased]

---

## [1.0.31] - 2026-12-26

### Fixed

- **R8 & widget stability**: kept `AndroidComposeView` name for `WidgetOverflowPolicy` in release builds, prevented widget long-press from leaking clicks to underlying widgets, and avoided redundant outline invalidation on every widget layout pass.
- **Private Space & data safety**: filtered Private Space notifications out of Notification Hub and previews, serialized `AppRepository.refreshApps()` and `CalendarRepository` refreshes, fixed `WeatherRepository` cancellation throttling and unbounded HTTP reads, fixed `MediaPlaybackMonitor` destroyed sessions and offloaded artwork scaling, fixed backup font-restore ordering, and scoped `AppLauncher` fallback to the primary profile.
- **Home UI, Settings & themes**: fixed Light/Dark text color selection in Settings, immediate refresh + EXIF orientation for custom desktop wallpapers, `isDark` propagation in `PaletteOverrides`, stale `onSwipeUp` closure, negative top padding clamp in compact windows, `AppActionModal` scrolling, `TodoEditorSheet` "None" time chip, `DragDropList` cancel drop, `NotificationHubOverlay` stuck cards, `EditQuickChipsSheet` duplicate/bounds safety, `CrashHandler` `Throwable`/OOM handling, and `IconPackManager` stream leaks.
- **CI, Manifest & locales**: unified JDK 21 in PR checks, added `lintDebug` and `assembleRelease` parity, enabled `usesCleartextTraffic="false"` and `dataExtractionRules`, keyed exported font cache by content hash, and updated Accessibility descriptions in ES/IT/PT-BR.

---

## [1.0.30] - 2026-12-26

### Changed

- **Updated app icon to the unified Minis App Suite style**: refreshed adaptive foreground, monochrome, and legacy mipmap launcher icons to match the Minis App Suite visual identity.

---

## [1.0.29] - 2026-12-25

### Added

- **The Minis Weather widget may now draw outside its own box**: the big weather glyph that sticks out of the widget was cut off at the widget edge, because every widget is clipped by its host view. For the packages in `WIDGET_OVERFLOW_ALLOWLIST` (`io.github.agaruppa.minisweather`, one constant in `data/widget/WidgetOverflowPolicy.kt`) the host view and its ancestors up to the widget container now get `clipChildren = false` / `clipToPadding = false` (`applyWidgetOverflowPolicy`), plus a 1 px `translationZ` so the overflowing part paints above the neighbouring cells. Every other package keeps the stock clipping, byte for byte.

### Fixed

- **The overflow flag survives a rebind, a resize and a re-attach**: it lives on `OpenLauncherAppWidgetHostView` and is re-applied in `setAppWidget`, `updateAppWidget`, `onLayout` and `onAttachedToWindow`, so a new container (another carousel page) joins the chain instead of silently clipping again.
- **Android 12+ clip bounds no longer cut the widget**: `setClipBounds` is ignored (always `null`) while overflow is allowed, and the walk stops before the Compose root view.

### Changed

- **While overflow is allowed the host view keeps its rounded outline provider but not `clipToOutline`**: an outline clip would cut the overflowing part, so the rounding of the widget card is whatever the widget itself paints; the outline still shapes the shadow. All other widgets keep the rounded outline clip exactly as before (`applyHostViewCornerRadius` is untouched).

### Tests

- `WidgetOverflowPolicyTest` (8 tests): the allowlist accepts only the exact package, the flags are applied to the host view and the whole container chain and restored for other packages, the walk stops at the Compose root, the depth limit covers the interop wrappers, the host view keeps the flag through `setAppWidget`/`layout` and drops `clipToOutline` while overflow is on, `clipBounds` is null on API 35, and `applyHostViewOverflow` allows the weather widget while clipping every other package.

---

## [1.0.28] - 2026-12-25

### Fixed

- **The monochrome widget theme no longer greys out the weather alert glyph**: the filter was a pure `setSaturation(0)` plus the ink curve `1.12·L − 18`, so every output was achromatic and the coloured ▲ of the Minis Weather widget arrived as a shade of grey. `buildOpenLauncherMonochromeColorMatrix(chromaGain = MONOCHROME_CHROMA_GAIN)` now maps every channel as `out = ink + k·(C − L)` with `ink = 1.12·L − 18` and `k = 0.75`: the warning triangle stays red / orange / yellow (`#E53935 → 188,59,56`, `#FB8C00 → 227,144,39`, `#FDD835 → 250,222,100`), while a grey (`C = L`) still comes out as the very same `ink`, so widget text and icons are pixel-identical. The luminance weights are read back from `setSaturation(0)` instead of being hard-coded, and `k = 0` reproduces the old matrix byte for byte — rolling the change back is one constant. `applyHostViewTheme` and the lazy `monochromeRenderEffect` are untouched. No AGSL/RuntimeShader.

### Changed

- **Colourful third-party widgets stay muted-colour under the monochrome theme** instead of turning grey: that is the deliberate price of keeping the alert colour, and the setting still desaturates them (`k = 0.75`, not `1`).

### Tests

- `HomeWidgetHostLogicTest`: the old desaturation test now checks the chroma gain (`m[0] − m[5] = k`, the plan's coefficients, alpha row intact); six new tests cover grey being identical to the `k = 0` matrix (`#000000`, `#808080`, `#FFFFFF`), the warm alert colours with their exact expected values and `R − B ≥ 100`, the byte-identical `k = 0` fallback, the identity alpha row with clamping at 0 and 255, the row sum staying at 1.12 for any gain, and the luminance weights coming from `setSaturation(0)`.

---

## [1.0.27] - 2026-12-25

### Fixed

- **The other apps of the suite now hear about the phone's own day/night switch**: with the theme mode on "follow the system" (`ThemeMode.SYSTEM`, the default) the launcher paints the night palette when Android turns night on, but nothing was written to the preferences, so the theme signature the read-only provider watches never changed and `notifyChange` never fired — Minis Weather (which caches the palette for 12 hours) and SysLine kept painting yesterday's colours. The polarity the launcher paints is now part of the signature (`resolvedNightPolarity(themeMode, uiMode)`): under `system` it follows the system night, under `light` and `dark` it stays fixed, so a fixed mode does not fire a notification nobody needs.
- **The night flag is taken from the configuration callback, not from a possibly stale `Resources`**: a launcher process that lives through a day/night switch is not guaranteed to hand a fresh `resources.configuration` to a reader, so `ThemeExportProvider` registers a `ComponentCallbacks` on the application and pushes `newConfig.uiMode` into the repository (`updateSystemNightMode`). Both the signature (and with it `notifyChange`) and `readThemeSnapshot` — the eleven-column row on `v1/theme` — read that flag, so a reader that queries right after the switch already gets the night palette.
- **`notifyChange` on the authority root as well as `v1/theme`**: a theme change now notifies `content://io.github.agaruppa.minislauncher.theme` and `content://io.github.agaruppa.minislauncher.theme/v1/theme`, the same way the font change already notifies its own paths.

### Changed

- **The weather line no longer needs Google Play Services**: the `play-services-location` dependency is gone from `gradle/libs.versions.toml` and `app/build.gradle.kts`, and `WeatherRepository` asks `android.location.LocationManager` for the last known fix of the enabled NETWORK / GPS / PASSIVE providers, falling back to one one-shot request (`LocationManagerCompat.getCurrentLocation`) with an 8 s timeout. Both entry points check `ACCESS_COARSE_LOCATION` (or fine) and return null when the permission is not granted, exactly like before.
- **The theme and font provider answers without blocking**: `ThemeExportProvider` no longer calls `runBlocking` on a binder thread. The collectors started in `onCreate` park the current `ThemeSnapshot` and the resolved font (row + TTF source) in `AtomicReference`s, so `query`, `getType` and `openFile` read them at once; a query that arrives before the first emission gets a documented default — the default scheme and `font_id = "system"` — instead of waiting on DataStore. The eleven-column row, the four font columns and the `"r"`-only file mode are unchanged.
- **The drawer icon warm-up waits for the first frame**: `AppIconCache.prewarmAll` runs `PREWARM_DRAWER_DELAY_MS` (600 ms) after the first composition, so on a cold start it no longer competes with the first frame. The Home icons are still warmed at once and the cache logic is untouched.
- **Russian F-Droid metadata**: `fastlane/metadata/android/ru-RU/` with `title.txt`, `short_description.txt`, `full_description.txt` and `changelogs/28.txt`.
- **The theme contract has a home**: `docs/THEME_CONTRACT.md` documents the authority, the three URIs, every column with its type and `#AARRGGBB` format, the compatibility rules, `notifyChange`, `openFile`, why the provider is exported without a permission, and how to check it locally with `adb shell content query`. The comments that pointed at a non-existent `DESIGN.md §8.2` now point there.
- **Repository hygiene**: 46 `*.bak-*` files under `app/src`, 4 in the root and `.backups/` are gone and gitignored; `rootProject.name` is `MinisLauncher`, the `justfile` header and the `MinisLauncher-*.apk/.aab` artifact names no longer say OpenLauncher; `AGENTS.md` and `CLAUDE.md` describe the tree as it is (package, toolchain, 602 tests, build commands); local tag `v1.0.26` marks `f8ed754`.

### Tests

- `ThemeSnapshotRepositoryTest`: the resolved polarity for every theme mode; a day→night→day switch in `system` mode changes the signature and the `dark` column of the snapshot and comes back to the very same signature; a fixed mode (`light`/`dark`) ignores the system night in both the signature and the snapshot.
- `ThemeExportProviderTest`: the provider answers `query`, refuses every write, and a real `Application.onConfigurationChanged` night switch (no preference written) makes it `notifyChange` the root and `v1/theme` and serve the night `dark = 1` row, with the morning switch as a change of its own.

---

## [1.0.26] - 2026-12-25

### Added

- **The launcher hands its current font to the other apps of the suite (Minis Weather, SysLine)**: the read-only provider `io.github.agaruppa.minislauncher.theme` now answers two more paths next to `v1/theme`. `content://io.github.agaruppa.minislauncher.theme/v1/font` returns one row of four columns — `font_id` (the preset id, e.g. `inter`, `poppins`, `system`, `custom`), `font_name` (the readable name; for a custom font the name the owner imported, else the file name), `font_hash` (sha256 of the TTF bytes, empty for `system`) and `updated_at` (milliseconds). `content://io.github.agaruppa.minislauncher.theme/v1/font/file` returns the TTF itself through `ContentResolver.openFileDescriptor(uri, "r")`: a bundled preset is copied once from `res/font` into the launcher's cache, a custom font is served straight from the imported file, and the system font has no file (`FileNotFoundException`). Only the read mode is accepted — `"w"`, `"rw"` and anything else throw `SecurityException`; `insert`, `update` and `delete` still throw, and the provider stays exported without a permission, exactly like the colour export.
- **Readers are told when the font changes**: `notifyChange` fires on the authority root, on `v1/font` and on `v1/font/file` from `setAppFont` (preset, imported file, reset to the system typeface) and from a successful font import, so a weather app can repaint without polling.
- **A broken or missing custom font never breaks the export**: when the imported file has disappeared, is empty, oversized or is not a font (no sfnt/OTF/TTC header), the provider reports `font_id = "system"` with an empty hash and `openFile` throws `FileNotFoundException` — the same answer as the system font.

### Tests

- `FontExportProviderTest` (12 Robolectric tests, SDK 35): the row for a bundled preset with the hash of the very `.ttf` on disk, the default Inter row, the system row, a custom file with and without a display name, a missing file, a file that is not a font, `openFile` byte-for-byte equal to the reported sha256 for both a preset and a custom file, the read-only mode and the write methods, and the `notifyChange` on preset, custom and system.

---

## [1.0.25] - 2026-12-25

### Changed

- **New app icon (owner's v2 icon suite)**: the adaptive icon now draws a solid `#6033A6` background (`drawable/ic_launcher_background.xml`), the coloured rocket-and-tiles artwork as the foreground (`drawable-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_foreground.png`, 108/162/216/324/432 px, fitted into the 66 dp safe zone of the 108 dp canvas) and the white glyph as the `<monochrome>` layer (`drawable-*/ic_launcher_monochrome.png`) for Android 13+ themed icons. The legacy `mipmap-*/ic_launcher.png` and `ic_launcher_round.png` (48/72/96/144/192 px) and the store icon (`docs/icon.png`, `fastlane/metadata/android/en-US/images/icon.png`) were regenerated from the same 512 px source. Package name, signing and behaviour are unchanged.

---

## [1.0.24] - 2026-12-25

### Fixed

- **Text and icons on pills, buttons and every other themed surface are always readable**: the content colour of a filled control was taken from the palette's `onPrimary` while the control itself was filled with the palette's ink, so the two could end up the same colour — a white pill with white text in the "Home widgets" sheet, a dark pill with dark text after picking a dark text colour. The sheet ink, the content of filled pills, the folder-card ink and accent, the accent labels and the destructive ink are now all derived through one contrast guard (`readableInkOn`), and the Material scheme re-checks `onSurface`, `onBackground`, `onSurfaceVariant`, `onPrimary`, `onError`, `onPrimaryContainer` and `onSecondaryContainer` against the surfaces they are painted on. It holds for every preset (Minis, Graphite, Midnight, OLED, Warm, Cool, dynamic, custom), both polarities and every text colour mode: a text colour that cannot read on the scheme it lands on (a light ink on a light scheme, a dark ink on a dark one) is kept in the palette for the theme export but never painted. A background or surface override now carries its surfaces with it, so the window, the sheets and the dialogs keep one polarity; on a mid-tone background the recessed well keeps only as much depth as the ink can still read on.
- **Theme export unchanged**: `ThemeSnapshot` / `ContentProvider` `io.github.agaruppa.minislauncher.theme` still reports the eleven columns with the colours the owner picked, verbatim.

### Added

- Contrast matrix unit test (`ThemeContrastMatrixTest`): every preset × dark/light × text colour mode (auto, light, dark, custom light, custom dark, custom mid), custom background/accent pairs and palette overrides, asserting at least 4.5:1 for text and 3:1 for icons on each painted pair.

---

## [1.0.23] - 2026-12-24

### Fixed

- **Settings footer points at Minis Launcher in every language**: the Spanish, Italian and Brazilian Portuguese footers still showed the upstream `github.com/bonfiglioalessio/openLauncher` address. All five locales now show `github.com/agaruppa/minis-launcher`.
- **Clock and Corner Button Follow the Colour Scheme**: The clock in all four styles (inline, stacked, outline, custom font) and the round corner button were painted with a fixed Niagara orange (`#E8A25F` / `#F08A24` / `#FFDCC0`) that ignored `Settings → Colors`. Both now take their colour from the picked palette: the clock digits use the accent (minutes a softened accent, with the palette ink as a fallback when the accent is too close to the background) and the corner button is filled with the accent and drawn in `onPrimary`. Glance cards, the media widget, the quick chips, the A–Z rail bubble and unread badges now use the palette's overlay ink instead of a hard-coded white, so they stay readable on light schemes too.

### Added

- **Colors Screen (`Settings → Colors`)**: New top-level settings entry with preset colour schemes (Minis dark, Graphite, Midnight, Black OLED, Warm light, Cool light, M3 Dynamic), a custom scheme built from a background and accent colour (swatches or HEX), and a desktop background that is the system wallpaper, a solid colour (default `#141318`, the Minis dark background) or a gallery picture with dim and blur sliders. The palette drives Home text, cards, chips, folders, the A–Z rail, Settings, sheets and dialogs; `color_scheme`, `custom_color_scheme`, `wallpaper_background`, `wallpaper_color`, `wallpaper_image` and `wallpaper_blur_percent` are part of backups.

---

## [1.0.22] - 2026-12-24

### Changed

- **Hygiene & Cleanup**: `android:allowBackup="false"` (the launcher has its own export/import), removed the unused `EXPAND_STATUS_BAR` permission together with the dead `Context.expandNotificationDrawer()` helper, and renamed the application class to `MinisLauncherApp` and the theme to `Theme.MinisLauncher`.
- **README**: release link now points at the `releases/latest` page instead of a hard-coded `v1.0.0` APK, the gesture list no longer claims a swipe-down opens the notification shade, build instructions drop machine-specific macOS paths, and the F-Droid repository (`https://agaruppa.github.io/fdroid/repo`) is listed.

---

## [1.6.0] - 2026-12-19

### Added

- **Brazilian Portuguese Localization** (#37): Complete `values-pt-rBR` translation covering Home, the A–Z drawer, Search, Settings, Timeline, notifications, widgets, folders, backup/restore and app shortcuts, registered in `localeFilters` so it ships in release builds and appears in the in-app language picker.
- **Alphabet Scroll on Both Sides** (#28): Added `Settings → Alphabet scroll on both sides` to keep A–Z edge scrolling active on both the left and right edges simultaneously so either thumb can open and scrub the app list; on Home only the preferred side renders visibly while the opposite edge stays an invisible touch zone, scrubbing shows and clears padding on the side being used, and single-hand settings and backups preserve the toggle state.
- **Favorites Display Mode** (#27): Replaced the **Show app names** toggle under `Settings → Favorites` with a 3-option **Favorites display mode** selector (**Default**, **Icons only**, **Names only**), migrating existing preferences cleanly and including the setting in backups.

### Changed

- **Grouped Settings Hub & Sub-screens**: Reorganized Settings into a 4-category hub (**Appearance**, **Home & Notifications**, **Navigation & Search**, **System & Backup**) with dedicated sub-screens, consolidated subsections, a unified **Clock** settings sheet with live preview, a compact **Inline notifications** sheet, and unified attention indicators for missing permissions.
- **Pre-release APK Workflow**: SemVer pre-release tags (`vX.Y.Z-rc.N` / `-beta.N`) now publish GitHub **Pre-releases** with signed APK/AAB artifacts using `## [Unreleased]` notes while skipping F-Droid updates and preserving full stable release changelogs.
- **Icon Launch & Gesture-Return Transitions**: Launching an app from Home, folders, the A–Z drawer, or Search now animates from its icon bounds with Android 13+ icon splash styling (`SPLASH_SCREEN_STYLE_ICON`), and returning Home via Android 11+ gesture navigation reports the matching Home icon bounds and surface so closing apps settle into their icon (Private Space icons excluded).
- **Icon Cache Headroom & Accounting**: `AppIconCache` now measures bitmap bytes via `allocationByteCount` and reserves a 20% headroom budget during background `prewarmAll` so large app lists no longer evict already-warmed Home favorites.
- **Uncompressed Bundled Fonts**: Kept `.ttf` font resources uncompressed in APKs (`noCompress += "ttf"`) so Android memory-maps them directly without UI-thread decompression.

### Fixed

- **Search List Scroll Position**: Fixed Search jumping past matching apps down to shortcuts or the web search row while typing; keeping a fixed top anchor in the results list and resetting scroll on query changes ensures matching apps always stay at the top.
- **Media Widget Opens the Media App** (#43): Tapping the media widget on Home now opens the app that is playing, on the screen its media notification opens. Home sent the session's launch `PendingIntent` without the sender-side start-mode opt-in, which Android 14+ blocks while `send()` still returns normally, so taps did nothing; the whole card is one tap target with press feedback.
- **Consistent Widget Corner Radius** (#26): Home widgets now enforce uniform rounded outlines matching widget previews by default (**Auto**, following the system widget radius), with a global **Corner radius** slider (`0–32 dp` or **Auto**) in the Home widgets sheet included in backups.
- **Home Scrolling & Boundary Swipes** (#25): Unified the Home clock, widgets/glance cards, and favorites into a single scrollable list so favorite rows no longer slide behind widgets or the status bar, and added boundary-aware swipe protection so scrolling to the top or bottom of a long favorites list does not accidentally open Search or pull down the notification drawer.
- **Android 14–16 Widget Configuration & Sizing**: Added `MODE_BACKGROUND_ACTIVITY_START_*` launch options when starting widget configuration activities, updated widget sizes directly via `AppWidgetManager.updateAppWidgetOptions` without platform default padding subtraction, and cleared padding whenever `AppWidgetHostView.setAppWidget` runs.

---

## [1.5.0] - 2026-12-16

### Added

- **Clock Format** (#22): `Settings → Clock format` picks how the Home clock shows hours: **Follow system** (the phone's 24-hour setting, the default), **24-hour** or **12-hour** (`1:45`, no AM/PM, like most minimal clocks). The choice also applies to times on Home: the glance row, Timeline, to-do editor and Search quick-add. It is included in backups.
- **Calculator in Search** (#22): Type arithmetic in Search (`+ - * / ^`, parentheses, `×` `÷`, `.` or `,` for decimals) and the result shows above the app results, in the app language's number style. Tap it, or press the keyboard's Search key, to copy it. Plain numbers and app names never show a result.
- **Contacts in Search** (#22): Turn on `Settings → Search contacts` to list up to 5 contacts whose name matches the query under the app results; tap one to open it in your contacts app, and the keyboard's Search key opens the first one when no app matches. Off by default and it asks for the contacts permission (`READ_CONTACTS`) only when turned on. Names are read once each time Search opens, kept in memory only and never saved, backed up or sent anywhere; the on/off setting is part of backups.

### Changed

- **Off-Main-Thread Loading & Faster Search**: Moved Home widget resolution, icon-pack queries, profile checks and `MediaNotificationListener` sync off the main thread, and isolated Search/Timeline state collection so typing in Search no longer recomposes the Home layer.

### Fixed

- **In-App Language Picker on Play Store**: Disabled App Bundle language splits (`bundle.language.enableSplit = false`) so Play Store installs keep all shipped locales (`en`, `it`, `es`).
- **Uninstalled App Shortcuts & Pin Sync**: Uninstalling an app now also cleans up its `home_shortcuts` rows, and accepting a pin request is serialized against pinned-shortcut sync to prevent a race before `request.accept()`.
- **Home Reset, Clock Format & Denied Permissions**: Pressing Home now closes shortcut, rename, change-icon and accessibility dialogs too; `LocalUse24hClock` picks up system 24-hour format changes without restarting; permanently denied Contacts or Calendar permissions now open App info so they can be granted directly.

---

## [1.4.0] - 2026-12-14

### Added

- **App Shortcuts on Home** (#2): Long-press an app and tap **+** next to any of its shortcuts to put it on Home, where it sits alongside favorites and folders (tap ✓ to take it off). Apps can also add their own shortcuts: OpenLauncher now answers `ShortcutManager.requestPinShortcut` (`ACTION_CONFIRM_PIN_SHORTCUT`) with an **Add shortcut to Home?** sheet, and the long-press menu lists an app's shortcut creation screens (`ACTION_CREATE_SHORTCUT`, e.g. MacroDroid macros). Long-press a Home shortcut to remove it, open its app or see App info; reorder or remove shortcuts in **Settings → Favorites**. Shortcuts are stored per app and profile (`home_shortcuts`, Room v9 with `MIGRATION_8_9`), keep the system's pinned set in sync, follow the app's live label and disabled state, and need OpenLauncher to be the default launcher. Private Space shortcuts are never stored, and backups do not include shortcuts.
- **Search App Shortcuts** (#2): Search now lists the app shortcuts whose name matches the query (for example "Scan QR code" or a MacroDroid macro on Home), under the app results with the owning app as subtitle; tap one to open it. One- and two-letter queries match the start of a word or the initials, longer ones anywhere in the shortcut's short or long label, and up to 8 shortcuts are shown. When no app matches, the keyboard's Search key opens the first shortcut. Long-press a result to open its app's menu, where **+** puts the shortcut on Home. Shortcuts are read once each time Search opens and again when an app changes them, never kept on disk; hidden apps and Private Space are left out, and it needs OpenLauncher to be the default launcher.
- **Change App Icons**: Long-press any app and pick **Change icon** to give it its own icon: one of the built-in Outline glyphs, any icon from the active icon pack (searchable, with the pack's own match first), or the app's original icon. **Default** goes back to following the icon pack. Private Space apps keep their default icon, since nothing about them is stored.
- **Backup & Restore**: `Settings → Backup` exports the launcher setup to a versioned JSON file and imports it back (#12), through Android's file picker: no storage permission, still no internet access. The file holds settings, theme and language, hidden apps, app names and icons, quick chips, gesture bindings, favorites and folders, plus the to-do list when **Include to-dos** is checked. App references store the profile as `personal`/`work` instead of the per-install user serial, so a restore on a new phone maps them to its own profiles. Import validates the file first (format, version, value ranges and ids), asks before replacing the current setup, skips apps that aren't installed and reports how many. Widgets, the imported clock font file, search history, notifications and Private Space apps are never exported.
- **Separate Home and Drawer Text Sizes** (#14): `Settings → Appearance → Separate Home and drawer sizes` sets the app-name size of Home and of the drawer (A–Z list, recent installs, search) on their own, in sp from 12 to 32, with the value shown at its real size. The other text in each area scales with it; Settings, menus and sheets keep **Text size**. Turning it on starts from the sizes on screen, so nothing jumps (`separate_text_sizes`, `home_text_size_sp`, `drawer_text_size_sp` in DataStore).
- **Notifications Where the App Is** (#16): `Settings → Notifications → Where to show notifications` adds three independent switches, all off by default, for **Favorites**, **Folders** and the **App list**. On those surfaces a chevron next to an app with notifications opens its three newest ones under the row (title, text, relative time), each opening the app on tap and with its own dismiss button, plus **Clear all** for that app; tapping the app still launches it. The A–Z list gains badges and keeps one row open at a time, and scrubbing closes it. Rows close when their notifications are dismissed, muted Hub apps stay hidden, and TalkBack gets Expand/Collapse actions, a "3 notifications, collapsed" state, a list of items and a Dismiss action on each. The Hub is unchanged. Texts stay in RAM only and are read only while the Hub or one of these surfaces is on (`inline_notifications_favorites`, `inline_notifications_folders`, `inline_notifications_app_list` in DataStore and backups).

### Changed

- **Notification Settings**: Notification badges and the notification-access prompt moved from **Appearance** to the new **Notifications** section of Settings.
- **Larger Text Size**: **Text size** now goes up to 150% (was 130%), and line heights grow with the text so large sizes no longer crowd rows.

### Fixed

- **Folder Opening Stutter**: The folder sheet on Home now opens inside the Home window instead of a new one, removing a ~50 ms WindowManager call that made the first frames stutter. It still closes with a tap outside, Back or a downward drag (also from the top of the app list), and the status bar no longer reappears while it is open.

---

## [1.3.0] - 2026-12-11

### Added
- **Rename Apps**: Long-press an app and pick **Rename** to give it a different name (#7), handy when two apps share the same label and icon. The new name is used in the A–Z list, favorites, folders, search and Settings, the app stays searchable by its original name, and **Use original name** restores it. Names are stored per app and profile (`custom_app_labels` in DataStore); Private Space apps cannot be renamed since their data is never persisted.
- **Theme Picker**: New `Settings → Appearance → Theme` option (**System default** / **Dark** / **Light**, EN/IT/ES) persisted in DataStore (`theme_mode`), overriding the system light/dark mode for Settings, menus and sheets.
- **Dark Home Text on Light Wallpapers**: Home clock, date, favorites, folders, widget-carousel indicator, alphabet rail, A–Z app list and the built-in Outline icons switch to dark ink with a soft light halo when the wallpaper supports dark text (`WallpaperColors.HINT_SUPPORTS_DARK_TEXT` on Android 12+, primary-color luminance on 8.1–11; live-updated on wallpaper change), with dark status/navigation bar icons. Stays white when the user's wallpaper dim is ≥ 30% and on Android 8.0; dark-glass cards and the Search, Timeline, Notification Hub and Recent installs overlays keep white text (Search uses a stronger scrim over light wallpapers).
- **Spanish Localization & In-App Language Picker**: Complete Spanish (`values-es`) translation and a Settings language picker that lists translated languages by autonym, wraps the app context with the saved locale, and needs no Kotlin change to add a language: a new `values-<tag>` folder appears in the picker once it sets `bool/language_supported` to `true`. `es` is registered in `androidResources.localeFilters` so Gradle keeps it in release APKs. Picking a language closes the sheet and starts a fresh activity instead of `recreate()`: MIUI's local relaunch throws `ClassCastException: BinderProxy cannot be cast to ClientTransaction`, leaves the window without focus and retries until Android reports an ANR.
- **Translation Guide**: Step-by-step [`translate-guide.md`](translate-guide.md) for humans and agents covering locale tags, string translation, `language_supported`, `localeFilters`, verification and docs.
- **Explicit Scheduling**: Tasks and events no longer guess dates from natural language. Write the title and pick an optional date and time from the shared Material 3 pickers; quick add in Search offers `No date`, `Today`, `Tomorrow`, a custom date and an optional time. The title is stored exactly as typed. Date badges and countdowns use compact string resources (`Tmrw`, `in 1h 59m`), so they follow the selected language.
- **Home Folders (Option A Interleaved Layout)**: Group Home favorite apps into folders (`home_folders` & `folder_apps`, Room v8 with `MIGRATION_7_8`) interleaved freely alongside single favorite apps, rendered with 2×2 mini-icon previews (`FolderPreviewIcon`), aggregated notification badges, a vertical Niagara-style `FolderPopupSheet`, 2-view `EditFolderSheet` (drag reorder, search-filter multi-select picker, ungroup to Home, delete), `AddToFolderSheet` with inline creation, Work Profile pause isolation + Private Space exclusion, and buffered `EditFavoritesSheet` support (`+ Folder` and drag-app-onto-folder merge).
- **Niagara-Style Home Widget Carousel**: Pin real Android AppWidgets in a horizontally swipeable carousel below the clock (merging `UP NEXT` / `TO-DO` Glance as Page 0 when active), featuring uniform height presets (`Compact` / `Medium` / `Large`), an optional OpenLauncher dark monochrome theme, a 2-step manager and app-grouped widget picker with large previews (`Settings → Widgets & Quick Bar → Widget carousel`, or long-press directly on any widget or the pill indicator), Work Profile pause isolation, Private Space exclusion, and gesture isolation.
- **Hide Favorite App Labels**: Optional **Show app names** toggle under `Settings → Favorites` to display icon-only favorites on Home while preserving notification badges, gestures, and TalkBack labels (#1).
- **Play Store Compliance & AAB Packaging**: Added an EN/IT **Accessibility Service Prominent Disclosure** dialog (`AccessibilityDisclosureDialog`) before opening Android Accessibility Settings from `Settings` or double-tap-to-lock on Home, linked the Privacy Policy in the Settings footer and GitHub Pages landing page, added Play Store `.aab` bundle builds + SHA-256 artifacts to CI (`build-apk.yml`) and `justfile` (`release-all`), and added `docs/play-store-checklist.md`.

### Changed
- **Light Theme for Sheets & Settings**: With the system light theme, every launcher-drawn bottom sheet (folders, app actions, favorites/folder/widget/quick-chip editors, to-do editor and quick-add date/time pickers, swipe-action, language and Settings pickers) now uses a light opaque surface with dark text via new theme-driven `SheetColors` (`LocalSheetColors`), the built-in Outline icon pack is inverted to dark strokes inside light sheets, clock-style previews follow the sheet colors, and Settings switches the status/navigation bar icons to dark so they stay visible. Dark theme and everything drawn over the wallpaper (Home, drawer, clock) are unchanged.
- **Localized Notification Previews**: Empty notification badge summaries now come from pluralized string resources instead of a hardcoded Italian message, so counts follow the selected language.
- **Empty Home Drawer Hint**: The empty Home screen now adds a short EN/IT hint under the favorites prompt explaining that the same edge (alphabet rail) also opens the app list, improving first-run gesture discovery.
- **Privacy Policy & GitHub Pages**: Updated `docs/privacy-policy.html` to document `ACCESS_HIDDEN_PROFILES`, `READ_CALENDAR`, in-RAM notification previews/Hub, no `INTERNET` permission, and the Accessibility prominent disclosure, and published `privacy-policy.html` in `fdroid-repo.yml`.
- **Official F-Droid & Reproducible Build Prep**: Plain `:app:assembleRelease` without `key.properties` now outputs `app-release-unsigned.apk` (pass `-PdebugSignRelease=true` for local debug-signed release builds) and disables `vcsInfo` metadata (`META-INF/version-control-info.textproto`) in release APKs; added official `fdroiddata` recipe template.

### Removed
- **Natural-Language Scheduling**: Quick add (`- <task>`) and the To-Do editor no longer read dates and times from the typed text (introduced in 1.2.0, e.g. `- dentist tomorrow 3pm`). The title is now kept exactly as typed; pick the date and time with the new chips and pickers instead.

### Fixed
- **All-Day Events in Google Calendar**: All-day events sent from the editor now end one full day after they start in every timezone, instead of following the local day boundary (23 hours in Italy, 5 hours in New York).

---

## [1.2.0] - 2026-12-07

### Added
- **Home Glance Widgets (UP NEXT & To-Do)**: Monochrome translucent `UP NEXT` banner and compact `TO-DO` list above favorites, merging read-only Google Calendar events (optional `READ_CALENDAR`) with local Room v7 tasks (`todo_tasks`), plus quick-add `- <task>` support in Search.
- **Daily Timeline Overlay**: Month/week calendar with day indicators and a 3-column vertical timeline spine with `NOW` divider, countdowns, and a unified Event / To-Do editor featuring Material 3 date/time pickers and Google Calendar insert handoff.
- **In-RAM Notification Hub**: Privacy-first monochrome notification center with swipe-to-dismiss and per-app mute, kept strictly in RAM with zero disk persistence.
- **Customizable Quick Chips Bar**: Off by default; scrollable action and app shortcut strip docked above the media player / bottom bar, configured from a single unified `Settings → Widgets & Quick Bar → Quick chips` entry (Private Space apps excluded).
- **Updated GitHub & Fastlane Screenshots**: Regenerated `home.png`, `settings.png`, and added `timeline.png` with original sample tasks/events alongside a balanced 3×2 screenshot gallery in `README.md`.

---

## [1.1.0] - 2026-12-04

### Added
- **Work Profile Isolation**: Dedicated **Work** / **Lavoro** section at the bottom of the A–Z drawer with a monochrome briefcase entry on the wave alphabet rail (auto-shown only while the Work Profile is active), live profile availability updates, and dimmed (`Work · Paused` / `Lavoro · In pausa`) results in fuzzy search when the profile is paused.
- **Private Space Isolation (Android 15+)**: OpenLauncher now sees the Private Space and isolates it in a dedicated **Private** / **Privato** section below Work (same typographic header style as Work, no filled surfaces), with a lock entry on the wave alphabet rail, a footer-style **Lock** row closing the section, tap-to-unlock (system biometric/PIN challenge) that scrolls straight to the revealed apps, and long-press for Private Space settings. While locked it collapses into a single "Private · Tap to unlock" row (or nothing, if "Hide private space when it's locked" is enabled); Private Space apps are searchable only while unlocked and are never stored in favorites, search history, recent installs or gesture bindings.
- **Hide Apps from Drawer**: Long-press any app → **Hide from drawer** / **Nascondi dal drawer** to keep it out of the A–Z list, the Work section, the rail letters, recent installs and search suggestions. Fuzzy search reveals a hidden app only when its full name is typed (e.g. `chrome`, not `chr`), tagged `Hidden` / `Nascosta`. Pinned favorites stay on Home, and hidden apps can be restored from the modal or from `Settings → Drawer → Hidden apps`. Stored per profile in DataStore; Private Space apps cannot be hidden (they are never persisted).
- **Configurable Home Horizontal Swipes**: Swipe left and right on Home can now be bound independently to **All apps**, any installed app (profile-isolated), or **Off** in `Settings → Gestures`.
- **Alphabet Rail Vertical Position**: Adjustable `0%–100%` resting height slider (`Settings → Appearance`) with smooth spring return-to-rest on Home for easier one-handed reach.
- **Self-Hosted F-Droid Repository & Obtainium Support**: Automated F-Droid repository on GitHub Pages with one-tap `fdroidrepos://` setup and QR code, plus direct Obtainium tracking.

### Improved
- **Profile Badges with Icon Packs**: Work and Private Space apps now show a crisp monochrome briefcase / lock badge on icon-pack and built-in Outline icons, replacing the system badge that was rendered mis-scaled in the top-left corner.
- **Alphabet Rail Accessibility & Font Scaling**: Full TalkBack slider/custom-action semantics on `NiagaraWaveRail` and dynamic rail sizing that prevents clipping under large system font scales.
- **README Download Section**: Pixel-aligned local SVG badges for Obtainium, F-Droid, and GitHub Releases with collapsible manual F-Droid details.

---

## [1.0.2] - 2026-12-03

Packaging and metadata release for IzzyOnDroid / F-Droid verification.

### Changed
- **APK Dependency Metadata Disabled**: Added `dependenciesInfo { includeInApk = false; includeInBundle = false }` in `app/build.gradle.kts` to omit AGP's encrypted `DEPENDENCY_INFO_BLOCK` (`0x504B4453`) from release artifacts.
- **Fastlane Metadata**: Added bilingual English (`en-US`) and Italian (`it-IT`) Fastlane store metadata (`title`, `short_description`, `full_description`, `changelogs/20.txt`), app icon (`512x512`), feature graphic (`1024x500`), and phone screenshots.

---

## [1.0.1] - 2026-12-03

Community feedback update focused on ergonomics, discoverability, and search.

### Added
- **Show Alphabet Bar on Home**: Optional toggle in `Settings → Appearance` (off by default) to keep the A–Z edge index visible on Home at subtle opacity for direct jumping while preserving Android's right-edge Back gesture when browsing.
- **Swipe Actions & Android App Shortcuts**: Swiping horizontally on any app row (right, or left in left-hand mode) now opens the app action sheet, which also loads dynamic/manifest Android **App Shortcuts** (`LauncherApps.getShortcuts`, Work Profile aware, zero extra permissions) when OpenLauncher is set as the default launcher.
- **In-App Web Search & Configurable Bottom Bar**:
  - Typing in `Search` now offers a clickable **Search web for "..."** row (and runs web search on keyboard Search/Enter when no app matches) using the browser without requiring `INTERNET` permission.
  - Added a **Web search engine** selector (**DuckDuckGo**, **Google**, **Startpage**, **Brave Search**, **Kagi**).
  - Replaced the single Gemini toggle with a **Bottom bar on Home** selector (**Off** / **Search bar** / **Ask Gemini**).
- **App List Refresh**: Added a manual **Refresh app list** action in `Settings → System` (reloading installed apps and clearing `AppIconCache`) alongside a throttled (`15s`) automatic refresh on `ON_RESUME`.

### Fixed
- **Gemini Intent Priority**: `Ask Gemini` now prefers launching the standalone Gemini app (`com.google.android.apps.bard`) before falling back to `ACTION_ASSIST`, avoiding landing on the Google feed on devices where Gemini is not the default assistant.
- **Recently Installed Top Safe Area**: Restored the status bar and applied `WindowInsets.statusBars.union(displayCutout)` padding in `RecentInstallsOverlay` so the header never overlaps the display cutout/punch-hole.

### Testing
- Expanded unit test coverage to 76 JVM unit tests across 19 suites (`PrefsRepositoryTest`, `ExtensionsTest`, `HomeViewModelTest`, `AppRowSwipeMathTest`).

---

## [1.0.0] - 2026-12-02

Initial public **OpenLauncher** release (forked and extensively redesigned from [yLauncher](https://github.com/ykatchou/ylauncher)).

### Added
- **Wallpaper-First Minimalist Home**:
  - Full-screen edge-to-edge layout over your system or live wallpaper with an adjustable `0%–70%` **Dim wallpaper** scrim for legibility.
  - Optional hidden status bar and navigation bar on Home (`Settings → Appearance`).
  - Live `BroadcastReceiver`-driven clock paired with a Pixel-style date & battery line (`Wed 2 dec · 100%`).
  - Simple home gestures: swipe down for the notification shade, swipe up for app search, swipe sideways for the A–Z drawer, and optional **Double-tap empty space to lock screen** (`ScreenLockAccessibilityService`, `canRetrieveWindowContent="false"`, Android 9+).
- **Customizable Clock Styles & Typography**:
  - 4 selectable clock styles: **Outline** (default, using Skia `Path.Op.UNION` contour simplification for crisp stroke joints with zero overlapping lines), **Classic**, **Minimal light**, and **Stacked**.
  - 5 built-in typography presets (**Josefin Bold**, **Josefin Light**, **Work Sans**, **Serif**, **Monospace**) plus custom `.ttf` / `.otf` font import with live previews.
- **Dynamic Wave Alphabet Rail & Zero-Jump A–Z Drawer**:
  - Invisible edge rail at rest on Home that blooms horizontally into a GPU-driven wave arc with a circular pop-out bubble and Pixel haptic ticks while scrubbing past `☆` (Home) and `°` (OpenLauncher footer).
  - Single persistent `LazyColumn` shared across scrubbing and browsing (zero layout jump on release), per-row edge fade (`graphicsLayer`), quick-search floating button, **Recently installed** list, and Android edge-back gesture compatibility.
- **Bottom-Docked Compact Media Player Widget**:
  - Symmetric dark-glass single-row media controller anchored cleanly at the bottom of Home (directly above the **Ask Gemini** bar when enabled, without shifting the clock or favorites).
  - Downscaled album art (`<=160px`) and thumb-sized **Previous / Play-Pause / Next** controls driven by active Android media sessions.
- **Optional "Ask Gemini" Quick Bar**:
  - Translucent bottom pill (toggleable in Settings) for one-tap access to Gemini text, voice, or the Gemini app.
- **Privacy-First Notification Count Badges**:
  - Optional numeric notification badge (`1`–`99`, `99+`) on favorite app icons on Home.
  - Zero message content reading, zero sender/title retention, and zero disk storage (`MediaNotificationListener` counts active notifications strictly in RAM while Home is visible).
- **Ranked Fuzzy & Initials Search**:
  - Instant diacritic-normalized app search with **`Last result`**, up to 5 **`Frequent searches`**, and ranking across exact prefix → word prefix → initials (e.g. `ft` → *Foody Tracker*, `wa` → *WhatsApp*) → substring → anchored subsequence, plus 2-step Back navigation.
- **Icon Packs & Work Profile / Private Space Support**:
  - Built-in minimalist white **Outline (built-in)** icon pack and support for external ADW/Nova/Apex icon packs (`appfilter.xml`).
  - Drag-and-drop favorites organizer (`Manage favorites`) and 3-action bottom sheet (`Add/Remove favorites`, `App info`, `Uninstall`) isolated per Android `UserHandle`.
  - Full EN/IT settings screen with an **Open-source (GPL-3.0) · Alessio Bonfiglio** footer and repository link.
- **Full Bilingual Localization & Open-Source Tooling**:
  - Complete **English** (`res/values/strings.xml`) and **Italian** (`res/values-it/strings.xml`) localization.
  - GitHub Actions CI (`PR Checks`) and automated tagged APK release workflow (`Build & Release APK`).

### Architecture & Performance
- Standalone application ID `io.github.agaruppa.minislauncher` (`OpenLauncherApp`, Room DB v6 `OpenLauncherDatabase`, DataStore `openlauncher_prefs`).
- ~1.8 MB R8-minified release APK, zero `Drawable`/`Bitmap` retention in `AppInfo`/`AppRepository`, 3 MB byte-bounded `AppIconCache` with single-IPC pre-warming, zero full-screen offscreen FBOs, and 70 JVM unit tests across 18 suites.

[1.1.0]: https://github.com/bonfiglioalessio/openLauncher/compare/v1.0.2...v1.1.0
[1.0.2]: https://github.com/bonfiglioalessio/openLauncher/compare/v1.0.1...v1.0.2
[1.0.1]: https://github.com/bonfiglioalessio/openLauncher/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/bonfiglioalessio/openLauncher/releases/tag/v1.0.0
