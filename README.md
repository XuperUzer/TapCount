<div align="center">

<!-- ⬇️ Replace this line with your logo when you have one (e.g. ./screenshots/logo.png) -->
<!-- <img src="./screenshots/logo.png" width="120" alt="Tap Count logo" /> -->

# 👆 Tap Count

**One tap. One number. Zero distractions.**

[![Platform](https://img.shields.io/badge/Platform-Android%208.0%2B-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-UI-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Material-3-757575?style=for-the-badge&logo=materialdesign&logoColor=white)](https://m3.material.io/)

[![License](https://img.shields.io/badge/License-Apache%202.0-blue?style=for-the-badge)](./LICENSE)
[![Version](https://img.shields.io/badge/Version-1.0.0-8BC34A?style=for-the-badge)](#)
[![PRs Welcome](https://img.shields.io/badge/PRs-welcome-ff69b4?style=for-the-badge)](#-contributing)
[![Made with Love](https://img.shields.io/badge/Made%20with-%E2%9D%A4%EF%B8%8F%20in%20India-ff5252?style=for-the-badge)](#)

**[Features](#-features)** · **[Screenshots](#-screenshots)** · **[Design](#-design-system)** · **[Under the hood](#-under-the-hood)** · **[Build it](#-getting-started)** · **[Roadmap](#-roadmap)**

</div>

---

Hey! 👋 I'm the developer behind **Tap Count**, and this repo is my little obsession.

I count a lot of things — reps at the gym, malas during japa, stock while packing orders, pages while studying. Every counter app I tried wanted an account, a subscription, a cloud sync, or a five-step onboarding. I just wanted to **tap a screen and see a number get bigger**. So I built the counter I actually wanted to use: one giant morphing shape, a huge number, and nothing else in the way.

Tap Count is that app. It's fully offline, has no ads, no accounts, no analytics, and it's built entirely in Kotlin with Jetpack Compose. Everything you see below — the morphing shapes, the custom palettes, the voice counting — was designed and tuned by hand. Feel free to poke around, steal ideas, or send a PR. ⭐

<div align="right"><a href="#-tap-count">↑ back to top</a></div>

---

## ✨ Why Tap Count?

| | |
| :--- | :--- |
| 🧘 **Zero friction** | Opens straight into the counter. No login, no onboarding, no ads. |
| 🔒 **Private by design** | Everything stays on your device in a local `Preferences DataStore`. No network permission needed. |
| ⚡ **Built for speed** | 100% Jetpack Compose, unidirectional data flow, and animations that never block a tap. |
| 🎨 **Actually pretty** | Material 3 with dynamic colour, four hand-tuned palettes, and an AMOLED pure-black mode. |
| 📐 **Never breaks** | Layout is math-driven, so it holds up in split-screen, pop-up windows and tiny displays. |
| 🗣️ **Speaks your language** | Native TTS voice counting in English, हिन्दी, Español, Français and Deutsch. |

<div align="right"><a href="#-tap-count">↑ back to top</a></div>

---

## 🚀 Features

### 🎯 Counting engine

| Feature | What it does |
| :--- | :--- |
| **Classic counting** | One tap, one count. The number scales, blurs and morphs into the next shape. |
| **Multi-Tap** | Set a multiplier — `2x`, `10x`, or any custom value you like — and every tap jumps by that much. |
| **Loop Mode** | Pick a target (5, 10, 20 … 100, or your own number). The counter wraps back to `1` and tracks how many loops you've completed. |
| **Keep Counting** | Want the running total *and* the loop progress? Turn this on and loop mode keeps climbing instead of resetting. |
| **Undo / Reverse** | One tap takes you back — without breaking your multiplier or loop cycles. |
| **Lock** | Freeze the counter so an accidental palm tap doesn't ruin a 500-rep session. |
| **Big numbers, done right** | Counts are stored as 64-bit integers, so even a 9-digit multiplier stays exact — no overflow, no negative numbers. |

### 🗣️ Voice & haptics

| Feature | What it does |
| :--- | :--- |
| **Voice counting** | Every tap is announced using the system TTS engine, at a snappy 1.1× speech rate. |
| **5 languages** | English, Hindi, Spanish, French and German — switch instantly from Settings. |
| **Preview button** | A built-in preview that speaks `1 2 3 4 5` in your chosen language, so you know how it sounds before you start. |
| **Language-safe** | The engine waits for the selected language to actually load before it speaks — no cut-off numbers, no silent taps. |
| **Haptic pulses** | 30 ms vibration on every count, with amplitude tuned per Android version. |

### 🎨 Looks

| Feature | What it does |
| :--- | :--- |
| **Material You** | Dynamic colour straight from your wallpaper on Android 12+. |
| **Handmade palettes** | Catppuccin, Ocean and Sunset — each with a light and a dark variant. |
| **AMOLED black** | Pure `#000000` background for OLED screens and late-night counting. |
| **12 morphing shapes** | The counter cycles through 12 corner-radius combos, so the number lives inside a shape that keeps changing. |
| **Edge-to-edge** | The UI draws behind the status and navigation bars and pads itself with insets. |

### 🎛️ Controls

| Feature | What it does |
| :--- | :--- |
| **Volume key counting** | Use the hardware volume buttons as a physical counter — volume-up adds, volume-down subtracts. |
| **Hold protection** | Key-repeat is ignored, so holding the button doesn't machine-gun your count. |
| **Screen awake** | Keeps the display on while you're counting. |
| **Persistent state** | Count, lock state and every setting survive app restarts. |

<div align="right"><a href="#-tap-count">↑ back to top</a></div>

---

## 📸 Screenshots

> **Note:** the images below are placeholders — drop your own PNGs into `screenshots/` and update the file names (or delete this note once they're in).

| 🏠 Home | 🔁 Loop Mode | ⚡ Multi-Tap | ⚙️ Settings |
| :---: | :---: | :---: | :---: |
| <img src="./screenshots/01_home.png" width="200" alt="Home screen" /> | <img src="./screenshots/02_loop_mode.png" width="200" alt="Loop mode" /> | <img src="./screenshots/03_multi_tap.png" width="200" alt="Multi-tap" /> | <img src="./screenshots/04_settings.png" width="200" alt="Settings" /> |
| The morphing counter | Loop target + cycles | Multiplier pills | Themes & voice |

| 🌙 AMOLED Black | 🎨 Catppuccin | 🌊 Ocean | 🌅 Sunset |
| :---: | :---: | :---: | :---: |
| <img src="./screenshots/05_amoled.png" width="200" alt="AMOLED black theme" /> | <img src="./screenshots/06_catppuccin.png" width="200" alt="Catppuccin palette" /> | <img src="./screenshots/07_ocean.png" width="200" alt="Ocean palette" /> | <img src="./screenshots/08_sunset.png" width="200" alt="Sunset palette" /> |
| Pure black, battery friendly | Soft lavender | Deep blue | Warm coral |

<!-- 🎬 Have a screen recording? Convert it to a GIF, drop it in screenshots/ and uncomment the block below. -->
<!--
### 🎬 In motion

<p align="center">
  <img src="./screenshots/demo.gif" width="320" alt="Tap Count demo" />
</p>
-->

<div align="right"><a href="#-tap-count">↑ back to top</a></div>

---

## 🎨 Design system

I didn't want Tap Count to look like every other counter, so the visual language is built around **soft, chunky, tactile shapes**.

### Motion

Every interaction is animated, and every animation is short enough that it never gets in your way.

| Interaction | Feel |
| :--- | :--- |
| **Press morph** | Buttons and rows spring into a rounder shape (`dampingRatio 0.55`, `stiffness 800`) while their background cross-fades. |
| **Number change** | The old digit blurs out and scales away while the new one sharpens in — 350 ms, `LinearOutSlowInEasing`. |
| **Screen navigation** | 260 ms slide + fade in, 180 ms slide + fade out, pure `tween` so it stays predictable on low-end devices. |
| **Selection** | Picking a segment slides the check mark in from the left and glides the label back into place. |
| **Shape morph** | The counter's four corner radii animate independently, so the shape melts from a squircle into a pill and back. |

### Palettes

| Palette | Primary | Background | Vibe |
| :--- | :--- | :--- | :--- |
| **Dynamic** | ![Dynamic](https://img.shields.io/badge/%20-6C7A2E?style=flat-square) | wallpaper | Material You, adapts to your device |
| **Catppuccin** | ![Catppuccin](https://img.shields.io/badge/%20-CBA6F7?style=flat-square) | ![bg](https://img.shields.io/badge/%20-1E1E2E?style=flat-square) | Soft lavender on deep charcoal |
| **Ocean** | ![Ocean](https://img.shields.io/badge/%20-82B1FF?style=flat-square) | ![bg](https://img.shields.io/badge/%20-0F172A?style=flat-square) | Calm blue, easy on the eyes |
| **Sunset** | ![Sunset](https://img.shields.io/badge/%20-FF8A65?style=flat-square) | ![bg](https://img.shields.io/badge/%20-1F1A18?style=flat-square) | Warm coral against warm black |

### Type

One custom rounded display font (`tt_rounds`) does all the heavy lifting, with weight doing the hierarchy: **Black** for numbers and titles, **Bold** for labels, **Medium** for supporting text. The counter itself auto-shrinks its horizontal scale when the number gets long, so it never spills outside the shape.

<div align="right"><a href="#-tap-count">↑ back to top</a></div>

---

## 🛠 Under the hood

No frameworks-of-the-month, no magic. Just the modern Android stack doing what it's good at.

```mermaid
graph TD
    A[MainActivity] --> B[MainViewModel]
    B --> C[TapUiState<br/>StateFlow]
    C --> A
    B --> D[SettingsRepository]
    D --> E[(Preferences DataStore)]
    B --> F[HapticManager]
    F --> G[Android TextToSpeech]
    F --> H[Vibrator / VibratorManager]
    A --> I[MainScreen<br/>MorphingTapIndicator]
    A --> J[SettingsScreen]
    A --> K[NavHost + transitions]
```

| Layer | Choice |
| :--- | :--- |
| **UI** | Jetpack Compose + Material 3, 100% declarative, zero XML layouts |
| **State** | `ViewModel` + `StateFlow`, single immutable `TapUiState` — unidirectional data flow |
| **Storage** | `Preferences DataStore` (async, transactional, no blocking reads) |
| **Navigation** | Navigation-Compose with custom `EnterTransition` / `ExitTransition` |
| **Voice** | Android `TextToSpeech` with a queued `UtteranceProgressListener` sequence |
| **Haptics** | `VibratorManager` / `VibrationEffect` with amplitude control |
| **Async** | Kotlin Coroutines + Flow (`debounce`, `distinctUntilChanged`, `NonCancellable` saves) |

### Repository layout

```text
TapCount/
└── app/src/main/java/com/tap/counter/
    ├── MainActivity.kt      # Activity, theme, nav graph, main screen, morphing indicator
    ├── SettingsScreen.kt    # All settings UI, custom dialogs, segmented controls
    └── HapticManager.kt     # TTS engine wrapper + vibration, queueing and language loading
```

<details>
<summary><b>🔍 A few implementation details I'm proud of</b></summary>

<br/>

- **Counts are `Long`, not `Int`.** With a 9-digit multiplier, `Int` overflowed and the counter went negative. Everything numeric now runs in 64-bit, so the number you see is always the number you have.
- **Taps are persisted with a 500 ms debounce.** Counting fast doesn't hammer the disk, but nothing is lost when the app is backgrounded.
- **The TTS engine queues instead of flushing.** The preview speaks `1 2 3 4 5` back-to-back through `QUEUE_ADD` and reports completion via `UtteranceProgressListener`, so no number gets cut off.
- **Language loading is awaited.** A tap right after switching languages re-applies the language and gives the engine a moment before speaking — that's why voice counting never goes silent.
- **The Settings tree is pre-warmed once at startup.** Compose pays a class-loading cost on the first composition; doing it invisibly at launch makes the first navigation feel as smooth as the tenth.

</details>

<div align="right"><a href="#-tap-count">↑ back to top</a></div>

---

## 🚀 Getting started

**Just want the app?** Grab the latest `.apk` from the [**Releases**](../../releases) tab and install it. That's it.

**Want to build it yourself?**

```bash
# 1. Clone
git clone https://github.com/XuperUzer/TapCount.git
cd TapCount

# 2. Open in Android Studio (Ladybug or newer)
# 3. Let Gradle sync, then hit Run ▶️
```

**Requirements**

| | |
| :--- | :--- |
| **Device** | Android 8.0 (Oreo) or newer |
| **IDE** | Android Studio Ladybug or newer |
| **Language** | Kotlin |

> 💡 Tip: build a **release** variant (with R8 enabled) when you're testing performance — Compose animations always look slower in debug builds.

<div align="right"><a href="#-tap-count">↑ back to top</a></div>

---

## 🗺 Roadmap

- [x] Morphing counter with 12 shapes
- [x] Multi-Tap, Loop Mode and Keep Counting
- [x] Voice counting in 5 languages + preview
- [x] Dynamic colour, 3 handmade palettes, AMOLED black
- [x] Volume-key counting and screen-awake
- [x] 64-bit counting (no more overflow)
- [ ] Home-screen widget for one-tap counting
- [ ] Custom sound packs instead of TTS
- [ ] Export / import your count history
- [ ] Wear OS companion
- [ ] More languages for voice counting

Have an idea that isn't here? [Open an issue](../../issues) — I read every single one.

<div align="right"><a href="#-tap-count">↑ back to top</a></div>

---

## 🤝 Contributing

Tap Count is a small project, and contributions are genuinely welcome — bug reports, translations, palette ideas, or a cleaner animation curve.

1. Fork the repo 🍴
2. Create a branch: `git checkout -b feature/my-idea`
3. Commit your changes: `git commit -m "Add my idea"`
4. Push and open a Pull Request 🚀

Please keep the code style consistent with what's already there (Kotlin, Compose, no XML layouts) and describe *why* the change makes the app better.

<div align="right"><a href="#-tap-count">↑ back to top</a></div>

---

## 📄 License

Released under the **Apache License 2.0** — see [LICENSE](./LICENSE) for the full text.

You can use, modify and redistribute Tap Count freely, including commercially, as long as you keep the license and attribution.

## 🙏 Credits

- **Jetpack Compose** and **Material 3** by Google — the whole UI stands on them.
- **`tt_rounds`** — the rounded display font that gives the counter its personality.
- Everyone who installs this thing and taps it a few thousand times. 💛

---

<div align="center">

### If Tap Count made your counting a little nicer, a ⭐ means a lot.

[![Star this repo](https://img.shields.io/badge/⭐%20Star%20this%20repo-181717?style=for-the-badge&logo=github&logoColor=white)](../../stargazers)
[![Report a bug](https://img.shields.io/badge/🐞%20Report%20a%20bug-ff5252?style=for-the-badge)](../../issues)
[![Request a feature](https://img.shields.io/badge/💡%20Request%20a%20feature-4285F4?style=for-the-badge)](../../issues)

<sub>Made with care, in Kotlin, on a phone that has been tapped way too many times.</sub>

</div>
