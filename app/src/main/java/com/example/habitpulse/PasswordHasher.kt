package com.example.habitpulse.data

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

// PBKDF2 with a random salt per user, so two users with the same password get different hashes
object PasswordHasher {

    private const val ITERATIONS = 100_000
    private const val KEY_LENGTH = 256

    fun newSalt(): String {
        val bytes = ByteArray(16)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hash(password: String, salt: String): String {
        val spec = PBEKeySpec(
            password.toCharArray(),
            Base64.decode(salt, Base64.NO_WRAP),
            ITERATIONS,
            KEY_LENGTH
        )
        val bytes = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA1").generateSecret(spec).encoded
        spec.clearPassword()
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    // MessageDigest.isEqual compares in constant time
    fun matches(password: String, salt: String, storedHash: String): Boolean {
        val attempt = Base64.decode(hash(password, salt), Base64.NO_WRAP)
        val stored = Base64.decode(storedHash, Base64.NO_WRAP)
        return MessageDigest.isEqual(attempt, stored)
    }
}
