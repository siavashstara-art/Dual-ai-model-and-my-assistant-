# Release & Deployment Guide: AFRINA AI MUSE

## Google Play Release Checklist

1. **Package ID**: `com.afrina.aimuse`
2. **Target SDK**: API 36 (Android 15 / 16 Preview)
3. **Min SDK**: API 24 (Android 7.0)
4. **Target Devices**: Optimized for mid-range hardware (Snapdragon 665 / 4 GB RAM)
5. **App Bundle (AAB)**:
   - File: `app/build/outputs/bundle/debug/app-debug.aab`
   - Upload via Google Play Console under **Production** or **Open Testing**.
6. **Continuous Delivery (CI/CD)**:
   - Configured via `.github/workflows/android.yml`.
   - Automatically builds test suite, debug APK, and AAB on every commit.
