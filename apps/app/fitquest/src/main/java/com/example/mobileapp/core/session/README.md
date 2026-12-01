# Session (`core/session`)

## Overview
Process-lifetime account-isolation coordinator and fail-closed guard. Watches `IdentityProvider.subject` and clears in-memory, account-scoped surfaces (`CoachCache`, `LiveCoachStore`, and `ActiveRunAccountScope`) whenever the signed-in account changes or the collector stops.

## Interface
- `AccountScopeCoordinator` ([AccountScopeCoordinator.kt](./AccountScopeCoordinator.kt)): Idempotent `start()` that opens `AccountScopeGuard`, launches an `UNDISPATCHED` collector on `IdentityProvider.subject.distinctUntilChanged()`, and resets account-scoped surfaces on subject transitions or collector completion.
- `AccountScopeGuard` ([AccountScopeGuard.kt](./AccountScopeGuard.kt)): Thread-safe `AtomicBoolean` gate (`isActive()`, `setActive(active)`) that starts closed (`false`).

## Invariants
- `[AccountScopeGuard.kt]`: Fail-closed default — starts `false` so `CoachCache`, `LiveCoachStore`, and `ActiveRunController` refuse to acquire or publish data unless `AccountScopeCoordinator` is actively watching.
- `[AccountScopeCoordinator.kt:start]`: Uses `CoroutineStart.UNDISPATCHED` so the initial reset completes synchronously on the caller's thread before `start()` returns, and `invokeOnCompletion` closes the guard and clears surfaces if the collector ever stops.
- `[AccountScopeCoordinator.kt:onAccountChanged]`: Stops `ActiveRunAccountScope` before clearing `CoachCache` and `LiveCoachStore`; preserves persisted Room rows and checkpoints for the departed account.

## Side Effects
- In-memory & lifecycle mutations: Cancels/abandons active run tracking and clears `CoachCache` and `LiveCoachStore` on account changes.
- Coroutine launch: Launches a process-lifetime collector on the injected `CoroutineScope`.
- Logging: Logs masked subject transitions (`Log.d`) and collector shutdown (`Log.w`) under tag `FitQuestAccount`.

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
