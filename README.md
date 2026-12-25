<div align="center">

# 👑 Prudhvi Ludo

**A vibrant, customizable Android Ludo game built 100% in Kotlin & Jetpack Compose — featuring 2–6 players, 5-token house rules, smart AI bots, synthesized SFX & music, festival themes, and animated rainbow borders.**

[![Latest Release](https://img.shields.io/github/v/release/rockstar-prudhviraj/PrudhviLudo?style=for-the-badge&color=FFD54F&labelColor=0A2463&logo=android)](https://github.com/rockstar-prudhviraj/PrudhviLudo/releases/latest)
[![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-00E676?style=for-the-badge&labelColor=0A2463&logo=android)](https://github.com/rockstar-prudhviraj/PrudhviLudo/releases/download/v1.3/PrudhviLudo-v1.3.apk)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-AA00FF?style=for-the-badge&labelColor=0A2463&logo=kotlin)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-2979FF?style=for-the-badge&labelColor=0A2463&logo=jetpackcompose)](https://developer.android.com/compose)
[![Stars](https://img.shields.io/github/stars/rockstar-prudhviraj/PrudhviLudo?style=for-the-badge&color=FF4081&labelColor=0A2463)](https://github.com/rockstar-prudhviraj/PrudhviLudo/stargazers)

<br/>

<a href="https://github.com/rockstar-prudhviraj/PrudhviLudo/releases/download/v1.3/PrudhviLudo-v1.3.apk">
  <img src="https://img.shields.io/badge/⬇%20DOWNLOAD%20APK-v1.3-FF1744?style=for-the-badge" alt="Download APK"/>
</a>

<br/><br/>

<img src="docs/preview.png" alt="Prudhvi Ludo Gameplay Preview" width="320" />

</div>

---

## ✨ Features

- **🎮 2 to 6 Players** — Red, Green, Yellow, Blue, Purple, and Orange seats, each with **5 tokens**
- **🤖 Smart AI Bots & Flexible Seats** — Switch any seat anytime between **Human** and **Bot** (or use **No Bots**, **1P vs Bots**, or **All Bots** presets)
- **🌈 Vibrant Royal Rainbow UI** — Animated rainbow borders around the app, board, active player card, and dice dock, with glossy 3D tokens, floating sparkles, and capture/victory burst effects
- **👑 Custom Names & Avatar Emblems** — Tap any player card to rename players (up to 14 characters), pick from 10 emoji emblems (`👑 🔥 ⚡ 🦁 🚀 🎯 🌟 💎 🐉 🎲`), and track live capture counts (`⚔`)
- **🎵 Zero-Asset Synthesized Audio** — Real-time `AudioTrack` sound effects (dice rattle, unlock, move, capture, home reached, bonus roll, forfeit, victory) + seamless looping background music with independent **Music** and **SFX** toggles (auto-pauses when backgrounded)
- **🎉 Seasonal & Festival Themes** — Auto-detects or lets you pick **Auto**, **Noel**, **New Year**, **Holi**, and **Diwali** palettes
- **▶ Start & ■ Stop Controls** — Start, pause/resume, or restart games cleanly right from the dice dock
- **📖 Interactive Startup Tutorial** — 5-step guided rules walkthrough shown on every app startup (and reopenable anytime via **? Tutorial**)
- **⚡ Lightweight & Offline** — No ads, no accounts, no internet required, no external audio assets — works on **Android 7.0+ (API 24+)**

---

## 📜 Custom House Rules

| Rule | How It Works |
| :--- | :--- |
| **Players & Tokens** | 2–6 players, **5 tokens** per player on a 52-square clockwise loop + 5-square home path |
| **Unlocking** | Roll a **5** or **6** to move a token out of the yard |
| **Bonus Rolls** | Rolling a **6** grants **+2 extra rolls**; capturing an opponent grants **+2 extra rolls**; reaching Home grants **0 extra rolls** |
| **Four 6s Rule** | Rolling **four 6s in a row** cancels the turn and passes to the next player |
| **Safe Squares & Captures** | **10 safe squares** (colored starts + stars) protect tokens; landing on an opponent elsewhere sends them back to the yard |
| **Exact Finish** | Must roll the exact number to enter center Home (progress `56`); first to finish all 5 tokens wins |

---

## 📲 Download & Install

1. Download **[PrudhviLudo-v1.3.apk](https://github.com/rockstar-prudhviraj/PrudhviLudo/releases/download/v1.3/PrudhviLudo-v1.3.apk)** from the [Releases page](https://github.com/rockstar-prudhviraj/PrudhviLudo/releases/tag/v1.3).
2. Open the APK on your Android phone (Android 7.0 / API 24 or higher).
3. Allow **"Install unknown apps"** if prompted, then tap **Install**.

*(Package ID: `com.prudhviraj.prudhviludo` — if you previously installed an older build, uninstall it after switching.)*

---

## 🛠 Tech Stack & Architecture

- **Language:** Kotlin 2.2
- **UI:** Jetpack Compose + Material 3 + custom `Canvas` board, 3D dice, particles & rainbow shaders
- **State:** `ViewModel` + `StateFlow` + Coroutines
- **Audio:** Pure PCM synthesis with Android `AudioTrack` (`LudoSoundManager` & `LudoMusicPlayer`)
- **Build:** Gradle (Kotlin DSL), `minSdk 24`, `compileSdk 37`, `applicationId "com.prudhviraj.prudhviludo"`

### Key Files
- `LudoKingScreen.kt` — Royal blue & animated rainbow UI, 15×15 board `Canvas`, rename/avatar dialog, burst FX
- `LudoViewModel.kt` — Turn loop, bonus-roll stacking, capture rules, smart bot scheduling, audio lifecycle
- `LudoModels.kt` — Rule constants, player names/avatars, capture tracking, `LudoUiState`
- `BoardGeometry.kt` — 52-cell track geometry, 10 safe squares, yard & finished token positioning
- `LudoBotAi.kt` — Heuristic AI scoring (unlock, finish, home path, capture, safe squares, escape threat)
- `SeasonalThemeEngine.kt` — Date-based season & festival theme resolver (API 24+ compatible)
- `LudoSoundManager.kt` & `LudoMusicPlayer.kt` — Synthesized SFX and seamless looping background music

---

## 🚀 Build from Source

```bash
git clone https://github.com/rockstar-prudhviraj/PrudhviLudo.git
cd PrudhviLudo
./gradlew :app:assembleDebug
```

For a signed Google Play release bundle (`.aab`), copy `keystore.properties.example` to `keystore.properties` (git-ignored), fill in your private upload keystore details, and run:

```bash
./gradlew :app:bundleRelease
```

Or open the folder directly in **Android Studio** and click **Run**.

---

## 🔒 Privacy Policy

**Prudhvi Ludo** is 100% offline with zero permissions and no data collection. Read the full [Privacy Policy](PRIVACY_POLICY.md).

---

## ⭐ Support & Feedback

Enjoyed **Prudhvi Ludo**? Drop a **⭐ Star** on the repo or open an **[Issue](https://github.com/rockstar-prudhviraj/PrudhviLudo/issues)** with ideas for new rules, themes, or sounds!

Made by [@rockstar-prudhviraj](https://github.com/rockstar-prudhviraj)
