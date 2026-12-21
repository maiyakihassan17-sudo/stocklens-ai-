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

    fun hasPin(userId: String): Boolean {
        val salt = prefs.getString(saltKey(userId), null)
        val hash = prefs.getString(hashKey(userId), null)
        return !salt.isNullOrBlank() && !hash.isNullOrBlank()
    }

    fun isValidPinFormat(pin: String): Boolean {
        return pin.length in MIN_PIN_LEN..MAX_PIN_LEN && pin.all { it.isDigit() }
    }

    fun setPin(userId: String, pin: String): Boolean {
        if (!isValidPinFormat(pin) || userId.isBlank()) return false
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        val derived = deriveHash(pin, salt)
        prefs.edit()
            .putString(saltKey(userId), encodeHex(salt))
            .putString(hashKey(userId), encodeHex(derived))
            .apply()
        failedAttemptsByUid.remove(userId)
        lockedUntilByUid.remove(userId)
        return true
    }

    fun remainingLockoutSeconds(userId: String, nowMs: Long = System.currentTimeMillis()): Int {
        val until = lockedUntilByUid[userId] ?: return 0
        val remaining = until - nowMs
        if (remaining <= 0L) {
            lockedUntilByUid.remove(userId)
            return 0
        }
        return ((remaining + 999L) / 1000L).toInt()
    }

    fun verifyPin(userId: String, pin: String, nowMs: Long = System.currentTimeMillis()): VerifyResult {
        if (remainingLockoutSeconds(userId, nowMs) > 0) {
            return VerifyResult.LockedOut(remainingLockoutSeconds(userId, nowMs))
        }
        if (!isValidPinFormat(pin)) {
            return recordFailure(userId, nowMs)
        }
        val saltHex = prefs.getString(saltKey(userId), null) ?: return VerifyResult.NotConfigured
        val hashHex = prefs.getString(hashKey(userId), null) ?: return VerifyResult.NotConfigured

        val salt = decodeHex(saltHex) ?: return VerifyResult.NotConfigured
        val expectedHash = decodeHex(hashHex) ?: return VerifyResult.NotConfigured

        val actualHash = deriveHash(pin, salt)
        return if (MessageDigest.isEqual(expectedHash, actualHash)) {
            failedAttemptsByUid.remove(userId)
            lockedUntilByUid.remove(userId)
            VerifyResult.Success
        } else {
            recordFailure(userId, nowMs)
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

    private fun recordFailure(userId: String, nowMs: Long): VerifyResult {
        val attempts = (failedAttemptsByUid[userId] ?: 0) + 1
        failedAttemptsByUid[userId] = attempts
        return if (attempts >= MAX_ATTEMPTS) {
            lockedUntilByUid[userId] = nowMs + LOCKOUT_MS
            failedAttemptsByUid[userId] = 0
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

    private fun saltKey(userId: String) = "pin_salt_$userId"
    private fun hashKey(userId: String) = "pin_hash_$userId"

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
    }
}
