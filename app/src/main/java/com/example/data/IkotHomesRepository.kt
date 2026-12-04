package com.example.data

import android.content.Context
import com.example.R
import com.example.geo.IkotAbasiGeofence
import com.example.model.BoundaryVersion
import com.example.model.EnquiryMessage
import com.example.model.FavouriteEntry
import com.example.model.ModerationReport
import com.example.model.PropertyListing
import com.example.model.UserNotification
import com.example.model.UserProfile
import com.example.model.safeDisplayName
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class IkotHomesRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Google Sign-In is required before accessing KNART HOMES Firestore.")

    private fun <T> Flow<T>.wrapFirestoreErrors(
        uid: String,
        opType: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, opType, path)
        }
        throw error
    }

    fun observeUserProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(uid, OperationType.GET, path)
        )
    }

    suspend fun ensureUserProfile(displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val profile = UserProfile(
                    userId = uid,
                    displayName = safeDisplayName(displayName, "Knart Member"),
                    role = "seeker",
                    verificationStatus = "unverified",
                    preferredTheme = "auto",
                    reducedMotion = false,
                    preferredCurrency = "NGN"
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserProfile(
        displayName: String,
        role: String,
        agencyName: String,
        preferredTheme: String,
        reducedMotion: Boolean,
        preferredCurrency: String,
        requestVerification: Boolean = false
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val safeRole = if (role in listOf("seeker", "owner", "agent")) role else "seeker"
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val updates = mutableMapOf<String, Any>(
                "displayName" to safeDisplayName(displayName, "Knart Member"),
                "role" to safeRole,
                "preferredTheme" to preferredTheme,
                "reducedMotion" to reducedMotion,
                "preferredCurrency" to preferredCurrency,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (agencyName.isNotBlank()) {
                updates["agencyName"] = agencyName.trim().take(80)
            }
            if (requestVerification) {
                updates["verificationStatus"] = "pending"
            }
            docRef.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // Aligned with firestore.rules allow list: moderationStatus == 'approved'
    fun observeApprovedListings(): Flow<List<PropertyListing>> = flow {
        val uid = requireUserId()
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("moderationStatus", "approved")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PropertyListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // Aligned with firestore.rules allow list: ownerId == uid
    fun observeOwnerListings(): Flow<List<PropertyListing>> = flow {
        val uid = requireUserId()
        val path = "listings"
        emitAll(
            db.collection("listings")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PropertyListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    // Admin-only full listing queue (never called unless AuthManager.isVerifiedAdmin(currentUser))
    fun observeAllListingsForAdmin(): Flow<List<PropertyListing>> = flow {
        val uid = requireUserId()
        val path = "listings"
        emitAll(
            db.collection("listings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PropertyListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun seedOfficialCatalogIfAdmin(onlyIfEmpty: Boolean = false): Result<Int> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in"))
        if (!AuthManager.isVerifiedAdmin(user)) {
            return Result.failure(SecurityException("Only verified administrators can seed public approved listings."))
        }
        return try {
            if (onlyIfEmpty) {
                val existing = db.collection("listings")
                    .whereEqualTo("moderationStatus", "approved")
                    .limit(1)
                    .get()
                    .await()
                if (!existing.isEmpty) {
                    return Result.success(0)
                }
            }
            val batch = db.batch()
            val seeds = SeedCatalog.officialListings(adminOwnerId = user.uid)
            for (item in seeds) {
                val docRef = db.collection("listings").document(item.id)
                batch.set(docRef, item.toCreateMap())
            }
            val boundaryRef = db.collection("boundary_versions").document(IkotAbasiGeofence.ACTIVE_BOUNDARY_VERSION)
            batch.set(
                boundaryRef,
                mapOf(
                    "versionTag" to IkotAbasiGeofence.ACTIVE_BOUNDARY_VERSION,
                    "lgaName" to "Ikot Abasi",
                    "stateName" to "Akwa Ibom",
                    "source" to IkotAbasiGeofence.BOUNDARY_SOURCE,
                    "active" to true,
                    "polygonVertexCount" to IkotAbasiGeofence.lgaPolygon.size.toLong(),
                    "updatedBy" to user.uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(seeds.size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "listings")
            Result.failure(e)
        }
    }

    suspend fun submitListing(listing: PropertyListing): Result<String> {
        var docPath = "listings"
        return try {
            val uid = requireUserId()
            val geoCheck = IkotAbasiGeofence.validateCoordinate(listing.latitude, listing.longitude)
            require(geoCheck.isInside) { geoCheck.message }
            require(listing.title.trim().length in 5..120) { "Title must be 5 to 120 characters." }
            require(listing.description.trim().length in 10..2000) { "Description must be 10 to 2000 characters." }
            require(listing.addressText.trim().length in 3..200) { "Address must be 3 to 200 characters." }
            require(listing.priceNgn > 0L) { "Price must be greater than zero." }

            val isAdmin = AuthManager.isVerifiedAdmin(auth.currentUser)
            val docRef = db.collection("listings").document()
            docPath = docRef.path
            val sanitized = listing.copy(
                ownerId = uid,
                ownerName = safeDisplayName(
                    listing.ownerName.ifBlank { auth.currentUser?.displayName },
                    "Knart Owner"
                ),
                boundaryVersion = IkotAbasiGeofence.ACTIVE_BOUNDARY_VERSION,
                moderationStatus = if (isAdmin) "approved" else "pending_review",
                verificationTier = "none",
                featured = false,
                viewCount = 0L,
                enquiryCount = 0L
            )
            docRef.set(sanitized.toCreateMap()).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateListingAvailability(listingId: String, availabilityStatus: String): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            require(listingId.isNotBlank())
            db.collection("listings").document(listingId).update(
                mapOf(
                    "availabilityStatus" to availabilityStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun moderateListing(
        listingId: String,
        moderationStatus: String,
        verificationTier: String,
        featured: Boolean
    ): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            db.collection("listings").document(listingId).update(
                mapOf(
                    "moderationStatus" to moderationStatus,
                    "verificationTier" to verificationTier,
                    "featured" to featured,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun incrementViewCount(listingId: String): Result<Unit> {
        val docPath = "listings/$listingId"
        return try {
            requireUserId()
            if (listingId.startsWith("ikot_seed_")) {
                val snap = db.collection("listings").document(listingId).get().await()
                if (!snap.exists()) return Result.success(Unit)
            }
            db.collection("listings").document(listingId).update(
                mapOf(
                    "viewCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeFavourites(): Flow<List<FavouriteEntry>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/favourites"
        emitAll(
            db.collection("users").document(uid).collection("favourites")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FavouriteEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun saveFavourite(
        listingId: String,
        folder: String,
        privateNote: String
    ): Result<Unit> {
        var docPath = "users/unauthenticated/favourites/$listingId"
        return try {
            val uid = requireUserId()
            require(listingId.isNotBlank())
            val docRef = db.collection("users").document(uid).collection("favourites").document(listingId)
            docPath = docRef.path
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "shortlistFolder" to folder,
                        "privateNote" to privateNote.take(300),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "listingId" to listingId,
                        "shortlistFolder" to folder,
                        "privateNote" to privateNote.take(300),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun removeFavourite(listingId: String): Result<Unit> {
        var docPath = "users/unauthenticated/favourites/$listingId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("favourites").document(listingId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    fun observeEnquiries(): Flow<List<EnquiryMessage>> = flow {
        val uid = requireUserId()
        val path = "enquiries"
        emitAll(
            db.collection("enquiries")
                .whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(EnquiryMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun sendEnquiry(
        listing: PropertyListing,
        enquiryType: String,
        message: String,
        preferredDate: String,
        preferredWindow: String
    ): Result<String> {
        var docPath = "enquiries"
        return try {
            val uid = requireUserId()
            val cleanMsg = message.trim()
            require(cleanMsg.length in 3..1000) { "Enquiry message must be 3 to 1000 characters." }

            val docRef = db.collection("enquiries").document()
            docPath = docRef.path
            val senderName = safeDisplayName(auth.currentUser?.displayName, "Knart Seeker")
            val appointmentState = if (enquiryType == "viewing" || preferredDate.isNotBlank()) "requested" else "none"

            val payload = mapOf(
                "listingId" to listing.id,
                "listingTitle" to listing.title.take(120),
                "senderId" to uid,
                "senderName" to senderName.take(60),
                "ownerId" to listing.ownerId,
                "participantIds" to listOf(uid, listing.ownerId),
                "enquiryType" to enquiryType,
                "message" to cleanMsg,
                "preferredDate" to preferredDate.take(40),
                "preferredWindow" to preferredWindow.take(40),
                "appointmentStatus" to appointmentState,
                "ownerReply" to "",
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            // Log confirmation notification for sender
            createNotification(
                title = "Enquiry sent",
                body = "Your $enquiryType request for ${listing.title} was recorded.",
                category = "enquiry",
                listingId = listing.id
            )
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun replyToEnquiry(
        enquiryId: String,
        ownerReply: String,
        appointmentStatus: String
    ): Result<Unit> {
        val docPath = "enquiries/$enquiryId"
        return try {
            requireUserId()
            db.collection("enquiries").document(enquiryId).update(
                mapOf(
                    "ownerReply" to ownerReply.trim().take(1000),
                    "appointmentStatus" to appointmentStatus,
                    "status" to "replied",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateAppointmentStatus(
        enquiryId: String,
        appointmentStatus: String
    ): Result<Unit> {
        val docPath = "enquiries/$enquiryId"
        return try {
            requireUserId()
            db.collection("enquiries").document(enquiryId).update(
                mapOf(
                    "appointmentStatus" to appointmentStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeNotifications(): Flow<List<UserNotification>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/notifications"
        emitAll(
            db.collection("users").document(uid).collection("notifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(UserNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun createNotification(
        title: String,
        body: String,
        category: String,
        listingId: String = ""
    ): Result<Unit> {
        var docPath = "users/unauthenticated/notifications"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("notifications").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to title.take(120),
                    "body" to body.take(400),
                    "category" to category,
                    "listingId" to listingId.take(128),
                    "read" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> {
        var docPath = "users/unauthenticated/notifications/$notificationId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("notifications").document(notificationId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "read" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeReports(isAdmin: Boolean): Flow<List<ModerationReport>> = flow {
        val uid = requireUserId()
        val path = "reports"
        val query = if (isAdmin) {
            db.collection("reports")
        } else {
            db.collection("reports").whereEqualTo("reporterId", uid)
        }
        emitAll(
            query.snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ModerationReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }

    suspend fun submitReport(
        listing: PropertyListing,
        reason: String,
        details: String
    ): Result<String> {
        var docPath = "reports"
        return try {
            val uid = requireUserId()
            val cleanDetails = details.trim()
            require(cleanDetails.length in 5..1000) { "Please provide at least 5 characters explaining the issue." }
            val docRef = db.collection("reports").document()
            docPath = docRef.path
            val severity = if (reason in listOf("scam", "outside_ikot_abasi", "impersonation")) "high" else "medium"
            docRef.set(
                mapOf(
                    "listingId" to listing.id,
                    "listingTitle" to listing.title.take(120),
                    "reporterId" to uid,
                    "reason" to reason,
                    "details" to cleanDetails,
                    "severity" to severity,
                    "status" to "open",
                    "resolutionNote" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, status: String, resolutionNote: String): Result<Unit> {
        val docPath = "reports/$reportId"
        return try {
            requireUserId()
            db.collection("reports").document(reportId).update(
                mapOf(
                    "status" to status,
                    "resolutionNote" to resolutionNote.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeActiveBoundary(): Flow<BoundaryVersion?> = flow {
        val uid = requireUserId()
        val path = "boundary_versions"
        emitAll(
            db.collection("boundary_versions")
                .whereEqualTo("active", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(BoundaryVersion::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .firstOrNull()
                }
                .wrapFirestoreErrors(uid, OperationType.LIST, path)
        )
    }
}
