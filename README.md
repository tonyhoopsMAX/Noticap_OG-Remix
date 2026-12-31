<div align="center">

<!-- Optional: Drag & drop your 512x512 app icon below in GitHub's web editor and replace ICON_URL -->
<!-- <img src="ICON_URL" alt="NotiCap Icon" width="96" /> -->

# NotiCap OG

**The privacy-first classic edition of NotiCap.** Put noisy apps on a daily notification allowance instead of muting them completely.  
Extra alerts stay quietly in a private on-device inbox until *you* are ready to check them.

[![Latest Release](https://img.shields.io/github/v/release/tonyhoopsMAX/Noticap_OG-Remix?include_prereleases&label=Release&color=2ea44f)](https://github.com/tonyhoopsMAX/Noticap_OG-Remix/releases)
[![Downloads](https://img.shields.io/github/downloads/tonyhoopsMAX/Noticap_OG-Remix/total?label=Downloads&color=1f6feb)](https://github.com/tonyhoopsMAX/Noticap_OG-Remix/releases)
[![Build APK](https://github.com/tonyhoopsMAX/Noticap_OG-Remix/actions/workflows/build-apk.yml/badge.svg)](https://github.com/tonyhoopsMAX/Noticap_OG-Remix/actions/workflows/build-apk.yml)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap_OG-Remix/releases)
[![Privacy](https://img.shields.io/badge/Privacy-100%25%20On--Device-6f42c1)](./PRIVACY.md)
[![Price](https://img.shields.io/badge/Cost-Free%20%C2%B7%20No%20Ads-009688)](./app/LICENSE)

<br />

[![Download APK](https://img.shields.io/badge/Download_APK-GitHub_Releases-2ea44f?style=for-the-badge&logo=android&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap_OG-Remix/releases)
[![Send Feedback](https://img.shields.io/badge/Send_Feedback-2_Min_Form-1a73e8?style=for-the-badge&logo=googleforms&logoColor=white)](https://forms.gle/DvqyLst17m16hsPq7)
[![Report Bug](https://img.shields.io/badge/Report_Bug-GitHub_Issues-24292e?style=for-the-badge&logo=github&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap_OG-Remix/issues)

</div>

---

## Why NotiCap?

Most phones force an all-or-nothing choice with noisy apps. NotiCap gives you the middle ground:

| Approach | What Happens | The Problem |
| :--- | :--- | :--- |
| **Leave notifications on** | Every promo and ping buzzes immediately | Constant distraction & burnout |
| **Mute the app** | Total silence | You forget to check and miss useful updates |
| **NotiCap Allowance** | Allow e.g. **3 alerts/day**; hold the rest locally | **Calm phone, zero missed messages** |

<!--
SCREENSHOTS (Optional but recommended):
Uncomment this table and drag-and-drop 4 screenshots in GitHub's web editor!

| Home & Caps | Held Inbox | 1-Tap Presets | Focus & Insights |
| :---: | :---: | :---: | :---: |
| <img src="SCREEN_1" width="200"/> | <img src="SCREEN_2" width="200"/> | <img src="SCREEN_3" width="200"/> | <img src="SCREEN_4" width="200"/> |
-->

---

## Key Features

- **App-by-App Allowances:** Set daily or hourly caps (e.g., *3/day*, *2/hour*, or *Unlimited*). Extra alerts can be **Held**, **Bundled**, or **Dismissed**, with bulk-editing support.
- **1-Tap Starter Presets:** Apply **Work**, **Student**, or **Minimal** rules instantly while keeping banking and 2FA apps Unlimited.
- **Private Held Inbox:** Read full captured text, copy codes with one tap, open the original notification directly, or hit **Undo Clear**.
- **Focus & Quiet Hours:** Start 15-, 30-, or 60-minute Focus sessions in one tap, or schedule per-app Quiet Hours.
- **Local Insights:** See 7-day interruptions avoided, time saved, and smart cap suggestions based on what you open vs. ignore.
- **OEM Battery Checklists:** Built-in keep-alive guides for **Xiaomi/HyperOS**, **Samsung One UI**, **OnePlus/OPPO**, **Vivo/Honor**, and stock Android.
- **Local Backup & Calm UI:** Material 3 Light/Dark/AMOLED themes and manual JSON backup/restore to any local folder. *(Optional extras like Calm Arcade & Leaderboard are hidden and off by default.)*

> [!IMPORTANT]
> **Smart Exceptions (Designed Not to Miss Urgent Alerts)**  
> Incoming calls, alarms, default SMS OTP verification codes, 2FA/authenticator apps, VIP contacts, and custom priority keywords are designed to automatically bypass caps and Focus sessions.  
> *Safety tip: Always keep critical banking, primary SMS, and urgent work apps set to **Unlimited**.*

---

## Download & Install

1. Go to [**GitHub Releases**](https://github.com/tonyhoopsMAX/Noticap_OG-Remix/releases) and download the latest `.apk` from the **Latest** release (see [How builds are shipped](#how-builds-are-shipped-cicd) below).
2. Open the APK and allow **Install unknown apps** if prompted.
3. Open **NotiCap** and follow the 5-step setup to grant **Notification Access** (the single core permission).

> [!TIP]
> **Want automatic updates?** Add `https://github.com/tonyhoopsMAX/Noticap_OG-Remix` inside [**Obtainium**](https://github.com/ImranR98/Obtainium) to get notified whenever a new release drops.

---

## How builds are shipped (CI/CD)

The app ships through two [GitHub Actions](https://github.com/tonyhoopsMAX/Noticap_OG-Remix/actions) workflows:

**1. [`build-apk.yml`](.github/workflows/build-apk.yml) — verification builds**

- **Debug APK on every push/PR** — unit tests run first (report-only, they never block the APK), then `:app:assembleDebug` produces a signed debug APK attached as a run artifact, so a branch can be inspected before it ships.

**2. [`release.yml`](.github/workflows/release.yml) — shipping releases**

- Runs on a `v*` tag push (e.g. `v0.9.1.0`) or manually via *Actions → Release NotiCap OG → Run workflow*.
- Builds `:app:assembleRelease`, then **verifies the APK**: the run fails unless the APK declares the application ID `com.noticap_re.nipkilabs` and the `versionName` from `app/build.gradle.kts`.
- **Publishes to GitHub Releases and marks it the Latest release**, attaching `NotiCap-OG-v<version>.apk`.
- **Release notes are generated from [`CHANGELOG.md`](./CHANGELOG.md)** plus the live build facts (version code, APK size, SHA-256, commit), so every release tells you what the new app and its updates contain.
- The tag **must match** `versionName` — the workflow refuses to publish a mismatched build.

**Signing**

- **Stable signing key** — builds sign with a committed, stable (public-by-design) debug key, so every new APK updates the previous one in place instead of failing with "App not installed".
- **Production signing** — set the `ANDROID_KEYSTORE_BASE64` and `ANDROID_KEYSTORE_PASSWORD` repository secrets to switch release builds to your production keystore automatically. Until then, release builds fall back to the stable beta key.

**App identity**

- Application ID: **`com.noticap_re.nipkilabs`** (declared in [`app/build.gradle.kts`](./app/build.gradle.kts), so it lands in the merged `AndroidManifest.xml` of every APK).
- Version: **`0.9.1.0`** — see [`CHANGELOG.md`](./CHANGELOG.md) for what's inside.

---

## Other editions of NotiCap

This repo is the **OG (classic)** edition — privacy-first, 100% on-device, no account. The same foundation ships in two more editions:

| Edition | What it is | Where |
| :--- | :--- | :--- |
| 🛡️ **NotiCap OG** *(this repo)* | Privacy-first classic: allowances, held inbox, focus, insights — all on-device | [github.com/tonyhoopsMAX/Noticap_OG-Remix](https://github.com/tonyhoopsMAX/Noticap_OG-Remix) |
| 🧪 **NotiCap Next** | The experimental line — AI writing help and power features built on the same foundation | [github.com/tonyhoopsMAX/Noticap_Next](https://github.com/tonyhoopsMAX/Noticap_Next) |
| 🪶 **NotiCap Lite** | The lightweight edition for simpler, calmer setups | [github.com/tonyhoopsMAX/Noticap_Lite](https://github.com/tonyhoopsMAX/Noticap_Lite) |

### More from this developer

- 📱 **[NipKit Launcher](https://github.com/tonyhoopsMAX/NipKit_Launcher)** — "One Engine, Many Skins." A fast, ad-free, paywall-free Android home-screen launcher built with Kotlin, Jetpack Compose, and Material 3 (10 built-in skins + free Theme Studio, zero permissions).
- 📝 **[SignSafe](https://github.com/tonyhoopsMAX/SignSafe)** — Your Freelancer Assistant (work in progress).

---

<details>
<summary><b>Why does Google Play Protect show an "Unverified app" prompt?</b></summary>
<br />
Any Android app distributed outside the Google Play Store triggers this generic prompt until it has thousands of installs. Tap <b>More details → Install anyway</b>. You can verify the APK's <code>SHA-256</code> checksum on the Releases page or audit the repository source code directly.
</details>

<details>
<summary><b>Known Limitations (v0.9.1.0 Early Beta)</b></summary>
<ul>
<li><b>Brief OS chime on Android 15+:</b> On certain devices, Android may play a split-second notification sound before NotiCap intercepts and holds the alert.</li>
<li><b>Aggressive OEM battery savers:</b> Brands like Xiaomi and Samsung may stop background listeners unless you complete the in-app battery keep-alive checklist.</li>
</ul>
</details>

---

## Privacy Guarantee

- **100% On-Device Filtering:** Notification text, rules, and Held Inbox history are stored locally on your phone and **never** leave your device.
- **Zero Tracking:** No ads, no analytics SDKs, no crash-reporting telemetry, and no cloud account required.
- **Optional Extras Stay Off:** The only network feature is the optional Leaderboard (hidden and **off by default**), which uses Google Sign-In and Firebase only if you explicitly enable it.

Read the full details in [**PRIVACY.md**](./PRIVACY.md).

---

## Feedback & Bug Reports

**NotiCap OG** is a **free indie project** currently in Early Beta (`v0.9.1.0`). Your honest feedback directly shapes `v1.0`!

- **Quick Feedback (2 mins):** [**Fill the Feedback Form**](https://forms.gle/DvqyLst17m16hsPq7)
- **Technical Bug Reports:** [**Open a GitHub Issue**](https://github.com/tonyhoopsMAX/Noticap_OG-Remix/issues)

When reporting a bug, please include **your phone model**, **Android version**, and **ROM** (e.g. *Redmi Note 13 · Android 15 · HyperOS 2*).

---

## License

Source code is publicly available to inspect and audit for security and privacy under the [**PolyForm Noncommercial License 1.0.0**](./app/LICENSE) *(free for personal use; commercial redistribution or re-uploading is prohibited)*.
