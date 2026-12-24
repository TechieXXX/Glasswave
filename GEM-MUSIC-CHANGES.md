# GEM Music

GEM Music is a modified version of Glasswave by nonny dev, licensed GPL-3.0 with additional terms in NOTICE.md. The legally required original credit is kept small in Settings/About and the profile sheet; AUTHORS.md, NOTICE.md and source headers are unchanged.

Author of this modified build: GEM. WhatsApp +2348068648958. Email gemanimation26@gmail.com.

Changes in 1.0.0-gem: GEM logo as launcher icon, splash and in-app branding; Glasswave branding removed from the interface; in-app updates, the remote service switch and usage reporting disabled (no prompts, no periodic checks); glassier modern Home with GEM Quick Play (Shuffle Recent, Offline Mix, Liked Shuffle, Battery Saver, Chat GEM); GEM Battery Saver on by default, smaller artwork caches, calmer background motion and a lightweight splash for speed and battery life.

## GEM updater (1.0.2-gem)
- In-app updates from GEM's own GitHub releases only: `TechieXXX/Glasswave`.
- Quiet check at most every 12 hours on open, plus "Check for updates" in
  Settings > General. No background service, no polling, no auto-download.
- When a newer release exists, every phone shows the GEM update banner.
  Tapping Update downloads the APK with progress (resumable), then Android's
  installer asks the user to confirm. Songs/settings are kept.
- To publish for everybody: bump `versionCode`/`versionName` in
  `app/build.gradle.kts`, commit, then push a tag like `v1.0.3`.
  `.github/workflows/gem-release.yml` builds and attaches
  `GEM-Music-1.0.3.apk` to the release. Release notes lines starting with
  "- " show in the banner and the What's new card.
- The APK must keep the same signing key as installed builds or Android will
  refuse the update; the release workflow uses the same signing setup as the
  current builds.
