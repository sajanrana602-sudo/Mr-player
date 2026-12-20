package com.sajanrana.mrplayer.data.repository

import android.content.Context
import android.content.SharedPreferences
import android.util.Base64
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class AdminAuthRepository @Inject constructor(@ApplicationContext context: Context) {
    private val prefs: SharedPreferences = runCatching {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        EncryptedSharedPreferences.create(
            context, "mr_admin_secure", masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
        )
    }.getOrElse { context.getSharedPreferences("mr_admin_secure", Context.MODE_PRIVATE) }

    init {
        if (!prefs.contains(KEY_HASH)) {
            setPassword(DEFAULT_PASSWORD)
        }
        if (!prefs.contains(KEY_USER)) {
            prefs.edit().putString(KEY_USER, DEFAULT_USERNAME).apply()
        }
        if (!prefs.contains(KEY_ANSWER_HASH)) {
            setSecurityAnswer(DEFAULT_ANSWER)
        }
    }

    fun getUsername(): String = prefs.getString(KEY_USER, DEFAULT_USERNAME) ?: DEFAULT_USERNAME

    suspend fun verify(username: String, password: String): Boolean = withContext(Dispatchers.IO) {
        val storedUser = prefs.getString(KEY_USER, DEFAULT_USERNAME) ?: DEFAULT_USERNAME
        if (!storedUser.equals(username.trim(), ignoreCase = true)) return@withContext false
        verifyPassword(password)
    }

    suspend fun verifyPassword(password: String): Boolean = withContext(Dispatchers.IO) {
        val saltString = prefs.getString(KEY_SALT, null) ?: return@withContext false
        val hashString = prefs.getString(KEY_HASH, null) ?: return@withContext false
        val salt = Base64.decode(saltString, Base64.NO_WRAP)
        val expected = Base64.decode(hashString, Base64.NO_WRAP)
        MessageDigest.isEqual(expected, pbkdf2(password, salt))
    }

    suspend fun changeCredentials(oldPassword: String, newUsername: String, newPassword: String): Boolean = withContext(Dispatchers.IO) {
        if (!verifyPassword(oldPassword) || newPassword.length < 6 || newUsername.isBlank()) return@withContext false
        setPassword(newPassword)
        prefs.edit().putString(KEY_USER, newUsername.trim()).apply()
        true
    }

    suspend fun resetPasswordWithSecurityAnswer(answer: String, newUsername: String, newPassword: String): Boolean = withContext(Dispatchers.IO) {
        val saltString = prefs.getString(KEY_ANSWER_SALT, null) ?: return@withContext false
        val hashString = prefs.getString(KEY_ANSWER_HASH, null) ?: return@withContext false
        val salt = Base64.decode(saltString, Base64.NO_WRAP)
        val expected = Base64.decode(hashString, Base64.NO_WRAP)
        val ok = MessageDigest.isEqual(expected, pbkdf2(answer.trim().lowercase(), salt))
        if (!ok || newPassword.length < 6 || newUsername.isBlank()) return@withContext false
        setPassword(newPassword)
        prefs.edit().putString(KEY_USER, newUsername.trim()).apply()
        true
    }

    fun isUsingDefaultPassword(): Boolean {
        val saltString = prefs.getString(KEY_SALT, null) ?: return false
        val hashString = prefs.getString(KEY_HASH, null) ?: return false
        val salt = Base64.decode(saltString, Base64.NO_WRAP)
        val expected = Base64.decode(hashString, Base64.NO_WRAP)
        return MessageDigest.isEqual(expected, pbkdf2(DEFAULT_PASSWORD, salt))
    }

    private fun setPassword(password: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(password, salt)
        prefs.edit()
            .putString(KEY_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    private fun setSecurityAnswer(answer: String) {
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(answer.trim().lowercase(), salt)
        prefs.edit()
            .putString(KEY_ANSWER_SALT, Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString(KEY_ANSWER_HASH, Base64.encodeToString(hash, Base64.NO_WRAP))
            .apply()
    }

    private fun pbkdf2(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, 120_000, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return factory.generateSecret(spec).encoded
    }

    companion object {
        private const val KEY_SALT = "salt"
        private const val KEY_HASH = "hash"
        private const val KEY_USER = "username"
        private const val KEY_ANSWER_SALT = "answer_salt"
        private const val KEY_ANSWER_HASH = "answer_hash"
        const val DEFAULT_USERNAME = "sajanrana602@gmail.com"
        const val DEFAULT_PASSWORD = "sajan12rana"
        const val SECURITY_QUESTION = "Who is your favourite person?"
        const val DEFAULT_ANSWER = "Nisha"
    }
}
