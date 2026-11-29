# Privacy Policy for Cookin

**Effective Date:** November 23, 2026  
**Application:** Cookin (Android)  
**Repository:** https://github.com/aetnox-dot/cooking-android  
**Contact Email:** ferrigproject@gmail.com

---

## 1. Overview

**Cookin** is an offline-first digital recipe book and kitchen assistant for Android. We respect your privacy and collect only the minimum amount of data required to provide optional cloud features, backups, and cross-device synchronization.

Cookin contains **no third-party advertising networks, no behavioral tracking SDKs, and no data brokers**.

---

## 2. Data We Access and How We Use It

### A. Local Device Storage & On-Device Features (Offline-First)

By default, all recipes, ingredients, cooking timers, local tag translation caches, server announcement history, notes, and preferences are stored locally on your device using Android Room (SQLite) and local app storage. Local data never leaves your device unless you explicitly choose to publish a recipe, use AI features, or enable Google Drive backups/sync.

- **On-Device Translation & Language Detection (Google ML Kit):** Recipe translation and language identification run locally on your device using Google ML Kit. When you choose to download an offline language pack (~30 MB per language), the model files are fetched directly from Google servers; your private recipe text is translated on-device and is not transmitted to Cookin servers for translation.
- **Hands-Free Voice Mode & Timer Notifications:** Optional voice commands and active cooking timer notifications are processed locally on your device. Cookin does not record or upload voice audio to our servers.

### B. Google Sign-In (`openid`, `userinfo.email`, `userinfo.profile`)

If you sign in with your Google Account, Cookin accesses:

- Your unique Google account identifier (`sub`) to associate your account, active session limit (up to 2 devices), community ratings, and optional subscription quotas.
- Your email address and basic profile information to authenticate your session and automatically generate your public author handle (prefix before `@`).

### C. Google Drive Hidden App Folder (`https://www.googleapis.com/auth/drive.appdata`)

When you explicitly enable **Cloud Backups** or **Cloud Sync**, Cookin requests permission to access only its own hidden application folder (`appDataFolder`) on your Google Drive:

- **Purpose:** Storing compressed recipe backup archives (`.zip`) and optional settings/recipe sync files (`settings.json.gz`, incremental recipe cards, and recipe photos).
- **Strict Isolation:** Cookin **cannot** view, read, modify, or delete any of your personal files, documents, folders, or photos stored elsewhere on your Google Drive.

### D. Optional Cloud Catalog, App Config, Feedback & AI Features (Cloudflare Workers & D1)

- **Published Recipes, Collections & Ratings:** Recipes and collections you explicitly mark as `PUBLIC` or `UNLISTED` (published in English), as well as your recipe ratings, are stored on our backend infrastructure (Cloudflare Workers & Cloudflare D1) so they can be accessed via public links, access codes, or rated by signed-in users.
- **App Configuration & Announcements:** On startup, the app sends its app version code (`X-App-Version`) to fetch system configuration (minimum supported version, modular maintenance status, and general service announcements). No personal advertising identifiers are sent.
- **AI Parsing, Search & Kitchen Assistant:** When you submit recipe text, food photos, search queries, or kitchen assistant prompts, that input is transmitted securely over HTTPS to our backend AI gateway solely to generate the requested recipe structure, menu, or cooking answer.
- **Voluntary Feedback:** Messages you voluntarily submit via the in-app feedback form are stored on our backend (Cloudflare D1) solely to review bug reports, improve the App, and respond to support requests.

---

## 3. Google API Services User Data Policy (Limited Use Disclosure)

Cookin's use and transfer to any other app of information received from Google APIs will adhere to the [Google API Services User Data Policy](https://developers.google.com/terms/api-services-user-data-policy), including the **Limited Use** requirements:

- Google user data is used exclusively to provide and improve user-facing backup, synchronization, and authentication features within Cookin.
- We do **not** sell, rent, or transfer Google user data to third parties or use it for advertising, creditworthiness, or profiling.
- **No Payment Data Collected:** Cookin does not directly collect, process, or store any user payment details or financial credentials.

---

## 4. Data Retention & Deletion

You remain in full control of your data at all times:

- **Backups & Sync Files:** You can delete individual backups, clear all backup archives, or purge sync files directly inside Cookin's backup settings, or revoke Cookin's access at any time via [Google Account Permissions](https://myaccount.google.com/permissions).
- **Downloaded Translation Models:** You can remove downloaded ML Kit offline language packs at any time in Cookin's settings.
- **Published Cloud Recipes, Feedback & Account:** You can delete any published recipe or collection directly inside the app, or request full deletion of your backend account record and submitted feedback by emailing [ferrigproject@gmail.com](mailto:ferrigproject@gmail.coms).

---

## 5. Changes to This Policy

We may update this Privacy Policy as new features are added to Cookin. Updates will be posted in this repository with a revised effective date.
