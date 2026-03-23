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

## Kid Screen
- [x] `MainActivity` — `RecyclerView` of whitelisted videos (thumbnail + title)
- [x] `VideoAdapter` with Coil thumbnail loading
- [x] Launch `PlayerActivity` on tap

## Player Screen
- [x] `PlayerActivity` — full-screen, landscape-locked
- [x] `YouTubePlayerView` with `DefaultPlayerUiController`
- [x] `IFramePlayerOptions`: controls=0, rel=0, ivLoadPolicy=3, ccLoadPolicy=0
- [ ] Pause-overlay suppression (JS `setInterval` workaround)
- [x] Auto-advance to next whitelisted video on `ENDED`

## Parent Config
- [x] `ParentConfigActivity` — app launcher entry point, whitelist editor (list + remove per item)
- [x] "Hand to child" button — launches `MainActivity` with `FLAG_NEW_TASK | FLAG_CLEAR_TASK`
- [ ] Google Sign-In flow
- [ ] Premium cookie planting into `CookieManager`

## Assets
- [ ] Design and add launcher icon (`mipmap/ic_launcher` + `ic_launcher_round`)

## Polish & Compliance
- [ ] Child-directed flag in Google API Console
- [ ] `tfua=1` embed param in player
- [ ] Manual smoke test: share video → appears in kid list → plays ad-free
