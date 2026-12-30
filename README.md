<div align="center">

<!-- Optional: Drag & drop your 512x512 app icon below in GitHub's web editor and replace ICON_URL -->
<!-- <img src="ICON_URL" alt="NotiCap Icon" width="96" /> -->

# NotiCap

**Put noisy apps on a daily notification allowance instead of muting them completely.**  
Extra alerts stay quietly in a private on-device inbox until *you* are ready to check them.

[![Latest Release](https://img.shields.io/github/v/release/tonyhoopsMAX/Noticap?include_prereleases&label=Release&color=2ea44f)](https://github.com/tonyhoopsMAX/Noticap/releases)
[![Downloads](https://img.shields.io/github/downloads/tonyhoopsMAX/Noticap/total?label=Downloads&color=1f6feb)](https://github.com/tonyhoopsMAX/Noticap/releases)
[![Android](https://img.shields.io/badge/Android-7.0%2B-3DDC84?logo=android&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap/releases)
[![Privacy](https://img.shields.io/badge/Privacy-100%25%20On--Device-6f42c1)](./PRIVACY.md)
[![Price](https://img.shields.io/badge/Cost-Free%20%C2%B7%20No%20Ads-009688)](./LICENSE)

<br />

[![Download APK](https://img.shields.io/badge/Download_APK-GitHub_Releases-2ea44f?style=for-the-badge&logo=android&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap/releases)
[![Send Feedback](https://img.shields.io/badge/Send_Feedback-2_Min_Form-1a73e8?style=for-the-badge&logo=googleforms&logoColor=white)](https://forms.gle/DvqyLst17m16hsPq7)
[![Report Bug](https://img.shields.io/badge/Report_Bug-GitHub_Issues-24292e?style=for-the-badge&logo=github&logoColor=white)](https://github.com/tonyhoopsMAX/Noticap/issues)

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
- **Local Backup & Calm UI:** Material 3 Light/Dark/AMOLED themes and manual JSON backup/restore to any local folder. *(Optional extras like Calm Arcade & Leaderboard are hidden and off by default).*

> [!IMPORTANT]
> **Smart Exceptions (Designed Not to Miss Urgent Alerts)**  
> Incoming calls, alarms, default SMS OTP verification codes, 2FA/authenticator apps, VIP contacts, and custom priority keywords are designed to automatically bypass caps and Focus sessions.  
> *Safety tip: Always keep critical banking, primary SMS, and urgent work apps set to **Unlimited**.*

---

## Download & Install

1. Go to [**GitHub Releases**](https://github.com/tonyhoopsMAX/Noticap/releases) and download the latest `.apk`.
2. Open the APK and allow **Install unknown apps** if prompted.
3. Open **NotiCap** and follow the 5-step setup to grant **Notification Access** (the single core permission).

> [!TIP]
> **Want automatic updates?** Add `https://github.com/tonyhoopsMAX/Noticap` inside [**Obtainium**](https://github.com/ImranR98/Obtainium) to get notified whenever a new release drops.

<details>
<summary><b>Why does Google Play Protect show an "Unverified app" prompt?</b></summary>
<br />
Any Android app distributed outside the Google Play Store triggers this generic prompt until it has thousands of installs. Tap <b>More details → Install anyway</b>. You can verify the APK's <code>SHA-256</code> checksum on the Releases page or audit the repository source code directly.
</details>

<details>
<summary><b>Known Limitations (v0.9.0 Early Beta)</b></summary>
<br />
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

NotiCap is a **free indie project** currently in Early Beta (`v0.9.0`). Your honest feedback directly shapes `v1.0`!

- **Quick Feedback (2 mins):** [**Fill out the Feedback Form**](YOUR_GOOGLE_FORM_LINK) *(Appears at the bottom too if you missed the top button)*
- **Technical Bug Reports:** [**Open a GitHub Issue**](https://github.com/tonyhoopsMAX/Noticap/issues)

When reporting a bug, please include your **phone model**, **Android version**, and **ROM** (e.g., *Redmi Note 13 · Android 15 · HyperOS 2*).

---

## License

Source code is publicly available to inspect and audit for security and privacy under the [**PolyForm Noncommercial License 1.0.0**](./LICENSE) *(free for personal use; commercial redistribution or re-uploading is prohibited)*.
