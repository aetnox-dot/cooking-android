# 🍳 Cooking — Smart Culinary Assistant & Recipe Book

[![Latest Release](https://img.shields.io/badge/Release-v2.15.0-success.svg?style=flat&logo=github)](https://github.com/aetnox-dot/cooking-android/releases)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF.svg?style=flat&logo=kotlin)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-2026.02.01-4285F4.svg?style=flat&logo=android)](https://developer.android.com/jetpack/compose)
[![Material 3](https://img.shields.io/badge/Material%203-Latest-006C4C.svg?style=flat&logo=materialdesign)](https://m3.material.io)
[![Nothing OS Design](https://img.shields.io/badge/Design-Nothing%20OS%20Style-D71921.svg?style=flat)](https://nothing.tech)

**Cooking** is an **offline-first** Android recipe book and kitchen assistant written in **Kotlin** and **Jetpack Compose**, paired with a **shared Cloud Recipe Database & Web Catalog** ([cooking.aetnox.workers.dev](https://cooking.aetnox.workers.dev)). It features an interactive AI sous-chef, automatic device manufacturer detection (Nothing Phone / Nothing OS styling), live dynamic serving recalculations, step-by-step cooking timers, and private JSON + Google Drive backups & sync.

> 🍡 **Latest: v2.15.0 «Mochi»** — *Made for every screen. Ready for every kitchen.*

---

## 📥 Download & Web Access

- **Android App (Android 11+)**: Download the signed APK directly from the [GitHub Releases Page](https://github.com/aetnox-dot/cooking-android/releases) (distributed directly with public SHA-256 checksums and independent VirusTotal / Koodous security scans below).
- **Web Catalog (Any Platform)**: Browse, search, and read community recipes, collections, and author profiles from any desktop or mobile browser at [cooking.aetnox.workers.dev](https://cooking.aetnox.workers.dev) — no installation required.

**v2.15.0 Mochi** (`versionCode 21500`) — SHA-256:

```
eb2f8ee298b977d9846c714a8e3e7e0fc127d8b3026bfd942e32f7cad2c0a274
```

### 🔒 Antivirus Scan Reports
- [VirusTotal](https://www.virustotal.com/gui/file/eb2f8ee298b977d9846c714a8e3e7e0fc127d8b3026bfd942e32f7cad2c0a274?nocache=1) — APK security scan report
- [Koodous](https://koodous.com/apks/eb2f8ee298b977d9846c714a8e3e7e0fc127d8b3026bfd942e32f7cad2c0a274/general-information) — APK static & behavioral analysis

---

## 🌟 Key Features

### 🤖 Interactive AI Sous-Chef & Smart Search
- **AI Cooking Assistant**: Real-time culinary Q&A during cook mode, ingredient substitution suggestions, baking timer recommendations, and live recipe patch application.
- **Post-Cooking Debrief**: After the last step, the sous-chef reviews the session and proposes one-tap fixes to the recipe.
- **Two-Phase Cloud Search**: AI-powered community search with quota management, local catalog filtering, and whole-menu planning.
- **Smart AI Editor**: Parse raw recipe text into structured sections and steps automatically using AI.

### ⏱️ Chef Mode & Cooking Timers
- **Dynamic Servings Scaler**: Automatically recalculates all ingredient weights and units as servings change.
- **Interactive Multi-Timers**: Built-in notifications, sound alerts, background tracking, and catch-up after reboot.
- **Hands-Free Voice Control**: Fully voice-driven cooking — "Cookin', next / read it / timer / stop" with spoken step narration.
- **ExoPlayer Video Viewer**: Seamless step-by-step video instructions using Media3 ExoPlayer.

### 📚 Recipe Book & Organization
- **FTS5 Full-Text Search**: Instant search across the entire library, with five recipe statuses and quick drafts.
- **Collections**: Group recipes into personal collections with quick add and remove.
- **Printing & Conversion**: Clean A4 / Eco print layouts and an inline unit & density converter (grams ↔ millilitres and beyond).
- **Smart Shopping Cart**: Consolidates ingredients across recipes with automatic summation by category.

### ☁️ Cloud Recipe Database, Web Catalog & Social
- **Cloud Recipe Database (Cloud Hub)**: Live cloud database backed by **Cloudflare Workers + Cloudflare D1 (SQLite FTS5)** storing public community recipes and curated collections, with full-text search, automatic server-side translation (`X-App-Lang`), private unlisted sharing via 10-digit access codes, and one-tap saving to your local library.
- **Cross-Platform Web Catalog**: Browse, filter, and search public recipes, collections, and author profiles in any browser at [cooking.aetnox.workers.dev](https://cooking.aetnox.workers.dev), manage your published cloud visibility, or open shared `/r/`, `/c/`, and `/u/` links directly in the Android app via verified Android App Links.
- **Google Drive Backups & Cross-Device Sync**: Private ZIP snapshots (with media presets and selective restore) and incremental delta sync stored in your own Google Drive hidden `appDataFolder`.
- **Google Sign-In**: Optional account access with multi-device session protection (local features require no account).
- **Authors & Ratings**: Author profiles, locally-subscribed favorite authors (no spam), and an interactive five-dot rating system.
- **Notification Center**: Server announcements and maintenance history with an unread counter and a live status banner.

### 🎨 Personalization & Nothing OS Design
- **Made for Every Screen**: Adaptive layouts for phones, tablets, and foldables — including a Tabletop mode that props the recipe up on the kitchen counter.
- **Nothing OS Style Integration**: Pitch-black dark mode (`#000000` / `#141414`), signature Nothing Red `#D71921` accent, NDot typography, and springy Haptic Feedback.
- **Nothing Device Auto-Detection**: Devices running Nothing OS automatically launch in Nothing style by default.
- **11 Dynamic App Themes**: System (Material You), Nothing (Dot Style), Mochi, Herbal Kitchen, Light Bakery, Morning Garden, Deep Ocean, Night Chef, Chocolate & Caramel, Neon Kitchen, and Custom Accent Theme.
- **5 Custom App Icons**: Full Color Brand, Neon, Night Chef, Nothing Dot Style, and Mochi.

### 💾 Data Safety, Offline-First & Export
- **Offline-First & Zero Lock-In**: All personal recipes, timers, search, and on-device translation run locally in SQLite (`Room`) without requiring a server — your library stays fully functional and portable via open JSON/Markdown exports and your own Google Drive backups.
- **One-Click JSON Backup**: Transactional import and export of all recipe data.
- **Markdown Export**: Instant copy of any recipe to clipboard formatted in clean Markdown.
- **Offline Translation**: Read any recipe in your language with on-device **Google ML Kit** language packs or the local **Tencent HY-MT 1.5 (GGUF)** neural model.
- **Privacy & Account Control**: Full in-app and web JSON cloud data export, one-click account deletion, content reporting, and author blocking.
- **Bilingual Interface**: Full support for English (🇬🇧) and Russian (🇷🇺) with proper pluralization rules.

---

## 🛠️ Tech Stack & Architecture

| Layer | Technology / Library |
| :--- | :--- |
| **Language** | Kotlin 2.2.10 |
| **UI Framework** | Jetpack Compose (BOM 2026.02.01), Material 3, Navigation Compose |
| **Architecture** | Clean Architecture + MVVM + StateFlow / Coroutines |
| **Local Database** | Room 2.8.5 (SQLite, KSP, Flow, Coroutines) |
| **Cloud Database & Web** | Cloudflare Workers, Cloudflare D1 (SQLite FTS5), Web Catalog (`cooking.aetnox.workers.dev`) |
| **Networking & Serialization** | Retrofit 2.11.0, OkHttp 4.12.0, Kotlinx Serialization, DNS-over-HTTPS (DoH) |
| **Media & Images** | Coil Compose 2.7.0, Media3 ExoPlayer 1.5.1 |
| **Preferences** | Jetpack DataStore Preferences, SharedPreferences |

---

## 📱 Build & Setup

### Requirements
- **Android Studio**: 2026.1+ (Ladybug / Jellyfish or newer)
- **JDK**: Java 17+ (JBR)
- **Min SDK**: API 30 (Android 11)
- **Target SDK**: API 36 (Android 15)

### Command Line Build (Git Bash / PowerShell)

```bash
# Set JAVA_HOME (if needed)
export JAVA_HOME="C:\Program Files\Android\Android Studio\jbr"

# Kotlin Compile Check
./gradlew.bat :app:compileDebugKotlin --console=plain

# Unit Tests Execution
./gradlew.bat :app:testDebugUnitTest --console=plain

# Assemble Debug APK
./gradlew.bat :app:assembleDebug --console=plain
```

---

## 📂 Repository Layout

```
app/                  — Android app (Kotlin + Jetpack Compose)
  src/main/           — source code (data / domain / ui), resources, manifest
  src/test/           — unit tests (16 files)
  src/androidTest/    — instrumented regression tests (6 files)
legal/                — privacy policy & terms of service
gradle/               — version catalog (libs.versions.toml)
```

> Internal design docs (project map, backend API reference, agent notebooks)
> are maintained locally in `docs/` and are intentionally kept out of this
> public repository. The cloud backend and public web catalog live in a
> separate repo: a Cloudflare Worker + D1 database serving
> `https://cooking.aetnox.workers.dev` and `/api/v1`.

