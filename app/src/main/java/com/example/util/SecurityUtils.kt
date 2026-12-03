package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom

object SecurityUtils {

    private val secureRandom = SecureRandom()

    fun generateSalt(byteCount: Int = 16): String {
        val bytes = ByteArray(byteCount)
        secureRandom.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashBytes = digest.digest(input.toByteArray(Charsets.UTF_8))
        return hashBytes.joinToString("") { "%02x".format(it) }
    }

    fun hashPin(pin: String, salt: String = generateSalt()): String {
        val hash = sha256Hex("$salt:$pin")
        return "$salt:$hash"
    }

    fun verifyPin(pin: String, storedHash: String): Boolean {
        val parts = storedHash.split(":")
        if (parts.size != 2) return false
        val salt = parts[0]
        val expectedHex = parts[1]
        val actualHex = sha256Hex("$salt:$pin")
        return MessageDigest.isEqual(
            actualHex.toByteArray(Charsets.UTF_8),
            expectedHex.toByteArray(Charsets.UTF_8)
        )
    }

    fun isValidPin(pin: String): Boolean {
        return pin.length in 4..6 && pin.all { it.isDigit() }
    }

    fun normalizePhone(raw: String): String {
        return raw.trim().replace(" ", "").replace("-", "")
    }

    fun isValidPhone(phone: String): Boolean {
        val normalized = normalizePhone(phone)
        return normalized.matches(Regex("^(\\+?\\d{10,13})$"))
    }
}
