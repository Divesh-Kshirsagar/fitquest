package com.example.mobileapp.core.auth

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * M11 — the two structural promises registration makes about the password.
 *
 *  1. **It never reaches our backend.** The credential belongs to the identity
 *     provider. FitQuest's API has no endpoint that accepts a password, so a
 *     password arriving there would mean the app had grown a way to send one —
 *     and the way to be sure it has not is to assert that nothing on the signup
 *     path can even name the backend client.
 *  2. **It never reaches a log.** Logs are the one place a secret escapes
 *     without anyone deciding to store it: they go to logcat, to bug reports,
 *     and to whatever is scraping the device.
 *
 * ### What this proves, and what it does not
 *
 * This is a source scan, in the same spirit as `OwnerScopedDaoSourceTest`: it
 * checks the text the compiler sees, so it catches a reference or a log line
 * being *written*. It does not prove anything about data at runtime — a
 * password could still be smuggled to the backend inside some other field, and
 * a log line could be built dynamically. Those are covered by the wire-level
 * assertions in `SupabaseSignUpClientTest`, which reads the actual request body
 * and header set off a real socket. Neither covers the chain alone.
 *
 * ### Why comments are stripped first
 *
 * `SupabaseAuthApi`'s KDoc names `FitQuestApi` precisely to say it is NOT
 * reachable from there. Scanning raw text would fail on that comment — a test
 * that cannot tell documentation from code would punish writing the
 * documentation.
 */
class NoPasswordLeakSourceTest {

    // ── The invariants ──────────────────────────────────────────────────────

    /**
     * The files a signup can pass through, from the form to the wire.
     */
    private val signupPath = listOf(
        "core/auth/SupabaseAuthApi.kt",
        "core/auth/SupabaseAuthClient.kt",
        "core/auth/AuthSession.kt",
        "core/auth/AuthTokens.kt",
        "ui/auth/SignUpScreen.kt",
        "ui/auth/SignUpValidation.kt",
        "ui/auth/LoginScreen.kt",
    )

    /**
     * Every source under the two auth packages, so a new file in either is
     * covered by the log scan without anyone remembering to add it.
     */
    private val authPackages = listOf("core/auth", "ui/auth")

    @Test
    fun `nothing on the signup path can reach the backend client`() {
        val problems = mutableListOf<String>()

        for (file in signupPath) {
            for (name in backendReferencesIn(readSource(file))) {
                problems += "$file references $name"
            }
        }

        assertEquals(
            "The password is the identity provider's credential and must never be " +
                "sendable to our own API — registration belongs on SupabaseAuthApi, " +
                "which has no route there.",
            emptyList<String>(),
            problems,
        )
    }

    @Test
    fun `no auth source logs a password`() {
        val problems = mutableListOf<String>()

        for (directory in authPackages) {
            for (file in sourceFilesIn(directory)) {
                val relative = "$directory/${file.name}"
                for (violation in passwordLeaksInLogging(readSource(relative))) {
                    problems += "$relative $violation"
                }
            }
        }

        assertEquals(
            "A logging call mentions a password. Logs reach logcat, bug reports and " +
                "anything scraping the device — a password must never be written to one.",
            emptyList<String>(),
            problems,
        )
    }

    @Test
    fun `the password is never stored on the session`() {
        // AuthTokens is what gets encrypted and written to disk, and it is what
        // the refresh path round-trips through memory for the life of the
        // process. A password field here would be persisted, not merely held.
        assertEquals(
            "AuthTokens must not carry the password: it is persisted, and a stored " +
                "password is a liability the session has no use for.",
            emptyList<String>(),
            passwordFieldsIn(readSource("core/auth/AuthTokens.kt")),
        )
    }

    // ── The checkers, and proof that they bite ──────────────────────────────

    /** Backend-client names appearing in code (not in a comment) in [source]. */
    private fun backendReferencesIn(source: String): List<String> {
        val code = stripComments(source)
        return BACKEND_NAMES.filter { code.contains(it) }
    }

    /**
     * Declarations in [source] that would store a password on a type.
     *
     * Anchored on the declared NAME rather than on the line merely mentioning a
     * password: `val tokens = session.signIn(email, password)` declares
     * `tokens` and only passes the password through, which is exactly what the
     * sign-in path is supposed to do. Flagging that would make the check
     * unusable and it would be deleted rather than fixed.
     */
    private fun passwordFieldsIn(source: String): List<String> =
        stripComments(source).lines()
            .filter { PASSWORD_DECLARATION.containsMatchIn(it) }
            .map { it.trim() }

    /**
     * Lines containing a logging call that also mention a password.
     *
     * Deliberately blunt. A log line whose prose happens to contain the word
     * "password" trips it too, and that is an acceptable cost: rewording a log
     * line is trivial, and a false negative here is a secret in logcat.
     */
    private fun passwordLeaksInLogging(source: String): List<String> =
        stripComments(source).lines()
            .withIndex()
            .filter { (_, line) -> LOG_CALL.containsMatchIn(line) && mentionsPassword(line) }
            .map { (index, line) -> "line ${index + 1}: ${line.trim()}" }

    private fun mentionsPassword(line: String): Boolean =
        PASSWORD_TOKEN.containsMatchIn(line) && SAFE_IDENTIFIERS.none { line.contains(it) }

    @Test
    fun `the backend-reference checker fails on the shape it was written to catch`() {
        // The check is only meaningful if code that reaches the backend fails
        // it — and only if a COMMENT naming the backend does not, since the
        // KDoc this file was written around names it on purpose.
        assertEquals(
            listOf("FitQuestApi"),
            backendReferencesIn("val api: FitQuestApi = client()"),
        )
        assertEquals(
            emptyList<String>(),
            backendReferencesIn("/** Not reachable: see FitQuestApi. */\nval x = 1"),
        )
    }

