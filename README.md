# Rotkaeppchen

A whitelist-only YouTube player for Android. Parents approve videos; kids watch only those — no ads, no suggestions, no browsing.

Built as a personal tool for my own child. Not designed for distribution or app stores.

## Why

YouTube Kids still surfaces content I haven't vetted. I needed an app where the *entire* video universe is a list I control, played ad-free through my YouTube Premium subscription.

## How It Works

The app has two modes separated by a hard boundary — once you hand the device to your child, there's no way back to the parent screen without reopening the app.

### Parent Mode (app launch)

The app always opens to the parent configuration screen.

- **Sign in** with your YouTube Premium Google account (WebView-based, plants session cookies for ad-free playback)
- **Manage the whitelist** — view saved videos, remove individual entries, or clear all
- **Export / Import** the whitelist as a JSON file (backup, transfer between devices)
- **"Hand to child"** — launches the kid screen and clears the back stack so the child can't navigate back

### Adding Videos

Share a video or playlist from the YouTube app to Rotkaeppchen via the Android share sheet:

1. Open a video (or playlist) in the YouTube app
2. Tap **Share** and select **Rotkaeppchen**
3. A dialog confirms the video was added (or that it's already in the whitelist)

Supports standard URLs (`youtube.com/watch?v=...`), short URLs (`youtu.be/...`), Shorts (`youtube.com/shorts/...`), and playlists (`&list=...`).

### Kid Mode

A simple list of approved videos (thumbnails + titles), shuffled each session. Tap to play.

- **Full-screen landscape player** with native playback controls (no YouTube web UI)
- **No ads** — YouTube Premium cookies are shared with the player WebView
- **No suggestions** — pause-screen overlays are hidden; end-screen suggestions are bypassed by auto-advancing to the next video
- **No escape** — back button is disabled; the child stays in the app
- **Video carousel** — tap the screen (after the first 60 seconds) to see a horizontal strip of other whitelisted videos and switch between them

## Tech Stack

| Component | Choice |
|---|---|
| Language | Kotlin |
| Player | [`android-youtube-player`](https://github.com/PierfrancescoSoffritti/android-youtube-player) IFrame API in WebView |
| Metadata | YouTube oEmbed (public, no API key needed) |
| Auth | WebView Google Sign-In + `CookieManager` |
| Storage | Local JSON file (`whitelist.json` in app-private storage) |

## Building

**Prerequisites**: JDK 17, Android SDK with API 36.

```bash
git clone https://github.com/<your-user>/Rotkaeppchen.git
cd Rotkaeppchen
./gradlew assembleDebug
```

The app needs no API keys or secrets to build and run. Metadata is fetched from YouTube's public oEmbed endpoint.

Install on a connected device:

```bash
./gradlew installDebug
```

## Limitations

- No parental PIN — security relies on the parent physically handing the device over
- No usage time limits
- No multiple child profiles
- Cookie-based Premium auth may break if Android WebView changes third-party cookie handling
- The DOM workaround hiding YouTube's pause suggestions is fragile (YouTube can change class names)

## License

Personal project. No license granted for redistribution or commercial use.
