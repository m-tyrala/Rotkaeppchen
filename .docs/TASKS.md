# Tasks

Package: `dev.mtyrala.rotkaeppchen`

## Project Setup
- [x] Init Android project (Kotlin DSL, min SDK 26, target SDK 35)
- [x] Add dependencies: android-youtube-player, play-services-auth, coroutines, coil, security-crypto
- [x] Configure `local.properties` + `BuildConfig` for YouTube API key
- [x] Set up `.gitignore`
- [x] Run `gradle wrapper` to generate `gradlew` / `gradlew.bat` binaries
- [x] Verify project builds (`assembleDebug` passing)

## Data Layer
- [x] `VideoEntry` model (videoId, title, thumbnailUrl)
- [x] `WhitelistRepository` — read/write `whitelist.json` in `filesDir`
- [x] `YouTubeMetadataService` — fetch title + thumbnail via Data API v3

## Share-to-Whitelist
- [x] `ShareReceiverActivity` — receive `ACTION_SEND` intent, parse YouTube URL
- [x] Video ID extraction (youtu.be / watch?v= / shorts/)
- [x] Wire up: fetch metadata → save → toast confirmation
- [x] Dialog theme so it overlays YouTube without a full screen switch
- [x] Playlist share support — scrapes `ytInitialData` from playlist page, adds all videos (up to ~100)

## Kid Screen
- [x] `MainActivity` — `RecyclerView` of whitelisted videos (thumbnail + title)
- [x] `VideoAdapter` with Coil thumbnail loading
- [x] Launch `PlayerActivity` on tap

## Player Screen
- [x] `PlayerActivity` — full-screen, landscape-locked
- [x] `YouTubePlayerView` with `DefaultPlayerUiController`
- [x] `IFramePlayerOptions`: controls=0, rel=0, ivLoadPolicy=3, ccLoadPolicy=0
- [x] Pause-overlay suppression (JS `setInterval` workaround)
- [x] Auto-advance to next whitelisted video on `ENDED`
- [x] Fullscreen immersive mode (no ActionBar, no status/nav bars)
- [x] Video carousel overlay (tap to show, auto-hide after 4s)
- [x] Suppress carousel during first 60 seconds of video
- [x] Randomize video order per session (process-level seed)

## Parent Config
- [x] `ParentConfigActivity` — app launcher entry point, whitelist editor (list + remove per item)
- [x] "Hand to child" button — launches `MainActivity` with `FLAG_NEW_TASK | FLAG_CLEAR_TASK`
- [x] Google Sign-In flow (`WebSignInActivity` — full-screen WebView → youtube.com/signin)
- [x] Premium cookie planting into `CookieManager` (on successful YouTube landing)
- [x] Export whitelist to JSON (share via Android share sheet)
- [x] Import whitelist from JSON file (merge, skip duplicates)

## Assets
- [ ] Design and add launcher icon (`mipmap/ic_launcher` + `ic_launcher_round`)

## Polish & Compliance
- [ ] Child-directed flag in Google API Console
- [ ] `tfua=1` embed param in player — **blocked**: `IFramePlayerOptions.Builder` has no custom-param API; requires either forking the library or injecting via the player WebView URL after load
- [ ] Manual smoke test: share video → appears in kid list → plays ad-free
