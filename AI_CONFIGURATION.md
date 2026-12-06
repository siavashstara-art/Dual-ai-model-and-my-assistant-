# AI Configuration Guide: AFRINA AI MUSE

## AI Engine Architecture

AFRINA AI MUSE uses Firebase AI Logic (`Firebase.ai`) backed by Google App Check for secure cloud Gemini API access without hardcoded client API keys.

### 1. Cloud Model Configuration
- **Primary Model**: `gemini-4-hydrogen`
  - `ThinkingLevel`: `ThinkingLevel.LOW` (prevents latency spikes).
- **Fallback Model**: `gemini-3.5-flash-lite`
  - `ThinkingLevel`: `ThinkingLevel.MINIMAL` (instant responsive failover).

### 2. App Check Security
App Check debug tokens are initialized in `MainActivity.onCreate()` via `configureAppCheck(this, intent)`. In release builds, reCAPTCHA Enterprise verification is automatically applied.

### 3. Local Neural Fallback Engine
When network connectivity is unavailable or rate limits occur:
- Eastern Muse generates contextual Haute Couture, Gulf beauty, and marketing advice offline.
- Western Muse generates software architecture, Clean Code recommendations, and build optimization plans offline.
