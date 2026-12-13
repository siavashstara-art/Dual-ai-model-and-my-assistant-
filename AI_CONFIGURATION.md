# AI Configuration Guide: AFRINA AI MUSE

## AI Engine Architecture

AFRINA AI MUSE uses Firebase AI Logic (`Firebase.ai`) backed by Google App Check for cloud Gemini access without client-side hardcoded API keys.

### 1. Cloud Model Configuration & Prompt Isolation
- **Primary Model**: `gemini-4-hydrogen` (`ThinkingLevel.LOW`)
- **Fallback Model**: `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`)
- **System Instruction Channel**: System identity, trilingual style directives, edition lock rules, and relevance-scored character memories (`MemoryContextSelector`, capped at 8 items / 1,200 chars) are sent via the native `systemInstruction` API parameter rather than concatenated with untrusted user text.

### 2. App Check Security (Variant-Split)
`MainActivity.onCreate()` invokes `configureAppCheck(this, intent)` prior to UI composition:
- **`debug` source set**: Uses `debugImplementation(libs.firebase.appcheck.debug)` and installs `DebugAppCheckProviderFactory`.
- **`release` source set**: Zero debug App Check dependency in release APKs; installs `RecaptchaAppCheckProviderFactory` when `recaptcha_site_key` is present.

### 3. Offline Rule-Based Fallback Engine
When offline or when cloud requests encounter non-recoverable errors or timeouts:
- `LocalFallbackProvider` provides deterministic, rule-based Persian, Arabic, and English guidance for **Darya (دریا)** and **Sara (سارا)** with zero network traffic.
