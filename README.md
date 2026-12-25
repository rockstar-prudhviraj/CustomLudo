<div align="center">

# 👑 Prudhvi Ludo

**A vibrant, 100% offline Android Ludo & board-game hub built in Kotlin & Jetpack Compose — featuring Computer (vs. AI), 2–6P Pass N Play, Snakes & Ladders, 8-slot offline Tournaments, customization (themes, dice, tokens, pets), Spin Wheel, Daily Quests, Season Pass, 15 languages, and hardened production reliability.**

[![Latest Release](https://img.shields.io/github/v/release/rockstar-prudhviraj/PrudhviLudo?style=for-the-badge&color=FFD54F&labelColor=0A2463&logo=android)](https://github.com/rockstar-prudhviraj/PrudhviLudo/releases/latest)
[![Platform](https://img.shields.io/badge/Android-7.0%2B%20(API%2024%2B)-00E676?style=for-the-badge&labelColor=0A2463&logo=android)](https://github.com/rockstar-prudhviraj/PrudhviLudo/releases/download/v2.0/PrudhviLudo-v2.0.apk)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2-AA00FF?style=for-the-badge&labelColor=0A2463&logo=kotlin)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-2979FF?style=for-the-badge&labelColor=0A2463&logo=jetpackcompose)](https://developer.android.com/compose)
[![Stars](https://img.shields.io/github/stars/rockstar-prudhviraj/PrudhviLudo?style=for-the-badge&color=FF4081&labelColor=0A2463)](https://github.com/rockstar-prudhviraj/PrudhviLudo/stargazers)

<br/>

<a href="https://github.com/rockstar-prudhviraj/PrudhviLudo/releases/download/v2.0/PrudhviLudo-v2.0.apk">
  <img src="https://img.shields.io/badge/⬇%20DOWNLOAD%20APK-v2.0-FF1744?style=for-the-badge" alt="Download APK"/>
</a>

<br/><br/>

<img src="docs/preview-v2.0.png" alt="Prudhvi Ludo v2.0 Home Hub Preview" width="320" />

</div>

---

## ✨ Features

- **🤖 Computer (vs. AI)** — Offline solo mode (2–4P) with **Classic** and **Rush** pacing, token color picker, and theme selector
- **👥 Pass N Play (2 to 6 Players)** — Local multiplayer with **Classic / Team Up / Quick** options, custom player names, and per-seat Human/Bot toggles
- **🐍 Snakes & Ladders** — Companion 10×10 board mode with **3 layouts** (Classic 100, Jungle Rapids, Royal Palace), 2–4P, AI or local play, and Start/Stop controls
- **🏆 Offline 8-Slot Tournaments** — Quarterfinal → Semifinal → Grand Final knockout bracket against bots (play live or simulate)
- **🎒 Inventory & Collection** — 7 Board Themes (Classic, Nature, Egypt, Disco, Candy, Pinball, Taj Mahal), 6 Dice Skins, 5 Token Designs, and 6 Companion Pets
- **🛍 Store & Events (Offline)** — Coins & Diamonds economy, daily free chest, Featured Bundles, Daily Lucky Spin Wheel, Daily Quests, and Monthly Season Pass
- **≡ In-Match Menu & Save/Resume** — Sound, Music, Vibration/haptics toggles, Save Game & Resume from Home, Restart, Exit confirmation, and Quick Rules (`i`)
- **🌐 Global Settings & 15 Languages** — Localized hub labels across English, Hindi, Telugu, Tamil, Bengali, Marathi, Gujarati, Kannada, Malayalam, Arabic, French, German, Spanish, Italian, and Indonesian
- **▶ Start & ■ Stop Controls** — Start, pause/resume, or restart games cleanly right from the dice dock
- **📖 Interactive Startup Tutorial** — 5-step guided rules walkthrough shown on every app startup (and reopenable anytime via **? Tutorial**)
- **🎵 Hardened Zero-Asset Audio** — Bounded SFX executor (`AudioTrack` state & min-buffer guarded) + seamless looping background music that auto-pauses when backgrounded
- **⚡ 100% Offline & Zero Permissions** — No ads, no accounts, no chat, no internet required — works on **Android 7.0+ (API 24+)**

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

1. Download **[PrudhviLudo-v2.0.apk](https://github.com/rockstar-prudhviraj/PrudhviLudo/releases/download/v2.0/PrudhviLudo-v2.0.apk)** from the [Releases page](https://github.com/rockstar-prudhviraj/PrudhviLudo/releases/tag/v2.0).
2. Open the APK on your Android phone (Android 7.0 / API 24 or higher).
3. Allow **"Install unknown apps"** if prompted, then tap **Install**.

*(Package ID: `com.prudhviraj.prudhviludo`, Version `2.0` / build `3`.)*

---

## 🛠 Tech Stack & Architecture

- **Language:** Kotlin 2.2
- **UI:** Jetpack Compose + Material 3 + custom `Canvas` board, 3D dice, particles & rainbow shaders
- **State:** `ViewModel` + `StateFlow` + Coroutines
- **Audio:** Pure PCM synthesis with Android `AudioTrack` (`LudoSoundManager` & `LudoMusicPlayer`)
- **Build:** Gradle (Kotlin DSL), `minSdk 24`, `compileSdk 37`, `applicationId "com.prudhviraj.prudhviludo"`

### Key Files
- `HomeHubScreens.kt` — Top economy bar, Home 2×2 mode grid, bottom nav, and mode setup dialogs
- `InventoryAndStoreScreens.kt` — Collection tabs (themes/dice/tokens/pets), Store, Spin Wheel, Quests, and Season Pass
- `CompanionModeScreens.kt` — Snakes & Ladders 10×10 board and 8-slot offline Tournament bracket
- `SettingsAndRulesDialogs.kt` — Global Settings, 15-language picker, In-Match Menu, Exit confirmation, Quick Rules
- `AppModels.kt` & `AppPersistence.kt` — Hub models, localized labels, validated local `SharedPreferences` + JSON storage
- `LudoKingScreen.kt` — Royal blue & animated rainbow UI, 15×15 board `Canvas`, rename/avatar dialog, burst FX
- `LudoViewModel.kt` — Turn loop, bonus-roll stacking, capture rules, smart bot scheduling, economy & audio lifecycle
- `LudoModels.kt` — Rule constants, player names/avatars, capture tracking, `LudoUiState`
- `BoardGeometry.kt` — 52-cell track geometry, 10 safe squares, yard & finished token positioning
- `LudoBotAi.kt` — Heuristic AI scoring (unlock, finish, home path, capture, safe squares, escape threat)
- `SeasonalThemeEngine.kt` — Date-based season & festival theme resolver (API 24+ compatible)
- `LudoSoundManager.kt` & `LudoMusicPlayer.kt` — Bounded, crash-safe synthesized SFX and looping background music
- `LudoRulesTest.kt` — Unit tests covering rules, board geometry, AI, Snakes layouts, bracket, languages, skins & themes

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

## 🗺 Upcoming Updates (Roadmap)

- **Snakes & Ladders Visual Upgrade** ([#2](https://github.com/rockstar-prudhviraj/PrudhviLudo/issues/2)): Add crisp square numbers (`1–100`) to every cell on the 10×10 board and give the snakes, ladders, and layout themes a unique signature design.

---

## 🔒 Privacy Policy

**Prudhvi Ludo** is 100% offline with zero permissions and no data collection. Read the full [Privacy Policy](PRIVACY_POLICY.md).

---

## ⭐ Support & Feedback

Enjoyed **Prudhvi Ludo**? Drop a **⭐ Star** on the repo or open an **[Issue](https://github.com/rockstar-prudhviraj/PrudhviLudo/issues)** with ideas for new rules, themes, or sounds!

Made by [@rockstar-prudhviraj](https://github.com/rockstar-prudhviraj)
