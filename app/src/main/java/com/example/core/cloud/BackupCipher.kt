package com.example.core.cloud

import java.nio.ByteBuffer
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/** Versioned password-encrypted envelope. No password or recovery key leaves the device. */
object BackupCipher {
    const val MAX_PLAINTEXT = 8 * 1024 * 1024
    const val MAX_ENVELOPE = MAX_PLAINTEXT + 64
    private const val ITERATIONS = 600_000
    private val magic = byteArrayOf(80,65,87,66,1)
    private val random = SecureRandom()
    private fun key(password: CharArray, salt: ByteArray): ByteArray {
        require(password.size in 12..128)
        val spec=PBEKeySpec(password,salt,ITERATIONS,256)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } catch (_: java.security.NoSuchAlgorithmException) {
            // API 24/25 fallback, PBKDF2 block 1 (32 requested bytes).
            val bytes=String(password).toByteArray(Charsets.UTF_8)
            try {
                val mac=Mac.getInstance("HmacSHA256")
                mac.init(SecretKeySpec(bytes,"HmacSHA256"))
                var u=mac.doFinal(salt+byteArrayOf(0,0,0,1))
                val out=u.copyOf()
                repeat(ITERATIONS-1) { u=mac.doFinal(u); for(i in out.indices)out[i]=(out[i].toInt() xor u[i].toInt()).toByte() }
                out
            } finally { bytes.fill(0) }
        } finally { spec.clearPassword() }
    }
    fun encrypt(plain:ByteArray,password:CharArray):ByteArray {
        require(plain.isNotEmpty() && plain.size<=MAX_PLAINTEXT)
        val salt=ByteArray(16).also(random::nextBytes);val nonce=ByteArray(12).also(random::nextBytes)
        val header=magic+salt+nonce
        val derived=key(password,salt)
        try {
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE,SecretKeySpec(derived,"AES"),GCMParameterSpec(128,nonce))
            cipher.updateAAD(header)
            return header+cipher.doFinal(plain)
        } finally { derived.fill(0) }
    }
    fun decrypt(data:ByteArray,password:CharArray):ByteArray {
        require(data.size in 50..MAX_ENVELOPE && data.copyOfRange(0,5).contentEquals(magic))
        val salt=data.copyOfRange(5,21);val nonce=data.copyOfRange(21,33);val derived=key(password,salt)
        try {
            val cipher=Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE,SecretKeySpec(derived,"AES"),GCMParameterSpec(128,nonce))
            cipher.updateAAD(data.copyOfRange(0,33))
            return cipher.doFinal(data.copyOfRange(33,data.size)).also{require(it.size<=MAX_PLAINTEXT)}
        } finally { derived.fill(0) }
    }
}
