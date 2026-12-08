package com.mryk814.androidkit.network

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * API トークンを Android Keystore の AES-GCM 256bit 鍵で暗号化・復号する。
 * 鍵は端末外へ出ず、平文を SharedPreferences 等へ残さない。
 * 鍵が失われた場合（端末初期化・鍵無効化など）は [decrypt] が `null` を返す。
 *
 * @param keyAlias アプリごとに指定する Android Keystore 上の鍵エイリアス
 */
class TokenCipher(
    private val keyAlias: String = DEFAULT_KEY_ALIAS,
) {
    init {
        require(keyAlias.isNotBlank()) { "keyAlias must not be blank" }
    }

    private fun key(): SecretKey {
        val store = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (store.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        generator.init(
            KeyGenParameterSpec.Builder(
                keyAlias,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build(),
        )
        return generator.generateKey()
    }

    fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION).apply { init(Cipher.ENCRYPT_MODE, key()) }
        val sealed = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return PREFIX + encodeBase64(cipher.iv) + ":" + encodeBase64(sealed)
    }

    fun decrypt(stored: String): String? = runCatching {
        require(stored.startsWith(PREFIX))
        val parts = stored.removePrefix(PREFIX).split(':', limit = 2)
        require(parts.size == 2)
        val iv = Base64.decode(parts[0], Base64.NO_WRAP)
        val sealed = Base64.decode(parts[1], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION).apply {
            init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(GCM_TAG_BITS, iv))
        }
        String(cipher.doFinal(sealed), Charsets.UTF_8)
    }.getOrNull()

    private fun encodeBase64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)

    companion object {
        const val DEFAULT_KEY_ALIAS = "androidkit_api_token_v1"
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val PREFIX = "v1:"
        private const val GCM_TAG_BITS = 128
    }
}
