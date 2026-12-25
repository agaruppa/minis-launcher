# Theme & font export contract (v1)

The single source of truth for what Minis Launcher hands to the other apps of the suite
(Minis Weather, SysLine) and for the rules a change to it has to follow. The code that
implements it: `theme/ThemeExportProvider.kt`, `theme/ThemeExportContract.kt`,
`theme/ThemeSnapshot.kt`, `theme/FontSnapshot.kt`.

## Authority and URIs

| What | Value |
| --- | --- |
| Authority | `io.github.agaruppa.minislauncher.theme` |
| Root (`ROOT_URI`) | `content://io.github.agaruppa.minislauncher.theme` — "read everything again" |
| Theme row (`THEME_URI`) | `content://io.github.agaruppa.minislauncher.theme/v1/theme` |
| Font row (`FONT_URI`) | `content://io.github.agaruppa.minislauncher.theme/v1/font` |
| Font bytes (`FONT_FILE_URI`) | `content://io.github.agaruppa.minislauncher.theme/v1/font/file` |

Every URI is answered by one provider, `ThemeExportProvider`. Any other path is not answered:
`query()` and `getType()` return `null`. Writes are refused — `insert`, `update` and `delete`
throw `UnsupportedOperationException`.

The version lives in the path (`v1`), not in a separate authority: one provider, one
permission model, and a future `v2` can be served next to `v1` by the same code.

## `v1/theme` — one row, eleven columns

`query()` always returns exactly one row; `getType()` answers
`vnd.android.cursor.item/v1.theme`.

