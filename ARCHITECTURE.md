# Architecture Documentation: AFRINA AI MUSE

## Overview

The application follows Modern Android Architecture (Clean Architecture + MVVM) with unidirectional data flow (UDF), explicit repository separation, and reactive `StateFlow` pipelines.

```
UI Layer (Jetpack Compose Screens + PrivacyConsentDialog)
       │
       ▼
ViewModel Layer (AfrinaViewModel + flatMapLatest StateFlow)
       │
       ├──► Repository Layer (data/repository/)
       │     ├─ ChatAndVoiceRepository
       │     ├─ SalonBusinessRepository
       │     ├─ AvatarAndContentRepository
       │     └─ RuntimeInstructionBuilder
       │
       ├──► Security & Network Layer (network/)
       │     ├─ SecureTokenStore (Android Keystore AES-256-GCM)
       │     └─ ExternalAutomationService (GitHub, Telegram, Instagram, Consent DataStore)
       │
       ├──► Data Layer (data/database/ - Room v8, exportSchema = true)
       │     ├─ AfrinaAppDatabase + AfrinaDatabaseMigrations (v1..v8)
       │     └─ AfrinaDao (15 entities: CRM, Ledger, Salons, Memories, Bridal, etc.)
       │
       └──► AI Layer (ai/)
             ├─ GeminiProvider (Firebase AI Logic + native systemInstruction + AppCheckInstaller)
             ├─ MemoryContextSelector (Relevance-scored & char-budgeted context retrieval)
             └─ LocalFallbackProvider (Deterministic offline rule-based assistant)
```

## Key Security & Architectural Guarantees

1. **Non-Destructive Room Migrations**: Schema exported to `/app/schemas` and upgraded via explicit SQL `Migration` objects (`MIGRATION_1_2`..`MIGRATION_7_8`) without destructive drops.
2. **Prompt Injection Defense & Context Budgeting**: Runtime instructions, persona rules, and selected memories are passed via the native `systemInstruction` channel of `Firebase.ai.generativeModel`, isolated from user prompt text.
3. **Variant-Separated App Check**: Debug builds include `firebase-appcheck-debug` via `debugImplementation`; release builds compile only `RecaptchaAppCheckProviderFactory`.
4. **Encrypted Credentials & Closed Backups**: OAuth/PAT/Bot tokens are encrypted at rest via `AndroidKeyStore` (`AES/GCM/NoPadding`), and `allowBackup="false"` prevents cloud leakage of salon CRM/financial records.
