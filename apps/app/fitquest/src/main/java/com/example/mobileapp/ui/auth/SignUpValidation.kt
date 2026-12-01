package com.example.mobileapp.ui.auth

/**
 * The shortest password Supabase's default policy accepts.
 *
 * This mirrors the server's *default*, not its authority: a project can be
 * configured with a longer minimum or with leaked-password protection, and
 * only Supabase can decide. That is why the client check is a courtesy that
 * catches the obvious case without a round trip, and why
 * `SupabaseAuthClient.SignUpOutcome.WeakPassword` still exists — the server's
 * refusal has to be handled whether or not we predicted it.
 */
internal const val MIN_PASSWORD_LENGTH = 6

/**
 * A reason the signup form cannot be submitted, with the sentence to show.
 *
 * One error at a time, and the message lives on the case rather than in the
 * screen, so what the user reads is decided by the same code that decided
 * something was wrong — a screen that re-derives the wording can drift from the
 * rule, and the rule is the part that is tested.
 */
internal sealed interface SignUpFieldError {

    val message: String

    object EmailRequired : SignUpFieldError {
        override val message: String = "Enter your email address."
    }

    object EmailInvalid : SignUpFieldError {
        override val message: String = "That doesn't look like an email address."
    }

    object PasswordRequired : SignUpFieldError {
        override val message: String = "Choose a password."
    }

    object PasswordTooShort : SignUpFieldError {
        override val message: String = "Use at least $MIN_PASSWORD_LENGTH characters."
    }

    object ConfirmRequired : SignUpFieldError {
        override val message: String = "Re-enter your password to confirm it."
    }

    object PasswordMismatch : SignUpFieldError {
        override val message: String = "Those passwords don't match."
    }
}

/**
 * Client-side validation for the signup form.
 *
 * Pure and Android-free on purpose: the rules are the part worth testing, and
 * a screen that can only be exercised by rendering it makes every rule an
 * instrumentation test. The screen calls [validate] and renders whatever comes
 * back.
 *
 * Field order is deliberate — email, then password, then confirmation — so the
 * user is told about the first thing in the form that is wrong rather than
 * whichever check happened to run last.
 */
internal object SignUpValidation {

    /**
     * A pragmatic address shape: one `@`, no whitespace, and a dotted domain.
     *
     * Deliberately not RFC 5322. A fully correct address grammar accepts quoted
     * local parts and bracketed IP literals that no real signup form wants, and
     * the cost of being strict here is that it rejects something supabase would
     * have accepted. The server is the authority; this only catches typing
     * mistakes before spending a request on them.
     */
    private val EMAIL_SHAPE = Regex("""^[^@\s]+@[^@\s.]+(\.[^@\s.]+)+$""")

    /**
     * The first problem with the form, or null when it is ready to submit.
     *
     * [password] is deliberately NOT trimmed. Leading and trailing spaces are
     * legitimate password characters, and silently stripping them would mean
     * signing the user up with a different password than the one they typed and
     * can see.
     */
    fun validate(email: String, password: String, confirmPassword: String): SignUpFieldError? {
        val address = email.trim()
        if (address.isEmpty()) return SignUpFieldError.EmailRequired
        if (!EMAIL_SHAPE.matches(address)) return SignUpFieldError.EmailInvalid

        if (password.isEmpty()) return SignUpFieldError.PasswordRequired
        if (password.length < MIN_PASSWORD_LENGTH) return SignUpFieldError.PasswordTooShort

        if (confirmPassword.isEmpty()) return SignUpFieldError.ConfirmRequired
        if (password != confirmPassword) return SignUpFieldError.PasswordMismatch

        return null
    }
}
