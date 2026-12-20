package com.example.core

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object SecurityCrypto {
    private const val PBKDF2_ITERATIONS = 10_000
    private const val KEY_LENGTH_BITS = 256
    private const val CODE_ALPHABET = "23456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private val random = SecureRandom()

    fun generateSalt(): String {
        val bytes = ByteArray(16)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPassword(password: String, saltHex: String): String {
        val salt = saltHex.chunked(2).map { it.toInt(16).toByte() }.toByteArray()
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val hash = factory.generateSecret(spec).encoded
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun verifyPassword(password: String, saltHex: String, expectedHashHex: String): Boolean {
        if (password.isEmpty() || saltHex.isBlank() || expectedHashHex.isBlank()) return false
        val actual = hashPassword(password, saltHex)
        return MessageDigest.isEqual(actual.toByteArray(), expectedHashHex.toByteArray())
    }

    fun generateVerificationCode(): String {
        val suffix = (1..6).map { CODE_ALPHABET[random.nextInt(CODE_ALPHABET.length)] }.joinToString("")
        return "SAP-$suffix"
    }

    fun normalizeMobile(input: String): String =
        input.filter { it.isDigit() }.takeLast(10)

    fun normalizeEmailKey(email: String): String =
        email.trim().lowercase().replace(Regex("[^a-z0-9]"), "_")

    fun isValidMobile(mobile: String): Boolean {
        val digits = mobile.filter { it.isDigit() }
        return digits.length in 10..13
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.length in 5..160 && trimmed.contains("@") && trimmed.contains(".")
    }
}

class AttemptRateLimiter(
    private val maxAttempts: Int = 5,
    private val lockoutDurationMs: Long = 60_000L
) {
    private var failedAttempts = 0
    private var lockedUntilMs = 0L

    fun checkAllowed(nowMs: Long = System.currentTimeMillis()): Result<Unit> {
        if (nowMs < lockedUntilMs) {
            val remainingSec = ((lockedUntilMs - nowMs) / 1000L).coerceAtLeast(1L)
            return Result.failure(IllegalStateException("Too many failed attempts. Please wait ${remainingSec}s and try again."))
        }
        return Result.success(Unit)
    }

    fun recordFailure(nowMs: Long = System.currentTimeMillis()) {
        failedAttempts++
        if (failedAttempts >= maxAttempts) {
            lockedUntilMs = nowMs + lockoutDurationMs
            failedAttempts = 0
        }
    }

    fun reset() {
        failedAttempts = 0
        lockedUntilMs = 0L
    }
}
