# MR Calculator V2 — Premium Edition

**MR Calculator** (v2.0, versionCode 2) is an advanced, offline-first Android calculator built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room (v2 with non-destructive migration)**, **DataStore**, and **Android Keystore + AES-256-GCM** encryption.

## What's New in V2.0
- **White Liquid Glass UI**: Soft white (`#F7F8FC`) & light grey (`#EEF1F7`) backdrop, translucent frosted white cards, blue (`#398BFF`) & violet (`#8065E8`) accents, dark navy text, subtle shadows, and balanced Dark/System themes with an instant Liquid Glass ON/OFF toggle.
- **About App Page**: Live `PackageInfo` version name/code/package retrieval, Android compatibility, honest update check, Share, Rate, Feedback, and Report a Problem.
- **Open Source Licenses**: Searchable, verified list of dependencies configured in `gradle/libs.versions.toml` with expandable license notices.
- **Privacy Policy & Terms**: Accurate local-first disclosures, version tracking, Terms dialog, and persisted Accept/Continue status.
- **App Permissions**: Lists only the permissions actually requested in `AndroidManifest.xml`, live grant status, zero-permission SAF/Photo Picker notice, and Android App Settings shortcut.
- **System Information**: Privacy-safe device, screen resolution/density, app build, and available storage metrics (zero restricted identifiers).
- **Local Admin Panel & Cloud Admin (Google Sign-In)**: First-run owner claim using salted `PBKDF2WithHmacSHA256` hashing (no hardcoded passwords or backdoors), rate-limit backoff, 15-minute session expiry, Room audit log (`admin_audit_logs`), editable App Info/Updates/Policy metadata, and configurable feature flags — plus optional **Cloud Admin (Google Sign-In)** publishing to Firestore.

## Remote Web Admin Control System & Offline Sync
- **Web Admin Dashboard (`web-admin/`)**: Responsive White Liquid Glass dashboard with light/dark mode, Email/Password + Google Sign-In, rate limiting, 30-minute idle timeout, password reset/change, and all 15 management sections (Overview, App Info, Branding, Version Management, Release Notes, Feature Management, Privacy Policy, Terms, Open Source Licenses, Contact Info, Announcements, Maintenance Mode, Config Management/Rollback/Export-Import, Admin Security, and Activity Logs).
- **Offline-First Remote Sync**: Android caches the latest validated Firestore config, open source licenses, config version, and last sync timestamp in DataStore, auto-syncs when connectivity returns, and keeps all calculator, converter, vault, About, policy, and license screens working offline without clearing cached data.
- **Security Rules & Blueprint**: Zero-trust `firestore.rules` (default deny, verified admin-only writes, immutable config history, append-only activity logs) and `firebase-blueprint.json`. See **`WEB_ADMIN_SETUP.md`** for manual Firebase Console steps (enabling Email/Password Auth, adding the admin user, and deploying Hosting/Rules).

## Core Features Preserved
1. Normal Calculator (`BigDecimal` exact engine, history, memory, editable expression, haptics/sound)
2. Scientific Calculator, 8-module Math Lab & Function Graph Plotter
3. 14-Category Unit & Offline-Cached Live Currency Converter (`open.er-api.com`)
4. 11 MIUI-Inspired Special Calculators
5. Secure File Vault (AES-256-GCM, PBKDF2-SHA256, Keystore envelope, recovery code, biometric prompt, private viewers)
6. Privacy-First SAF File Manager
7. Calculation History (Room)
8. Settings V2 & Navigation across all 14 screens

## Build & GitHub Actions
- Build Debug APK: `./gradlew :app:assembleDebug`
- Run Unit Tests: `./gradlew :app:testDebugUnitTest`
- CI Workflow: `.github/workflows/android-debug.yml` restores `debug.keystore` from `debug.keystore.base64` (or falls back to `keytool`) on JDK 21, runs `:app:assembleDebug`, and uploads `app/build/outputs/apk/debug/*.apk`.
