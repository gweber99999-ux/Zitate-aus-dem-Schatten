package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.security.MessageDigest

private val Context.shadowGateDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "shadow_gate_security"
)

data class ShadowGateSession(
    val username: String,
    val issuedAtMillis: Long,
    val expiresAtMillis: Long
) {
    fun remainingDays(nowMillis: Long = System.currentTimeMillis()): Int {
        val diff = (expiresAtMillis - nowMillis).coerceAtLeast(0L)
        return ((diff + 86_399_999L) / 86_400_000L).toInt()
    }
}

sealed interface ShadowGateAuthResult {
    data class Success(val session: ShadowGateSession) : ShadowGateAuthResult
    data class Error(val message: String) : ShadowGateAuthResult
}

object ShadowGateCrypto {
    const val PC_ID = "android"
    const val EXPIRY_MS = 2_592_000_000L // 30 Tage

    fun normalizeUserKey(username: String): String =
        username.trim().lowercase().toByteArray(Charsets.UTF_8).joinToString(separator = "") { byte ->
            ((byte.toInt() and 0xFF) + 0x100).toString(16).substring(1)
        }

    fun hashPassword(password: String): String {
        val input = "shadow_gate:$password".toByteArray(Charsets.UTF_8)
        val digest = MessageDigest.getInstance("SHA-256").digest(input)
        return digest.joinToString(separator = "") { byte ->
            ((byte.toInt() and 0xFF) + 0x100).toString(16).substring(1)
        }
    }

    fun constantTimeEquals(a: String, b: String): Boolean =
        MessageDigest.isEqual(
            a.toByteArray(Charsets.UTF_8),
            b.toByteArray(Charsets.UTF_8)
        )

    fun encodeSecurityRecord(username: String, timestampMs: Long, pcId: String = PC_ID): String {
        val safeUser = username.replace("\\", "\\\\").replace("\"", "\\\"")
        val safePc = pcId.replace("\\", "\\\\").replace("\"", "\\\"")
        val json = """{"pc":"$safePc","t":$timestampMs,"u":"$safeUser"}"""
        return encodeBase64(json.toByteArray(Charsets.UTF_8))
    }

    fun parseSecurityRecord(raw: String?): ShadowGateSession? {
        if (raw.isNullOrBlank()) return null
        return try {
            val decoded = decodeBase64(raw).toString(Charsets.UTF_8)
            val pc = extractJsonString(decoded, "pc") ?: return null
            val t = extractJsonLong(decoded, "t") ?: return null
            val u = extractJsonString(decoded, "u")?.takeIf { it.isNotBlank() } ?: return null
            if (pc != PC_ID || t <= 0L) return null
            ShadowGateSession(
                username = u,
                issuedAtMillis = t,
                expiresAtMillis = t + EXPIRY_MS
            )
        } catch (_: Exception) {
            null
        }
    }

    fun isSecurityRecordExpired(raw: String?, nowMillis: Long = System.currentTimeMillis()): Boolean {
        val parsed = parseSecurityRecord(raw) ?: return true
        return (nowMillis - parsed.issuedAtMillis) > EXPIRY_MS || nowMillis < parsed.issuedAtMillis
    }

    private fun extractJsonString(json: String, key: String): String? {
        val regex = Regex(""""$key"\s*:\s*"((?:\\.|[^"\\])*)"""")
        val match = regex.find(json) ?: return null
        return match.groupValues[1]
            .replace("\\\"", "\"")
            .replace("\\\\", "\\")
    }

    private fun extractJsonLong(json: String, key: String): Long? {
        val regex = Regex(""""$key"\s*:\s*(\d+)""")
        return regex.find(json)?.groupValues?.getOrNull(1)?.toLongOrNull()
    }

    private const val BASE64_ALPHABET =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789+/"

    private fun encodeBase64(bytes: ByteArray): String {
        if (bytes.isEmpty()) return ""
        val sb = StringBuilder(((bytes.size + 2) / 3) * 4)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xFF
            val hasB1 = i + 1 < bytes.size
            val hasB2 = i + 2 < bytes.size
            val b1 = if (hasB1) bytes[i + 1].toInt() and 0xFF else 0
            val b2 = if (hasB2) bytes[i + 2].toInt() and 0xFF else 0

            val triple = (b0 shl 16) or (b1 shl 8) or b2
            sb.append(BASE64_ALPHABET[(triple shr 18) and 0x3F])
            sb.append(BASE64_ALPHABET[(triple shr 12) and 0x3F])
            sb.append(if (hasB1) BASE64_ALPHABET[(triple shr 6) and 0x3F] else '=')
            sb.append(if (hasB2) BASE64_ALPHABET[triple and 0x3F] else '=')
            i += 3
        }
        return sb.toString()
    }