    @Test
    fun `the session-field checker fails on the shape it was written to catch`() {
        assertEquals(
            listOf("val password: String,"),
            passwordFieldsIn("data class T(\n    val password: String,\n)"),
        )
        // A use is not a declaration: reading a password is not storing one.
        assertEquals(
            emptyList<String>(),
            passwordFieldsIn("val tokens = session.signIn(email, password)"),
        )
    }

    @Test
    fun `the log checker fails on the shape it was written to catch`() {
        // An invariant that cannot fail on the code it exists to prevent is
        // decoration. Each of these is a real way the secret could be written
        // out, and the checker must reject every one of them.
        val leaking = listOf(
            "Log.d(TAG, \"signup password=\$password\")",
            "Log.e(TAG, \"failed for \$password\")",
            "println(\"confirm=\" + confirmPassword)",
            "System.out.println(confirmPassword)",
        )

        for (line in leaking) {
            assertTrue(
                "the checker did not reject: $line",
                passwordLeaksInLogging(line).isNotEmpty(),
            )
        }
    }

    @Test
    fun `the log checker accepts the logging that is actually there`() {
        // The counterweight: a checker that rejects everything is as useless as
        // one that rejects nothing, and this is the logging the auth package
        // legitimately does.
        val benign = listOf(
            """Log.w(TAG, "account scope control stopped")""",
            """Log.e(TAG, "observer failed to start", e)""",
            """visualTransformation = PasswordVisualTransformation(),""",
            """api.passwordGrant(SupabaseAuthApi.GRANT_PASSWORD, body)""",
        )

        for (line in benign) {
            assertEquals(
                "the checker wrongly rejected: $line",
                emptyList<String>(),
                passwordLeaksInLogging(line),
            )
        }
    }

    // ── Source access ───────────────────────────────────────────────────────

    private fun readSource(relative: String): String {
        val file = resolveSource(relative)
        assertTrue(
            "Could not locate $relative from ${File(".").absolutePath}. This test reads the " +
                "real sources, so failing to find them must not be reported as a pass.",
            file != null,
        )
        return file!!.readText()
    }

    private fun sourceFilesIn(directory: String): List<File> {
        val root = resolveSource(directory)
        assertTrue(
            "Could not locate the $directory package from ${File(".").absolutePath}.",
            root != null,
        )
        val files = root!!.listFiles { f -> f.isFile && f.name.endsWith(".kt") }?.sortedBy { it.name }
        assertTrue("$directory contains no Kotlin sources", !files.isNullOrEmpty())
        return files!!
    }

    /**
     * Walks up from the working directory looking for the module's source root.
     * Gradle unit tests run with the module directory as the working directory;
     * the upward walk covers being launched from the repo root instead.
     */
    private fun resolveSource(relative: String): File? {
        var dir: File? = File(".").absoluteFile
        repeat(6) {
            val candidate = File(dir, "src/main/java/com/example/mobileapp/$relative")
            if (candidate.exists()) return candidate
            dir = dir?.parentFile
        }
        return null
    }

    /**
     * Removes comments while leaving string literals intact.
     *
     * The string handling is not optional: this codebase contains
     * `"https://unconfigured.invalid/auth/v1/"`, and a naive `//` scan would
     * swallow the rest of that line — and, on another line, could swallow the
     * very log statement this test exists to find.
     */
    private fun stripComments(source: String): String {
        val out = StringBuilder(source.length)
        var i = 0
        while (i < source.length) {
            when {
                source.startsWith("//", i) ->
                    while (i < source.length && source[i] != '\n') i++

                source.startsWith("/*", i) -> {
                    val end = source.indexOf("*/", i + 2)
                    i = if (end < 0) source.length else end + 2
                }

                source.startsWith("\"\"\"", i) -> {
                    out.append("\"\"\"").also { i += 3 }
                    while (i < source.length && !source.startsWith("\"\"\"", i)) out.append(source[i++])
                    if (i < source.length) {
                        out.append("\"\"\"")
                        i += 3
                    }
                }

                source[i] == '"' -> {
                    out.append(source[i++])
                    while (i < source.length && source[i] != '"') {
                        if (source[i] == '\\' && i + 1 < source.length) out.append(source[i++])
                        if (i < source.length) out.append(source[i++])
                    }
                    if (i < source.length) out.append(source[i++])
                }

                else -> out.append(source[i++])
            }
        }
        return out.toString()
    }

    private companion object {

        /** Names that would mean the signup path can reach FitQuest's own API. */
        val BACKEND_NAMES = listOf("FitQuestApi", "FitQuestApiClient", "BACKEND_BASE_URL")

        /** A property whose NAME mentions a password, i.e. one that stores it. */
        val PASSWORD_DECLARATION =
            Regex("""^\s*(val|var)\s+\w*password\w*\s*[:=]""", RegexOption.IGNORE_CASE)

        /** Anything that writes text somewhere durable or observable. */
        val LOG_CALL = Regex("""Log\.[dviwe]\(|println\(|print\(|System\.out|Timber\.""")

        /** Any identifier mentioning a password, including `confirmPassword`. */
        val PASSWORD_TOKEN = Regex("""\w*password\w*""", RegexOption.IGNORE_CASE)

        /**
         * Names that match [PASSWORD_TOKEN] but name no secret — a Compose
         * transformation that only decides whether to draw bullets.
         */
        val SAFE_IDENTIFIERS = listOf("PasswordVisualTransformation")
    }
}
