package com.chriisworkss.pesotrack.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.KeyGenerator
import javax.crypto.Mac
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

class PinVault(context: Context) {
    private val storage = context.getSharedPreferences("pin_verifier", Context.MODE_PRIVATE)
    private val alias = "pesotrack-pin-v1"
    val enabled get() = storage.contains("tag")

    private fun key(create: Boolean): SecretKey {
        val keys = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keys.getKey(alias, null) as? SecretKey)?.let { return it }
        check(create) { "The secure key is unavailable." }
        return KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_HMAC_SHA256, "AndroidKeyStore").run {
            init(KeyGenParameterSpec.Builder(alias, KeyProperties.PURPOSE_SIGN or KeyProperties.PURPOSE_VERIFY).build())
            generateKey()
        }
    }

    private fun tag(pin: String, salt: ByteArray, create: Boolean): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, 180_000, 256)
        val bytes = try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded }
        finally { spec.clearPassword() }
        return try { Mac.getInstance("HmacSHA256").apply { init(key(create)) }.doFinal(bytes) }
        finally { bytes.fill(0) }
    }

    fun set(pin: String) {
        require(Regex("[0-9]{6,12}").matches(pin)) { "Use a PIN of 6–12 digits." }
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val verifier = tag(pin, salt, true)
        check(storage.edit().clear().putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("tag", Base64.encodeToString(verifier, Base64.NO_WRAP)).commit()) { "Could not save the app lock." }
    }

    @Synchronized
    fun verify(pin: String): Boolean {
        require(System.currentTimeMillis() >= storage.getLong("retry", 0)) { "Too many attempts. Try again in 30 seconds." }
        val actual = Base64.decode(storage.getString("tag", ""), Base64.NO_WRAP)
        val salt = Base64.decode(storage.getString("salt", ""), Base64.NO_WRAP)
        val valid = Regex("[0-9]{6,12}").matches(pin) && MessageDigest.isEqual(actual, tag(pin, salt, false))
        val count = if (valid) 0 else storage.getInt("count", 0) + 1
        storage.edit().putInt("count", if (count >= 5) 0 else count)
            .putLong("retry", if (count >= 5) System.currentTimeMillis() + 30_000 else 0).commit()
        return valid
    }

    fun clear() {
        check(storage.edit().clear().commit()) { "Could not remove the app lock." }
    }
}
