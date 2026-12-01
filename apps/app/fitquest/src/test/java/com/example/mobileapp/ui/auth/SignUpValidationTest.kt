package com.example.mobileapp.ui.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * M11 — the signup form's rules, tested without a screen.
 *
 * These are the checks that decide whether a request is spent at all, and they
 * are the ones a user meets most often: an empty field, a mistyped address, two
 * passwords that do not match. Keeping [SignUpValidation] pure means every rule
 * is a one-line assertion here rather than a rendered-compose test, and it
 * means the rules cannot be changed without one of these failing.
 */
class SignUpValidationTest {

    private val email = "newrunner@example.com"
    private val password = "hunter2secret"

    private fun validate(
        email: String = this.email,
        password: String = this.password,
        confirmPassword: String = this.password,
    ) = SignUpValidation.validate(email, password, confirmPassword)

    // ── Empty fields ────────────────────────────────────────────────────────

    @Test
    fun `an empty email is refused`() {
        assertEquals(SignUpFieldError.EmailRequired, validate(email = ""))
    }

    @Test
    fun `a whitespace-only email is refused as missing, not as malformed`() {
        // The distinction the user sees: "enter your email" is a nudge,
        // "that isn't an email" is a complaint about something they did not
        // type. Whitespace is a non-answer, so it reads as missing.
        assertEquals(SignUpFieldError.EmailRequired, validate(email = "   "))
    }

    @Test
    fun `an empty password is refused`() {
        assertEquals(
            SignUpFieldError.PasswordRequired,
            validate(password = "", confirmPassword = ""),
        )
    }

    @Test
    fun `an empty confirmation is refused`() {
        assertEquals(SignUpFieldError.ConfirmRequired, validate(confirmPassword = ""))
    }

    // ── Password rules ──────────────────────────────────────────────────────

    @Test
    fun `a password below the minimum length is refused`() {
        val short = "a".repeat(MIN_PASSWORD_LENGTH - 1)
        assertEquals(
            SignUpFieldError.PasswordTooShort,
            validate(password = short, confirmPassword = short),
        )
    }

    @Test
    fun `a password exactly at the minimum length is accepted`() {
        val exact = "a".repeat(MIN_PASSWORD_LENGTH)
        assertNull(validate(password = exact, confirmPassword = exact))
    }

    @Test
    fun `mismatched passwords are refused`() {
        assertEquals(
            SignUpFieldError.PasswordMismatch,
            validate(password = "hunter2secret", confirmPassword = "hunter2secrez"),
        )
    }

    @Test
    fun `a password is not trimmed, so surrounding spaces are significant`() {
        // Silently stripping spaces would sign the user up with a different
        // password than the one they typed and can see — and the mismatch here
        // is real: those are two different strings.
        assertEquals(
            SignUpFieldError.PasswordMismatch,
            validate(password = " hunter2secret", confirmPassword = "hunter2secret"),
        )
        // The same two strings, compared to themselves, are fine.
        assertNull(validate(password = " hunter2secret ", confirmPassword = " hunter2secret "))
    }

    // ── Address rules ───────────────────────────────────────────────────────

    @Test
    fun `addresses that are not addresses are refused`() {
        for (candidate in listOf(
            "not-an-address",
            "a@b",              // no dotted domain
            "a b@c.d",          // whitespace
            "a@@b.c",           // two at-signs
            "a@b..c",           // empty label
            "@b.c",             // no local part
            "a@.c",             // empty first label
        )) {
            assertEquals(
                "expected $candidate to be refused",
                SignUpFieldError.EmailInvalid,
                validate(email = candidate),
            )
        }
    }

    @Test
    fun `an address is trimmed before it is checked`() {
        // A pasted address routinely arrives with a trailing space. Trimming is
        // the same normalisation the client applies before sending, so what is
        // validated is what is submitted.
        assertNull(validate(email = "  newrunner@example.com  "))
        assertNull(validate(email = "newrunner@example.com "))
    }

    @Test
    fun `ordinary addresses are accepted`() {
        for (candidate in listOf(
            "newrunner@example.com",
            "a.b+tag@sub.example.co.uk",
            "UPPER@EXAMPLE.COM",
            "x@y.zz",
        )) {
            assertNull("expected $candidate to be accepted", validate(email = candidate))
        }
    }

    // ── Ordering ────────────────────────────────────────────────────────────

    @Test
    fun `the email is reported before the password`() {
        // One message at a time, and it is the first thing in the form that is
        // wrong — otherwise the user fixes the password and is then told about
        // the email they typed first.
        assertEquals(
            SignUpFieldError.EmailInvalid,
            validate(email = "nope", password = "", confirmPassword = ""),
        )
    }

    @Test
    fun `the password is reported before the confirmation`() {
        assertEquals(
            SignUpFieldError.PasswordRequired,
            validate(password = "", confirmPassword = "something"),
        )
    }

    // ── A complete form ─────────────────────────────────────────────────────

    @Test
    fun `a well-formed form has no error`() {
        assertNull(validate())
    }

    @Test
    fun `every error carries something to show the user`() {
        // The message is part of the case rather than the screen, so a case
        // added without wording would render an empty error row — a failure the
        // user sees as the app doing nothing.
        val everyCase = listOf(
            SignUpFieldError.EmailRequired,
            SignUpFieldError.EmailInvalid,
            SignUpFieldError.PasswordRequired,
            SignUpFieldError.PasswordTooShort,
            SignUpFieldError.ConfirmRequired,
            SignUpFieldError.PasswordMismatch,
        )

        for (case in everyCase) {
            assertNotNull(case.message)
            assertTrue(
                "${case::class.simpleName} has no message to show",
                case.message.isNotBlank(),
            )
        }
    }
}
