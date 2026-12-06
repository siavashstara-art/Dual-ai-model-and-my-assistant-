# Architecture Documentation: AFRINA AI MUSE

## Overview

The application follows Modern Android Architecture (Clean Architecture + MVVM) with unidirectional data flow (UDF).

```
UI Layer (Jetpack Compose)
       │
       ▼
ViewModel Layer (AfrinaViewModel + StateFlow)
       │
   ┌───┴──────────────────────────────┐
   ▼                                  ▼
Data Layer (Room Database)       AI Layer (AfrinaAiRepository)
 - AICharacterEntity              - GeminiProvider (Firebase AI Logic)
 - CharacterMemoryEntity          - LocalFallbackProvider
 - ConversationEntity             - MediaGenerationProvider
 - MessageEntity
 - AvatarConfigEntity
 - TaskRecordEntity
 - ContentProjectEntity
 - LessonEntity
```

## Key Layers

1. **UI Layer (`ui/screens`, `ui/theme`)**:
   - 100% Jetpack Compose using Material Design 3.
   - Luxury Dark Theme (Deep Black, Champagne Gold, Warm Ivory).
   - Canvas-based custom rendering for 2.5D avatars and live image privacy filtering.
2. **ViewModel Layer (`ui/viewmodel`)**:
   - Manages UI state reactively using Kotlin Coroutines and `StateFlow`.
   - Lifecycle-aware state observation preventing background memory leaks.
3. **AI Layer (`ai/`)**:
   - Provider abstraction via `AIProvider`.
   - `GeminiProvider` utilizing Firebase AI Logic with App Check attestation.
   - `LocalFallbackProvider` offering contextual offline responses.
4. **Data Layer (`data/database/`)**:
   - Local SQLite persistence via Room (`AfrinaAppDatabase`, `AfrinaDao`).
   - Isolated memory records per character to prevent context bleeding.
