# KuyogLive AI Integration Log

## Models, Config & SDK (`AiConfig`, `AiRepository`)
- **Primary SDK**: Firebase AI Logic (`com.google.firebase:firebase-ai` via `Firebase.ai`)
- **App Check**: `AppCheckHelper.kt` initializes Firebase App Check before Compose UI or AI calls (`DebugAppCheckProviderFactory` in debug builds, `RecaptchaAppCheckProviderFactory` in release builds).
- **Centralized Model Config & Failover (`AiConfig.kt`)**:
  - Primary model: `gemini-4-hydrogen` (`ThinkingLevel.LOW`)
  - Fallback model: `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`)
  - Explicit 30-second timeout (`REQUEST_TIMEOUT_MS = 30_000L`, `FALLBACK_TIMEOUT_MS = 30_000L`), exponential backoff on transient HTTP 429/5xx failures, 1-second per-scope rate limiter, and bounded 48-entry response cache.
- **Optional On-Device Key Override**: Users may optionally store a personal Gemini API key in Settings (DataStore Preferences, never hardcoded or committed). When configured, requests use `generativelanguage.googleapis.com` over OkHttp, including SSE streaming (`streamGenerateContent?alt=sse`).

## Capabilities & Structured Schemas
- **Home Companion Chat**: Calm, formal conversation scoped by user preference and selected mascot (`Kuyo` / `Yogi`).
- **Explore GPS, Maps, Tiered Administrative Geofencing & Synchronized Guide Chat (`ExploreRepository`, `ExploreViewModel`, `ExploreMapCard`, `SearchScope`)**:
  - High-accuracy live GPS (`PRIORITY_HIGH_ACCURACY` `getCurrentLocation` + 2s/5m updates while `RESUMED`), accuracy/freshness filtering (`<= 100 m` & `<= 30 s`), and Android `Location.distanceTo` calculations.
  - Tiered administrative geofencing (`SearchScope`: City `CITY`, Province `PROVINCE`, Region `REGION`) with safety caps and progressive expansion.
  - Uses Google Maps Compose + Google Places Nearby Search when `MAPS_API_KEY` is provided, automatically falling back to OpenStreetMap Overpass when blank.
  - Guide Chat receives live lat/lng, accuracy, selected category, radius, and fetched nearby places, returning strict JSON to synchronize map pins and filters.
- **Wellness Exercise Discovery, Equipment-Free Catalog & Workout Session (`WellnessCatalog`, `WellnessViewModel`, `WellnessScreen`)**:
  - 50+ equipment-free exercises with fuzzy search, cardio/strength/mobility categories, and workout timer with stop lifecycle and "Are you tired?" dialog returning to exercise list.
- **Scan & Analyze (`ScanViewModel`, `ScanScreen`)**:
  - Strict schemas for `Identify`, `Diagnose` (with interactive yes/no checks and `whenToSeekHelp`), and `Cook` (ingredients, steps, macros).
  - Never guesses on blurry, dark, or unrecognizable photos (`isClear = false` surfaces `ScanUiState.Unclear` with lighting/distance tips and `Retake`).
  - Supports clarifying follow-up question chips, explicit Save to Room history, Share intent, and Speak/Stop.

## Honest Offline Demo Mode & R8
- **Honest Demo Mode**: When Demo Mode is enabled in Settings, every screen displays `DEMO MODE ACTIVE`. Sample places/exercises work offline, while live Gemini chat/scan features never fabricate fake AI replies and explicitly inform the user.
- **Release Optimization**: Release builds run R8 minification and resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) with tailored `proguard-rules.pro` keep rules.
