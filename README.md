# Apex Drive & Admin Panel

An Android multi-module project (`talha895/talha-car-`) featuring a 3D OpenGL ES open-world street racing game (`:app`) and a dedicated owner-only management console (`:adminpanel`), backed by Google Sign-In and Firebase Firestore.

---

## Direct APK Downloads (GitHub Releases)

Every push to `main` or `master` (or manual workflow dispatch) runs [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) to build, sign, and publish the APKs automatically:

### Ready-to-Install APKs (Exact Running Build — Google Sign-In Pre-Authorized)
- **Apex Drive (Game APK):** `https://github.com/talha895/talha-car-/releases/latest/download/app-debug.apk`
- **Admin Panel (Owner Console APK):** `https://github.com/talha895/talha-car-/releases/latest/download/admin-panel-debug.apk`

### Signed Release APKs
- **Apex Drive (Release APK):** `https://github.com/talha895/talha-car-/releases/latest/download/app-release.apk`
- **Admin Panel (Release APK):** `https://github.com/talha895/talha-car-/releases/latest/download/admin-panel-release.apk`

> Build artifacts are also uploaded under the **Actions -> Build Release APK -> `release-apks`** workflow run.

---

## Project Modules

| Module | App Name | Application ID | Purpose |
| :--- | :--- | :--- | :--- |
| `:app` | **Apex Drive** | `com.aistudio.apexdrive.rtxqmw` | 3D Open-World Street Racing Game, Garage Customization, Google Sign-In, Cloud Sync, and Top-Up Store |
| `:adminpanel` | **Admin Panel** | `com.aistudio.apexdrive.adminpanel` | Owner-only console to manage 1,000+ players, live events, global/single force sign-out, checkout settings, and top-up order approvals |

---

## Key Features

### Apex Drive (`:app`)
- **Open-World 3D Racing:** Custom OpenGL ES 2.0 renderer, sculpted cars (`D` to `S` tier), paint/refit workshop, upgrades, career cities, PvP duels, dynamic weather, and day/night cycle.
- **Google Sign-In & Multi-Account Safety:** Jetpack `CredentialManager` Google authentication with per-user DataStore scoping so different accounts never share local state.
- **Real-Time Firebase Sync:** Cloud garage, lap records, race history, and live enforcement of single-user or global sign-out timestamps.
- **Privacy-Safe Top-Up Store:** Players pick a coin/diamond pack, pay through the owner's configured `https://` hosted merchant checkout link (without exposing personal phone numbers), and submit a transaction reference ID for verification.

### Admin Panel (`:adminpanel`)
- **Owner-Only Zero-Trust Access:** Firestore security rules (`firestore.rules`) strictly restrict administrative reads/writes and live configuration updates to the verified owner email (`talhasajidh3@gmail.com`).
- **Player Management (1,000+ Accounts):** Search, view stats, grant coins/diamonds/cars, or trigger single/global force sign-out.
- **Live Ops & Checkout Config:** Configure maintenance mode, welcome bonus coins, reward multiplier, announcements, and the hosted checkout store alias, provider label, and `https://` checkout URL.
- **Top-Up Orders Tab:** Inspect `PENDING` orders and approve (atomically crediting player coins and diamonds) or reject them in one tap.

---

## GitHub Actions & Release Signing Setup

The workflow [`.github/workflows/build-apk.yml`](.github/workflows/build-apk.yml) automatically generates a temporary release keystore if repository secrets are not set. For consistent Google Sign-In across updates, add your upload keystore to **GitHub Repository Settings -> Secrets and variables -> Actions**:

1. `KEYSTORE_BASE64`: Base64-encoded `.jks` / `.keystore` file (`base64 -w 0 my-upload-key.jks`)
2. `STORE_PASSWORD`: Keystore password
3. `KEY_PASSWORD`: Key password for alias `upload`

Make sure the **SHA-1** certificate fingerprint of your signing keystore is also added to both Android apps (`com.aistudio.apexdrive.rtxqmw` and `com.aistudio.apexdrive.adminpanel`) in your **Firebase Console -> Project Settings** so Google Sign-In works in release builds.

---

## Local Development

### Prerequisites
- Android Studio / JDK 21
- Android SDK (compileSdk 36, minSdk 24)
- Firebase CLI & Node.js (for running Firestore rules tests locally)

### Build Commands
```bash
# Build Debug APKs
./gradlew :app:assembleDebug :adminpanel:assembleDebug

# Run Core & Physics Unit Tests
./gradlew :app:testDebugUnitTest --tests "com.example.CarPhysicsTest" --tests "com.example.ExampleUnitTest"

# Test Firestore Security Rules with Local Emulator
firebase emulators:exec --only firestore --project demo-test "node --test firestore.test.js"

# Deploy Firestore Security Rules
firebase deploy --only firestore:rules
```
