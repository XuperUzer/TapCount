<a name="top"></a>

<div align="center">

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="./assets/App_Banner/Banner_Night.png">
  <source media="(prefers-color-scheme: light)" srcset="./assets/App_Banner/Banner_Light.png">
  <img alt="TapCount Banner" src="./assets/App_Banner/Banner_Light.png" width="100%">
</picture>

<br/><br/>

[![Android](https://img.shields.io/badge/Android-8.0%2B-4A5016?style=for-the-badge&logo=android&logoColor=E5E9C5&labelColor=232708)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-4A5016?style=for-the-badge&logo=kotlin&logoColor=E5E9C5&labelColor=232708)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-5F6822?style=for-the-badge&logo=jetpackcompose&logoColor=E5E9C5&labelColor=232708)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Material%203-Expressive-5F6822?style=for-the-badge&logo=materialdesign&logoColor=E5E9C5&labelColor=232708)](https://m3.material.io/)

<br/>

[![License](https://img.shields.io/badge/License-Apache%202.0-383F12?style=for-the-badge&labelColor=232708)](./LICENSE)
[![Release](https://img.shields.io/github/v/release/XuperUzer/TapCount?style=for-the-badge&color=6D7830&labelColor=232708&label=Release)](https://github.com/XuperUzer/TapCount/releases/latest)
[![PRs Welcome](https://img.shields.io/badge/PRs-Welcome-383F12?style=for-the-badge&labelColor=232708)](#-contributing)
[![Made in India](https://img.shields.io/badge/Made%20with-%E2%9D%A4%EF%B8%8F%20in%20India-4A5016?style=for-the-badge&labelColor=232708)](#top)

<br/>

[![Features](https://img.shields.io/badge/Features-2A300C?style=flat-square)](#-features)
[![Screenshots](https://img.shields.io/badge/Screenshots-2A300C?style=flat-square)](#-screenshots)
[![Design](https://img.shields.io/badge/Design-2A300C?style=flat-square)](#-design-system)
[![Architecture](https://img.shields.io/badge/Under%20the%20hood-2A300C?style=flat-square)](#-under-the-hood)
[![Get Started](https://img.shields.io/badge/Get%20started-4A5016?style=flat-square)](#-getting-started)
[![Roadmap](https://img.shields.io/badge/Roadmap-2A300C?style=flat-square)](#-roadmap)

</div>

<br/>

> [!TIP]
> **One giant morphing shape. One crisp number. Zero clutter.**
> Opens straight into the counter — offline, no ads, no accounts, no analytics.

Hey! 👋 I'm Niraj Sharma the developer behind **Tap Count**, and this repo is my little obsession.

I count a lot of things — reps at the gym, malas during japa, stock while packing orders, pages while studying. Every counter app I tried wanted an account, a subscription, a cloud sync, or a five-step onboarding. I just wanted to **tap a screen and see a number get bigger**.

So I built the counter I actually wanted to use: entirely in Kotlin with Jetpack Compose, tuned by hand down to the morphing shapes, custom palettes, and voice counting. Feel free to poke around, steal ideas, or send a PR. ⭐

<div align="right"><sub><a href="#top">↑ Back to top</a></sub></div>

---

## ✨ Why Tap Count?

<table>
  <tr>
    <td width="50%" valign="top">
      <b>🧘 Zero friction</b><br/>
      <sub>Opens straight into the counter. No login, no onboarding, no ads.</sub>
    </td>
    <td width="50%" valign="top">
      <b>🔒 Private by design</b><br/>
      <sub>Everything stays on-device in local <code>Preferences DataStore</code>. No network permission needed.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <b>⚡ Built for speed</b><br/>
      <sub>100% Jetpack Compose, unidirectional data flow, and animations that never block a tap.</sub>
    </td>
    <td width="50%" valign="top">
      <b>🎨 Material You, perfected</b><br/>
      <sub>Dynamic wallpaper colour, hand-tuned palettes, and an AMOLED pure-black mode.</sub>
    </td>
  </tr>
  <tr>
    <td width="50%" valign="top">
      <b>📐 Never breaks</b><br/>
      <sub>Math-driven layout that holds up in split-screen, pop-up windows and tiny displays.</sub>
    </td>
    <td width="50%" valign="top">
      <b>🗣️ Speaks your language</b><br/>
      <sub>Native TTS voice counting in English, हिन्दी, Español, Français and Deutsch.</sub>
    </td>
  </tr>
</table>

<div align="right"><sub><a href="#top">↑ Back to top</a></sub></div>

---

## 📸 Screenshots

<table align="center">
  <tr>
    <td align="center" width="50%">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="./assets/App_Showcase/Main_home_Night.png">
        <source media="(prefers-color-scheme: light)" srcset="./assets/App_Showcase/Main_home.png">
        <img alt="Counter Home Screen" src="./assets/App_Showcase/Main_home.png" width="300">
      </picture>
      <br/>
    </td>
    <td align="center" width="50%">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="./assets/App_Showcase/Home_loopmode_Night.png">
        <source media="(prefers-color-scheme: light)" srcset="./assets/App_Showcase/Home_loopmode.png">
        <img alt="Loop Mode Screen" src="./assets/App_Showcase/Home_loopmode.png" width="300">
      </picture>
      <br/>
    </td>
  </tr>
  <tr>
    <td align="center" width="50%">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="./assets/App_Showcase/Home_multitap_Night.png">
        <source media="(prefers-color-scheme: light)" srcset="./assets/App_Showcase/Home_multitap.png">
        <img alt="Multi-Tap Mode Screen" src="./assets/App_Showcase/Home_multitap.png" width="300">
      </picture>
      <br/>
    </td>
    <td align="center" width="50%">
      <picture>
        <source media="(prefers-color-scheme: dark)" srcset="./assets/App_Showcase/Main_settings_Night.png">
        <source media="(prefers-color-scheme: light)" srcset="./assets/App_Showcase/Main_settings.png">
        <img alt="Settings Screen" src="./assets/App_Showcase/Main_settings.png" width="300">
      </picture>
      <br/>
    </td>
  </tr>
</table>

<div align="right"><sub><a href="#top">↑ Back to top</a></sub></div>

---

## 🚀 Features

### 🎯 Counting engine

| Feature | What it does |
| :--- | :--- |
| **Classic counting** | One tap, one count. The number scales, blurs and morphs into the next shape. |
| **Multi-Tap** | Set a multiplier — `2x`, `10x`, or any custom value — and every tap jumps by that much. |
| **Loop Mode** | Pick a target (5, 10, 20 … 100, or your own). Wraps back to `1` and tracks completed loops. |
| **Keep Counting** | Keep the running total *and* loop progress climbing together instead of resetting. |
| **Undo / Reverse** | One tap takes you back without breaking your multiplier or loop cycles. |
| **Lock** | Freeze the counter so an accidental palm tap doesn't ruin a 500-rep session. |
| **64-bit precision** | Counts are stored as `Long`, so even a 9-digit multiplier stays exact — no overflow, no negatives. |

### 🗣️ Voice & haptics

| Feature | What it does |
| :--- | :--- |
| **Voice counting** | Every tap is announced via system TTS at a snappy `1.1×` speech rate. |
| **5 languages** | English, Hindi, Spanish, French and German — switch instantly from Settings. |
| **Preview button** | Speaks `1 2 3 4 5` in your chosen language so you can audition it before counting. |
| **Language-safe** | Waits for the selected language to actually load before speaking — no silent taps or cut-offs. |
| **Haptic pulses** | `30 ms` vibration on every count, with amplitude tuned per Android version. |

### 🎛️ Controls & display

| Feature | What it does |
| :--- | :--- |
| **Volume key counting** | Count with hardware buttons: <kbd>Vol +</kbd> adds, <kbd>Vol −</kbd> subtracts. |
| **Hold protection** | Key-repeat is ignored, so holding a button doesn't machine-gun your count. |
| **Screen awake** | Keeps the display on throughout your session. |
| **Edge-to-edge UI** | Draws behind status and navigation bars with clean inset padding. |
| **Persistent state** | Count, lock state and every setting survive app restarts. |

<div align="right"><sub><a href="#top">↑ Back to top</a></sub></div>

---

## 🎨 Design system

Built around **soft, chunky, tactile Material 3 Expressive shapes** — playful to tap, calm to look at.

### Colour palettes

| Palette | Light | Dark | Notes |
| :--- | :---: | :---: | :--- |
| **Material You** | ![Dynamic](https://img.shields.io/badge/Dynamic-Wallpaper%20Seed-4A5016?style=flat-square&labelColor=232708) | ![Dynamic](https://img.shields.io/badge/Auto-Dark%20Scheme-6D7830?style=flat-square&labelColor=232708) | Adapts to your Android 12+ wallpaper |
| **Catppuccin** | ![Catppuccin Light](https://img.shields.io/badge/Primary-%238839EF-8839EF?style=flat-square&labelColor=EFF1F5) | ![Catppuccin Dark](https://img.shields.io/badge/Primary-%23CBA6F7-CBA6F7?style=flat-square&labelColor=1E1E2E) | Soft pastel contrast |
| **Ocean** | ![Ocean Light](https://img.shields.io/badge/Primary-%23005BBC-005BBC?style=flat-square&labelColor=F0F9FF) | ![Ocean Dark](https://img.shields.io/badge/Primary-%2382B1FF-82B1FF?style=flat-square&labelColor=0F172A) | Cool slate & sky blues |
| **Sunset** | ![Sunset Light](https://img.shields.io/badge/Primary-%23D84315-D84315?style=flat-square&labelColor=FFF3F0) | ![Sunset Dark](https://img.shields.io/badge/Primary-%23FF8A65-FF8A65?style=flat-square&labelColor=1F1A18) | Warm terracotta tones |
| **AMOLED Black** | — | ![AMOLED](https://img.shields.io/badge/Background-%23000000-000000?style=flat-square&labelColor=1A1A1A) | Pure black for OLED & late nights |

### Expressive motion

Every interaction is animated — and short enough that it never gets in the way of a rapid tap.

| Interaction | Spec & feel |
| :--- | :--- |
| **Shape morph** | Counter cycles through **12 corner-radius combos**, melting from squircle to pill and back. |
| **Press morph** | Buttons and rows spring rounder (`dampingRatio 0.55`, `stiffness 800`) while cross-fading colour. |
| **Number change** | Old digit blurs and scales out while the new one sharpens in (`350 ms`, `LinearOutSlowInEasing`). |
| **Screen transitions** | `260 ms` slide + fade in, `180 ms` slide + fade out — pure `tween` for low-end smoothness. |
| **Segmented selection** | Checkmark slides in from the left as the label glides into place. |

<div align="right"><sub><a href="#top">↑ Back to top</a></sub></div>

---

## 🛠 Under the hood

```mermaid
%%{init: {'theme': 'base', 'themeVariables': {'primaryColor': '#383F12', 'primaryTextColor': '#F4F6E4', 'primaryBorderColor': '#6D7830', 'lineColor': '#8D9A4B', 'secondaryColor': '#4A5016', 'secondaryTextColor': '#F4F6E4', 'tertiaryColor': '#232708', 'tertiaryTextColor': '#E5E9C5', 'fontFamily': 'sans-serif'}}}%%
graph TD
    A[MainActivity] --> B[MainViewModel]
    B --> C["TapUiState (StateFlow)"]
    C --> A
    B --> D[SettingsRepository]
    D --> E[(Preferences DataStore)]
    B --> F[HapticManager]
    F --> G[Android TextToSpeech]
    F --> H[Vibrator / VibratorManager]
    A --> I[MainScreen · MorphingTapIndicator]
    A --> J[SettingsScreen]
    A --> K[NavHost + transitions]
```

| Layer | Choice |
| :--- | :--- |
| **UI** | Jetpack Compose + Material 3 — 100% declarative, zero XML layouts |
| **State** | `ViewModel` + `StateFlow`, single immutable `TapUiState` (UDF) |
| **Storage** | `Preferences DataStore` (async, transactional, non-blocking) |
| **Navigation** | Navigation-Compose with custom `EnterTransition` / `ExitTransition` |
| **Voice** | Android `TextToSpeech` with queued `UtteranceProgressListener` sequence |
| **Haptics** | `VibratorManager` / `VibrationEffect` with amplitude control |
| **Async** | Kotlin Coroutines + Flow (`debounce`, `distinctUntilChanged`, `NonCancellable` saves) |

<details>
<summary><b>📂 Repository layout</b></summary>

<br/>

```text
TapCount/
└── app/src/main/java/com/tap/counter/
    ├── MainActivity.kt      # Activity, theme, nav graph, main screen, morphing indicator
    ├── SettingsScreen.kt    # All settings UI, custom dialogs, segmented controls
    └── HapticManager.kt     # TTS engine wrapper + vibration, queueing and language loading
```

</details>

<details>
<summary><b>🔍 Implementation details worth noting</b></summary>

<br/>

- **Counts are `Long`, not `Int`.** With a 9-digit multiplier, `Int` overflowed and went negative. Everything numeric runs in 64-bit, so the number you see is always exact.
- **Taps persist with a `500 ms` debounce.** Fast counting doesn't hammer disk, yet nothing gets lost when backgrounded.
- **Queued TTS preview.** Speaks `1 2 3 4 5` back-to-back through `QUEUE_ADD` and reports completion via `UtteranceProgressListener`, so nothing gets cut off.
- **Language loading is awaited.** Tapping right after switching languages re-applies the locale and gives the engine a moment before speaking.
- **Pre-warmed Settings tree.** Paying Compose's first-composition cost invisibly at launch makes opening Settings feel instant.

</details>

<div align="right"><sub><a href="#top">↑ Back to top</a></sub></div>

---

## 📦 Getting started

> **Just want to use it?** Download the latest `.apk` from [**Releases**](../../releases) and install it — that's it.

Want to build from source?

```bash
git clone [https://github.com/XuperUzer/TapCount.git](https://github.com/XuperUzer/TapCount.git)
cd TapCount
./gradlew assembleDebug
```
<div align="right"><sub><a href="#top">↑ Back to top</a></sub></div>

---

## 🗺 Roadmap

- [x] Morphing counter with 12 shapes
- [x] Multi-Tap, Loop Mode and Keep Counting
- [x] Voice counting in 5 languages + preview
- [x] Dynamic colour, 3 handmade palettes & AMOLED black
- [x] Volume-key counting and screen-awake
- [x] 64-bit counting (no more overflow)
- [ ] Home-screen widget for one-tap counting
- [ ] Custom sound packs alongside TTS
- [ ] Export / import count history
- [ ] Wear OS companion
- [ ] More languages for voice counting

Have an idea that isn't here? [Open an issue](../../issues) — I read every single one.

<div align="right"><sub><a href="#top">↑ Back to top</a></sub></div>

---

## 🤝 Contributing

Tap Count is a small project, and contributions are genuinely welcome — bug reports, translations, palette ideas, or a cleaner animation curve.

1. Fork the repo 🍴
2. Create a branch: `git checkout -b feature/my-idea`
3. Commit your changes: `git commit -m "Add my idea"`
4. Push and open a Pull Request 🚀

Please stick to Kotlin + Compose (no XML layouts) and explain *why* the change makes the app better.

<div align="right"><sub><a href="#top">↑ Back to top</a></sub></div>

---

## 📄 License & credits

Released under the **Apache License 2.0** — see [LICENSE](./LICENSE). You can use, modify and redistribute Tap Count freely, including commercially, as long as you keep the license and attribution.

- **Jetpack Compose** & **Material 3** by Google — the foundation of the whole UI.
- **`tt_rounds`** — the rounded display font giving the counter its personality.
- Everyone who installs Tap Count and taps it a few thousand times. ♥️

---

<div align="center">

### If Tap Count made your counting a little nicer, a ⭐ means a lot.

[![Star on GitHub](https://img.shields.io/badge/Star%20on-GitHub-4A5016?style=for-the-badge&logo=github&logoColor=E5E9C5&labelColor=232708)](../../stargazers)
[![Report a Bug](https://img.shields.io/badge/Report-a%20Bug-5F6822?style=for-the-badge&labelColor=232708)](../../issues)
[![Request a Feature](https://img.shields.io/badge/Request-a%20Feature-5F6822?style=for-the-badge&labelColor=232708)](../../issues)

<br/>

<sub>Built with care, in Kotlin, on a phone that has been tapped way too many times.</sub>

</div>
