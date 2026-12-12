package com.example.carvo.data.api

import android.content.Context
import android.content.SharedPreferences
import com.example.carvo.BuildConfig

enum class ServerMode(val label: String, val defaultUrl: String) {
    EMULATOR("Android Emülatör", BuildConfig.API_BASE_URL),
    PHYSICAL_LAN("Fiziksel Cihaz (Aynı Wi-Fi)", "http://192.168.1.100:3000/api/"),
    PRODUCTION("Canlı Sunucu (HTTPS)", "https://api.carvo.com/api/")
}

object NetworkConfig {
    private const val PREFS_NAME = "carvo_network_prefs"
    private const val KEY_MODE = "server_mode"
    private const val KEY_URL = "base_url"

    private var prefs: SharedPreferences? = null
    private var currentMode: ServerMode = ServerMode.EMULATOR
    private var currentBaseUrl: String = ServerMode.EMULATOR.defaultUrl

    fun init(context: Context) {
        if (prefs == null) {
            prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val savedMode = prefs?.getString(KEY_MODE, ServerMode.EMULATOR.name)
            currentMode = ServerMode.entries.find { it.name == savedMode } ?: ServerMode.EMULATOR
            val savedUrl = prefs?.getString(KEY_URL, currentMode.defaultUrl)
            currentBaseUrl = normalizeApiUrl(savedUrl ?: currentMode.defaultUrl)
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
            ?.apply()
        RetrofitClient.rebuild(normalized)
    }

    fun normalizeApiUrl(rawUrl: String): String {
        var url = rawUrl.trim()
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "http://$url"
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
