package com.example.model

import androidx.annotation.Keep
import com.example.geo.IkotAbasiGeofence
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class CurrencyDisplay(val code: String, val symbol: String, val ngnRate: Double) {
    NGN("NGN", "₦", 1.0),
    USD("USD", "$", 1600.0),
    GBP("GBP", "£", 2020.0);

    companion object {
        fun fromRaw(raw: String): CurrencyDisplay =
            entries.firstOrNull { it.code == raw } ?: NGN
    }
}

enum class ListingPurpose(val raw: String, val label: String) {
    RENT("rent", "For Rent"),
    SALE("sale", "For Sale"),
    SHORTLET("shortlet", "Shortlet"),
    LEASE("lease", "Lease");

    companion object {
        fun fromRaw(raw: String): ListingPurpose =
            entries.firstOrNull { it.raw == raw } ?: RENT
    }
}

enum class VerificationTier(val raw: String, val label: String) {
    NONE("none", "Unverified"),
    IDENTITY_VERIFIED("identity_verified", "ID Verified"),
    PROPERTY_INSPECTED("property_inspected", "Inspected & Verified");

    companion object {
        fun fromRaw(raw: String): VerificationTier =
            entries.firstOrNull { it.raw == raw } ?: NONE
    }
}

enum class AvailabilityStatus(val raw: String, val label: String) {
    AVAILABLE("available", "Available"),
    RESERVED("reserved", "Reserved"),
    LET("let", "Let"),
    SOLD("sold", "Sold"),
    PAUSED("paused", "Paused");

    companion object {
        fun fromRaw(raw: String): AvailabilityStatus =
            entries.firstOrNull { it.raw == raw } ?: AVAILABLE
    }
}

enum class ModerationStatus(val raw: String, val label: String) {
    APPROVED("approved", "Published"),
    PENDING_REVIEW("pending_review", "Pending Review"),
    CHANGES_REQUESTED("changes_requested", "Changes Requested"),
    REJECTED("rejected", "Rejected"),
    SUSPENDED("suspended", "Suspended");

    companion object {
        fun fromRaw(raw: String): ModerationStatus =
            entries.firstOrNull { it.raw == raw } ?: PENDING_REVIEW
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val role: String = "seeker",
    val agencyName: String = "",
    val verificationStatus: String = "unverified",
    val preferredTheme: String = "auto",
    val reducedMotion: Boolean = false,
    val preferredCurrency: String = "NGN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val base = mutableMapOf<String, Any>(
            "userId" to userId,
            "displayName" to safeDisplayName(displayName, "Knart Member"),
            "role" to role.ifBlank { "seeker" },
            "verificationStatus" to verificationStatus.ifBlank { "unverified" },
            "preferredTheme" to preferredTheme.ifBlank { "auto" },
            "reducedMotion" to reducedMotion,
            "preferredCurrency" to preferredCurrency.ifBlank { "NGN" },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (agencyName.isNotBlank()) {
            base["agencyName"] = agencyName.take(80)
        }
        return base
    }
}

