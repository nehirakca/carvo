package com.example.carvo.data.api

import android.content.Context
import android.content.SharedPreferences
import com.example.carvo.BuildConfig

enum class ServerMode(val label: String, val defaultUrl: String) {
    PRODUCTION("Carvo Bulut Sunucu (Render)", BuildConfig.API_BASE_URL),
    EMULATOR("Android Emülatör (Yerel)", "http://10.0.2.2:3000/api/"),
    PHYSICAL_LAN("Yerel Wi-Fi (PC)", "http://192.168.1.108:3000/api/")
}

object NetworkConfig {
    private const val PREFS_NAME = "carvo_network_prefs"
    private const val KEY_MODE = "server_mode"
    private const val KEY_URL = "base_url"
    private const val KEY_CLOUD_MIGRATED_V1 = "cloud_migrated_v1"

    private var prefs: SharedPreferences? = null
    private var currentMode: ServerMode = ServerMode.PRODUCTION
    private var currentBaseUrl: String = ServerMode.PRODUCTION.defaultUrl

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val alreadyMigrated = prefs?.getBoolean(KEY_CLOUD_MIGRATED_V1, false) ?: false

            if (!alreadyMigrated) {
                // Eski yerel kurulumlardan (10.0.2.2 / LAN / api.carvo.com) tek seferlik canlı bulut sunucusuna geçiş
                currentMode = ServerMode.PRODUCTION
                currentBaseUrl = normalizeApiUrl(ServerMode.PRODUCTION.defaultUrl)
                prefs?.edit()
                    ?.putString(KEY_MODE, currentMode.name)
                    ?.putString(KEY_URL, currentBaseUrl)
                    ?.putBoolean(KEY_CLOUD_MIGRATED_V1, true)
                    ?.apply()
            } else {
                val savedMode = prefs?.getString(KEY_MODE, ServerMode.PRODUCTION.name)
                currentMode = ServerMode.entries.find { it.name == savedMode } ?: ServerMode.PRODUCTION
                val savedUrl = prefs?.getString(KEY_URL, currentMode.defaultUrl)
                currentBaseUrl = normalizeApiUrl(savedUrl ?: currentMode.defaultUrl)
            }
        }
    }

    fun getMode(): ServerMode = currentMode

    fun getBaseUrl(): String = currentBaseUrl

    fun getOriginUrl(): String {
        return currentBaseUrl.removeSuffix("/").removeSuffix("/api").trimEnd('/')
    }

    fun setConfig(mode: ServerMode, customUrl: String? = null) {
        val normalized = normalizeApiUrl(customUrl?.takeIf { it.isNotBlank() } ?: mode.defaultUrl)
        currentMode = mode
        currentBaseUrl = normalized
        prefs?.edit()
            ?.putString(KEY_MODE, mode.name)
            ?.putString(KEY_URL, normalized)
            ?.putBoolean(KEY_CLOUD_MIGRATED_V1, true)
            ?.apply()
        RetrofitClient.rebuild(normalized)
    }

    fun normalizeApiUrl(rawUrl: String): String {
        var url = rawUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://$url"
        }
        url = url.trimEnd('/')
        if (!url.endsWith("/api")) {
            url = "$url/api"
        }
        return "$url/"
    }

    fun resolveMediaUrl(path: String?): String? {
        if (path.isNullOrBlank()) return null
        if (path.startsWith("http://") || path.startsWith("https://") ||
            path.startsWith("content://") || path.startsWith("file://")
        ) {
            return path
        }
        val cleanPath = if (path.startsWith("/")) path else "/$path"
        return "${getOriginUrl()}$cleanPath"
    }
}
