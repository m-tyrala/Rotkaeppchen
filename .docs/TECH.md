# TECH.md — Rotkaeppchen Technical Approach

## Build Setup

- **Language**: Kotlin (JVM target 17)
- **Min SDK**: 26 (Android 8.0) — covers ~95% of active devices; required for modern `CookieManager` behaviour
- **Target SDK**: 35 (Android 15)
- **Build system**: Gradle with Kotlin DSL (`build.gradle.kts`)
- **Single-module app** — no reason to split modules at MVP scale

### Key dependencies

```kotlin
// Player
implementation("com.pierfrancescosoffritti.androidyoutubeplayer:core:<latest>")

// Google Sign-In (for Premium cookie acquisition)
implementation("com.google.android.gms:play-services-auth:<latest>")

// YouTube Data API v3 (metadata: title + thumbnail)
implementation("com.google.apis:google-api-services-youtube:v3-rev222-1.25.0")
implementation("com.google.http-client:google-http-client-android:<latest>")

// Coroutines (API calls off main thread)
implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:<latest>")

// Coil (thumbnail image loading)
implementation("io.coil-kt:coil:<latest>")
```

---

## Screen Architecture

Three activities, no navigation library — simple `startActivity`. No fragments needed at MVP scale.

```
Tap app icon
    └── ParentConfigActivity   ← LAUNCHER, always the entry point
            ├── Whitelist editor (list of saved videos, remove per item)
            ├── Google Sign-In (Premium cookie planting)
            └── [Hand to child] ──► MainActivity (FLAG_NEW_TASK | FLAG_CLEAR_TASK)
                                        └── PlayerActivity
                                                └── (back) → MainActivity

ShareReceiverActivity          ← independent, triggered from YouTube share sheet
```

The back stack is fully cleared when handing to the child — there is no navigation path from `MainActivity` or `PlayerActivity` back to `ParentConfigActivity`. To return to config, the parent closes the app and reopens it via the launcher.

### Parent config (`ParentConfigActivity`)
- App launcher entry point (`android:exported="true"`, MAIN + LAUNCHER intent filter)
- Whitelist editor: scrollable list of saved `VideoEntry` items with a remove button each
- Google Sign-In button — on success, plants Premium session cookies into `CookieManager`
- "Hand to child" button launches `MainActivity` with cleared back stack

### Kid screen (`MainActivity`)
- `RecyclerView` of whitelisted videos: thumbnail + title
- Tapping a video launches `PlayerActivity` with the video ID
- `onBackPressed` overridden to do nothing (kid cannot exit to OS home by accident — optional, revisit)

### Player screen (`PlayerActivity`)
- Full-screen, landscape-locked
- `YouTubePlayerView` from `android-youtube-player`
- Custom native UI replaces YouTube web chrome
- On `VIDEO_ENDED`: immediately load next whitelisted video — no end-screen tap window
- Hides `ytp-pause-overlay-container` via the library's documented JS workaround

---

## Data Layer

### Whitelist storage

```kotlin
// Model
data class VideoEntry(val videoId: String, val title: String, val thumbnailUrl: String)

// Storage: JSON array in internal files dir
// Path: context.filesDir/whitelist.json
// Read/write via Gson or kotlinx.serialization
```

Whitelist is small (tens of entries at most) — no database needed.

### YouTube Data API v3 — metadata fetch

- Called once per video when a new entry is added to the whitelist
- Fetches `snippet.title` and `snippet.thumbnails.medium.url`
- API key stored in `local.properties` → injected into `BuildConfig` at compile time (never committed)
- Quota: 10,000 units/day; each `videos.list` call costs 1 unit — plenty for MVP usage

```kotlin
// Example call (runs in IO dispatcher)
suspend fun fetchVideoMetadata(videoId: String, apiKey: String): VideoEntry
```

---

## Auth & Premium Cookies

### Flow

1. Parent opens config → taps "Sign in with Google"
2. Google Sign-In SDK authenticates the parent's account
3. A hidden `WebView` navigates to `https://www.youtube.com` while authenticated — this plants Premium-session cookies in Android's `CookieManager`
4. The `YouTubePlayerView` WebView inherits these cookies automatically (same `CookieManager` instance)
5. YouTube's servers recognise the Premium subscription → no ads served

### Cookie persistence

- `CookieManager.getInstance().setAcceptCookie(true)`
- `CookieManager.getInstance().setAcceptThirdPartyCookies(webView, true)` — required for the YouTube player iframe
- Cookies survive app restarts; sign-in only needed once until session expires

### Risk: third-party cookie deprecation in Chromium WebView

