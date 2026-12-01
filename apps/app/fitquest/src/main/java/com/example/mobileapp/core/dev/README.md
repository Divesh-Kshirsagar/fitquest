# Dev (`core/dev`)

## Overview
Synthetic location and step-delta simulators for emulator and desk testing without physical movement or hardware step-counter sensors.

## Interface
- `DevLocationSimulator` ([DevLocationSimulator.kt](./DevLocationSimulator.kt)): Exposes `DEFAULT_WALK_PATH` and `simulateWalk(path, intervalMs): Flow<Location>`.
- `DevStepSimulator` ([DevStepSimulator.kt](./DevStepSimulator.kt)): Exposes `simulateSteps(stepsPerEmission, intervalMs): Flow<Int>`.

## Invariants
- `[DevLocationSimulator.kt:simulateWalk]`, `[DevStepSimulator.kt:simulateSteps]`: Both return infinite cold `Flow`s that emit until the collecting coroutine is cancelled.

## Side Effects
- None

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
