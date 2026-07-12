package com.example.service.crypto

import java.security.MessageDigest
import javax.crypto.Cipher
import javax.crypto.spec.SecretKeySpec
import javax.crypto.spec.IvParameterSpec
import java.security.SecureRandom

class CryptoManager {
    // For simplicity in offline direct connect without handshake, we use a shared fixed key derived from a seed.
    // In a full production system, use Diffie-Hellman Key Exchange over the socket.
    private val keyBytes = MessageDigest.getInstance("SHA-256").digest("BlueCallSharedSecret2026".toByteArray())
    private val secretKey = SecretKeySpec(keyBytes, "AES")
    
    // Fixed IV for simplicity since it's real-time voice, or append IV to packets. We'll use fixed IV.
    private val ivBytes = MessageDigest.getInstance("MD5").digest("FixedVoiceIV".toByteArray())
    private val ivSpec = IvParameterSpec(ivBytes)

    fun encrypt(data: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, secretKey, ivSpec)
        return cipher.doFinal(data)
    }

    fun decrypt(data: ByteArray): ByteArray? {
        return try {
            val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
            cipher.init(Cipher.DECRYPT_MODE, secretKey, ivSpec)
            cipher.doFinal(data)
        } catch (e: Exception) {
            null
        }
    }
}
