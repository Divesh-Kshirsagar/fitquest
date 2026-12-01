package com.example.mobileapp.core.config

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The control that keeps a world-readable Supabase row from becoming a
 * token-exfiltration primitive.
 *
 * Every case here is a value someone could put in that row. What matters is
 * that the ones that must be refused return null rather than throwing, because
 * a refusal has to cost nothing: the previous URL simply stays in force.
 *
 * The two policy shapes below are the two flavours' real configurations:
 * `railway` (https only, allowlisted) and `local` (any host, cleartext allowed).
 */
class BackendUrlPolicyTest {

    private val railway = BackendUrlPolicy(
        allowedHosts = listOf(".up.railway.app"),
        allowInsecureScheme = false,
    )

    private val local = BackendUrlPolicy(
        allowedHosts = emptyList(),
        allowInsecureScheme = true,
    )

    // ── Accepted, and normalized ─────────────────────────────────────────────

    @Test
    fun `an https url on an allowlisted host is accepted`() {
        assertEquals(
            "https://fitquestv1-production.up.railway.app/",
            railway.validate("https://fitquestv1-production.up.railway.app/"),
        )
    }

    @Test
    fun `the trailing slash is normalized to exactly one`() {
        // The result is a Retrofit base URL *and* the input to `coachingWsUrl`.
        // Both append their own paths, so a value with no slash, one slash or
        // four must all come out identical or the two transports disagree.
        val expected = "https://fitquestv1-production.up.railway.app/"
        assertEquals(expected, railway.validate("https://fitquestv1-production.up.railway.app"))
        assertEquals(expected, railway.validate("https://fitquestv1-production.up.railway.app/"))
        assertEquals(expected, railway.validate("https://fitquestv1-production.up.railway.app///"))
    }

    @Test
    fun `surrounding whitespace is trimmed rather than rejected`() {
        // A dashboard cell that was pasted with a trailing newline is a typo,
        // not an attack, and refusing it would look like the feature is broken.
        assertEquals(
            "https://fitquestv1-production.up.railway.app/",
            railway.validate("  https://fitquestv1-production.up.railway.app/  \n"),
        )
    }

    @Test
    fun `a base path is preserved`() {
        assertEquals(
            "https://fitquestv1-production.up.railway.app/gateway/",
            railway.validate("https://fitquestv1-production.up.railway.app/gateway"),
        )
    }

    @Test
    fun `the explicitly named https port is dropped as the default`() {
        // `:443` and no port must normalize identically, or two rows that mean
        // the same server would produce two different base URLs.
        assertEquals(
            "https://fitquestv1-production.up.railway.app/",
            railway.validate("https://fitquestv1-production.up.railway.app:443/"),
        )
    }

    @Test
    fun `the host match is case insensitive`() {
        assertEquals(
            "https://fitquestv1-production.up.railway.app/",
            railway.validate("HTTPS://FitQuestV1-Production.UP.Railway.APP/"),
        )
    }

    // ── Refused: shape ───────────────────────────────────────────────────────

    @Test
    fun `an empty or absent value is not a url`() {
        assertNull(railway.validate(null))
        assertNull(railway.validate(""))
        assertNull(railway.validate("   "))
    }

    @Test
    fun `text that is not a url is refused`() {
        assertNull(railway.validate("not a url"))
        assertNull(railway.validate("/api/v1"))
        assertNull(railway.validate("fitquestv1-production.up.railway.app"))
    }

    @Test
    fun `a non-http scheme is refused`() {
        // None of these has a meaning as a Retrofit base URL, and the first two
        // are how a configuration row would be turned into a local-file read.
        assertNull(railway.validate("file:///etc/hosts"))
        assertNull(railway.validate("javascript:alert(1)"))
        assertNull(railway.validate("ftp://fitquestv1-production.up.railway.app/"))
    }

    @Test
    fun `credentials in the authority are refused`() {
        // OkHttp would turn these into a Basic auth header and send it to
        // whatever host the row named. A backend URL never carries them.
        assertNull(railway.validate("https://user:pass@fitquestv1-production.up.railway.app/"))
        assertNull(railway.validate("https://user@fitquestv1-production.up.railway.app/"))
    }

    @Test
    fun `a query or a fragment is refused`() {
        // Neither has a meaning on a base URL — and both are the shape of a
        // value pasted from somewhere it did not belong.
        assertNull(railway.validate("https://fitquestv1-production.up.railway.app/?redirect=x"))
        assertNull(railway.validate("https://fitquestv1-production.up.railway.app/#frag"))
    }

    // ── Refused: transport security ──────────────────────────────────────────

    @Test
    fun `cleartext is refused in a build that forbids it`() {
        // Android already blocks cleartext in a release build, so adopting this
        // would discard a working https URL in exchange for one that cannot
        // connect at all.
        assertNull(railway.validate("http://fitquestv1-production.up.railway.app/"))
    }

    @Test
    fun `a non-default https port is refused`() {
        // Railway and Supabase publish on 443. A port is legitimate only for a
        // dev backend on the LAN, which is the case `allowInsecureScheme` covers.
        assertNull(railway.validate("https://fitquestv1-production.up.railway.app:8443/"))
    }

    @Test
    fun `cleartext is accepted in a build that allows it`() {
        assertEquals("http://10.0.2.2:8000/", local.validate("http://10.0.2.2:8000/"))
        assertEquals("http://192.168.1.20:8000/", local.validate("http://192.168.1.20:8000"))
    }

    // ── Refused: the allowlist ───────────────────────────────────────────────

    @Test
    fun `a host outside the allowlist is refused`() {
        assertNull(railway.validate("https://evil.example.com/"))
        assertNull(railway.validate("https://fitquestv1-production.up.railway.app.evil.example.com/"))
    }

    @Test
    fun `a suffix entry does not match a host that merely ends with it`() {
        // The dot is part of the entry, so the match has to fall on a real label
        // boundary: `evil-up.railway.app` is a different registrable domain from
        // anything Railway issues, and it must not pass.
        assertNull(railway.validate("https://evil-up.railway.app/"))
        assertNull(railway.validate("https://notrailway.app/"))
    }

    @Test
    fun `a suffix entry does not match the bare registrable domain`() {
        // `.up.railway.app` grants subdomains, not `up.railway.app` itself —
        // which is a wider grant than any of these entries is meant to make.
        assertNull(railway.validate("https://up.railway.app/"))
    }

    @Test
    fun `an exact entry matches only that host`() {
        val customDomain = BackendUrlPolicy(
            allowedHosts = listOf("api.fitquest.example"),
            allowInsecureScheme = false,
        )

        assertEquals("https://api.fitquest.example/", customDomain.validate("https://api.fitquest.example/"))
        assertNull(customDomain.validate("https://evil.fitquest.example/"))
        assertNull(customDomain.validate("https://fitquest.example/"))
    }

    @Test
    fun `blank entries in the list are ignored rather than matching everything`() {
        val withBlanks = BackendUrlPolicy(
            allowedHosts = listOf("", "   ", ".up.railway.app"),
            allowInsecureScheme = false,
        )

        assertEquals(
            "https://fitquestv1-production.up.railway.app/",
            withBlanks.validate("https://fitquestv1-production.up.railway.app/"),
        )
        assertNull(withBlanks.validate("https://evil.example.com/"))
    }

    @Test
    fun `an empty allowlist accepts any host, which is only the local flavour`() {
        // Deliberate: `local` exists to reach a laptop whose address is chosen
        // in .env, and pinning it here would mean editing this list on every
        // network change.
        assertEquals("https://anything.example.com/", local.validate("https://anything.example.com/"))
    }
}
