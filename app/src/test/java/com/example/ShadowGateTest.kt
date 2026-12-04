package com.example

import com.example.data.ShadowGateCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.MessageDigest

class ShadowGateTest {

    @Test
    fun hashPasswordUsesShadowGatePrefixAndSha256Hex() {
        val expected = MessageDigest.getInstance("SHA-256")
            .digest("shadow_gate:atomic".toByteArray(Charsets.UTF_8))
            .joinToString(separator = "") { byte ->
                ((byte.toInt() and 0xFF) + 0x100).toString(16).substring(1)
            }

        val actual = ShadowGateCrypto.hashPassword("atomic")
        assertEquals(64, actual.length)
        assertEquals(expected, actual)
        assertNotEquals(ShadowGateCrypto.hashPassword("other"), actual)
        assertTrue(ShadowGateCrypto.constantTimeEquals(actual, expected))
        assertFalse(ShadowGateCrypto.constantTimeEquals(actual, "wrong"))
    }

    @Test
    fun securityRecordRoundTripsAndValidatesExpiry() {
        val issuedAt = 1_700_000_000_000L
        val username = "Cid Kagenou \"Shadow\" \\01"
        val encoded = ShadowGateCrypto.encodeSecurityRecord(username, issuedAt)

        val parsed = ShadowGateCrypto.parseSecurityRecord(encoded)
        assertNotNull(parsed)
        assertEquals(username, parsed?.username)
        assertEquals(issuedAt, parsed?.issuedAtMillis)
        assertEquals(issuedAt + ShadowGateCrypto.EXPIRY_MS, parsed?.expiresAtMillis)

        // Gültig innerhalb von 30 Tagen (inklusive Grenze)
        assertFalse(ShadowGateCrypto.isSecurityRecordExpired(encoded, issuedAt))
        assertFalse(ShadowGateCrypto.isSecurityRecordExpired(encoded, issuedAt + ShadowGateCrypto.EXPIRY_MS))

        // Abgelaufen nach 30 Tagen + 1 ms
        assertTrue(ShadowGateCrypto.isSecurityRecordExpired(encoded, issuedAt + ShadowGateCrypto.EXPIRY_MS + 1L))

        // Manipulierte Zeitstempel in der Zukunft werden abgelehnt
        assertTrue(ShadowGateCrypto.isSecurityRecordExpired(encoded, issuedAt - 1L))

        // Falscher PC-Bezeichner oder ungültiges Format werden abgelehnt
        val wrongPc = ShadowGateCrypto.encodeSecurityRecord("Shadow", issuedAt, pcId = "other_device")
        assertNull(ShadowGateCrypto.parseSecurityRecord(wrongPc))
        assertTrue(ShadowGateCrypto.isSecurityRecordExpired(wrongPc, issuedAt))
        assertTrue(ShadowGateCrypto.isSecurityRecordExpired(null, issuedAt))
        assertTrue(ShadowGateCrypto.isSecurityRecordExpired("not-valid-base64!", issuedAt))
    }

    @Test
    fun normalizeUserKeyPreventsCollisions() {
        assertNotEquals(
            ShadowGateCrypto.normalizeUserKey("cid 1"),
            ShadowGateCrypto.normalizeUserKey("cid_1")
        )
        assertEquals(
            ShadowGateCrypto.normalizeUserKey("Shadow"),
            ShadowGateCrypto.normalizeUserKey("  shadow  ")
        )
    }
}
