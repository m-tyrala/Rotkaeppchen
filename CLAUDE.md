# Rotkaeppchen — KidTube Android App

## Project Overview

A single-purpose Android app that lets a child watch only parent-approved YouTube videos — no ads (via Premium auth), no browse, no suggestions. Codename: Rotkaeppchen (Little Red Riding Hood).

See `.docs/PRD.md` for full requirements.

## Tech Stack

| Component | Choice |
|---|---|
| Language | Kotlin |
| Player | `android-youtube-player` 13.0.0 + `custom-ui` 13.0.0 |
| Metadata | YouTube Data API v3 |
| Auth | Google Sign-In SDK + `CookieManager` |
| Storage | Local JSON in `filesDir` |

## Build Environment

| Tool | Version / Path |
|---|---|
| AGP | 8.9.1 |
| Gradle | 8.11.1 |
| Kotlin | 2.0.21 |
| compileSdk / targetSdk | 36 |
| minSdk | 26 (Android 8.0) |
| JDK | 17 — `C:\Program Files\Eclipse Adoptium\jdk-17.0.18.8-hotspot` |
| Android SDK | `C:\Users\tyral\AppData\Local\Android\Sdk` |

`org.gradle.java.home` is set explicitly in `gradle.properties` — see `.docs/troubleshooting.md`.

## Project Structure

```
Rotkaeppchen/
├── CLAUDE.md
├── .gitignore
├── .docs/
│   ├── PRD.md
│   ├── TECH.md
│   ├── TASKS.md
│   ├── troubleshooting.md
│   ├── contracts/
│   └── temp/
├── gradle/
│   ├── libs.versions.toml
│   └── wrapper/
│       └── gradle-wrapper.properties
├── gradle.properties
├── gradlew / gradlew.bat
├── settings.gradle.kts
├── build.gradle.kts
└── app/
    ├── build.gradle.kts
    ├── proguard-rules.pro
    └── src/main/
        ├── AndroidManifest.xml
        ├── kotlin/dev/mtyrala/rotkaeppchen/
        │   ├── ParentConfigActivity.kt   ← launcher / whitelist editor
        │   ├── MainActivity.kt           ← kid screen
        │   ├── PlayerActivity.kt         ← full-screen player
        │   ├── ShareReceiverActivity.kt  ← YouTube share sheet handler
        │   ├── VideoAdapter.kt
        │   ├── WhitelistAdapter.kt
        │   └── data/
        │       ├── VideoEntry.kt
        │       ├── WhitelistRepository.kt
        │       └── YouTubeMetadataService.kt
        └── res/
            ├── layout/
            └── values/
```

## Key Architectural Decisions

- **`ParentConfigActivity` is the launcher** — always the entry point; "Hand to child" launches `MainActivity` with `FLAG_NEW_TASK | FLAG_CLEAR_TASK`, no path back
- **WebView-based player** via IFrame Player API — no direct YouTube APK dependency
- **Custom native UI** (`DefaultPlayerUiController`) replaces YouTube web chrome
- **Ad-free via Premium cookies** — app never strips ads itself (TOS-compliant)
- **Whitelist-only** — no search, no subscriptions, no recommendations
- **Share-to-whitelist** — parent shares YouTube URL from YouTube app → `ShareReceiverActivity` extracts video ID, fetches metadata, saves to whitelist
- On video `ENDED`, immediately load next whitelisted video to prevent end-screen tap

## TOS Constraints

- Never strip or block ads programmatically — Premium auth handles this
- Self-designate as child-directed in Google API Console (COPPA/GDPR)
- No YouTube cloning: no search, no browse, no comments

## Docs-as-Code

```
.docs/
├── contracts/
├── temp/
├── PRD.md
├── TECH.md
├── TASKS.md
├── ADR.md             ← not yet created
└── troubleshooting.md
```

## Secrets

Use Bitwarden CLI. Never store API keys or OAuth credentials in code, memory, or Obsidian notes.
- YouTube Data API v3 key: `local.properties` → `BuildConfig.YOUTUBE_API_KEY`
- Google OAuth client ID: retrieve via `bw` as needed
