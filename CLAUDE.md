# CLAUDE.md — Minis Launcher

Read [`AGENTS.md`](AGENTS.md) first: it is the engineering guide for this repository (identity,
toolchain, source layout, invariants, release checklist). This file only points at the other
sources of truth.

- [`README.md`](README.md) / [`README.ru.md`](README.ru.md) — what the launcher is and what it does.
- [`docs/THEME_CONTRACT.md`](docs/THEME_CONTRACT.md) — the read-only theme and font export contract
  (`content://io.github.agaruppa.minislauncher.theme`): URIs, columns, compatibility rules,
  `notifyChange`, `openFile`, local checks.
- [`CHANGELOG.md`](CHANGELOG.md) — what changed in every version.
- [`translate-guide.md`](translate-guide.md) — how to add a language.

Quick facts: package `io.github.agaruppa.minislauncher`, version 1.0.28 (versionCode 29),
Gradle 9.7.1 / AGP 9.3.2 / Kotlin 2.4.10, compileSdk 37, targetSdk 36, minSdk 26, **JDK 21**,
618 JVM unit tests (`./gradlew --no-daemon :app:testDebugUnitTest` — Robolectric needs macOS or
x86_64 Linux, it fails on linux-aarch64), release APK `./gradlew --no-daemon :app:assembleRelease`
signed from `key.properties`.
