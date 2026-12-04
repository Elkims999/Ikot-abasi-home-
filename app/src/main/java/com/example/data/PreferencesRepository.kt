package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.geo.IkotAbasiGeofence
import com.example.model.CurrencyDisplay
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.ikotPrefsDataStore: DataStore<Preferences> by preferencesDataStore(name = "ikot_homes_prefs")

data class SessionPrefs(
    val explicitlySignedOut: Boolean = false,
    val lastUid: String = "",
    val lastDisplayName: String = ""
)

data class LocalDisplayPrefs(
    val themeMode: ThemeMode = ThemeMode.AUTO,
    val reducedMotion: Boolean = false,
    val highContrast: Boolean = false,
    val compactDensity: Boolean = false,
    val currency: CurrencyDisplay = CurrencyDisplay.NGN,
    val recentSearches: List<String> = emptyList()
)

data class ListingDraft(
    val currentStep: Int = 0,
    val propertyType: String = "Duplex",
    val purpose: String = "rent",
    val title: String = "",
    val description: String = "",
    val community: String = "Ikot Abasi Urban",
    val addressText: String = "",
    val approximateOnly: Boolean = false,
    val latitude: Double = IkotAbasiGeofence.URBAN_CENTER.latitude,
    val longitude: Double = IkotAbasiGeofence.URBAN_CENTER.longitude,
    val priceNgn: Long = 0L,
    val rentFrequency: String = "yearly",
    val priceNegotiable: Boolean = true,
    val agencyFeeNgn: Long = 0L,
    val cautionFeeNgn: Long = 0L,
    val serviceChargeNgn: Long = 0L,
    val bedrooms: Int = 3,
    val bathrooms: Int = 3,
    val furnishing: String = "unfurnished",
    val conditionLabel: String = "newly_built",
    val imageKey: String = "duplex",
    val amenitiesCsv: String = "Borehole Water,Gated Compound,Prepaid Meter",
    val hasSavedDraft: Boolean = false
)

class PreferencesRepository(context: Context) {
    private val dataStore = context.applicationContext.ikotPrefsDataStore

    private object Keys {
        val EXPLICITLY_SIGNED_OUT = booleanPreferencesKey("explicitly_signed_out")
        val LAST_UID = stringPreferencesKey("last_uid")
        val LAST_DISPLAY_NAME = stringPreferencesKey("last_display_name")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val COMPACT_DENSITY = booleanPreferencesKey("compact_density")
        val CURRENCY = stringPreferencesKey("currency")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")

        // Auto-saved Listing Wizard Draft keys
        val DRAFT_ACTIVE = booleanPreferencesKey("draft_active")
        val DRAFT_STEP = intPreferencesKey("draft_step")
        val DRAFT_TYPE = stringPreferencesKey("draft_type")
        val DRAFT_PURPOSE = stringPreferencesKey("draft_purpose")
        val DRAFT_TITLE = stringPreferencesKey("draft_title")
        val DRAFT_DESC = stringPreferencesKey("draft_desc")
        val DRAFT_COMMUNITY = stringPreferencesKey("draft_community")
        val DRAFT_ADDRESS = stringPreferencesKey("draft_address")
        val DRAFT_APPROX = booleanPreferencesKey("draft_approx")
        val DRAFT_LAT = doublePreferencesKey("draft_lat")
        val DRAFT_LNG = doublePreferencesKey("draft_lng")
        val DRAFT_PRICE = longPreferencesKey("draft_price")
        val DRAFT_FREQ = stringPreferencesKey("draft_freq")
        val DRAFT_NEG = booleanPreferencesKey("draft_neg")
        val DRAFT_AGENCY = longPreferencesKey("draft_agency")
        val DRAFT_CAUTION = longPreferencesKey("draft_caution")
        val DRAFT_SERVICE = longPreferencesKey("draft_service")
        val DRAFT_BEDS = intPreferencesKey("draft_beds")
        val DRAFT_BATHS = intPreferencesKey("draft_baths")
        val DRAFT_FURNISHING = stringPreferencesKey("draft_furnishing")
        val DRAFT_CONDITION = stringPreferencesKey("draft_condition")
        val DRAFT_IMAGE_KEY = stringPreferencesKey("draft_image_key")
        val DRAFT_AMENITIES = stringPreferencesKey("draft_amenities")
    }

