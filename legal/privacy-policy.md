# Privacy Policy for Cookin

**Effective Date:** December 6, 2026  
**Application:** Cookin (Android & Web Catalog)  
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

- **On-Device Translation & Language Detection (Google ML Kit & Optional Tencent HY-MT1.5):** Recipe translation and language identification run locally on your device using Google ML Kit or the optional local Tencent HY-MT1.5 (1.8B) model. Offline ML Kit language packs (~30 MB) are downloaded from Google servers; the optional HY-MT1.5 model (~600 MB) is downloaded directly from Hugging Face (`huggingface.co`). Your private recipe text is translated on-device and is not transmitted to Cookin servers for translation.
- **Hands-Free Voice Mode & Timer Notifications:** Active cooking timer notifications are processed locally on your device. For optional hands-free voice commands, speech recognition uses the system Android speech recognition service (such as Google Speech Services) when an internet connection is available, and falls back to on-device offline recognition when offline (if an offline speech pack is installed on your device). Cookin itself does not record or store your voice audio on its servers.

### B. Google Sign-In (`openid`, `userinfo.email`, `userinfo.profile`)

If you choose to sign in with your Google Account, Cookin accesses:

- Your unique Google account identifier (`sub`) to associate your account, active session limit (up to 2 mobile devices and 1 web session), community ratings, and optional quota tiers.
- Your email address and basic profile information to authenticate your session. For privacy by default, new accounts are assigned a neutral random public handle (`chef-xxxxxxxx`), which you may customize once every 30 days.

### C. Google Drive Hidden App Folder (`https://www.googleapis.com/auth/drive.appdata`)

When you explicitly enable **Cloud Backups** or **Cloud Sync**, Cookin requests permission to access only its own hidden application folder (`appDataFolder`) on your Google Drive:

- **Purpose:** Storing compressed recipe backup archives (`.zip`) and optional settings/recipe sync files (`settings.json.gz`, incremental recipe cards, and recipe photos).
- **Strict Isolation:** Cookin **cannot** view, read, modify, or delete any of your personal files, documents, folders, or photos stored elsewhere on your Google Drive.

### D. Backend Infrastructure, Subprocessors & AI Features

- **Cloud Hosting & Database (Cloudflare):** Our backend and database are hosted on Cloudflare, Inc. We store your account record, device identifiers, session metadata (device model/OS and client type), published recipes/collections, ratings, user block lists, and voluntary feedback.
- **Rate Limiting & Security Logs:** To prevent abuse and brute-force attacks, IP addresses are temporarily processed for rate limiting and security audit logs. Content reports store only a one-way truncated SHA-256 hash of the IP address.
- **Third-Party AI Providers (Subprocessors):** When you use AI Digitization (including food photos up to 5 MB), the Kitchen Assistant, or AI Search / Menu Planning (which may include up to 240 titles, tags, and ingredients from your local recipe library), your input is transmitted over HTTPS via our gateway to third-party AI model providers (such as Google Gemini, OpenAI-compatible APIs, or Anthropic Claude) solely to generate the requested response.
- **AI Request Logs & Voluntary Feedback:** For diagnostics, abuse prevention, and quota accounting, our server temporarily logs brief snippets of AI requests and responses linked to your account, as well as voluntary in-app feedback messages.

---

## 3. Legal Bases (GDPR Art. 6) & International Transfers

- **Contract / Service Provision (Art. 6(1)(b)):** Authentication, session management, cloud publishing, and AI features requested by you.
- **Legitimate Interests (Art. 6(1)(f)):** Security, rate limiting, fraud/abuse prevention, and content moderation.
- **Consent (Art. 6(1)(a)):** Optional Google Drive backups and functional favorites cookies on the web catalog.
- **International Transfers:** Data processed by Cloudflare and third-party AI providers may be transferred to and processed in the United States and other jurisdictions under standard contractual safeguards.

---

## 4. Google API Services User Data Policy (Limited Use Disclosure)

Cookin's use and transfer to any other app of information received from Google APIs will adhere to the [Google API Services User Data Policy](https://developers.google.com/terms/api-services-user-data-policy), including the **Limited Use** requirements:

- Google user data is used exclusively to provide and improve user-facing backup, synchronization, and authentication features within Cookin.
- We do **not** sell, rent, or transfer Google user data to third parties or use it for advertising, creditworthiness, or profiling.
- **No Payment Data Collected:** Cookin does not directly collect, process, or store any user payment details or financial credentials.

---

## 5. Data Retention, Anonymization & Your Rights

- **Automatic Expiration & Anonymization:** Inactive sessions expire and are purged after **90 days**. AI request logs (snippets and account link), feedback account links, admin audit IP addresses, and closed content reports are automatically **anonymized or deleted after 95 days**.
- **Export & Portability (GDPR Art. 15 & 20):** You can download a full JSON export of your cloud data at any time in the app's Account Settings or on the [Account Deletion page](https://cooking.aetnox.workers.dev/delete-account).
- **Account Deletion (GDPR Art. 17):** You can permanently delete your account and all associated cloud data immediately inside the app, on https://cooking.aetnox.workers.dev/delete-account, or by emailing [ferrigproject@gmail.com](mailto:ferrigproject@gmail.com).
- **Backups & Permissions:** You can purge Google Drive backups in app settings or revoke access via [Google Account Permissions](https://myaccount.google.com/permissions).

---

## 6. Children's Privacy

Cookin is not directed to children under **13 years of age** (or **16 years of age** in the European Economic Area / UK where required by local law). If you believe a child has provided personal data, please contact [ferrigproject@gmail.com](mailto:ferrigproject@gmail.com) for immediate deletion.

---

## 7. Changes to This Policy

We may update this Privacy Policy as new features are added to Cookin. Updates will be posted on https://cooking.aetnox.workers.dev/privacy and in this repository with a revised effective date.
