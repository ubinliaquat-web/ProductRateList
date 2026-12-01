# Product Rate List (Android · Kotlin · Jetpack Compose)

Offline-first price list: Product Name, Company Name, Purchase Rate, Sale Rate, Per Unit / Carton Rate (all PKR).
Room database on the phone, Gmail sign-in, private backup in Google Drive App Data.

## Architecture
UI (Compose) -> MainViewModel -> Room (ProductDao)   [single source of truth, works offline]
                              -> SyncEngine -> DriveBackup (Drive appDataFolder, one JSON file)
SyncWorker (WorkManager) runs SyncEngine when internet is available.

Sync rule: every product has a UUID + updatedAt. Two-way merge, newest edit wins.
Deleted products are kept as hidden tombstones so a deletion also reaches other devices.

## 1. Google OAuth setup (free)
1. Open https://console.cloud.google.com and create a project (e.g. "Product Rate List").
2. APIs & Services > Library > search "Google Drive API" > Enable.
3. APIs & Services > OAuth consent screen (Google Auth Platform > Branding):
   - User type: External. App name: Product Rate List. Add your support email.
   - Data access / Scopes: add `.../auth/drive.appdata` (and email/profile).
   - Audience: while status is "Testing", add every Gmail address that will sign in under "Test users".
     (drive.appdata is a non-sensitive scope, so you can publish to Production without Google verification.)
4. Get your SHA-1 fingerprints:
   - Debug:  `keytool -list -v -keystore ~/.android/debug.keystore -alias androiddebugkey -storepass android -keypass android`
     (Windows: `%USERPROFILE%\.android\debug.keystore`)
   - Release: `keytool -list -v -keystore /path/to/product-rate-list.jks -alias productratelist`
5. Credentials > Create credentials > OAuth client ID > Application type: Android.
   - Package name: `com.productratelist`
   - SHA-1: paste the fingerprint.
   Create ONE Android client for the debug SHA-1 and ONE for the release SHA-1.
   (If you publish via Google Play App Signing, also add the SHA-1 shown in Play Console > App integrity.)
6. No client ID or JSON file goes into the code. Google matches package name + SHA-1 automatically.
   Wait a few minutes after creating the client, then test.

## 2. Build and run
1. Install Android Studio (latest stable). File > Open > select this folder. Let Gradle sync.
2. Run on a phone/emulator with Google Play services (emulator image must say "Google Play").

## 3. Signed release APK
1. Create a keystore (once, keep it and its passwords safe forever):
   `keytool -genkeypair -v -keystore product-rate-list.jks -alias productratelist -keyalg RSA -keysize 2048 -validity 10000`
2. Copy `keystore.properties.example` to `keystore.properties` and fill in the path, passwords and alias.
3. Command line: `./gradlew assembleRelease` -> `app/build/outputs/apk/release/app-release.apk` (already signed).
   Or Android Studio: Build > Generate Signed App Bundle / APK > APK > choose the .jks > release.
4. Add the release SHA-1 (step 4/5 above) so Google Sign-In works in the release APK.
5. Install: `adb install app/build/outputs/apk/release/app-release.apk`

Gradle wrapper note: gradle-wrapper.properties is included (Gradle 8.9). Android Studio downloads Gradle itself;
for `./gradlew` on the command line run `gradle wrapper` once or use Android Studio's terminal.

## Cloud build with GitHub Actions (no computer needed)
Workflow: `.github/workflows/build.yml`. On every push it builds `app-debug.apk`, uploads it as an
Actions artifact, and attaches it to the "debug-latest" release (direct .apk download).
The workflow installs Gradle 8.9 itself, so no gradle-wrapper.jar is required. If you upload only the ZIP
to the repository root, the workflow unzips and builds it automatically.
Debug builds use the fixed key `app/debug.keystore` so the SHA-1 never changes. Register that SHA-1 in your
Google Cloud Android OAuth client (the run page prints it). This key is for debug builds only.
