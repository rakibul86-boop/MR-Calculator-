# Privacy Policy — MR Calculator

**Effective Date:** December 2026

MR Calculator is designed to be local-first and privacy-respecting.

1. **Local Calculations & History**: All calculations, scientific evaluations, tool outputs, and history entries are processed and stored locally on your device using Room and DataStore. No calculation data is transmitted to external servers.
2. **Secure File Vault**: Files imported into the Secure File Vault are encrypted locally using AES-256-GCM with keys protected by PBKDF2-SHA256 and Android Keystore. MR Calculator never uploads, reads, or backs up your vault files or passwords. Encrypted vault data is excluded from Android Auto Backup and device-to-device transfer.
3. **File Manager Permissions**: The File Manager uses Android's Storage Access Framework (SAF) and Photo Picker. It accesses only the specific files and folders you explicitly choose.
4. **Network Access (Optional)**: Internet permission is used solely when you manually request live currency exchange rates from `open.er-api.com`. Cached rates remain on your device for offline use.
5. **Biometrics**: Optional biometric unlock relies on Android's system `BiometricPrompt`. Biometric templates never leave your device's secure hardware.
6. **Data Deletion**: Deleting a file from the vault securely overwrites and deletes the encrypted local copy. Clearing history or uninstalling the app permanently removes all local data.