@Keep
@IgnoreExtraProperties
data class PropertyListing(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val ownerName: String = "",
    val ownerRole: String = "owner",
    val title: String = "",
    val description: String = "",
    val purpose: String = "rent",
    val propertyType: String = "House",
    val community: String = "Ikot Abasi Urban",
    val addressText: String = "",
    val approximateOnly: Boolean = false,
    val latitude: Double = IkotAbasiGeofence.URBAN_CENTER.latitude,
    val longitude: Double = IkotAbasiGeofence.URBAN_CENTER.longitude,
    val boundaryVersion: String = IkotAbasiGeofence.ACTIVE_BOUNDARY_VERSION,
    val priceNgn: Long = 0L,
    val rentFrequency: String = "yearly",
    val priceNegotiable: Boolean = false,
    val agencyFeeNgn: Long = 0L,
    val cautionFeeNgn: Long = 0L,
    val serviceChargeNgn: Long = 0L,
    val bedrooms: Long = 0L,
    val bathrooms: Long = 0L,
    val furnishing: String = "unfurnished",
    val conditionLabel: String = "newly_built",
    val availabilityStatus: String = "available",
    val moderationStatus: String = "pending_review",
    val verificationTier: String = "none",
    val featured: Boolean = false,
    val imageKey: String = "duplex",
    val amenities: List<String> = emptyList(),
    val viewCount: Long = 0L,
    val enquiryCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun totalMoveInCostNgn(): Long =
        priceNgn + agencyFeeNgn + cautionFeeNgn + serviceChargeNgn

    fun toCreateMap(): Map<String, Any> = mapOf(
        "ownerId" to ownerId,
        "ownerName" to safeDisplayName(ownerName, "Knart Owner"),
        "ownerRole" to if (ownerRole == "agent") "agent" else "owner",
        "title" to title.trim().take(120),
        "description" to description.trim().take(2000),
        "purpose" to purpose,
        "propertyType" to propertyType,
        "community" to community,
        "addressText" to addressText.trim().take(200),
        "approximateOnly" to approximateOnly,
        "latitude" to latitude,
        "longitude" to longitude,
        "boundaryVersion" to boundaryVersion,
        "priceNgn" to priceNgn,
        "rentFrequency" to rentFrequency,
        "priceNegotiable" to priceNegotiable,
        "agencyFeeNgn" to agencyFeeNgn,
        "cautionFeeNgn" to cautionFeeNgn,
        "serviceChargeNgn" to serviceChargeNgn,
        "bedrooms" to bedrooms,
        "bathrooms" to bathrooms,
        "furnishing" to furnishing,
        "conditionLabel" to conditionLabel,
        "availabilityStatus" to availabilityStatus,
        "moderationStatus" to moderationStatus,
        "verificationTier" to verificationTier,
        "featured" to featured,
        "imageKey" to imageKey.take(120),
        "amenities" to amenities.take(15),
        "viewCount" to viewCount,
        "enquiryCount" to enquiryCount,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FavouriteEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val listingId: String = "",
    val shortlistFolder: String = "Saved",
    val privateNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EnquiryMessage(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val ownerId: String = "",
    val participantIds: List<String> = emptyList(),
    val enquiryType: String = "viewing",
    val message: String = "",
    val preferredDate: String = "",
    val preferredWindow: String = "",
    val appointmentStatus: String = "none",
    val ownerReply: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ModerationReport(
    @DocumentId val id: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val reporterId: String = "",
    val reason: String = "wrong_price",
    val details: String = "",
    val severity: String = "medium",
    val status: String = "open",
    val resolutionNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserNotification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val body: String = "",
    val category: String = "system",
    val listingId: String = "",
    val read: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BoundaryVersion(
    @DocumentId val id: String = "",
    val versionTag: String = IkotAbasiGeofence.ACTIVE_BOUNDARY_VERSION,
    val lgaName: String = "Ikot Abasi",
    val stateName: String = "Akwa Ibom",
    val source: String = IkotAbasiGeofence.BOUNDARY_SOURCE,
    val active: Boolean = true,
    val polygonVertexCount: Long = IkotAbasiGeofence.lgaPolygon.size.toLong(),
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class SortOrder(val label: String) {
    NEWEST("Newest"),
    PRICE_LOW("Price: Low to High"),
    PRICE_HIGH("Price: High to Low"),
    MOST_VIEWED("Most Viewed")
}

data class SearchFilterState(
    val query: String = "",
    val purpose: String? = null,
    val propertyType: String? = null,
    val community: String? = null,
    val minBedrooms: Int = 0,
    val furnishing: String? = null,
    val maxPriceNgn: Long? = null,
    val verifiedOnly: Boolean = false,
    val sortOrder: SortOrder = SortOrder.NEWEST,
    val pageIndex: Int = 0,
    val pageSize: Int = 6
)

fun formatCurrency(amountNgn: Long, currency: CurrencyDisplay): String {
    val converted = amountNgn.toDouble() / currency.ngnRate
    val formatter = NumberFormat.getNumberInstance(Locale.US).apply {
        maximumFractionDigits = if (currency == CurrencyDisplay.NGN) 0 else 0
    }
    return "${currency.symbol}${formatter.format(converted.toLong())}"
}

fun frequencyLabel(raw: String): String = when (raw) {
    "yearly" -> "/yr"
    "monthly" -> "/mo"
    "nightly" -> "/night"
    else -> ""
}

fun furnishingLabel(raw: String): String = when (raw) {
    "furnished" -> "Furnished"
    "partially_furnished" -> "Part-Furnished"
    else -> "Unfurnished"
}

fun conditionDisplayLabel(raw: String): String = when (raw) {
    "newly_built" -> "Newly Built"
    "renovated" -> "Renovated"
    "plot_cleared" -> "Cleared & Surveyed"
    else -> "Well Maintained"
}

/**
 * Ensures display/owner names satisfy firestore.rules minimum length (>= 2 chars)
 * and maximum length (<= 60 chars) even when a Google profile uses a single character.
 */
fun safeDisplayName(raw: String?, fallback: String = "Knart Member"): String {
    val clean = raw?.trim().orEmpty().take(60)
    return if (clean.length >= 2) clean else fallback.trim().ifBlank { "Knart Member" }.take(60)
}