    private fun decodeBase64(encoded: String): ByteArray {
        val clean = encoded.trim()
        require(clean.length % 4 == 0) { "Invalid Base64 length" }
        val out = ArrayList<Byte>((clean.length * 3) / 4)
        var i = 0
        while (i < clean.length) {
            val c0 = decodeChar(clean[i])
            val c1 = decodeChar(clean[i + 1])
            val c2Char = clean[i + 2]
            val c3Char = clean[i + 3]
            val c2 = if (c2Char == '=') 0 else decodeChar(c2Char)
            val c3 = if (c3Char == '=') 0 else decodeChar(c3Char)
            val triple = (c0 shl 18) or (c1 shl 12) or (c2 shl 6) or c3
            out.add(((triple shr 16) and 0xFF).toByte())
            if (c2Char != '=') out.add(((triple shr 8) and 0xFF).toByte())
            if (c3Char != '=') out.add((triple and 0xFF).toByte())
            i += 4
        }
        return out.toByteArray()
    }

    private fun decodeChar(c: Char): Int {
        val idx = BASE64_ALPHABET.indexOf(c)
        require(idx >= 0) { "Invalid Base64 char" }
        return idx
    }
}

class ShadowGateRepository(context: Context) {
    private val dataStore = context.applicationContext.shadowGateDataStore

    private object Keys {
        val KEY_DAT = stringPreferencesKey("key_dat")
        const val USER_HASH_PREFIX = "user_hash_"
        const val USER_NAME_PREFIX = "user_display_"
    }

    val activeSessionFlow: Flow<ShadowGateSession?> = dataStore.data.map { prefs ->
        val raw = prefs[Keys.KEY_DAT]
        if (ShadowGateCrypto.isSecurityRecordExpired(raw)) null
        else ShadowGateCrypto.parseSecurityRecord(raw)
    }

    val hasAnyAccountFlow: Flow<Boolean> = dataStore.data.map { prefs ->
        prefs.asMap().keys.any { it.name.startsWith(Keys.USER_HASH_PREFIX) }
    }

    suspend fun register(username: String, password: String): ShadowGateAuthResult {
        val cleanUser = username.trim()
        if (cleanUser.length !in 2..30) {
            return ShadowGateAuthResult.Error("Der Benutzername muss 2 bis 30 Zeichen lang sein.")
        }
        if (!cleanUser.all { it.isLetterOrDigit() || it == '_' || it == '-' || it == ' ' }) {
            return ShadowGateAuthResult.Error("Bitte nur Buchstaben, Zahlen, Leerzeichen, _ oder - verwenden.")
        }
        if (password.length < 4) {
            return ShadowGateAuthResult.Error("Das Passwort muss mindestens 4 Zeichen lang sein.")
        }

        val normalizedKey = ShadowGateCrypto.normalizeUserKey(cleanUser)
        val hashKey = stringPreferencesKey("${Keys.USER_HASH_PREFIX}$normalizedKey")
        val displayKey = stringPreferencesKey("${Keys.USER_NAME_PREFIX}$normalizedKey")

        val existing = dataStore.data.first()[hashKey]
        if (existing != null) {
            return ShadowGateAuthResult.Error("Dieser Schatten-Name existiert bereits. Bitte melde dich an.")
        }

        val passwordHash = ShadowGateCrypto.hashPassword(password)
        val now = System.currentTimeMillis()
        val encodedRecord = ShadowGateCrypto.encodeSecurityRecord(cleanUser, now)

        dataStore.edit { prefs ->
            prefs[hashKey] = passwordHash
            prefs[displayKey] = cleanUser
            prefs[Keys.KEY_DAT] = encodedRecord
        }

        return ShadowGateAuthResult.Success(
            ShadowGateSession(
                username = cleanUser,
                issuedAtMillis = now,
                expiresAtMillis = now + ShadowGateCrypto.EXPIRY_MS
            )
        )
    }

    suspend fun login(username: String, password: String): ShadowGateAuthResult {
        val cleanUser = username.trim()
        if (cleanUser.isEmpty() || password.isEmpty()) {
            return ShadowGateAuthResult.Error("Bitte Benutzername und Passwort eingeben.")
        }

        val normalizedKey = ShadowGateCrypto.normalizeUserKey(cleanUser)
        val hashKey = stringPreferencesKey("${Keys.USER_HASH_PREFIX}$normalizedKey")
        val displayKey = stringPreferencesKey("${Keys.USER_NAME_PREFIX}$normalizedKey")

        val prefs = dataStore.data.first()
        val storedHash = prefs[hashKey]
        val storedDisplay = prefs[displayKey] ?: cleanUser

        if (storedHash == null) {
            return ShadowGateAuthResult.Error("Unbekannter Benutzername. Registriere zuerst ein Konto.")
        }

        val candidateHash = ShadowGateCrypto.hashPassword(password)
        if (!ShadowGateCrypto.constantTimeEquals(storedHash, candidateHash)) {
            return ShadowGateAuthResult.Error("Falsches Passwort für das Schatten-Tor.")
        }

        val now = System.currentTimeMillis()
        val encodedRecord = ShadowGateCrypto.encodeSecurityRecord(storedDisplay, now)
        dataStore.edit { mutablePrefs ->
            mutablePrefs[Keys.KEY_DAT] = encodedRecord
        }

        return ShadowGateAuthResult.Success(
            ShadowGateSession(
                username = storedDisplay,
                issuedAtMillis = now,
                expiresAtMillis = now + ShadowGateCrypto.EXPIRY_MS
            )
        )
    }

    suspend fun logout() {
        dataStore.edit { prefs ->
            prefs.remove(Keys.KEY_DAT)
        }
    }

}
