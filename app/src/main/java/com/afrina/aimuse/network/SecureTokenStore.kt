package com.afrina.aimuse.network

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.util.Log
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private const val TOKEN_STORE_PREFS = "afrina_secure_tokens"
private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
private const val KEY_ALIAS = "afrina_connector_aes_gcm_key"
private const val CIPHER_TRANSFORMATION = "AES/GCM/NoPadding"
private const val GCM_TAG_BITS = 128
private const val GCM_IV_BYTES = 12
private const val ENCRYPTED_PREFIX = "v1:"
private const val TAG = "SecureTokenStore"

interface TokenCipher {
    fun encrypt(plaintext: String): String
    fun decrypt(ciphertext: String): String
}

class AndroidKeystoreTokenCipher(
    private val keyAlias: String = KEY_ALIAS
) : TokenCipher {

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        val existing = keyStore.getKey(keyAlias, null) as? SecretKey
        if (existing != null) return existing

        val specBuilder = KeyGenParameterSpec.Builder(
            keyAlias,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .setRandomizedEncryptionRequired(true)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            specBuilder.setUnlockedDeviceRequired(false)
        }

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        keyGen.init(specBuilder.build())
        return keyGen.generateKey()
    }

    override fun encrypt(plaintext: String): String {
        if (plaintext.isBlank()) return ""
        val secretKey = getOrCreateSecretKey()
        val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(iv.size + encrypted.size)
        System.arraycopy(iv, 0, combined, 0, iv.size)
        System.arraycopy(encrypted, 0, combined, iv.size, encrypted.size)
        return ENCRYPTED_PREFIX + Base64.encodeToString(combined, Base64.NO_WRAP)
    }

    override fun decrypt(ciphertext: String): String {
        if (ciphertext.isBlank() || !ciphertext.startsWith(ENCRYPTED_PREFIX)) return ""
        return try {
            val encoded = ciphertext.removePrefix(ENCRYPTED_PREFIX)
            val combined = Base64.decode(encoded, Base64.NO_WRAP)
            if (combined.size <= GCM_IV_BYTES) return ""
            val iv = combined.copyOfRange(0, GCM_IV_BYTES)
            val encrypted = combined.copyOfRange(GCM_IV_BYTES, combined.size)
            val secretKey = getOrCreateSecretKey()
            val cipher = Cipher.getInstance(CIPHER_TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decrypt credential entry", e)
            ""
        }
    }
}

class SecureTokenStore(
    private val prefs: SharedPreferences,
    private val cipher: TokenCipher = AndroidKeystoreTokenCipher()
) {
    constructor(context: Context, cipher: TokenCipher = AndroidKeystoreTokenCipher()) : this(
        prefs = context.applicationContext.getSharedPreferences(TOKEN_STORE_PREFS, Context.MODE_PRIVATE),
        cipher = cipher
    )

    private object Keys {
        const val GITHUB_TOKEN = "enc_github_token"
        const val TELEGRAM_BOT_TOKEN = "enc_telegram_bot_token"
        const val TELEGRAM_CHAT_ID = "enc_telegram_chat_id"
        const val INSTAGRAM_USER_ID = "enc_instagram_user_id"
        const val INSTAGRAM_ACCESS_TOKEN = "enc_instagram_access_token"
    }

    private val _credentials = MutableStateFlow(readCredentials())
    val credentialsFlow: Flow<ConnectorCredentials> = _credentials.asStateFlow()

    fun getCurrentCredentials(): ConnectorCredentials = _credentials.value

    private fun readCredentials(): ConnectorCredentials {
        return ConnectorCredentials(
            githubToken = decryptField(Keys.GITHUB_TOKEN),
            telegramBotToken = decryptField(Keys.TELEGRAM_BOT_TOKEN),
            telegramChatId = decryptField(Keys.TELEGRAM_CHAT_ID),
            instagramUserId = decryptField(Keys.INSTAGRAM_USER_ID),
            instagramAccessToken = decryptField(Keys.INSTAGRAM_ACCESS_TOKEN)
        )
    }

    private fun decryptField(key: String): String {
        val raw = prefs.getString(key, null).orEmpty()
        if (raw.isBlank()) return ""
        return try {
            cipher.decrypt(raw)
        } catch (e: Exception) {
            Log.e(TAG, "Unable to decrypt field $key", e)
            ""
        }
    }

    fun saveCredentials(creds: ConnectorCredentials) {
        prefs.edit().apply {
            putEncrypted(this, Keys.GITHUB_TOKEN, creds.githubToken.trim())
            putEncrypted(this, Keys.TELEGRAM_BOT_TOKEN, creds.telegramBotToken.trim())
            putEncrypted(this, Keys.TELEGRAM_CHAT_ID, creds.telegramChatId.trim())
            putEncrypted(this, Keys.INSTAGRAM_USER_ID, creds.instagramUserId.trim())
            putEncrypted(this, Keys.INSTAGRAM_ACCESS_TOKEN, creds.instagramAccessToken.trim())
        }.apply()
        _credentials.value = ConnectorCredentials(
            githubToken = creds.githubToken.trim(),
            telegramBotToken = creds.telegramBotToken.trim(),
            telegramChatId = creds.telegramChatId.trim(),
            instagramUserId = creds.instagramUserId.trim(),
            instagramAccessToken = creds.instagramAccessToken.trim()
        )
    }

    suspend fun migrateLegacyPlaintextIfNeeded(
        legacyCreds: ConnectorCredentials,
        clearLegacyPlaintext: suspend () -> Unit
    ) {
        val hasLegacy = legacyCreds.githubToken.isNotBlank() ||
            legacyCreds.telegramBotToken.isNotBlank() ||
            legacyCreds.telegramChatId.isNotBlank() ||
            legacyCreds.instagramUserId.isNotBlank() ||
            legacyCreds.instagramAccessToken.isNotBlank()

        if (!hasLegacy) return

        val existing = _credentials.value
        val merged = ConnectorCredentials(
            githubToken = existing.githubToken.ifBlank { legacyCreds.githubToken.trim() },
            telegramBotToken = existing.telegramBotToken.ifBlank { legacyCreds.telegramBotToken.trim() },
            telegramChatId = existing.telegramChatId.ifBlank { legacyCreds.telegramChatId.trim() },
            instagramUserId = existing.instagramUserId.ifBlank { legacyCreds.instagramUserId.trim() },
            instagramAccessToken = existing.instagramAccessToken.ifBlank { legacyCreds.instagramAccessToken.trim() }
        )
        saveCredentials(merged)
        clearLegacyPlaintext()
    }

    private fun putEncrypted(editor: SharedPreferences.Editor, key: String, value: String) {
        if (value.isBlank()) {
            editor.remove(key)
        } else {
            editor.putString(key, cipher.encrypt(value))
        }
    }
}
