# KNART HOMES

**KNART HOMES** is the official Android property marketplace for **Ikot Abasi LGA, Akwa Ibom State, Nigeria**, built with Kotlin, Jetpack Compose, Material Design 3, and Firebase Firestore.

- **Official Application Name:** `KNART HOMES`
- **Current Version:** `1.0.0` (`versionCode` `10000`)
- **Application ID (Package Name):** `com.aistudio.ikothomes.qxmpzk`
- **Supported Android Devices:** Android 7.0 (API 24) through Android 16 (API 36)

---

## Download Android APK

Once you publish a tagged release (for example `v1.0.0`) on GitHub, users can download the official signed APK directly from the **Latest Release** page:

> **[Download Latest KNART HOMES APK (GitHub Releases)](../../releases/latest)**
> *(After pushing to GitHub, you can also share `https://github.com/<YOUR_USERNAME>/<YOUR_REPO>/releases/latest` directly with users.)*

### How to Install on Android
1. Visit this repository on GitHub and open **Releases** (or tap the **Download Latest KNART HOMES APK** link above).
2. Select the latest **KNART HOMES** version (e.g., `v1.0.0`).
3. Scroll down to the **Assets** section and tap **`Knart-Homes-v1.0.0.apk`** to download it.
4. Open the downloaded `.apk` file from your browser downloads or Android File Manager.
5. If Android asks for permission to install apps from your browser or file manager (*"Install unknown apps"*), tap **Settings**, enable **Allow from this source**, return, and tap **Install**.
6. Only install **KNART HOMES** APKs downloaded from the official GitHub Releases page or another trusted distribution channel you control.

---

## Key Features
- **Monochrome Liquid Glass Interface:** High-contrast black/white/grey Material 3 interface supporting Auto, Light, and Dark themes, Reduced Motion, High-Contrast borders, and Compact density.
- **Verified Ikot Abasi LGA Geofencing:** Authoritative 17-vertex Ikot Abasi polygon enforcement across both the app and Firestore security rules covering Ikot Abasi Urban, Ibekwe, Marina Waterfront, Ikpa Ibekwe, Edemeya, Ukpum Ete, Essene, Ukpum Okon, and Okon.
- **Smart Search & Pagination:** Natural-language keyword matching, multi-facet filters (Rent, Sale, Shortlet, Lease, type, community, beds, price, verified status), interactive map explorer, and paginated property cards.
- **Move-In Cost Transparency:** Full itemized pricing breakdown (base price, agency fee, caution deposit, service charge, and total move-in cost) with NGN/USD/GBP conversion.
- **Shortlists & Side-by-Side Comparison:** Save listings to shortlist folders (*Saved*, *Visit this week*, *Maybe later*), attach private notes, and compare up to 3 properties side by side.
- **Enquiries, Viewing Appointments & Notifications:** Message property owners/agents, request and track viewing dates, and view status alerts in the inbox.
- **Listing Wizard & Owner/Admin Consoles:** Multi-step listing creation with saved drafts and Android Photo Picker, owner performance analytics, and admin moderation/reporting tools.
- **Google Sign-In & Cloud Persistence:** Secured via Android Credential Manager and Firebase Firestore.

---

## Build & Distribution Setup (For Maintainers)

### 1. Local APK Builds
Use the included Gradle wrapper (`gradlew`) in the repository root:

```bash
# Debug APK (for local testing; output: app/build/outputs/apk/debug/app-debug.apk)
./gradlew assembleDebug

# Signed Release APK (requires signing environment variables; output: app/build/outputs/apk/release/app-release.apk)
export KEYSTORE_PATH=/path/to/my-upload-key.jks
export STORE_PASSWORD=your_store_password
export KEY_PASSWORD=your_key_password
./gradlew assembleRelease
```

> Note: On a fresh clone, materialize `debug.keystore` before running `./gradlew assembleDebug`:
> ```bash
> base64 -d debug.keystore.base64 > debug.keystore
> ```