If Android's WebView ships a Chromium build that blocks third-party cookies, the Premium auth flow may break. Mitigation: monitor `androidx.webkit` release notes; fall back to in-WebView Google sign-in if needed (see ADR).

---

## Player Configuration

### `playerVars` passed to IFrame API

```javascript
{
  autoplay: 1,
  controls: 0,       // hide YouTube native controls (custom UI takes over)
  rel: 0,            // limit end-screen suggestions to same channel
  modestbranding: 1,
  playsinline: 1,
  iv_load_policy: 3  // hide annotations
}
```

### Suppressing pause-screen suggestions

```javascript
// Injected via library's JS injection hook — runs every 500ms
setInterval(function() {
  var el = document.querySelector('.ytp-pause-overlay-container');
  if (el) el.style.display = 'none';
}, 500);
```

This is a best-effort, fragile workaround. The custom native UI is the primary defence — the web overlay is hidden behind native controls regardless.

### Auto-advance on `VIDEO_ENDED`

```kotlin
override fun onStateChange(youTubePlayer: YouTubePlayer, state: PlayerConstants.PlayerState) {
    if (state == PlayerConstants.PlayerState.ENDED) {
        val next = whitelist.nextAfter(currentVideoId)
        youTubePlayer.loadVideo(next.videoId, 0f)
    }
}
```

---

## Security & Compliance

| Concern | Approach |
|---|---|
| API key in source | `local.properties` → `BuildConfig`; `.gitignore` covers `local.properties` |
| PIN storage | `EncryptedSharedPreferences` (Jetpack Security) |
| Child-directed flag | Set in Google API Console project; `tfua=1` embed param for COPPA |
| No ad stripping | Ads removed via Premium auth only — no CSS/JS ad blocking |
| `INTERNET` permission | Required; no other dangerous permissions needed |

---

---

## Whitelist — Adding Videos via Android Share Sheet

Rotkaeppchen registers as a share target for `text/plain`. When the parent shares a video from the YouTube app, it appears in the Android share sheet and handles the URL directly — no copy-paste into a config screen needed.

### Intent filter (`AndroidManifest.xml`)

```xml
<activity
    android:name=".ShareReceiverActivity"
    android:exported="true"
    android:theme="@style/Theme.Rotkaeppchen.Dialog">
    <intent-filter>
        <action android:name="android.intent.action.SEND" />
        <category android:name="android.intent.category.DEFAULT" />
        <data android:mimeType="text/plain" />
    </intent-filter>
</activity>
```

`Theme.Rotkaeppchen.Dialog` makes it render as a floating dialog over YouTube — parent never fully leaves the YouTube app.

### URL parsing

YouTube shares URLs in three forms:

| Form | Example |
|---|---|
| Short | `https://youtu.be/VIDEO_ID` |
| Standard | `https://www.youtube.com/watch?v=VIDEO_ID` |
| Shorts | `https://www.youtube.com/shorts/VIDEO_ID` |

```kotlin
fun extractVideoId(url: String): String? {
    val patterns = listOf(
        Regex("""youtu\.be/([A-Za-z0-9_-]{11})"""),
        Regex("""[?&]v=([A-Za-z0-9_-]{11})"""),
        Regex("""shorts/([A-Za-z0-9_-]{11})""")
    )
    return patterns.firstNotNullOfOrNull { it.find(url)?.groupValues?.get(1) }
}
```

### Flow

1. `ShareReceiverActivity.onCreate` receives `ACTION_SEND` intent
2. Extract video ID from the shared URL
3. If ID is already in the whitelist → show "Already saved" and finish
4. Fetch metadata (title + thumbnail) via YouTube Data API v3 on IO dispatcher
5. Append `VideoEntry` to `whitelist.json`
6. Show confirmation snackbar/toast: **"Added: [title]"**
7. `finish()` — returns parent to YouTube

### `ShareReceiverActivity` sketch

```kotlin
class ShareReceiverActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(Intent.EXTRA_TEXT) ?: return finish()
        val videoId = extractVideoId(url) ?: return finishWithError("Not a YouTube video URL")

        lifecycleScope.launch {
            val repo = WhitelistRepository(this@ShareReceiverActivity)
            if (repo.contains(videoId)) return@launch finishWithToast("Already in whitelist")

            val entry = fetchVideoMetadata(videoId, BuildConfig.YOUTUBE_API_KEY)
                ?: return@launch finishWithError("Could not fetch video info")

            repo.add(entry)
            finishWithToast("Added: ${entry.title}")
        }
    }
}
```

---

## Out of Scope (MVP)

See `.docs/PRD.md` — parental PIN, time limits, multiple profiles, remote whitelist, iOS.
