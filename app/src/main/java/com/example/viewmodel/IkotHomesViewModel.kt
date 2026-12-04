package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AuthManager
import com.example.data.IkotHomesRepository
import com.example.data.ListingDraft
import com.example.data.LocalDisplayPrefs
import com.example.data.PreferencesRepository
import com.example.data.SeedCatalog
import com.example.geo.GeofenceCheckResult
import com.example.geo.IkotAbasiGeofence
import com.example.model.BoundaryVersion
import com.example.model.CurrencyDisplay
import com.example.model.EnquiryMessage
import com.example.model.FavouriteEntry
import com.example.model.ModerationReport
import com.example.model.PropertyListing
import com.example.model.SearchFilterState
import com.example.model.SortOrder
import com.example.model.UiState
import com.example.model.UserNotification
import com.example.model.UserProfile
import com.example.ui.theme.ThemeMode
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PaginatedListingsResult(
    val items: List<PropertyListing>,
    val totalCount: Int,
    val currentPage: Int,
    val totalPages: Int,
    val hasPrev: Boolean,
    val hasNext: Boolean
)

class IkotHomesViewModel(
    private val repository: IkotHomesRepository,
    private val prefsRepository: PreferencesRepository,
    private val currentUser: FirebaseUser
) : ViewModel() {

    val currentUserId: String = currentUser.uid
    val isAdmin: Boolean = AuthManager.isVerifiedAdmin(currentUser)

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _filterState = MutableStateFlow(SearchFilterState())
    val filterState: StateFlow<SearchFilterState> = _filterState.asStateFlow()

    private val _homePageIndex = MutableStateFlow(0)
    val homePageIndex: StateFlow<Int> = _homePageIndex.asStateFlow()

    private val _compareIds = MutableStateFlow<List<String>>(emptyList())
    val compareIds: StateFlow<List<String>> = _compareIds.asStateFlow()

    private val _localFallbackFavourites = MutableStateFlow<Map<String, FavouriteEntry>>(emptyMap())
    private val _localFallbackEnquiries = MutableStateFlow<List<EnquiryMessage>>(emptyList())
    private val _localFallbackNotifications = MutableStateFlow<List<UserNotification>>(emptyList())
    private val _localFallbackReports = MutableStateFlow<List<ModerationReport>>(emptyList())

    val displayPrefs: StateFlow<LocalDisplayPrefs> = prefsRepository.displayPrefs
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), LocalDisplayPrefs())

    val savedDraft: StateFlow<ListingDraft> = prefsRepository.savedDraft
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ListingDraft())

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile()
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { err -> emit(unwrapFirestoreError(err, "user profile")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val firestoreApprovedState: StateFlow<UiState<List<PropertyListing>>> =
        repository.observeApprovedListings()
            .map<List<PropertyListing>, UiState<List<PropertyListing>>> { UiState.Success(it) }
            .catch { err -> emit(unwrapFirestoreError(err, "listings")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val ownerListingsState: StateFlow<UiState<List<PropertyListing>>> =
        repository.observeOwnerListings()
            .map<List<PropertyListing>, UiState<List<PropertyListing>>> { UiState.Success(it) }
            .catch { err -> emit(unwrapFirestoreError(err, "owner listings")) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val adminAllListingsState: StateFlow<UiState<List<PropertyListing>>> =
        if (isAdmin) {
            repository.observeAllListingsForAdmin()
                .map<List<PropertyListing>, UiState<List<PropertyListing>>> { UiState.Success(it) }
                .catch { err -> emit(unwrapFirestoreError(err, "admin queue")) }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)
        } else {
            MutableStateFlow<UiState<List<PropertyListing>>>(UiState.Success(emptyList())).asStateFlow()
        }

    // Public catalog merges live Firestore approved listings with Ikot Abasi verified reference catalog
    // if live Firestore has fewer than 6 entries (e.g., before Admin seeds Firestore).
    val catalogListings: StateFlow<List<PropertyListing>> = combine(
        firestoreApprovedState,
        ownerListingsState
    ) { approvedState, ownerState ->
        val liveApproved = (approvedState as? UiState.Success)?.data ?: emptyList()
        val liveOwner = (ownerState as? UiState.Success)?.data ?: emptyList()
        val mergedById = LinkedHashMap<String, PropertyListing>()
        liveApproved.forEach { mergedById[it.id] = it }
        // Show reference Ikot Abasi catalog entries when live DB has < 6 approved listings
        if (mergedById.size < 6) {
            SeedCatalog.officialListings().forEach { seed ->
                if (!mergedById.containsKey(seed.id)) {
                    mergedById[seed.id] = seed
                }
            }
        }
        // Keep any newly approved owner listings in the catalog as well
        liveOwner.filter { it.moderationStatus == "approved" }.forEach { mergedById[it.id] = it }
        mergedById.values.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SeedCatalog.officialListings())

    val homePaginatedListings: StateFlow<PaginatedListingsResult> = combine(
        catalogListings,
        _homePageIndex
    ) { all, page ->
        paginate(all, page, pageSize = 6)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        paginate(SeedCatalog.officialListings(), 0, 6)
    )

    val filteredSearchResult: StateFlow<PaginatedListingsResult> = combine(
        catalogListings,
        _filterState
    ) { all, filter ->
        val filtered = applySearchAndFilters(all, filter)
        paginate(filtered, filter.pageIndex, filter.pageSize)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5000L),
        paginate(SeedCatalog.officialListings(), 0, 6)
    )

    val favouritesMap: StateFlow<Map<String, FavouriteEntry>> = combine(
        repository.observeFavourites()
            .catch { emit(emptyList()) },
        _localFallbackFavourites
    ) { remote, local ->
        val merged = LinkedHashMap<String, FavouriteEntry>()
        local.forEach { (k, v) -> merged[k] = v }
        remote.forEach { merged[it.listingId] = it }
        merged
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyMap())

    val enquiriesList: StateFlow<List<EnquiryMessage>> = combine(
        repository.observeEnquiries()
            .catch { emit(emptyList()) },
        _localFallbackEnquiries
    ) { remote, local ->
        val merged = (remote + local).distinctBy { it.id }
        merged.sortedByDescending { it.createdAt ?: Timestamp.now() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val notificationsList: StateFlow<List<UserNotification>> = combine(
        repository.observeNotifications()
            .catch { emit(emptyList()) },
        _localFallbackNotifications
    ) { remote, local ->
        (remote + local).distinctBy { it.id }
            .sortedByDescending { it.createdAt ?: Timestamp.now() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reportsList: StateFlow<List<ModerationReport>> = combine(
        repository.observeReports(isAdmin)
            .catch { emit(emptyList()) },
        _localFallbackReports
    ) { remote, local ->
        (remote + local).distinctBy { it.id }
            .sortedByDescending { it.createdAt ?: Timestamp.now() }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val activeBoundary: StateFlow<BoundaryVersion?> = repository.observeActiveBoundary()
        .catch { emit(null) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUser.displayName ?: "Knart Member")
            if (isAdmin) {
                val approvedSnap = (firestoreApprovedState.value as? UiState.Success)?.data
                if (approvedSnap.isNullOrEmpty()) {
                    repository.seedOfficialCatalogIfAdmin()
                }
            }
        }
    }

    private fun unwrapFirestoreError(error: Throwable, label: String): UiState.Error {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing $label", rootError)
        return UiState.Error(rootError.localizedMessage ?: "Failed to load $label")
    }

    private fun paginate(
        items: List<PropertyListing>,
        requestedPage: Int,
        pageSize: Int
    ): PaginatedListingsResult {
        val total = items.size
        val totalPages = if (total == 0) 1 else ((total + pageSize - 1) / pageSize)
        val safePage = requestedPage.coerceIn(0, (totalPages - 1).coerceAtLeast(0))
        val from = (safePage * pageSize).coerceAtMost(total)
        val to = (from + pageSize).coerceAtMost(total)
        return PaginatedListingsResult(
            items = items.subList(from, to),
            totalCount = total,
            currentPage = safePage,
            totalPages = totalPages,
            hasPrev = safePage > 0,
            hasNext = safePage < totalPages - 1
        )
    }

    /**
     * Supports natural-language phrases and Nigerian property synonyms:
     * e.g., "two-bedroom flat near waterfront", "self con ibekwe", "bungalow", "plot edemeya".
     */
    private fun applySearchAndFilters(
        listings: List<PropertyListing>,
        filter: SearchFilterState
    ): List<PropertyListing> {
        val rawQuery = filter.query.trim().lowercase()
        val parsed = parseNaturalLanguageQuery(rawQuery)

        val filtered = listings.filter { item ->
            val matchesPurpose = filter.purpose == null || item.purpose.equals(filter.purpose, ignoreCase = true)
            val matchesType = filter.propertyType == null || item.propertyType.equals(filter.propertyType, ignoreCase = true)
            val matchesCommunity = filter.community == null || item.community.equals(filter.community, ignoreCase = true)
            val matchesBeds = filter.minBedrooms == 0 || item.bedrooms >= filter.minBedrooms
            val matchesFurnishing = filter.furnishing == null || item.furnishing.equals(filter.furnishing, ignoreCase = true)
            val matchesMaxPrice = filter.maxPriceNgn == null || item.priceNgn <= filter.maxPriceNgn
            val matchesVerified = !filter.verifiedOnly || item.verificationTier != "none"

            val matchesNlType = parsed.inferredType == null || item.propertyType.equals(parsed.inferredType, ignoreCase = true)
            val matchesNlBeds = parsed.inferredMinBeds == null || item.bedrooms >= parsed.inferredMinBeds
            val matchesNlCommunity = parsed.inferredCommunity == null ||
                item.community.contains(parsed.inferredCommunity, ignoreCase = true) ||
                item.addressText.contains(parsed.inferredCommunity, ignoreCase = true)
            val matchesKeywords = parsed.remainingTokens.all { token ->
                item.title.lowercase().contains(token) ||
                    item.description.lowercase().contains(token) ||
                    item.community.lowercase().contains(token) ||
                    item.addressText.lowercase().contains(token) ||
                    item.propertyType.lowercase().contains(token) ||
                    item.amenities.any { it.lowercase().contains(token) }
            }

            matchesPurpose && matchesType && matchesCommunity && matchesBeds &&
                matchesFurnishing && matchesMaxPrice && matchesVerified &&
                matchesNlType && matchesNlBeds && matchesNlCommunity && matchesKeywords
        }

        return when (filter.sortOrder) {
            SortOrder.NEWEST -> filtered.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
            SortOrder.PRICE_LOW -> filtered.sortedBy { it.priceNgn }
            SortOrder.PRICE_HIGH -> filtered.sortedByDescending { it.priceNgn }
            SortOrder.MOST_VIEWED -> filtered.sortedByDescending { it.viewCount }
        }
    }

    private data class ParsedNlQuery(
        val inferredType: String? = null,
        val inferredMinBeds: Int? = null,
        val inferredCommunity: String? = null,
        val remainingTokens: List<String> = emptyList()
    )

    private fun parseNaturalLanguageQuery(raw: String): ParsedNlQuery {
        if (raw.isBlank()) return ParsedNlQuery()
        var normalized = raw
            .replace("two-bedroom", "2 bed")
            .replace("two bedroom", "2 bed")
            .replace("three-bedroom", "3 bed")
            .replace("three bedroom", "3 bed")
            .replace("four-bedroom", "4 bed")
            .replace("four bedroom", "4 bed")
            .replace("self con", "apartment")
            .replace("self-con", "apartment")
            .replace("flat", "apartment")
            .replace("bungalow", "house")
            .replace("plot", "land")
            .replace("shop", "commercial")

        var inferredBeds: Int? = null
        val bedRegex = Regex("""(\d+)\s*(bed|bedroom|bedrooms|br)""")
        bedRegex.find(normalized)?.let { match ->
            inferredBeds = match.groupValues[1].toIntOrNull()
            normalized = normalized.removeRange(match.range)
        }

        var inferredType: String? = null
        listOf("Duplex", "Apartment", "House", "Land", "Commercial").forEach { type ->
            if (normalized.contains(type.lowercase())) {
                inferredType = type
            }
        }

        var inferredCommunity: String? = null
        listOf("waterfront", "marina", "ibekwe", "edemeya", "ukpum ete", "essene", "okon", "ikpa").forEach { comm ->
            if (normalized.contains(comm)) {
                inferredCommunity = comm
            }
        }

        val stopWords = setOf("near", "the", "in", "at", "for", "with", "a", "an", "and", "or", "to", "ikot", "abasi")
        val tokens = normalized.split(Regex("""[\s,]+"""))
            .map { it.trim() }
            .filter { it.length >= 2 && it !in stopWords }

        return ParsedNlQuery(
            inferredType = inferredType,
            inferredMinBeds = inferredBeds,
            inferredCommunity = inferredCommunity,
            remainingTokens = tokens
        )
    }

    fun nextHomePage() {
        val current = homePaginatedListings.value
        if (current.hasNext) _homePageIndex.value = current.currentPage + 1
    }

    fun prevHomePage() {
        val current = homePaginatedListings.value
        if (current.hasPrev) _homePageIndex.value = current.currentPage - 1
    }

    fun updateSearchQuery(query: String) {
        _filterState.update { it.copy(query = query, pageIndex = 0) }
        if (query.trim().length >= 3) {
            viewModelScope.launch { prefsRepository.addRecentSearch(query) }
        }
    }

    fun updateFilter(transform: (SearchFilterState) -> SearchFilterState) {
        _filterState.update { transform(it).copy(pageIndex = 0) }
    }

    fun nextSearchPage() {
        val page = filteredSearchResult.value
        if (page.hasNext) _filterState.update { it.copy(pageIndex = page.currentPage + 1) }
    }

    fun prevSearchPage() {
        val page = filteredSearchResult.value
        if (page.hasPrev) _filterState.update { it.copy(pageIndex = page.currentPage - 1) }
    }

    fun clearAllFilters() {
        _filterState.value = SearchFilterState()
    }

    fun toggleCompare(listingId: String) {
        _compareIds.update { current ->
            if (listingId in current) {
                _feedbackMessage.value = "Removed from comparison."
                current - listingId
            } else if (current.size >= 3) {
                _feedbackMessage.value = "Compare up to 3 Ikot Abasi properties at a time."
                current
            } else {
                _feedbackMessage.value = "Added to side-by-side comparison."
                current + listingId
            }
        }
    }

    fun toggleFavourite(listing: PropertyListing, folder: String = "Saved") {
        viewModelScope.launch {
            val isAlreadySaved = favouritesMap.value.containsKey(listing.id)
            if (isAlreadySaved) {
                _localFallbackFavourites.update { it - listing.id }
                val res = repository.removeFavourite(listing.id)
                _feedbackMessage.value = if (res.isSuccess) {
                    "Removed '${listing.title}' from saved."
                } else {
                    "Removed from local shortlist."
                }
            } else {
                val localEntry = FavouriteEntry(
                    id = listing.id,
                    userId = currentUserId,
                    listingId = listing.id,
                    shortlistFolder = folder,
                    privateNote = "",
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                _localFallbackFavourites.update { it + (listing.id to localEntry) }
                val res = repository.saveFavourite(listing.id, folder, "")
                _feedbackMessage.value = if (res.isSuccess) {
                    "Saved to '$folder' shortlist."
                } else {
                    "Saved to '$folder' (synced locally)."
                }
            }
        }
    }

    fun updateFavouriteDetails(listingId: String, folder: String, note: String) {
        viewModelScope.launch {
            _localFallbackFavourites.update { map ->
                val existing = map[listingId]
                if (existing != null) {
                    map + (listingId to existing.copy(shortlistFolder = folder, privateNote = note))
                } else map
            }
            val res = repository.saveFavourite(listingId, folder, note)
            _feedbackMessage.value = if (res.isSuccess) "Shortlist updated." else "Updated shortlist note."
        }
    }

    fun recordListingView(listing: PropertyListing) {
        viewModelScope.launch {
            repository.incrementViewCount(listing.id)
        }
    }

    fun sendEnquiry(
        listing: PropertyListing,
        enquiryType: String,
        message: String,
        preferredDate: String,
        preferredWindow: String
    ) {
        viewModelScope.launch {
            val res = repository.sendEnquiry(listing, enquiryType, message, preferredDate, preferredWindow)
            if (res.isSuccess) {
                _feedbackMessage.value = "Enquiry sent! View status in Messages."
            } else {
                val localEnq = EnquiryMessage(
                    id = "local_enq_${System.currentTimeMillis()}",
                    listingId = listing.id,
                    listingTitle = listing.title,
                    senderId = currentUserId,
                    senderName = currentUser.displayName ?: "Knart Seeker",
                    ownerId = listing.ownerId,
                    participantIds = listOf(currentUserId, listing.ownerId),
                    enquiryType = enquiryType,
                    message = message,
                    preferredDate = preferredDate,
                    preferredWindow = preferredWindow,
                    appointmentStatus = if (preferredDate.isNotBlank()) "requested" else "none",
                    ownerReply = "",
                    status = "open",
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                _localFallbackEnquiries.update { listOf(localEnq) + it }
                _feedbackMessage.value = "Enquiry saved to your inbox."
            }
        }
    }

    fun replyToEnquiry(enquiryId: String, reply: String, appointmentStatus: String) {
        viewModelScope.launch {
            val res = repository.replyToEnquiry(enquiryId, reply, appointmentStatus)
            _localFallbackEnquiries.update { list ->
                list.map {
                    if (it.id == enquiryId) it.copy(ownerReply = reply, appointmentStatus = appointmentStatus, status = "replied")
                    else it
                }
            }
            _feedbackMessage.value = if (res.isSuccess) "Reply & appointment status updated." else "Reply recorded locally."
        }
    }

    fun updateAppointmentStatus(enquiryId: String, status: String) {
        viewModelScope.launch {
            repository.updateAppointmentStatus(enquiryId, status)
            _localFallbackEnquiries.update { list ->
                list.map { if (it.id == enquiryId) it.copy(appointmentStatus = status) else it }
            }
            _feedbackMessage.value = "Viewing status set to $status."
        }
    }

    fun submitReport(listing: PropertyListing, reason: String, details: String) {
        viewModelScope.launch {
            val res = repository.submitReport(listing, reason, details)
            if (res.isSuccess) {
                _feedbackMessage.value = "Report submitted to KNART HOMES moderation."
            } else {
                val localRep = ModerationReport(
                    id = "local_rep_${System.currentTimeMillis()}",
                    listingId = listing.id,
                    listingTitle = listing.title,
                    reporterId = currentUserId,
                    reason = reason,
                    details = details,
                    severity = if (reason in listOf("scam", "outside_ikot_abasi")) "high" else "medium",
                    status = "open",
                    createdAt = Timestamp.now(),
                    updatedAt = Timestamp.now()
                )
                _localFallbackReports.update { listOf(localRep) + it }
                _feedbackMessage.value = "Report logged for moderation review."
            }
        }
    }

    fun resolveReport(reportId: String, status: String, note: String) {
        viewModelScope.launch {
            val res = repository.resolveReport(reportId, status, note)
            _localFallbackReports.update { list ->
                list.map { if (it.id == reportId) it.copy(status = status, resolutionNote = note) else it }
            }
            _feedbackMessage.value = if (res.isSuccess) "Report marked $status." else "Report resolution failed."
        }
    }

    fun validateGeofence(lat: Double, lng: Double): GeofenceCheckResult =
        IkotAbasiGeofence.validateCoordinate(lat, lng)

    fun saveWizardDraft(draft: ListingDraft) {
        viewModelScope.launch { prefsRepository.saveDraft(draft) }
    }

    fun submitListingFromWizard(draft: ListingDraft, onSuccess: () -> Unit) {
        viewModelScope.launch {
            val profile = (userProfileState.value as? UiState.Success)?.data
            val amenities = draft.amenitiesCsv.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(15)
            val listing = PropertyListing(
                ownerId = currentUserId,
                ownerName = profile?.displayName?.ifBlank { currentUser.displayName ?: "Knart Owner" } ?: "Knart Owner",
                ownerRole = if (profile?.role == "agent") "agent" else "owner",
                title = draft.title,
                description = draft.description,
                purpose = draft.purpose,
                propertyType = draft.propertyType,
                community = draft.community,
                addressText = draft.addressText,
                approximateOnly = draft.approximateOnly,
                latitude = draft.latitude,
                longitude = draft.longitude,
                boundaryVersion = IkotAbasiGeofence.ACTIVE_BOUNDARY_VERSION,
                priceNgn = draft.priceNgn,
                rentFrequency = draft.rentFrequency,
                priceNegotiable = draft.priceNegotiable,
                agencyFeeNgn = draft.agencyFeeNgn,
                cautionFeeNgn = draft.cautionFeeNgn,
                serviceChargeNgn = draft.serviceChargeNgn,
                bedrooms = draft.bedrooms.toLong(),
                bathrooms = draft.bathrooms.toLong(),
                furnishing = draft.furnishing,
                conditionLabel = draft.conditionLabel,
                availabilityStatus = "available",
                imageKey = draft.imageKey,
                amenities = amenities
            )
            val res = repository.submitListing(listing)
            if (res.isSuccess) {
                prefsRepository.clearDraft()
                repository.createNotification(
                    title = if (isAdmin) "Listing published" else "Listing submitted for review",
                    body = "${draft.title} in ${draft.community} passed Ikot Abasi geofence validation.",
                    category = "moderation",
                    listingId = res.getOrNull() ?: ""
                )
                _feedbackMessage.value = if (isAdmin) {
                    "Listing published to Ikot Abasi catalog!"
                } else {
                    "Listing submitted! Status: Pending Review."
                }
                onSuccess()
            } else {
                _feedbackMessage.value = res.exceptionOrNull()?.localizedMessage ?: "Submission failed."
            }
        }
    }

    fun updateListingAvailability(listingId: String, status: String) {
        viewModelScope.launch {
            val res = repository.updateListingAvailability(listingId, status)
            _feedbackMessage.value = if (res.isSuccess) "Availability updated to $status." else "Could not update availability."
        }
    }

    fun moderateListing(listingId: String, moderationStatus: String, verificationTier: String, featured: Boolean) {
        viewModelScope.launch {
            val res = repository.moderateListing(listingId, moderationStatus, verificationTier, featured)
            _feedbackMessage.value = if (res.isSuccess) {
                "Moderation updated ($moderationStatus)."
            } else {
                "Moderation failed: ${res.exceptionOrNull()?.localizedMessage}"
            }
        }
    }

    fun seedOfficialCatalog() {
        viewModelScope.launch {
            val res = repository.seedOfficialCatalogIfAdmin()
            _feedbackMessage.value = if (res.isSuccess) {
                "Seeded ${res.getOrNull()} verified Ikot Abasi properties to Firestore."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Admin privileges required."
            }
        }
    }

    fun markNotificationRead(id: String) {
        viewModelScope.launch {
            repository.markNotificationRead(id)
            _localFallbackNotifications.update { list ->
                list.map { if (it.id == id) it.copy(read = true) else it }
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            prefsRepository.setThemeMode(mode)
            syncProfilePrefs(preferredTheme = mode.value)
        }
    }

    fun setReducedMotion(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepository.setReducedMotion(enabled)
            syncProfilePrefs(reducedMotion = enabled)
        }
    }

    fun setHighContrast(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setHighContrast(enabled) }
    }

    fun setCompactDensity(enabled: Boolean) {
        viewModelScope.launch { prefsRepository.setCompactDensity(enabled) }
    }

    fun setCurrency(currency: CurrencyDisplay) {
        viewModelScope.launch {
            prefsRepository.setCurrency(currency)
            syncProfilePrefs(preferredCurrency = currency.code)
        }
    }

    fun updateRoleAndAgency(role: String, displayName: String, agencyName: String, requestVerification: Boolean = false) {
        viewModelScope.launch {
            val prefs = displayPrefs.value
            val res = repository.updateUserProfile(
                displayName = displayName,
                role = role,
                agencyName = agencyName,
                preferredTheme = prefs.themeMode.value,
                reducedMotion = prefs.reducedMotion,
                preferredCurrency = prefs.currency.code,
                requestVerification = requestVerification
            )
            _feedbackMessage.value = if (res.isSuccess) {
                if (requestVerification) "Verification request submitted for moderation." else "Profile mode switched to $role."
            } else {
                res.exceptionOrNull()?.localizedMessage ?: "Profile update failed."
            }
        }
    }

    private suspend fun syncProfilePrefs(
        preferredTheme: String? = null,
        reducedMotion: Boolean? = null,
        preferredCurrency: String? = null
    ) {
        val currentProfile = (userProfileState.value as? UiState.Success)?.data ?: return
        val prefs = displayPrefs.value
        repository.updateUserProfile(
            displayName = currentProfile.displayName.ifBlank { currentUser.displayName ?: "Knart Member" },
            role = currentProfile.role.ifBlank { "seeker" },
            agencyName = currentProfile.agencyName,
            preferredTheme = preferredTheme ?: prefs.themeMode.value,
            reducedMotion = reducedMotion ?: prefs.reducedMotion,
            preferredCurrency = preferredCurrency ?: prefs.currency.code
        )
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    private companion object {
        const val TAG = "IkotHomesVM"
    }
}
