<div align="center">

# 👆 Tap Count
**The Ultimate, distraction-free counting experience.**

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=flat-square&logo=android)](https://www.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-100%25-7F52FF?style=flat-square&logo=kotlin)](https://kotlinlang.org/)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square)](https://developer.android.com/jetpack/compose)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg?style=flat-square)](https://opensource.org/licenses/MIT)

> A beautifully minimal, lightning-fast, and highly customizable tap counter app. Whether you are tracking inventory, chanting mantras, or analyzing habits, Tap Count is designed to make counting effortless and visually stunning.

</div>

---

## ✨ Core Features

### 🎯 Advanced Counting Mechanics
* **Classic & Multi-Tap:** Count one by one, or set a custom multiplier (e.g., +2, +5, +100) to count in batches instantly.
* **Smart Loop Mode:** Set a target limit. The app automatically resets the main counter and tracks your completed loop cycles.
* **Continuous Flow (Keep Counting):** Want to track total taps while hitting loop milestones? Enable 'Keep Counting' to see both your absolute total and loop progress seamlessly.
* **Flawless Reversal:** Made a mistake? The reverse button flawlessly subtracts counts without breaking your loop cycles or multipliers.

### 🗣️ Auditory & Haptic Feedback
* **Human-Like Voice Announcements:** Powered by a smart Neural TTS Engine, the app speaks your count out loud using premium, natural-sounding native voices.
* **Multi-Language Support:** Localized voice feedback available in **English, हिन्दी (Hindi), Español (Spanish), Français (French), and Deutsch (German)**.
* **Responsive Haptics:** Feel every tap with satisfying, precise vibration pulses mapped natively to your device's hardware.

### 🎛️ Hardware Integration & Controls
* **Volume Key Counting:** Keep your eyes off the screen. Map the physical volume buttons to increment or decrement the count.
* **Smart Press-and-Hold Protection:** Hardware integration is optimized to prevent accidental "machine-gun" counting if a button is held down.
* **Screen Awake:** A built-in toggle to prevent your display from timing out during long counting sessions.

### 🎨 Flagship UI / UX
* **True Edge-to-Edge Design:** A completely immersive experience that seamlessly blends with your system's status and navigation bars.
* **Extreme Responsiveness:** Dynamic proportional scaling ensures the UI never breaks, overlaps, or cuts off—even in extreme Split-Screen or Pop-up window modes.
* **Custom Theming:** Personalize your app with:
  * Dynamic System Colors (Material You)
  * Handcrafted Premium Palettes: *Catppuccin, Ocean, Sunset*
  * **AMOLED Pure Black Mode** for extreme battery saving and reduced eye strain at night.

---

## 📸 App Showcase

*(Add your actual screenshot links below)*

| 🏠 Main Counter | 🎨 Themes & Appearance | ⚙️ Smart Logic | 🔊 Controls & Voice |
| :---: | :---: | :---: | :---: |
| <img src="https://via.placeholder.com/250x500.png?text=Main+Screen" width="200"/> | <img src="https://via.placeholder.com/250x500.png?text=Settings+Appearance" width="200"/> | <img src="https://via.placeholder.com/250x500.png?text=Counting+Logic" width="200"/> | <img src="https://via.placeholder.com/250x500.png?text=Controls" width="200"/> |

---

## 🛠️ Under the Hood (For Developers)

While the app is simple to use, it is built on a robust, modern Android architecture:
- **100% Jetpack Compose:** Fully declarative UI for smooth and expressive M3 animations.
- **Unidirectional Data Flow (UDF):** Powered by `ViewModel` and `StateFlow` for absolute precision in state management.
- **Preferences DataStore:** Lightning-fast, asynchronous local storage for all user settings.
- **Adaptive Architecture:** Uses math-driven layout constraints instead of fixed scaling, making it 100% stable across all screen dimensions.

---

## 🚀 Download & Installation

1. **Get it on Google Play:** *(Add Play Store Link Here)*
2. **Direct APK Download:** Go to the [Releases](../../releases) tab to download the latest `.apk` file.

**Manual Build:**
```bash
# Clone the repository
git clone [https://github.com/yourusername/TapCount.git](https://github.com/yourusername/TapCount.git)

# Open the project in Android Studio (Ladybug or newer)
# Sync Gradle and Run on your device (Android 8.0+)
