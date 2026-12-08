package com.fasthometv.launcher

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Almacenamiento cifrado respaldado por Android Keystore (AES-256-GCM)
 * para proteger tokens, URLs internas y secretos de webhooks sin dependencias externas.
 */
object SecureVault {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "fasthometv_master_aes_key"
    private const val PREFS_NAME = "launcher_secure_vault"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey? {
        return try {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            val existing = ks.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry
            if (existing != null) {
                return existing.secretKey
            }
            val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            keyGenerator.init(spec)
            keyGenerator.generateKey()
        } catch (_: Exception) {
            null
        }
    }

    fun putSecret(context: Context, key: String, plainValue: String) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        if (plainValue.isEmpty()) {
            prefs.edit().remove(key).apply()
            return
        }
        val secretKey = getOrCreateKey() ?: return
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey)
            val iv = cipher.iv
            val cipherBytes = cipher.doFinal(plainValue.toByteArray(Charsets.UTF_8))
            val encodedIv = Base64.encodeToString(iv, Base64.NO_WRAP)
            val encodedData = Base64.encodeToString(cipherBytes, Base64.NO_WRAP)
            prefs.edit().putString(key, "$encodedIv:$encodedData").apply()
        } catch (_: Exception) {
        }
    }

    fun getSecret(context: Context, key: String, defaultValue: String = ""): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(key, null)
        if (raw.isNullOrBlank()) {
            // Migración transparente desde preferencias legadas si existieran, eliminando el texto plano
            val legacyPrefs = context.getSharedPreferences("launcher", Context.MODE_PRIVATE)
            if (legacyPrefs.contains(key)) {
                val legacyVal = legacyPrefs.getString(key, defaultValue) ?: defaultValue
                legacyPrefs.edit().remove(key).apply()
                if (legacyVal.isNotEmpty()) {
                    putSecret(context, key, legacyVal)
                }
                return legacyVal
            }
            return defaultValue
        }
        val parts = raw.split(":", limit = 2)
        if (parts.size != 2) return defaultValue
        val secretKey = getOrCreateKey() ?: return defaultValue
        return try {
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        } catch (_: Exception) {
            defaultValue
        }
    }
}

