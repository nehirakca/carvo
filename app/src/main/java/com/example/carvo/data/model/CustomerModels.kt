package com.example.carvo.data.model

import com.google.gson.annotations.SerializedName

/**
 * Müşteri (CUSTOMER) Modülü Veri Modelleri.
 * Dosya Sahibi: Nehir Akca (feat/customer-panel)
 */
data class CustomerShowroomResponse(
    @SerializedName("total_active_count") val totalActiveCount: Int = 0,
    @SerializedName("brands") val brands: List<String> = emptyList(),
    @SerializedName("vehicles") val vehicles: List<Vehicle> = emptyList()
)

data class CustomerDashboardSummary(
    @SerializedName("active_showroom_count") val activeShowroomCount: Int = 0,
    @SerializedName("favorites_count") val favoritesCount: Int = 0,
    @SerializedName("upcoming_appointments_count") val upcomingAppointmentsCount: Int = 0,
    @SerializedName("completed_appointments_count") val completedAppointmentsCount: Int = 0,
    @SerializedName("unread_notifications_count") val unreadNotificationsCount: Int = 0
)

data class CustomerFavoritesResponse(
    @SerializedName("favorite_ids") val favoriteIds: List<String> = emptyList(),
    @SerializedName("vehicles") val vehicles: List<Vehicle> = emptyList()
)

data class CustomerCreateAppointmentRequest(
    @SerializedName("vehicle_id") val vehicleId: String? = null,
    @SerializedName("appointment_date") val appointmentDate: String,
    @SerializedName("appointment_time") val appointmentTime: String,
    @SerializedName("type") val type: String = "TEST_DRIVE",
    @SerializedName("notes") val notes: String? = null
)

data class CustomerNotification(
    @SerializedName("id") val id: String,
    @SerializedName("target_role") val targetRole: String? = null,
    @SerializedName("user_id") val userId: String? = null,
    @SerializedName("title") val title: String,
    @SerializedName("message") val message: String,
    @SerializedName("category") val category: String = "INFO",
    @SerializedName("target_route") val targetRoute: String? = null,
    @SerializedName("related_id") val relatedId: String? = null,
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("created_at") val createdAt: String? = null
)


// --- UYGULAMA İÇİ MESAJLAŞMA MODELLERİ (Müşteri <-> Satış Danışmanı) ---

data class MessageThreadSummary(
    @SerializedName("peer_id") val peerId: String,
    @SerializedName("peer_name") val peerName: String,
    @SerializedName("peer_role") val peerRole: String = "CONSULTANT",
    @SerializedName("peer_phone") val peerPhone: String? = null,
    @SerializedName("peer_branch") val peerBranch: String? = null,
    @SerializedName("last_message") val lastMessage: String = "",
    @SerializedName("last_message_at") val lastMessageAt: String = "",
    @SerializedName("unread_count") val unreadCount: Int = 0,
    @SerializedName("vehicle_id") val vehicleId: String? = null
)

data class MessageContactItem(
    @SerializedName("id") val id: String,
    @SerializedName("full_name") val fullName: String,
    @SerializedName("role") val role: String = "CONSULTANT",
    @SerializedName("phone") val phone: String? = null,
    @SerializedName("branch_id") val branchId: String? = null
)

data class MessageThreadsResponse(
    @SerializedName("total_unread") val totalUnread: Int = 0,
    @SerializedName("threads") val threads: List<MessageThreadSummary> = emptyList(),
    @SerializedName("available_contacts") val availableContacts: List<MessageContactItem> = emptyList()
)

data class DirectMessageItem(
    @SerializedName("id") val id: String,
    @SerializedName("sender_id") val senderId: String,
    @SerializedName("receiver_id") val receiverId: String,
    @SerializedName("vehicle_id") val vehicleId: String? = null,
    @SerializedName("content") val content: String,
    @SerializedName("is_read") val isRead: Boolean = false,
    @SerializedName("is_mine") val isMine: Boolean = false,
    @SerializedName("created_at") val createdAt: String = ""
)

data class MessageThreadDetailResponse(
    @SerializedName("peer") val peer: MessageContactItem,
    @SerializedName("messages") val messages: List<DirectMessageItem> = emptyList()
)

data class SendDirectMessageRequest(
    @SerializedName("receiver_id") val receiverId: String,
    @SerializedName("content") val content: String,
    @SerializedName("vehicle_id") val vehicleId: String? = null
)

data class UnreadCountResponse(
    @SerializedName("unread_count") val unreadCount: Int = 0
)


data class TradeInOfferRequest(
    @SerializedName("offer_type") val offerType: String = "SELL",
    @SerializedName("brand") val brand: String,
    @SerializedName("series_model") val seriesModel: String,
    @SerializedName("year") val year: Int,
    @SerializedName("km") val km: Int? = null,
    @SerializedName("fuel_type") val fuelType: String? = "Benzin",
    @SerializedName("transmission") val transmission: String? = "Otomatik",
    @SerializedName("plate") val plate: String? = null,
    @SerializedName("expected_price") val expectedPrice: Double? = null,
    @SerializedName("damage_notes") val damageNotes: String? = null,
    @SerializedName("contact_phone") val contactPhone: String? = null,
    @SerializedName("target_vehicle_label") val targetVehicleLabel: String? = null
)