| Column | Type | Meaning |
| --- | --- | --- |
| `preset` | TEXT | Effective scheme id: `minis`, `graphite`, `midnight`, `oled`, `warm`, `cool`, `dynamic`, `custom` |
| `dark` | INTEGER | `1` when the palette on screen is the night one, `0` otherwise. This is the polarity of the colours that are painted, not the theme mode that was asked for: a light custom background under the night theme reads as `0` |
| `background` | TEXT | `#AARRGGBB` |
| `surface` | TEXT | `#AARRGGBB` |
| `surfaceVariant` | TEXT | `#AARRGGBB` |
| `primary` | TEXT | `#AARRGGBB` |
| `onPrimary` | TEXT | `#AARRGGBB` |
| `cardContainer` | TEXT | `#AARRGGBB` |
| `textColor` | TEXT | `#AARRGGBB` — the ink actually painted on `surface` |
| `textColorMode` | TEXT | How the ink was picked: `auto`, `light`, `dark` or `custom` (the owner's own hex) |
| `updatedAt` | INTEGER | Milliseconds since the epoch, the moment of the query |

Colour format is always `#AARRGGBB`, upper-case hex, alpha first — the form the weather app
parses (`hexArgb()` in `ThemeSnapshot.kt`). Nothing personal is exported: no app names, no
wallpaper, no settings beyond the theme itself.

The row is read from the snapshot the provider's collector parks, so `query()` never blocks on
the preferences. Before the very first emission (a query that arrives in the same millisecond
the provider is created) the provider answers the default scheme: `preset = minis`, the
palette in the system polarity, `textColorMode = auto`.

## `v1/font` — one row, four columns

`getType()` answers `vnd.android.cursor.item/v1.font`.

| Column | Type | Meaning |
| --- | --- | --- |
| `font_id` | TEXT | `inter`, `jost`, `poppins`, `literata`, `atkinson`, `system` or `custom` |
| `font_name` | TEXT | Human name: the preset label, the imported file name, or `System` |
| `font_hash` | TEXT | Lower-case hex sha256 of the TTF bytes that are painted; an empty string for `system` |
| `updated_at` | INTEGER | Milliseconds since the epoch, the moment of the query |

The hash is what lets a reader cache the file: same hash, same font, no need to open the stream
again. An unknown id lands on Inter; a custom file that is gone, empty, too large or not a font
(no sfnt/OTF header) is reported as `system` with an empty hash, never as bytes a font engine
would reject.

Before the first emission the row is `system` / `System` / empty hash.

## `v1/font/file` — the TTF itself

`getType()` answers `font/ttf`. `openFile(uri, mode)`:

- only the mode `"r"` is accepted; every other mode throws `SecurityException` — the launcher
  never hands out a writable handle to its own font;
- a bundled preset is copied once into `cacheDir/font-export/` and that copy is opened
  read-only; an imported `.ttf`/`.otf` is opened where it lives;
- `system`, or a custom file that is gone, throws `FileNotFoundException`;
- `openFile` on any other path returns `null`.

`openFile` serves the font the collector last resolved, so it does not block on the preferences
either; the bytes come from a file that already exists (the cached copy) or from the owner's
imported file.

## Change notification

Readers subscribe with a `ContentObserver` on the URI they care about — on the root to hear
about everything, on `v1/theme` or `v1/font` for one row:

```kotlin
val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
    override fun onChange(selfChange: Boolean, uri: Uri?) {
        // read the row again: query(resolver, THEME_URI, null, null, null)
    }
}
resolver.registerContentObserver(ROOT_URI, true, observer)
```

`ThemeExportContract.notifyFontChanged(resolver)` notifies the root, `v1/font` and
`v1/font/file`. A theme change notifies the root and `v1/theme`, and it fires for a system
day/night switch as well: the polarity the launcher paints is part of the theme signature
(`PrefsRepository.themeSignature`), and the provider pushes the system night mask in from
`ComponentCallbacks.onConfigurationChanged` — no preference is written when the phone turns
night on, so the configuration change is the only signal there is.

## Exported without a permission — why

`android:exported="true"` and no `android:permission` on the provider. The data is the
launcher's own colours and its own font: nothing personal, nothing that can be written back,
and every other app of the suite is a separate package that has to be able to read it without
a runtime grant. The read-only surface (three GET-like paths, `"r"` only, `insert`/`update`/
`delete` throwing) is the protection; a signature permission would instead mean that a
third-party reader could never be added without a rebuild of both apps.

## Compatibility rules

1. **Only append.** A new column goes to the end of `COLUMNS` and of `row()`; the order and the
   meaning of the existing ones never change.
2. **Read by name.** A reader asks for the columns it knows (`projection` is ignored, the whole
   row is served) and ignores the ones it does not; a reader must not depend on the column
   count or on the position of a column.
3. **Missing column = old launcher.** A reader treats an absent column as the default value of
   its own contract (`dark = 0`, `textColorMode = auto`, `font_hash = ""`).
4. **`v2` only for a breaking change.** Removing or re-meaning a column, changing the format of
   a value (`#AARRGGBB` → anything else) or changing the authority is a new path (`v2/...`)
   served next to `v1`, never an edit of `v1`.
5. **No permission, no writes.** The provider stays read-only; a writable path is a new
   contract with its own authority and permission, never a mode on this one.

## Checking it locally

On a device with the launcher installed (adb over USB or wireless debugging):

```sh
# the theme row: eleven columns, one row
adb shell content query --uri content://io.github.agaruppa.minislauncher.theme/v1/theme

# the font row: four columns
adb shell content query --uri content://io.github.agaruppa.minislauncher.theme/v1/font

# a single column, read by name
adb shell content query --uri content://io.github.agaruppa.minislauncher.theme/v1/theme --projection preset:dark:textColor

# the provider is exported and read-only: this must fail with a write error
adb shell content insert --uri content://io.github.agaruppa.minislauncher.theme/v1/theme --bind preset:s:minis

# watch the notifications while the owner changes the scheme in Settings → Colors
adb shell content query --uri content://io.github.agaruppa.minislauncher.theme
adb logcat -s ContentService | grep minislauncher.theme

# the font bytes: pull the TTF and compare its sha256 with font_hash
adb exec-out content read --uri content://io.github.agaruppa.minislauncher.theme/v1/font/file > font.ttf
shasum -a 256 font.ttf
```

Unit tests that pin the contract: `app/src/test/java/.../theme/ThemeExportProviderTest.kt`
(theme row, read-only, day/night notification), `FontExportProviderTest.kt` (font row, hashes,
`openFile` modes), `ThemeSnapshotTest.kt` (column names and order).
