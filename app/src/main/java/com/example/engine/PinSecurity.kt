package com.example.engine

import java.security.MessageDigest

object PinSecurity {
    fun hashPin(pin: String, salt: String = "xclone_pro_local_v1"): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val bytes = digest.digest("$salt:$pin".toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun verifyPin(pin: String, storedHash: String?, salt: String = "xclone_pro_local_v1"): Boolean {
        if (storedHash.isNullOrBlank()) return true
        return hashPin(pin, salt) == storedHash
    }
}
