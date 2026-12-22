package com.example.util

import android.content.Context
import android.content.SharedPreferences
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Stores and verifies the Store Owner's 4-6 digit PIN using a per-account random salt
 * and PBKDF2WithHmacSHA256. Prevents unauthorized role escalation on shared counter phones.
 */
class OwnerPinManager internal constructor(
    private val prefs: SharedPreferences
) {
    constructor(context: Context) : this(
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    private val failedAttemptsByUid = mutableMapOf<String, Int>()
    private val lockedUntilByUid = mutableMapOf<String, Long>()

    fun hasPin(userId: String): Boolean = hasPin(userId, DEFAULT_SCOPE)

    fun hasPin(userId: String, businessId: String): Boolean {
        val scope = scopeKey(userId, businessId)
        val salt = prefs.getString(saltKey(scope), null)
        val hash = prefs.getString(hashKey(scope), null)
        if (!salt.isNullOrBlank() && !hash.isNullOrBlank()) return true
        // Fallback only for default workspace if legacy uid-only PIN exists
        if (businessId == DEFAULT_SCOPE) {
            val legSalt = prefs.getString(saltKey(sanitize(userId)), null)
            val legHash = prefs.getString(hashKey(sanitize(userId)), null)
            return !legSalt.isNullOrBlank() && !legHash.isNullOrBlank()
        }
        return false
    }

    fun isValidPinFormat(pin: String): Boolean {
        return pin.length in MIN_PIN_LEN..MAX_PIN_LEN && pin.all { it.isDigit() }
    }

    fun setPin(userId: String, pin: String): Boolean = setPin(userId, DEFAULT_SCOPE, pin)

    fun setPin(userId: String, businessId: String, pin: String): Boolean {
        if (!isValidPinFormat(pin) || userId.isBlank()) return false
        val scope = scopeKey(userId, businessId)
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = deriveHash(pin, salt)
        prefs.edit()
            .putString(saltKey(scope), encodeHex(salt))
            .putString(hashKey(scope), encodeHex(derived))
            .apply()
        failedAttemptsByUid.remove(scope)
        lockedUntilByUid.remove(scope)
        return true
    }

    fun remainingLockoutSeconds(userId: String, nowMs: Long = System.currentTimeMillis()): Int =
        remainingLockoutSeconds(userId, DEFAULT_SCOPE, nowMs)

    fun remainingLockoutSeconds(
        userId: String,
        businessId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        val scope = scopeKey(userId, businessId)
        val until = lockedUntilByUid[scope] ?: return 0
        val remaining = until - nowMs
        if (remaining <= 0L) {
            lockedUntilByUid.remove(scope)
            return 0
        }
        return ((remaining + 999L) / 1000L).toInt()
    }

    fun verifyPin(userId: String, pin: String, nowMs: Long = System.currentTimeMillis()): VerifyResult =
        verifyPin(userId, DEFAULT_SCOPE, pin, nowMs)

    fun verifyPin(
        userId: String,
        businessId: String,
        pin: String,
        nowMs: Long = System.currentTimeMillis()
    ): VerifyResult {
        val scope = scopeKey(userId, businessId)
        if (remainingLockoutSeconds(userId, businessId, nowMs) > 0) {
            return VerifyResult.LockedOut(remainingLockoutSeconds(userId, businessId, nowMs))
        }
        if (!isValidPinFormat(pin)) {
            return recordFailure(scope, nowMs)
        }
        var saltHex = prefs.getString(saltKey(scope), null)
        var hashHex = prefs.getString(hashKey(scope), null)
        if ((saltHex == null || hashHex == null) && businessId == DEFAULT_SCOPE) {
            saltHex = prefs.getString(saltKey(sanitize(userId)), null)
            hashHex = prefs.getString(hashKey(sanitize(userId)), null)
        }
        val finalSaltHex = saltHex ?: return VerifyResult.NotConfigured
        val finalHashHex = hashHex ?: return VerifyResult.NotConfigured

        val salt = decodeHex(finalSaltHex) ?: return VerifyResult.NotConfigured
        val expectedHash = decodeHex(finalHashHex) ?: return VerifyResult.NotConfigured

        val actualHash = deriveHash(pin, salt)
        return if (MessageDigest.isEqual(expectedHash, actualHash)) {
            failedAttemptsByUid.remove(scope)
            lockedUntilByUid.remove(scope)
            VerifyResult.Success
        } else {
            recordFailure(scope, nowMs)
        }
    }

    private fun encodeHex(bytes: ByteArray): String =
        bytes.joinToString(separator = "") { "%02x".format(it) }

    private fun decodeHex(hex: String): ByteArray? {
        if (hex.length % 2 != 0 || hex.isEmpty()) return null
        return runCatching {
            ByteArray(hex.length / 2) { i ->
                hex.substring(i * 2, i * 2 + 2).toInt(16).toByte()
            }
        }.getOrNull()
    }

    private fun recordFailure(scope: String, nowMs: Long): VerifyResult {
        val attempts = (failedAttemptsByUid[scope] ?: 0) + 1
        failedAttemptsByUid[scope] = attempts
        return if (attempts >= MAX_ATTEMPTS) {
            lockedUntilByUid[scope] = nowMs + LOCKOUT_MS
            failedAttemptsByUid[scope] = 0
            VerifyResult.LockedOut((LOCKOUT_MS / 1000L).toInt())
        } else {
            VerifyResult.Invalid(attemptsRemaining = MAX_ATTEMPTS - attempts)
        }
    }

    private fun deriveHash(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, PBKDF2_ITERATIONS, HASH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun sanitize(raw: String): String =
        raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "_")

    private fun scopeKey(userId: String, businessId: String): String =
        "${sanitize(userId)}__${sanitize(businessId.ifBlank { DEFAULT_SCOPE })}"

    private fun saltKey(scope: String) = "pin_salt_$scope"
    private fun hashKey(scope: String) = "pin_hash_$scope"

    sealed interface VerifyResult {
        data object Success : VerifyResult
        data object NotConfigured : VerifyResult
        data class Invalid(val attemptsRemaining: Int) : VerifyResult
        data class LockedOut(val secondsRemaining: Int) : VerifyResult
    }

    companion object {
        private const val PREFS_NAME = "stocklens_owner_pin"
        private const val ALGORITHM = "PBKDF2WithHmacSHA256"
        private const val PBKDF2_ITERATIONS = 10_000
        private const val SALT_BYTES = 16
        private const val HASH_BITS = 256
        private const val MIN_PIN_LEN = 4
        private const val MAX_PIN_LEN = 6
        private const val MAX_ATTEMPTS = 5
        private const val LOCKOUT_MS = 30_000L
        const val DEFAULT_SCOPE = "biz_building"
    }
}
