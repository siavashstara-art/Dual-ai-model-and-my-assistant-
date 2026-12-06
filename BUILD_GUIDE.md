# Build & Packaging Guide: AFRINA AI MUSE

## Prerequisites

- Android SDK API 36 (Minimum API 24)
- JDK 17 or JDK 21
- Gradle 9.x+

## Commands

### 1. Run Unit Tests
```bash
gradle :app:testDebugUnitTest
```

### 2. Assemble Debug APK
```bash
gradle :app:assembleDebug
```
Output:
`app/build/outputs/apk/debug/app-debug.apk`

### 3. Generate Android App Bundle (AAB)
```bash
gradle :app:bundleDebug
```
Output:
`app/build/outputs/bundle/debug/app-debug.aab`

### 4. Release Build Signing Automation
To generate a signed release APK or bundle:
```bash
export KEYSTORE_PATH="/path/to/upload-keystore.jks"
export STORE_PASSWORD="your-keystore-password"
export KEY_PASSWORD="your-key-password"
gradle :app:assembleRelease
gradle :app:bundleRelease
```