### 2. One-Time Release Signing Setup (Required Before Public Release)
**KNART HOMES** uses the `release` signing configuration in `app/build.gradle.kts` (`keyAlias = "upload"`). Do **not** commit your `.jks` keystore or passwords to Git.

1. **Generate an upload keystore** (keep this file backed up safely — losing it prevents future updates from installing over older versions):
   ```bash
   keytool -genkeypair -v \
     -keystore my-upload-key.jks \
     -alias upload \
     -keyalg RSA -keysize 2048 -validity 10000
   ```
2. **Extract your release SHA-1 and SHA-256 fingerprints** and register them in **Firebase Console → Project Settings → Your Android app (`com.aistudio.ikothomes.qxmpzk`)**, then download and commit the updated `app/google-services.json` (or store it in `GOOGLE_SERVICES_JSON_BASE64`) so Google Sign-In works in release builds:
   ```bash
   keytool -list -v -keystore my-upload-key.jks -alias upload
   ```
3. **Encode your keystore as Base64**:
   ```bash
   base64 -w 0 my-upload-key.jks
   ```
4. **Add GitHub Actions Secrets** in your GitHub repository under **Settings → Secrets and variables → Actions**:
   - `RELEASE_KEYSTORE_BASE64`: Base64 output of `my-upload-key.jks`
   - `RELEASE_STORE_PASSWORD`: Keystore password
   - `RELEASE_KEY_PASSWORD`: Key password for alias `upload`
   - *(Optional)* `GOOGLE_SERVICES_JSON_BASE64`: Base64-encoded `app/google-services.json` if you prefer injecting it via secrets instead of committing updates.

---

## Versioning & Future Update Workflow

**KNART HOMES** preserves the application ID (`com.aistudio.ikothomes.qxmpzk`) and signing identity across all releases so users can install new versions directly over existing ones without losing data.

The GitHub Actions workflow (`.github/workflows/build-apk.yml`) automatically maps semantic version tags to increasing Android `versionCode` values (`MAJOR * 10000 + MINOR * 100 + PATCH`):

| Release Tag | `versionName` | `versionCode` | Output APK Filename | Purpose |
|---|---|---|---|---|
| `v1.0.0` | `1.0.0` | `10000` | `Knart-Homes-v1.0.0.apk` | Initial release |
| `v1.0.1` | `1.0.1` | `10001` | `Knart-Homes-v1.0.1.apk` | Small fixes |
| `v1.1.0` | `1.1.0` | `10100` | `Knart-Homes-v1.1.0.apk` | New features |
| `v2.0.0` | `2.0.0` | `20000` | `Knart-Homes-v2.0.0.apk` | Major update |

### Commands to Publish a New Release
1. Commit and push your updates to `main` (this automatically triggers a Debug APK build & artifact upload):
   ```bash
   git add .
   git commit -m "Describe your changes"
   git push origin main
   ```
2. Tag the release and push the tag to trigger the signed Release APK build and automatic GitHub Release:
   ```bash
   git tag -a v1.0.0 -m "KNART HOMES v1.0.0"
   git push origin v1.0.0
   ```
3. Open **Actions** on GitHub to monitor the build, then verify `Knart-Homes-v1.0.0.apk` appears under **Releases** without overwriting any earlier releases.

---

## Troubleshooting
- **"App not installed" / "Package conflicts with an existing package":** Ensure the new APK is signed with the same upload keystore (`my-upload-key.jks`, alias `upload`) as the previously installed release build. If switching from a debug build to a signed release build, uninstall the debug test APK once first.
- **"Install blocked" on Android:** Open **Settings → Apps → Special app access → Install unknown apps** and allow your browser or file manager.
- **Google Sign-In fails on release APK:** Verify the release keystore's SHA-1 and SHA-256 fingerprints are added to Firebase Console for `com.aistudio.ikothomes.qxmpzk` and `app/google-services.json` is updated.
- **GitHub Actions release job fails before compiling:** Confirm `RELEASE_KEYSTORE_BASE64`, `RELEASE_STORE_PASSWORD`, and `RELEASE_KEY_PASSWORD` are set in GitHub Repository Secrets.
