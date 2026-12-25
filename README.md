# MR Calculator

**MR Calculator** is an advanced, offline-capable Android calculator application built with **Kotlin**, **Jetpack Compose**, **Material 3**, **Room**, **DataStore**, and **Android Keystore + AES-256-GCM** encryption.

## Key Features
1. **Normal Calculator**: Exact `BigDecimal` recursive-descent expression parser (no floating-point errors like `0.1+0.2`), editable expression field, live preview, parentheses, percentage, copy/paste, memory (`MC`, `MR`, `M+`, `M-`), continuous calculations, haptic/sound toggles.
2. **Scientific Calculator & Math Lab**: Full trig/inverse/hyperbolic functions (DEG/RAD), roots, logs, factorials, `nPr`/`nCr`, fractions, complex numbers, 2×2 matrices, 3D vectors, statistics, linear/quadratic/cubic equation solvers, numerical derivative & Simpson's rule integral, and an interactive **Function Graph Plotter**.
3. **14-Category Unit & Live Currency Converter**: Length, Weight, Temperature, Area, Volume, Speed, Time, Pressure, Energy, Power, Data Storage, Angle, Frequency, plus Currency (`open.er-api.com` with Room caching and honest Live vs. Cached/Offline status).
4. **11 MIUI-Inspired Special Calculators**: BMI, Age, Date Difference, Discount, GST/Tax, Percentage, Loan, EMI, Investment/SIP, Split Bill, and Numeral System (DEC/BIN/OCT/HEX).
5. **Secure File Vault**: Genuine two-tier **AES-256-GCM** envelope encryption with **PBKDF2WithHmacSHA256** (120,000 iterations), Android Keystore sealing, SHA-256 integrity verification before optional source removal, 24-character Recovery Code & optional Security Question recovery (never bypasses encryption!), cooldown lockout protection, optional Biometric prompt, auto-lock on backgrounding, and private in-app viewers for photos, videos, audio, PDFs, and text documents.
6. **Privacy-First File Manager**: Powered by Android **Storage Access Framework (SAF)** — browse folders/Downloads, search, sort (Name/Date/Size), Grid/List views, info, copy, rename, share, and delete with confirmation.
7. **Calculation History**: Persisted locally via Room with search, date grouping, favorites, copy, reuse, and delete.
8. **Liquid Glass UI & Themes**: Instant System / Light / Dark switching and a dedicated **Liquid Glass Mode ON/OFF** toggle.

## Security Architecture
- Every vault file is encrypted with a fresh 12-byte random IV under a random 256-bit DEK using `AES/GCM/NoPadding`.
- Plaintext vault passwords/PINs are never stored.
- If a user forgets their password, the Recovery Code or Security Question answer genuinely unwraps the DEK and re-wraps it under the new password while preserving all encrypted files.
- Encrypted files reside in private internal storage (`filesDir/vault_encrypted/`) and are excluded from OS cloud backup and device transfer.
- Temporary preview files for video/audio/PDF playback are securely zero-wiped and deleted on close and vault lock.

## Build & Test Instructions
- Open the project root in **Android Studio** (or build via CLI).
- Compile Debug APK: `./gradlew :app:assembleDebug`
- Run Unit Tests: `./gradlew :app:testDebugUnitTest`
- Release APK: configure signing credentials via environment variables (`KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_PASSWORD`) and run `./gradlew :app:assembleRelease`.