    val sessionPrefs: Flow<SessionPrefs> = dataStore.data.map { prefs ->
        SessionPrefs(
            explicitlySignedOut = prefs[Keys.EXPLICITLY_SIGNED_OUT] ?: false,
            lastUid = prefs[Keys.LAST_UID] ?: "",
            lastDisplayName = prefs[Keys.LAST_DISPLAY_NAME] ?: ""
        )
    }

    suspend fun getSessionPrefsSnapshot(): SessionPrefs = sessionPrefs.first()

    suspend fun recordSignIn(uid: String, displayName: String) {
        dataStore.edit { prefs ->
            prefs[Keys.EXPLICITLY_SIGNED_OUT] = false
            prefs[Keys.LAST_UID] = uid
            if (displayName.isNotBlank()) {
                prefs[Keys.LAST_DISPLAY_NAME] = displayName.trim().take(60)
            }
        }
    }

    suspend fun recordExplicitSignOut() {
        dataStore.edit { prefs ->
            prefs[Keys.EXPLICITLY_SIGNED_OUT] = true
            prefs[Keys.LAST_UID] = ""
        }
    }

    val displayPrefs: Flow<LocalDisplayPrefs> = dataStore.data.map { prefs ->
        LocalDisplayPrefs(
            themeMode = ThemeMode.fromRaw(prefs[Keys.THEME_MODE] ?: "auto"),
            reducedMotion = prefs[Keys.REDUCED_MOTION] ?: false,
            highContrast = prefs[Keys.HIGH_CONTRAST] ?: false,
            compactDensity = prefs[Keys.COMPACT_DENSITY] ?: false,
            currency = CurrencyDisplay.fromRaw(prefs[Keys.CURRENCY] ?: "NGN"),
            recentSearches = (prefs[Keys.RECENT_SEARCHES] ?: "")
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() }
        )
    }

    val savedDraft: Flow<ListingDraft> = dataStore.data.map { prefs ->
        ListingDraft(
            currentStep = prefs[Keys.DRAFT_STEP] ?: 0,
            propertyType = prefs[Keys.DRAFT_TYPE] ?: "Duplex",
            purpose = prefs[Keys.DRAFT_PURPOSE] ?: "rent",
            title = prefs[Keys.DRAFT_TITLE] ?: "",
            description = prefs[Keys.DRAFT_DESC] ?: "",
            community = prefs[Keys.DRAFT_COMMUNITY] ?: "Ikot Abasi Urban",
            addressText = prefs[Keys.DRAFT_ADDRESS] ?: "",
            approximateOnly = prefs[Keys.DRAFT_APPROX] ?: false,
            latitude = prefs[Keys.DRAFT_LAT] ?: IkotAbasiGeofence.URBAN_CENTER.latitude,
            longitude = prefs[Keys.DRAFT_LNG] ?: IkotAbasiGeofence.URBAN_CENTER.longitude,
            priceNgn = prefs[Keys.DRAFT_PRICE] ?: 0L,
            rentFrequency = prefs[Keys.DRAFT_FREQ] ?: "yearly",
            priceNegotiable = prefs[Keys.DRAFT_NEG] ?: true,
            agencyFeeNgn = prefs[Keys.DRAFT_AGENCY] ?: 0L,
            cautionFeeNgn = prefs[Keys.DRAFT_CAUTION] ?: 0L,
            serviceChargeNgn = prefs[Keys.DRAFT_SERVICE] ?: 0L,
            bedrooms = prefs[Keys.DRAFT_BEDS] ?: 3,
            bathrooms = prefs[Keys.DRAFT_BATHS] ?: 3,
            furnishing = prefs[Keys.DRAFT_FURNISHING] ?: "unfurnished",
            conditionLabel = prefs[Keys.DRAFT_CONDITION] ?: "newly_built",
            imageKey = prefs[Keys.DRAFT_IMAGE_KEY] ?: "duplex",
            amenitiesCsv = prefs[Keys.DRAFT_AMENITIES] ?: "Borehole Water,Gated Compound,Prepaid Meter",
            hasSavedDraft = prefs[Keys.DRAFT_ACTIVE] ?: false
        )
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        dataStore.edit { it[Keys.THEME_MODE] = mode.value }
    }

    suspend fun setReducedMotion(enabled: Boolean) {
        dataStore.edit { it[Keys.REDUCED_MOTION] = enabled }
    }

    suspend fun setHighContrast(enabled: Boolean) {
        dataStore.edit { it[Keys.HIGH_CONTRAST] = enabled }
    }

    suspend fun setCompactDensity(enabled: Boolean) {
        dataStore.edit { it[Keys.COMPACT_DENSITY] = enabled }
    }

    suspend fun setCurrency(currency: CurrencyDisplay) {
        dataStore.edit { it[Keys.CURRENCY] = currency.code }
    }

    suspend fun addRecentSearch(query: String) {
        val clean = query.trim().replace("|", "")
        if (clean.length < 2) return
        dataStore.edit { prefs ->
            val current = (prefs[Keys.RECENT_SEARCHES] ?: "")
                .split("|")
                .map { it.trim() }
                .filter { it.isNotEmpty() && !it.equals(clean, ignoreCase = true) }
            val updated = (listOf(clean) + current).take(6)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("|")
        }
    }

    suspend fun saveDraft(draft: ListingDraft) {
        dataStore.edit { prefs ->
            prefs[Keys.DRAFT_ACTIVE] = true
            prefs[Keys.DRAFT_STEP] = draft.currentStep
            prefs[Keys.DRAFT_TYPE] = draft.propertyType
            prefs[Keys.DRAFT_PURPOSE] = draft.purpose
            prefs[Keys.DRAFT_TITLE] = draft.title
            prefs[Keys.DRAFT_DESC] = draft.description
            prefs[Keys.DRAFT_COMMUNITY] = draft.community
            prefs[Keys.DRAFT_ADDRESS] = draft.addressText
            prefs[Keys.DRAFT_APPROX] = draft.approximateOnly
            prefs[Keys.DRAFT_LAT] = draft.latitude
            prefs[Keys.DRAFT_LNG] = draft.longitude
            prefs[Keys.DRAFT_PRICE] = draft.priceNgn
            prefs[Keys.DRAFT_FREQ] = draft.rentFrequency
            prefs[Keys.DRAFT_NEG] = draft.priceNegotiable
            prefs[Keys.DRAFT_AGENCY] = draft.agencyFeeNgn
            prefs[Keys.DRAFT_CAUTION] = draft.cautionFeeNgn
            prefs[Keys.DRAFT_SERVICE] = draft.serviceChargeNgn
            prefs[Keys.DRAFT_BEDS] = draft.bedrooms
            prefs[Keys.DRAFT_BATHS] = draft.bathrooms
            prefs[Keys.DRAFT_FURNISHING] = draft.furnishing
            prefs[Keys.DRAFT_CONDITION] = draft.conditionLabel
            prefs[Keys.DRAFT_IMAGE_KEY] = draft.imageKey
            prefs[Keys.DRAFT_AMENITIES] = draft.amenitiesCsv
        }
    }

    suspend fun clearDraft() {
        dataStore.edit { prefs ->
            prefs[Keys.DRAFT_ACTIVE] = false
            prefs[Keys.DRAFT_STEP] = 0
            prefs[Keys.DRAFT_TITLE] = ""
            prefs[Keys.DRAFT_DESC] = ""
            prefs[Keys.DRAFT_ADDRESS] = ""
            prefs[Keys.DRAFT_PRICE] = 0L
        }
    }
}
