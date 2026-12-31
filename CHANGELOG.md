# Changelog — NotiCap OG

All notable changes to **NotiCap OG** are recorded here.
The version numbers match `versionName` in [`app/build.gradle.kts`](./app/build.gradle.kts), and the
newest section is published verbatim in the **release notes** of every GitHub Release by
[`.github/workflows/release.yml`](./.github/workflows/release.yml).

---

## 0.9.1.0 — 2026-12-31

The first build shipped under the developer's own application ID, with the new smart-protection
profiles and the custom/community preset hub.

### Changed — new app identity (please read)

- **Package name is now `com.noticap_re.nipkilabs`** everywhere (was the AI Studio placeholder
  `com.aistudio.noticap.kzsujm`). The Kotlin namespace, the launcher activity, the notification
  listener, the Quick Settings tile, the home-screen widget receiver and the widget broadcast
  actions all moved with it.
- **Because the application ID changed, Android treats this as a new app.** Your existing rules,
  caps and Held inbox are read from the old package, so install this build **fresh** (uninstall the
  old `com.aistudio.noticap.*` copy first, or install side by side and reconfigure). From 0.9.1.0
  onward every update installs in place over the previous one.
- Version bumped from `0.9.0` to `0.9.1.0`; the in-app version card, the terms footer, the
  backup file header and the update-check `User-Agent` all report the new version.

### Added — smart protection profiles

- **Smart Protection Profiles**: six independent shields that run before your caps are applied —
  *Music, Media & Podcasts*, *Navigation, Timers & Live* (maps, rides, deliveries, downloads),
  *Ongoing & Foreground Shield* (system, Bluetooth and non-clearable alerts),
  *Calls, Alarms & Critical*, *OTP, Banking & Default SMS*, and *Smart Promo & Noise Auto-Cap*.
- **Sync shields across installed apps** in one tap, so you no longer hand-edit rules app by app.
  Profiles are saved per preset, so switching context does not lose your shields.
- **User Presets Hub** (Settings → Presets): build your own preset, tune per-category caps and
  shields, save it, re-apply it later, or delete it.
- **Preset import/export as JSON** — copy a preset to a file or paste JSON straight into the app.
- **GitHub Community Presets** tab: browse creator and community presets fetched from GitHub, or
  fall back to the bundled offline list when there is no network.
- **Two new notification categories** — *Media & Music* and *Maps & Live* — so media and live
  activity alerts can be classified separately from chat, video and shopping noise.

### Improved

- **Six design themes** (Tactile Synth default, plus Frosted Glass, Cozy Pixel, Neo-Editorial,
  Obsidian Amber and Classic OG) with System/Light/Dark/AMOLED modes and matching splash.
- **Matte 3D Tactile Synth ceramic bell icon** and theme-native Signal Flow charts.
- **Theme Studio** now lives in Settings → Theme Studio instead of being scattered.
- **Held tab gestures**: swipe ← opens the originating app, swipe → removes, hold + ↑ opens Custom
  Rules (hold longer for the Presets Hub), hold + ↓ removes.
- **Lag-free Held inbox**: windowed loading, single-pass grouping and batched counter flushes that
  are easier on the battery.
- **Calm Arcade** gains three attention games — Stroop Focus, Schulte Grid and Signal Echo — plus
  the seasonal bell hats and sound packs. All of it stays hidden and off by default.

### Build & release engineering

- **New release pipeline** ([`.github/workflows/release.yml`](./.github/workflows/release.yml)):
  unit tests → `:app:assembleRelease` → APK verification → publish to the **latest** GitHub Release
  with these notes. Every build is guaranteed to declare `com.noticap_re.nipkilabs`, because the
  workflow fails if the APK's manifest reports anything else.
- Release notes are generated from this changelog, so a release can never ship without a summary of
  what changed.
- Stable signing key is preserved, so `0.9.1.0 R1, R2, …` all install over each other. Set
  `ANDROID_KEYSTORE_BASE64` / `ANDROID_KEYSTORE_PASSWORD` to sign with your production keystore.
- Removed the last AI Studio leftovers: project name is `NotiCap OG`, unused Gemini capability
  metadata dropped, screenshot/icon assets renamed, and the `.env` template no longer mentions a
  retired AI feature.

### Fixed

- Widget broadcast actions, the notification listener and the Quick Settings tile keep working
  after the package move (they are registered under the new namespace).
- Google Services fallback strings still compile when no `google-services.json` is committed.

---

## 0.9.0 — 2026-12-30

Baseline public beta of the OG edition (AI Studio scaffolding, `com.aistudio.noticap.kzsujm`).

- App-by-app daily/hourly allowances with Held, Bundled and Dismissed behaviour.
- 1-tap starter presets (Work, Student, Minimal) that keep banking and 2FA apps unlimited.
- Private on-device Held inbox with full text, one-tap code copy, open-original and Undo Clear.
- Focus sessions and per-app Quiet Hours, 7-day local insights and smart cap suggestions.
- OEM battery keep-alive checklists, local JSON backup/restore, Material 3 themes.
