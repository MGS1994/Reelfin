package com.reelfin.android.data

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey
import java.util.UUID

class SessionManager(context: Context) {
    private val appContext = context.applicationContext

    private val prefs: SharedPreferences by lazy {
        runCatching {
            val masterKey = MasterKey.Builder(appContext)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build()
            EncryptedSharedPreferences.create(
                appContext,
                "reelfin_secure_session",
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        }.getOrElse {
            appContext.getSharedPreferences("reelfin_session_fallback", Context.MODE_PRIVATE)
        }
    }

    fun getOrCreateDeviceId(): String {
        val existing = prefs.getString(KEY_DEVICE_ID, null)
        if (!existing.isNullOrBlank()) return existing
        val created = UUID.randomUUID().toString()
        prefs.edit().putString(KEY_DEVICE_ID, created).apply()
        return created
    }

    fun saveSession(session: ServerSession) {
        prefs.edit()
            .putString(KEY_SERVER_URL, session.serverUrl)
            .putString(KEY_SERVER_NAME, session.serverName)
            .putString(KEY_USER_ID, session.userId)
            .putString(KEY_USERNAME, session.username)
            .putString(KEY_ACCESS_TOKEN, session.accessToken)
            .putString(KEY_DEVICE_ID, session.deviceId)
            .putString(KEY_LAST_URL, session.serverUrl)
            .putString(KEY_LAST_USER, session.username)
            .apply()
    }

    fun loadSession(): ServerSession? {
        val serverUrl = prefs.getString(KEY_SERVER_URL, null)
        val userId = prefs.getString(KEY_USER_ID, null)
        val accessToken = prefs.getString(KEY_ACCESS_TOKEN, null)
        if (serverUrl.isNullOrBlank() || userId.isNullOrBlank() || accessToken.isNullOrBlank()) {
            return null
        }
        return ServerSession(
            serverUrl = serverUrl,
            serverName = prefs.getString(KEY_SERVER_NAME, "Jellyfin") ?: "Jellyfin",
            userId = userId,
            username = prefs.getString(KEY_USERNAME, "User") ?: "User",
            accessToken = accessToken,
            deviceId = getOrCreateDeviceId()
        )
    }

    fun clearSession() {
        prefs.edit()
            .remove(KEY_SERVER_URL)
            .remove(KEY_SERVER_NAME)
            .remove(KEY_USER_ID)
            .remove(KEY_USERNAME)
            .remove(KEY_ACCESS_TOKEN)
            .apply()
    }

    fun getLastServerUrl(): String = prefs.getString(KEY_LAST_URL, "") ?: ""

    fun getLastUsername(): String = prefs.getString(KEY_LAST_USER, "") ?: ""

    companion object {
        private const val KEY_SERVER_URL = "server_url"
        private const val KEY_SERVER_NAME = "server_name"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_ACCESS_TOKEN = "access_token"
        private const val KEY_DEVICE_ID = "device_id"
        private const val KEY_LAST_URL = "last_url"
        private const val KEY_LAST_USER = "last_user"
    }
}
