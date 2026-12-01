# Auth UI

## Overview
Provides the authentication and first-run onboarding screens for FitQuest: welcome entry (`WelcomeScreen`), email/password sign-in (`LoginScreen`), Supabase account registration (`SignUpScreen`) with pure client-side form validation (`SignUpValidation`), and the 4-step explorer setup wizard (`OnboardingScreen`).

## Interface
- `WelcomeScreen : Screen` (`WelcomeScreen.kt:WelcomeScreen`): Entry screen with a "Get Started" action that pushes `LoginScreen`.
- `LoginScreen : Screen` (`LoginScreen.kt:LoginScreen`): Email/password sign-in screen backed by `AuthSession.signIn` and `UserProfileRepository`.
- `SignUpScreen : Screen` (`SignUpScreen.kt:SignUpScreen`): Account registration screen posting to Supabase Auth via `AuthSession.signUp`, handling both immediate session creation and email-confirmation notice states.
- `OnboardingScreen : Screen` (`OnboardingScreen.kt:OnboardingScreen`): 4-step onboarding flow covering concept, conquest rules, runtime permissions (`PermissionManager.REQUIRED_PERMISSIONS`), and initial profile setup.
- `internal const val MIN_PASSWORD_LENGTH = 6` (`SignUpValidation.kt:MIN_PASSWORD_LENGTH`): Minimum client-side password length matching Supabase's default policy.
- `internal sealed interface SignUpFieldError` (`SignUpValidation.kt:SignUpFieldError`): Typed validation error cases (`EmailRequired`, `EmailInvalid`, `PasswordRequired`, `PasswordTooShort`, `ConfirmRequired`, `PasswordMismatch`).
- `internal object SignUpValidation` (`SignUpValidation.kt:SignUpValidation`): Pure, Android-free signup form validator exposing `validate(email, password, confirmPassword)`.

## Invariants
- Registration credentials are sent only to Supabase Auth via `AuthSession`; `SignUpScreen` and `LoginScreen` have no direct access to the FitQuest backend client (`SignUpScreen.kt:SignUpScreen`, `LoginScreen.kt:LoginScreen`).
- `SignUpValidation.validate` checks fields in fixed order (email, password, confirmation) and does not trim `password` (`SignUpValidation.kt:SignUpValidation`).
- Both `LoginScreen` and `SignUpScreen` route authenticated sessions to `MainHubScreen` if `profile.isOnboardingCompleted` is true, or `OnboardingScreen` otherwise (`LoginScreen.kt:LoginScreen`, `SignUpScreen.kt:SignUpScreen`).
- `SignUpScreen` disables navigation to `LoginScreen` while a request is in flight and keeps `ConfirmationNotice` on screen until explicitly dismissed (`SignUpScreen.kt:SignUpScreen`).

## Side Effects
- Performs network authentication calls via `AuthSession.signIn` and `AuthSession.signUp` (`LoginScreen.kt:LoginScreen`, `SignUpScreen.kt:SignUpScreen`).
- Requests Android runtime permissions via `ActivityResultContracts.RequestMultiplePermissions` (`OnboardingScreen.kt:OnboardingScreen`).
- Writes user profile, today's quests, and default achievements to local repositories on onboarding completion (`OnboardingScreen.kt:OnboardingScreen`).
- Mutates Voyager navigation stack via `push`, `pop`, and `replaceAll` (`WelcomeScreen.kt:WelcomeScreen`, `LoginScreen.kt:LoginScreen`, `SignUpScreen.kt:SignUpScreen`, `OnboardingScreen.kt:OnboardingScreen`).

## Verification
- Run: `./gradlew :app:testLocalDebugUnitTest` (from `apps/app`)
