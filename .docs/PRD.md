# PRD: KidTube — Whitelisted YouTube Player for Android

## Problem

I need a safe way for my kid to watch YouTube videos from a pre-approved list only — no ads (using my Premium account), no random suggestions, no ability to wander off into unvetted content.

## MVP scope

A single-purpose Android app with two screens: a parent config layer and a kid-facing player.

## Functional requirements

### 1. Video whitelist

- Parent provides a list of YouTube video URLs/IDs stored locally on the device.
- The kid-facing screen shows **only** these videos (thumbnail + title fetched via YouTube Data API v3).
- No search, no browse, no recommendations — the list is the entire universe.

### 2. Ad-free playback via Premium auth

- The app uses a WebView-based YouTube player (IFrame Player API via `android-youtube-player` library).
- Parent signs in with their Google/YouTube Premium account inside the WebView so YouTube recognises the Premium subscription.
- Cookies are shared into the WebView via Android `CookieManager` so the session persists.
- **The app never strips or blocks ads itself** — ad removal is handled entirely by YouTube's Premium recognition. This keeps the app TOS-compliant.

### 3. Suppressed suggestions / controlled UI

- The library's **custom native UI** replaces YouTube's web player chrome — kid interacts with native Android play/pause/seek controls, not YouTube's overlay.
- The web player's `ytp-pause-overlay-container` (pause-screen suggestions) is hidden via the library's documented DOM workaround (`setInterval` + `querySelector`).
- `rel=0` player parameter is set so any residual suggestions come from the same channel only.
- On video end (`onStateChange → ENDED`), the app immediately loads the next whitelisted video — no time for end-screen suggestions to be tapped.
- Videos are loaded as a playlist via the `playlist` playerVar where possible.

## Architecture

```
┌──────────────────────────────────────┐
│           Android App                │
│                                      │
│  ┌────────────┐   ┌───────────────┐  │
│  │ Parent     │   │ Kid screen    │  │
│  │ config     │   │               │  │
│  │            │   │  Video list   │  │
│  │ • Edit     │   │  (whitelist)  │  │
│  │   whitelist│   │       │       │  │
│  │ • Google   │   │       ▼       │  │
│  │   sign-in  │   │  WebView +    │  │
│  │            │   │  IFrame API   │  │
│  │            │   │  (custom UI)  │  │
│  └────────────┘   └───────────────┘  │
│                                      │
│  Local storage: whitelist JSON       │
│  CookieManager: Premium auth        │
└──────────────────────────────────────┘
         │                  │
         ▼                  ▼
   YT Data API v3     YT IFrame Player
   (metadata only)    (playback in WebView)
```

## Tech stack

| Component | Choice | Reason |
|---|---|---|
| Language | Kotlin | Modern Android default |
| Player | `android-youtube-player` (PierfrancescoSoffritti) | Wraps IFrame API in WebView, custom native UI, TOS-compliant, 5k+ apps use it |
| Metadata | YouTube Data API v3 | Fetch titles/thumbnails for whitelist; free 10k units/day quota is plenty |
| Auth | Google Sign-In SDK + `CookieManager` | Share Premium session cookies into the player WebView |
| Storage | Local JSON file or SharedPreferences | Whitelist is small, no backend needed |

## TOS constraints to respect

- **No ad stripping.** Ad-free comes from Premium auth only.
- **No player overlays.** The native UI replaces (not overlays) the web player — this is the library's standard mode, not a hack.
- **Independent value.** Parental whitelist control is functionality YouTube doesn't offer natively.
- **Child-directed compliance.** Self-designate as child-directed in Google API Console; comply with COPPA/GDPR; disable personalised ads via embed parameter.
- **No YouTube cloning.** App is clearly a parental tool, not a YouTube replacement. No search, no subscriptions, no comments.

## Known risks / limitations

| Risk | Impact | Mitigation |
|---|---|---|
| DOM workaround for hiding pause suggestions is fragile | YouTube can change class names anytime | Monitor updates; the native custom UI is the primary defence, DOM hide is a bonus layer |
| Cookie-based Premium auth may break with third-party cookie changes | Ads could start showing | Watch Chromium WebView updates; may need to switch to in-WebView Google sign-in flow |
| WebView Media Integrity API could flag the app | Playback could be blocked | Library is widely used (Tumblr, McDonald's, etc.) and follows the official IFrame approach — low risk |
| `rel=0` only limits suggestions to same channel, doesn't remove them | Some same-channel suggestions may leak through | Custom native UI hides the web overlay; auto-advance on ENDED handles the rest |

## Out of scope (MVP)

- Parental PIN / app lock
- Usage time limits
- Multiple child profiles
- Remote whitelist management
- iOS version
