package com.jiro.app.data.auth

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

sealed class SignUpResult {
    data object SignedIn : SignUpResult()
    data object EmailConfirmationRequired : SignUpResult()
}

class SupabaseAuthRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("jiro_secure_auth", Context.MODE_PRIVATE)

    companion object {
        private const val BASE_URL = "https://kkwprxvngxjeerjewrox.supabase.co"
        private const val PUBLISHABLE_KEY = "sb_publishable_xwbZvWHvy40I1eZUWYTmAw_lcHzaWMP"
        private const val KEY_ALIAS = "jiro_supabase_refresh_key"
    }

    suspend fun signUp(fullName: String, email: String, password: String): SignUpResult =
        withContext(Dispatchers.IO) {
            val body = JSONObject()
                .put("email", email.trim())
                .put("password", password)
                .put("data", JSONObject().put("full_name", fullName.trim()))
            val response = post("signup", body)
            if (response.has("access_token") && response.has("refresh_token")) {
                saveSession(response)
                SignUpResult.SignedIn
            } else {
                SignUpResult.EmailConfirmationRequired
            }
        }

    suspend fun signInWithGoogleIdToken(idToken: String, rawNonce: String) = withContext(Dispatchers.IO) {
        val response = post(
            "token?grant_type=id_token",
            JSONObject()
                .put("provider", "google")
                .put("id_token", idToken)
                .put("nonce", rawNonce)
        )
        saveSession(response)
    }

    suspend fun signIn(email: String, password: String) = withContext(Dispatchers.IO) {
        val response = post("token?grant_type=password", JSONObject()
            .put("email", email.trim())
            .put("password", password))
        saveSession(response)
    }

    suspend fun restoreSession(): Boolean = withContext(Dispatchers.IO) {
        val refreshToken = readRefreshToken() ?: return@withContext false
        try {
            val response = post("token?grant_type=refresh_token", JSONObject().put("refresh_token", refreshToken))
            saveSession(response)
            true
        } catch (_: Exception) {
            clearSession()
            false
        }
    }

    suspend fun sendPasswordReset(email: String) = withContext(Dispatchers.IO) {
        post("recover", JSONObject().put("email", email.trim()))
    }

    suspend fun getCurrentUser(): JSONObject = withContext(Dispatchers.IO) {
        val token = prefs.getString("access_token", null)
            ?: throw IllegalStateException("Your session has expired. Please log in again.")
        requestUser("GET", null, token)
    }

    suspend fun updateProfile(fullName: String, username: String): JSONObject = withContext(Dispatchers.IO) {
        val token = prefs.getString("access_token", null)
            ?: throw IllegalStateException("Your session has expired. Please log in again.")
        val attributes = JSONObject().put("full_name", fullName.trim()).put("username", username.trim())
        requestUser("PUT", JSONObject().put("data", attributes), token)
    }

    private fun requestUser(method: String, body: JSONObject?, bearer: String): JSONObject {
        val connection = (URL("$BASE_URL/auth/v1/user").openConnection() as HttpURLConnection).apply {
            requestMethod = method
            connectTimeout = 15_000
            readTimeout = 15_000
            setRequestProperty("apikey", PUBLISHABLE_KEY)
            setRequestProperty("Authorization", "Bearer $bearer")
            setRequestProperty("Accept", "application/json")
            if (body != null) { doOutput = true; setRequestProperty("Content-Type", "application/json") }
        }
        try {
            if (body != null) connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val responseText = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = if (responseText.isBlank()) JSONObject() else JSONObject(responseText)
            if (status !in 200..299) throw IllegalStateException(json.optString("message", "Profile request failed ($status)."))
            return json
        } finally { connection.disconnect() }
    }
    suspend fun signOut() = withContext(Dispatchers.IO) {
        try {
            val accessToken = prefs.getString("access_token", null)
            if (!accessToken.isNullOrBlank()) post("logout", JSONObject(), accessToken)
        } finally {
            clearSession()
        }
    }

    private fun post(path: String, body: JSONObject, bearer: String? = null): JSONObject {
        val connection = (URL("$BASE_URL/auth/v1/$path").openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 15_000
            readTimeout = 15_000
            doOutput = true
            setRequestProperty("apikey", PUBLISHABLE_KEY)
            setRequestProperty("Content-Type", "application/json")
            setRequestProperty("Accept", "application/json")
            if (!bearer.isNullOrBlank()) setRequestProperty("Authorization", "Bearer $bearer")
        }
        try {
            connection.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val status = connection.responseCode
            val stream = if (status in 200..299) connection.inputStream else connection.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() }.orEmpty()
            val json = if (text.isBlank()) JSONObject() else JSONObject(text)
            if (status !in 200..299) {
                val message = json.optString("msg").ifBlank {
                    json.optString("message").ifBlank {
                        json.optString("error_description").ifBlank { json.optString("error", "Request failed ($status)") }
                    }
                }
                throw IllegalStateException(message)
            }
            return json
        } finally {
            connection.disconnect()
        }
    }

    private fun saveSession(response: JSONObject) {
        val access = response.optString("access_token")
        val refresh = response.optString("refresh_token")
        if (access.isBlank() || refresh.isBlank()) throw IllegalStateException("Authentication response did not contain a session.")
        prefs.edit()
            .putString("access_token", access)
            .putString("refresh_token_encrypted", encrypt(refresh))
            .apply()
    }

    private fun readRefreshToken(): String? =
        prefs.getString("refresh_token_encrypted", null)?.let { runCatching { decrypt(it) }.getOrNull() }

    private fun clearSession() {
        prefs.edit().clear().apply()
    }

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }
        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setRandomizedEncryptionRequired(true)
                .build()
        )
        return generator.generateKey()
    }

    private fun encrypt(value: String): String {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
        val encrypted = cipher.doFinal(value.toByteArray(Charsets.UTF_8))
        return Base64.encodeToString(cipher.iv + encrypted, Base64.NO_WRAP)
    }

    private fun decrypt(value: String): String {
        val combined = Base64.decode(value, Base64.NO_WRAP)
        val iv = combined.copyOfRange(0, 12)
        val payload = combined.copyOfRange(12, combined.size)
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(128, iv))
        return String(cipher.doFinal(payload), Charsets.UTF_8)
    }
}
