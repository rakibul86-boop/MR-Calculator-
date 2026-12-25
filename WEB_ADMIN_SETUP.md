# MR Calculator V2 — Web Admin Control System Setup Guide

This project includes a private, responsive **Web Admin Dashboard** in `web-admin/`, hardened **Cloud Firestore Security Rules** (`firestore.rules`), and offline-first remote configuration sync inside the Android app.

> **Transparency Note:** No passwords, Admin SDK private keys, or service-account credentials are committed to this repository. **Email/Password Auth** and **Firebase Hosting** deployment are completed directly in your Firebase Console / CLI.

## Provisioned Firebase Backend
- **Project ID:** `gen-lang-client-0060405430`
- **Firestore Database ID:** `ai-studio-android-mrcalcul-07dcf646-1531-4bda-b742-e738103c46a3`
- **Configured Admin Email:** `rakibul866988747@gmail.com`

## 1. Enable Email/Password Authentication & Create Initial Admin Account
AI Studio provisions Firestore and **Google Sign-In** automatically. To also use **Email & Password** login on the Web Admin Dashboard:
1. Open the [Firebase Console](https://console.firebase.google.com/project/gen-lang-client-0060405430/authentication/providers).
2. Go to **Authentication → Sign-in method** and enable **Email/Password**.
3. Go to **Authentication → Users → Add user**.
4. Add `rakibul866988747@gmail.com` and choose a strong password directly in the console (never commit it to code).
5. Ensure the user's email is verified (`email_verified == true`), or sign in with Google once using the same verified email.
6. Public registration is disabled inside `web-admin/index.html` and blocked by `firestore.rules`.

## 2. Optional: Add Extra Administrators
In Firestore Console under database `ai-studio-android-mrcalcul-07dcf646-1531-4bda-b742-e738103c46a3`:
- Create a document at `/admins/<firebase_auth_uid>` with:
  ```json
  { "email": "extra-admin@example.com", "role": "ADMIN", "enabled": true }
  ```
- Client writes to `/admins` are blocked by `firestore.rules`.

## 3. Deploy the Web Admin Dashboard (`web-admin/`)
Using the Firebase CLI from the repository root:
```bash
firebase login
firebase use gen-lang-client-0060405430
firebase deploy --only hosting,firestore:rules
```
When hosted on Firebase Hosting, `web-admin/app.js` loads your public Firebase web config automatically from `/__/firebase/init.json`.

### Running Locally for Testing
1. Register a Web App in Firebase Console (**Project Settings → General → Your apps → Add Web app**).
2. Serve `web-admin/` with any static HTTP server (e.g., `npx serve web-admin`).
3. Click **Firebase Connection** on the login page and paste only the public Web App config (`apiKey`, `appId`, `authDomain`, `projectId`).

## 4. Verify Firestore Security Rules Locally
```bash
firebase emulators:exec --only firestore --project demo-no-project "node --test firestore.test.js"
```

## 5. Offline-First & Safety Guarantees
- Android caches the latest synced config, version number, last sync date, and open-source licenses in **DataStore**.
- When offline, MR Calculator displays an **Offline (Cached)** indicator and keeps every calculator tool, converter, policy, About page, license list, and encrypted File Vault working without data loss.
- Remote flags never delete, weaken, or upload encrypted File Vault contents.
- Maintenance Mode shows a clear notice banner without locking users out of offline calculations or local files.
