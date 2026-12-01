# TTS (`core/tts`)

## Overview
Native Android Text-to-Speech coaching controller. Listens to `LiveCoachStore.message`, deduplicates and normalizes coaching text via `CoachingSpeechGate`, and speaks new live coaching messages through `TtsSynthesizer` (`AndroidTtsSynthesizer`).

## Interface
- `TtsSynthesizer` ([TtsSynthesizer.kt](./TtsSynthesizer.kt)): Best-effort engine abstraction (`isReady`, `setOnReadyChanged`, `speak(text, flushPrevious)`, `stop()`, `release()`).
- `AndroidTtsSynthesizer` ([AndroidTtsSynthesizer.kt](./AndroidTtsSynthesizer.kt)): Application-context wrapper around `android.speech.tts.TextToSpeech`.
- `CoachingSpeechController` ([CoachingSpeechController.kt](./CoachingSpeechController.kt)): App-scoped coordinator with `enabled`, `start()`, `stop()`, `stopSpeaking()`, and `release()`.
- `CoachingSpeechGate` ([CoachingSpeechGate.kt](./CoachingSpeechGate.kt)): Bounded in-memory deduplication (`recentCapacity = 16`) and markdown-stripping speech normalizer (`decide(response): Decision`, `speechText(response): String?`).

## Invariants
- `[CoachingSpeechController.kt:start]`: Uses `drop(1)` on `LiveCoachStore.message` so a retained message from before subscription is never spoken on startup/reconnect; queues at most one latest-wins `pendingText` while TTS is binding.
- `[CoachingSpeechGate.kt:decide]`: Synchronizes access to its bounded `ArrayDeque`/`HashSet` ring (`recentCapacity = 16`) keyed by `(context_fingerprint, normalizedText)`, suppressing duplicate deliveries in memory without DB persistence.
- `[AndroidTtsSynthesizer.kt]`: Wraps all framework calls in `runCatching` so TTS binding/voice failures never throw or crash callers.

## Side Effects
- Audio & OS service: `[AndroidTtsSynthesizer.kt]` binds `android.speech.tts.TextToSpeech` using `applicationContext` and plays spoken audio (`QUEUE_FLUSH` by default in `CoachingSpeechController`).
- Logging: `[AndroidTtsSynthesizer.kt]` logs init/utterance lifecycle events to `Log.d`/`Log.w` under tag `CoachingTts`.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
