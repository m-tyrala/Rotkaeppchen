# Rotkaeppchen — KidTube Android App

## Project Overview

A single-purpose Android app that lets a child watch only parent-approved YouTube videos — no ads (via Premium auth), no browse, no suggestions. Codename: Rotkaeppchen (Little Red Riding Hood).

See `.docs/PRD.md` for full requirements.

## Tech Stack

| Component | Choice |
|---|---|
| Language | Kotlin |
| Player | `android-youtube-player` (PierfrancescoSoffritti) |
| Metadata | YouTube Data API v3 |
| Auth | Google Sign-In SDK + `CookieManager` |
| Storage | Local JSON / SharedPreferences |

## Project Structure (planned)

```
Rotkaeppchen/
├── PRD.md                   # Business & functional requirements (root, not .docs/)
├── CLAUDE.md                # This file
├── .docs/                   # Docs-as-Code (TECH.md, ADR.md, etc.)
├── app/
│   └── src/main/
│       ├── kotlin/          # Kotlin source
│       └── res/             # Android resources
├── build.gradle.kts
└── settings.gradle.kts
```

## Key Architectural Decisions

- **WebView-based player** via IFrame Player API — no direct YouTube APK dependency
- **Custom native UI** replaces YouTube web chrome — kid never touches YouTube overlays
- **Ad-free via Premium cookies** — app never strips ads itself (TOS-compliant)
- **Whitelist-only** — no search, no subscriptions, no recommendations
- On video `ENDED`, immediately load next whitelisted video to prevent end-screen tap

## TOS Constraints

- Never strip or block ads programmatically — Premium auth handles this
- Self-designate as child-directed in Google API Console (COPPA/GDPR)
- No YouTube cloning: no search, no browse, no comments

## Docs-as-Code

Standard `.docs/` structure:

```
.docs/
├── contracts/
├── temp/
├── PRD.md
├── TECH.md
├── ADR.md
└── troubleshooting.md
```

## Secrets

Use Bitwarden CLI. Never store API keys or OAuth credentials in code, memory, or Obsidian notes.
- YouTube Data API v3 key: retrieve via `bw get password "youtube-data-api-key"` (or equivalent item name)
- Google OAuth client ID: retrieve via `bw` as needed
