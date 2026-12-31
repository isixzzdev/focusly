package com.focusly.app.core.security

import java.net.URI
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Pure JVM-safe security helpers for password hashing, input validation, and URL sanitization.
 * Sensitive device-level secrets are additionally wrapped with Android Keystore AES-GCM in [KeystoreSecretStore].
 */
object SecurityUtils {
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private val EMAIL_REGEX = Regex("^[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}$")

    fun generateSaltBase64(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return Base64.getEncoder().encodeToString(bytes)
    }

    fun hashPassword(password: String, saltBase64: String): String {
        val salt = Base64.getDecoder().decode(saltBase64)
        val spec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
            val hash = factory.generateSecret(spec).encoded
            Base64.getEncoder().encodeToString(hash)
        } finally {
            spec.clearPassword()
        }
    }

    fun verifyPassword(password: String, saltBase64: String, expectedHashBase64: String): Boolean {
        val computed = hashPassword(password, saltBase64)
        return MessageDigest.isEqual(
            computed.toByteArray(Charsets.UTF_8),
            expectedHashBase64.toByteArray(Charsets.UTF_8)
        )
    }

    fun isValidEmail(email: String): Boolean {
        val trimmed = email.trim()
        return trimmed.length in 5..254 && EMAIL_REGEX.matches(trimmed)
    }

    fun validatePassword(password: String): String? = when {
        password.length < 8 -> "Password must be at least 8 characters."
        !password.any { it.isLetter() } -> "Password must include at least one letter."
        !password.any { it.isDigit() } -> "Password must include at least one number."
        else -> null
    }

    fun isSafeHttpsUrl(rawUrl: String, allowLocalHttp: Boolean = true): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty() || trimmed.length > 2048) return false
        return try {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase() ?: return false
            val host = uri.host?.lowercase() ?: return false
            if (scheme == "https") return true
            if (allowLocalHttp && scheme == "http" && host in setOf("localhost", "127.0.0.1", "10.0.2.2")) {
                return true
            }
            false
        } catch (_: Exception) {
            false
        }
    }

    fun sanitizeFilename(name: String): String {
        val cleaned = name.replace(Regex("[^A-Za-z0-9._\\- ]"), "_")
            .replace("..", "_")
            .trim()
        return cleaned.ifBlank { "focusly_export" }.take(80)
    }
}
