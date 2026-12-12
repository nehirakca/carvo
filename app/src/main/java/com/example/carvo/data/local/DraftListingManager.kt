package com.example.carvo.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.carvo.data.model.CreateVehicleRequest
import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

data class DraftVehicleListing(
    val id: String = UUID.randomUUID().toString(),
    val request: CreateVehicleRequest,
    val localPhotoUris: List<String> = emptyList(),
    val savedAt: String = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale("tr", "TR")).format(Date()),
    val errorReason: String? = null
)

class DraftListingManager(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("carvo_drafts_prefs", Context.MODE_PRIVATE)
    private val gson = Gson()

    fun getDrafts(): List<DraftVehicleListing> {
        val json = prefs.getString(KEY_DRAFTS, null) ?: return emptyList()
        return try {
            val type = object : TypeToken<List<DraftVehicleListing>>() {}.type
            gson.fromJson(json, type) ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveDraft(
        request: CreateVehicleRequest,
        localPhotoUris: List<String>,
        errorReason: String?
    ): List<DraftVehicleListing> {
        val list = getDrafts().toMutableList()
        list.add(
            0,
            DraftVehicleListing(
                request = request,
                localPhotoUris = localPhotoUris,
                errorReason = errorReason
            )
        )
        persist(list)
        return list
    }

    fun removeDraft(draftId: String): List<DraftVehicleListing> {
        val list = getDrafts().filterNot { it.id == draftId }
        persist(list)
        return list
    }

    private fun persist(list: List<DraftVehicleListing>) {
        prefs.edit().putString(KEY_DRAFTS, gson.toJson(list)).apply()
    }

    companion object {
        private const val KEY_DRAFTS = "draft_listings_json"
    }
}
