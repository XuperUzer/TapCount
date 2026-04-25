# 👆 Tap Count 

A highly optimized, feature-rich, and beautifully animated Tap Counter application for Android. Built entirely with **Kotlin** and **Jetpack Compose**, this app focuses on absolute precision, system-driven architecture, and a flawless Edge-to-Edge user experience.

## ✨ Key Features

### 🎯 Advanced Counting Logic
* **Multi-Tap Support:** Increase counts by custom multiplier values (e.g., +5, +10).
* **Smart Loop Mode:** Auto-reset the counter upon reaching a specific limit, keeping track of total loop cycles.
* **Keep Counting:** Option to track total taps while displaying loop milestones seamlessly.
* **Absolute Precision:** Mathematical state management ensures reverse counting and loop cycles never desync.

### 🗣️ Intelligent Accessibility & TTS
* **Neural TTS Engine:** Filters out robotic fallback voices in favor of premium, natural-sounding local voices.
* **Multi-Language Support:** Localized voice announcements (English, Hindi, Spanish, French, German).
* **Rapid Queue Flush:** Keeps up with extreme tapping speeds without audio overlap or lag.
* **Custom Interceptors:** Bypasses native Android TTS bugs (e.g., the Hindi '9' English pronunciation bug) with dynamic text replacement.

### 🎛️ Hardware Integration
* **Volume Key Mapping:** Count seamlessly using physical volume buttons.
* **Hardware Auto-Repeat Fix:** Implements `repeatCount == 0` logic to prevent accidental machine-gun counting when holding volume keys.
* **Haptic Feedback:** Dynamic vibration pulses mapped to device capabilities (VibratorManager for Android 12+).

### 🎨 Flagship UI / UX
* **True Edge-to-Edge:** Deep system-bar integration with transparent navigation and status bars.
* **Extreme Responsiveness:** Dynamic proportional scaling (`scaleFactor`) ensures the UI never cuts off, overlaps, or breaks—even in extreme Split-Screen or Pop-up window modes.
* **Expressive Animations:** Utilizes Material 3 `FastOutSlowInEasing` and custom spring physics for morphing indicators, pill toggles, and seamless screen transitions.
* **Theming & Palettes:** Features Dynamic Colors, AMOLED Pure Black mode, and custom handcrafted palettes (Catppuccin, Ocean, Sunset).

## 🛠️ Technical Architecture

This project is built avoiding "hacks" in favor of clean, system-driven Android development principles.

* **UI Toolkit:** 100% Jetpack Compose
* **Language:** Kotlin (Targeting JVM 17)
* **State Management:** `ViewModel` combined with `StateFlow` for unidirectional data flow (UDF) and safe state persistence.
* **Local Storage:** `Preferences DataStore` for asynchronous, safe, and lightning-fast settings persistence.
* **Navigation:** Navigation Compose with expressive transition animations.
* **SDK Target:** Android 15 (API 35/36 Ready)

## 🚀 Getting Started

### Prerequisites
* Android Studio (Latest Stable / Ladybug)
* JDK 17

### Installation
1. Clone the repository:
   ```bash
   git clone [https://github.com/yourusername/TapCount.git](https://github.com/yourusername/TapCount.git)
