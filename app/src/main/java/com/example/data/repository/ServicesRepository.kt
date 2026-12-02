package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AppNotification
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.CommunityNotice
import com.example.data.model.Complaint
import com.example.data.model.EducationNotice
import com.example.data.model.EmergencyContact
import com.example.data.model.JobPost
import com.example.data.model.LocalDirectoryEntry
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceListing
import com.example.data.model.MarriageProfile
import com.example.data.model.MarriageRequest
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ServicesRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    // --- BLOOD DONORS & REQUESTS ---
    fun observeBloodDonors(): Flow<List<BloodDonor>> =
        db.collection("blood_donors").whereEqualTo("listed", true).snapshots()
            .map { it.toObjects(BloodDonor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllBloodDonorsAdmin(): Flow<List<BloodDonor>> =
        db.collection("blood_donors").snapshots()
            .map { it.toObjects(BloodDonor::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeActiveBloodRequests(): Flow<List<BloodRequest>> =
        db.collection("blood_requests").whereEqualTo("status", "ACTIVE").snapshots()
            .map { snap ->
                snap.toObjects(BloodRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeBloodRequestsReport(uid: String, isEmergencyManager: Boolean): Flow<List<BloodRequest>> {
        if (isEmergencyManager) {
            return db.collection("blood_requests").snapshots()
                .map { snap ->
                    snap.toObjects(BloodRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }
        val publicFlow = db.collection("blood_requests")
            .whereIn("status", listOf("ACTIVE", "FULFILLED"))
            .snapshots()
            .map { snap ->
                snap.toObjects(BloodRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        val ownFlow = db.collection("blood_requests")
            .whereEqualTo("requesterId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(BloodRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }
        return combine(publicFlow, ownFlow) { publicList, ownList ->
            (publicList + ownList)
                .distinctBy { it.id }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun saveBloodDonorProfile(
        name: String,
        bloodGroup: String,
        wardNumber: Int,
        villageName: String,
        lastDonationDate: String,
        available: Boolean,
        listed: Boolean,
        consentToShareContact: Boolean,
        contactPhone: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val ref = db.collection("blood_donors").document(uid)
        return try {
            require(wardNumber in 1..9) { "Ward 1-9 required" }
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "name" to name.trim().take(80),
                "bloodGroup" to bloodGroup,
                "wardNumber" to wardNumber,
                "available" to available,
                "listed" to listed,
                "consentToShareContact" to consentToShareContact,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (villageName.isNotBlank()) payload["villageName"] = villageName.trim().take(80)
            if (lastDonationDate.isNotBlank()) payload["lastDonationDate"] = lastDonationDate.trim().take(30)
            if (consentToShareContact && contactPhone.isNotBlank()) {
                payload["contactPhone"] = contactPhone.trim().take(25)
            }
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun createBloodRequest(
        requesterName: String,
        patientName: String,
        bloodGroup: String,
        unitsNeeded: Int,
        hospitalOrLocation: String,
        wardNumber: Int,
        contactPhone: String,
        urgency: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            require(patientName.isNotBlank() && contactPhone.trim().length >= 5) { "Valid patient name & phone required" }
            db.collection("blood_requests").document().set(
                mapOf(
                    "requesterId" to uid,
                    "requesterName" to requesterName.take(80),
                    "patientName" to patientName.trim().take(80),
                    "bloodGroup" to bloodGroup,
                    "unitsNeeded" to unitsNeeded.coerceIn(1, 20),
                    "hospitalOrLocation" to hospitalOrLocation.trim().take(200),
                    "wardNumber" to wardNumber.coerceIn(1, 9),
                    "contactPhone" to contactPhone.trim().take(25),
                    "urgency" to urgency,
                    "status" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "blood_requests")
            Result.failure(e)
        }
    }

    suspend fun markBloodRequestFulfilled(requestId: String): Result<Unit> =
        try {
            db.collection("blood_requests").document(requestId)
                .update(mapOf("status" to "FULFILLED", "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "blood_requests/$requestId")
            Result.failure(e)
        }

    // --- MARKETPLACE ---
    fun observeApprovedMarketplace(): Flow<List<MarketplaceListing>> =
        db.collection("marketplace_listings").whereEqualTo("status", "APPROVED").snapshots()
            .map { snap ->
                snap.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeOwnMarketplace(uid: String): Flow<List<MarketplaceListing>> =
        db.collection("marketplace_listings").whereEqualTo("sellerId", uid).snapshots()
            .map { snap ->
                snap.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observePendingMarketplaceAdmin(): Flow<List<MarketplaceListing>> =
        db.collection("marketplace_listings").whereEqualTo("status", "PENDING").snapshots()
            .map { snap -> snap.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeMarketplaceReport(isMarketplaceManager: Boolean): Flow<List<MarketplaceListing>> =
        if (isMarketplaceManager) {
            db.collection("marketplace_listings").snapshots()
                .map { snap ->
                    snap.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        } else {
            db.collection("marketplace_listings")
                .whereIn("status", listOf("APPROVED", "SOLD"))
                .snapshots()
                .map { snap ->
                    snap.toObjects(MarketplaceListing::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
        }

    suspend fun createMarketplaceListing(
        seller: UserProfile,
        title: String,
        description: String,
        category: MarketplaceCategory,
        priceBdt: Long,
        wardNumber: Int,
        villageName: String,
        contactNote: String
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            require(title.isNotBlank() && description.isNotBlank()) { "Title and description required" }
            val status = if (category.requiresApproval) "PENDING" else "APPROVED"
            val payload = mutableMapOf<String, Any>(
                "sellerId" to uid,
                "sellerName" to seller.fullName.ifBlank { "Seller" }.take(80),
                "sellerVerified" to seller.verifiedResident,
                "title" to title.trim().take(120),
                "description" to description.trim().take(1200),
                "category" to category.name,
                "priceBdt" to priceBdt.coerceAtLeast(0L),
                "wardNumber" to wardNumber.coerceIn(1, 9),
                "status" to status,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (villageName.isNotBlank()) payload["villageName"] = villageName.trim().take(80)
            if (contactNote.isNotBlank()) payload["contactNote"] = contactNote.trim().take(120)
            db.collection("marketplace_listings").document().set(payload).await()
            Result.success(status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "marketplace_listings")
            Result.failure(e)
        }
    }

    suspend fun updateMarketplaceStatus(listingId: String, status: String, note: String = ""): Result<Unit> =
        try {
            val update = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (note.isNotBlank()) update["moderationNote"] = note.trim().take(300)
            db.collection("marketplace_listings").document(listingId).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "marketplace_listings/$listingId")
            Result.failure(e)
        }

    suspend fun updateMarketplaceListing(
        listingId: String,
        title: String,
        description: String,
        category: MarketplaceCategory,
        priceBdt: Long,
        wardNumber: Int,
        villageName: String,
        contactNote: String,
        status: String? = null,
        moderationNote: String? = null
    ): Result<Unit> =
        try {
            require(title.isNotBlank() && description.isNotBlank()) { "Title and description required" }
            val update = mutableMapOf<String, Any>(
                "title" to title.trim().take(120),
                "description" to description.trim().take(1200),
                "category" to category.name,
                "priceBdt" to priceBdt.coerceAtLeast(0L),
                "wardNumber" to wardNumber.coerceIn(1, 9),
                "villageName" to villageName.trim().take(80),
                "contactNote" to contactNote.trim().take(120),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!status.isNullOrBlank()) update["status"] = status
            if (moderationNote != null) update["moderationNote"] = moderationNote.trim().take(300)
            db.collection("marketplace_listings").document(listingId).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "marketplace_listings/$listingId")
            Result.failure(e)
        }

    suspend fun deleteMarketplaceListing(listingId: String): Result<Unit> =
        try {
            db.collection("marketplace_listings").document(listingId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "marketplace_listings/$listingId")
            Result.failure(e)
        }

    // --- MATRIMONIAL ---
    fun observeApprovedMarriageProfiles(): Flow<List<MarriageProfile>> =
        db.collection("marriage_profiles").whereEqualTo("status", "APPROVED").snapshots()
            .map { snap ->
                snap.toObjects(MarriageProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeOwnMarriageProfiles(uid: String): Flow<List<MarriageProfile>> =
        db.collection("marriage_profiles").whereEqualTo("authorId", uid).snapshots()
            .map { snap -> snap.toObjects(MarriageProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observePendingMarriageAdmin(): Flow<List<MarriageProfile>> =
        db.collection("marriage_profiles").whereEqualTo("status", "PENDING").snapshots()
            .map { snap -> snap.toObjects(MarriageProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllMarriageProfilesAdmin(): Flow<List<MarriageProfile>> =
        db.collection("marriage_profiles").snapshots()
            .map { snap ->
                snap.toObjects(MarriageProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeAllMarriageRequestsAdmin(): Flow<List<MarriageRequest>> =
        db.collection("marriage_requests").snapshots()
            .map { snap ->
                snap.toObjects(MarriageRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeMarriageRequests(uid: String): Flow<List<MarriageRequest>> {
        val sent = db.collection("marriage_requests").whereEqualTo("senderId", uid).snapshots()
            .map { it.toObjects(MarriageRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        val received = db.collection("marriage_requests").whereEqualTo("profileOwnerId", uid).snapshots()
            .map { it.toObjects(MarriageRequest::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
        return combine(sent, received) { s, r ->
            (s + r).distinctBy { it.id }.sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    }

    suspend fun createMarriageProfile(
        profileType: String,
        displayName: String,
        age: Int,
        height: String,
        education: String,
        occupation: String,
        maritalStatus: String,
        religion: String,
        wardNumber: Int,
        villageName: String,
        about: String,
        partnerPreferences: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            require(age in 18..90) { "Age must be 18+" }
            require(displayName.isNotBlank() && education.isNotBlank() && occupation.isNotBlank()) { "Required fields missing" }
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "profileType" to profileType,
                "displayName" to displayName.trim().take(80),
                "age" to age,
                "education" to education.trim().take(120),
                "occupation" to occupation.trim().take(120),
                "maritalStatus" to maritalStatus.trim().take(40),
                "wardNumber" to wardNumber.coerceIn(1, 9),
                "villageName" to villageName.trim().ifBlank { "Ward $wardNumber" }.take(80),
                "about" to about.trim().take(1000),
                "contactPreference" to "Contact request only",
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (height.isNotBlank()) payload["height"] = height.trim().take(30)
            if (religion.isNotBlank()) payload["religion"] = religion.trim().take(40)
            if (partnerPreferences.isNotBlank()) payload["partnerPreferences"] = partnerPreferences.trim().take(600)
            db.collection("marriage_profiles").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "marriage_profiles")
            Result.failure(e)
        }
    }

    suspend fun sendMarriageContactRequest(
        profile: MarriageProfile,
        senderName: String,
        message: String,
        senderContactInfo: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            require(profile.authorId != uid) { "Cannot send request to your own profile" }
            require(message.isNotBlank()) { "Message is required" }
            val payload = mutableMapOf<String, Any>(
                "profileId" to profile.id,
                "profileDisplayName" to profile.displayName.take(80),
                "profileOwnerId" to profile.authorId,
                "senderId" to uid,
                "senderName" to senderName.take(80),
                "message" to message.trim().take(600),
                "status" to "PENDING",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (senderContactInfo.isNotBlank()) payload["senderContactInfo"] = senderContactInfo.trim().take(200)
            db.collection("marriage_requests").document().set(payload).await()
            sendNotification(
                recipientId = profile.authorId,
                type = "MARRIAGE_REQUEST",
                title = "New Matrimonial Request",
                message = "$senderName sent a contact request for ${profile.displayName}",
                targetRoute = "services/matrimonial"
            )
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "marriage_requests")
            Result.failure(e)
        }
    }

    suspend fun respondMarriageRequest(
        requestId: String,
        status: String,
        ownerContactReply: String
    ): Result<Unit> =
        try {
            val update = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (ownerContactReply.isNotBlank()) update["ownerContactReply"] = ownerContactReply.trim().take(200)
            db.collection("marriage_requests").document(requestId).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "marriage_requests/$requestId")
            Result.failure(e)
        }

    suspend fun moderateMarriageProfile(profileId: String, status: String, note: String = ""): Result<Unit> =
        try {
            val update = mutableMapOf<String, Any>(
                "status" to status,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (note.isNotBlank()) update["moderationNote"] = note.trim().take(300)
            db.collection("marriage_profiles").document(profileId).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "marriage_profiles/$profileId")
            Result.failure(e)
        }

    // --- JOBS & EDUCATION ---
    fun observeJobs(): Flow<List<JobPost>> =
        db.collection("job_posts").whereEqualTo("active", true).snapshots()
            .map { snap -> snap.toObjects(JobPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeAllJobsAdmin(): Flow<List<JobPost>> =
        db.collection("job_posts").snapshots()
            .map { snap -> snap.toObjects(JobPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeEducationNotices(): Flow<List<EducationNotice>> =
        db.collection("education_notices").whereEqualTo("active", true).snapshots()
            .map { snap -> snap.toObjects(EducationNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }

    fun observeAllEducationAdmin(): Flow<List<EducationNotice>> =
        db.collection("education_notices").snapshots()
            .map { snap -> snap.toObjects(EducationNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedByDescending { it.createdAt?.seconds ?: 0L } }

    suspend fun createJobPost(
        title: String,
        organization: String,
        jobType: String,
        location: String,
        salaryOrNote: String,
        applicationInfo: String,
        contactInfo: String,
        expiryDate: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "title" to title.trim().take(120),
                "organization" to organization.trim().take(120),
                "jobType" to jobType,
                "location" to location.trim().take(120),
                "applicationInfo" to applicationInfo.trim().take(600),
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (salaryOrNote.isNotBlank()) payload["salaryOrNote"] = salaryOrNote.trim().take(200)
            if (contactInfo.isNotBlank()) payload["contactInfo"] = contactInfo.trim().take(120)
            if (expiryDate.isNotBlank()) payload["expiryDate"] = expiryDate.trim().take(30)
            db.collection("job_posts").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "job_posts")
            Result.failure(e)
        }
    }

    suspend fun updateJobPost(
        jobId: String,
        title: String,
        organization: String,
        jobType: String,
        location: String,
        salaryOrNote: String,
        applicationInfo: String,
        contactInfo: String,
        expiryDate: String,
        active: Boolean = true
    ): Result<Unit> =
        try {
            db.collection("job_posts").document(jobId).update(
                mapOf(
                    "title" to title.trim().take(120),
                    "organization" to organization.trim().take(120),
                    "jobType" to jobType,
                    "location" to location.trim().take(120),
                    "salaryOrNote" to salaryOrNote.trim().take(200),
                    "applicationInfo" to applicationInfo.trim().take(600),
                    "contactInfo" to contactInfo.trim().take(120),
                    "expiryDate" to expiryDate.trim().take(30),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "job_posts/$jobId")
            Result.failure(e)
        }

    suspend fun deleteJobPost(jobId: String): Result<Unit> =
        try {
            db.collection("job_posts").document(jobId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "job_posts/$jobId")
            Result.failure(e)
        }

    suspend fun createEducationNotice(
        category: String,
        title: String,
        details: String,
        wardNumber: Int,
        contactInfo: String,
        authorName: String = "",
        subjectOrClass: String = "",
        scheduleOrFee: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "category" to category,
                "title" to title.trim().take(150),
                "details" to details.trim().take(1000),
                "wardNumber" to wardNumber.coerceIn(0, 9),
                "status" to "OPEN",
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (authorName.isNotBlank()) payload["authorName"] = authorName.trim().take(80)
            if (subjectOrClass.isNotBlank()) payload["subjectOrClass"] = subjectOrClass.trim().take(120)
            if (scheduleOrFee.isNotBlank()) payload["scheduleOrFee"] = scheduleOrFee.trim().take(120)
            if (contactInfo.isNotBlank()) payload["contactInfo"] = contactInfo.trim().take(120)
            db.collection("education_notices").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "education_notices")
            Result.failure(e)
        }
    }

    suspend fun updateEducationNotice(
        noticeId: String,
        category: String,
        title: String,
        details: String,
        wardNumber: Int,
        contactInfo: String,
        subjectOrClass: String = "",
        scheduleOrFee: String = "",
        status: String? = null,
        active: Boolean = true
    ): Result<Unit> =
        try {
            val update = mutableMapOf<String, Any>(
                "category" to category,
                "title" to title.trim().take(150),
                "details" to details.trim().take(1000),
                "subjectOrClass" to subjectOrClass.trim().take(120),
                "scheduleOrFee" to scheduleOrFee.trim().take(120),
                "wardNumber" to wardNumber.coerceIn(0, 9),
                "contactInfo" to contactInfo.trim().take(120),
                "active" to active,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!status.isNullOrBlank()) update["status"] = status
            db.collection("education_notices").document(noticeId).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "education_notices/$noticeId")
            Result.failure(e)
        }

    suspend fun markEducationTuitionFulfilled(noticeId: String, fulfilled: Boolean = true): Result<Unit> =
        try {
            db.collection("education_notices").document(noticeId).update(
                mapOf(
                    "status" to if (fulfilled) "FULFILLED" else "OPEN",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "education_notices/$noticeId")
            Result.failure(e)
        }

    suspend fun deleteEducationNotice(noticeId: String): Result<Unit> =
        try {
            db.collection("education_notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "education_notices/$noticeId")
            Result.failure(e)
        }

    // --- EMERGENCY, DIRECTORY & NOTICES ---
    fun observeEmergencyContacts(): Flow<List<EmergencyContact>> =
        db.collection("emergency_contacts").whereEqualTo("active", true).snapshots()
            .map { it.toObjects(EmergencyContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllEmergencyAdmin(): Flow<List<EmergencyContact>> =
        db.collection("emergency_contacts").snapshots()
            .map { it.toObjects(EmergencyContact::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeLocalDirectory(): Flow<List<LocalDirectoryEntry>> =
        db.collection("local_directory").whereEqualTo("active", true).snapshots()
            .map { it.toObjects(LocalDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAllDirectoryAdmin(): Flow<List<LocalDirectoryEntry>> =
        db.collection("local_directory").snapshots()
            .map { it.toObjects(LocalDirectoryEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeCommunityNotices(): Flow<List<CommunityNotice>> =
        db.collection("community_notices").whereEqualTo("active", true).snapshots()
            .map { snap ->
                snap.toObjects(CommunityNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<CommunityNotice> { it.pinned }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }

    fun observeAllNoticesAdmin(): Flow<List<CommunityNotice>> =
        db.collection("community_notices").snapshots()
            .map { snap ->
                snap.toObjects(CommunityNotice::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedWith(compareByDescending<CommunityNotice> { it.pinned }.thenByDescending { it.createdAt?.seconds ?: 0L })
            }

    suspend fun createEmergencyContact(
        serviceType: String,
        name: String,
        profession: String = "",
        phone: String,
        address: String,
        wardNumber: Int,
        officialSourceNote: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "serviceType" to serviceType,
                "name" to name.trim().take(120),
                "phone" to phone.trim().take(30),
                "wardNumber" to wardNumber.coerceIn(0, 9),
                "active" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (profession.isNotBlank()) payload["profession"] = profession.trim().take(100)
            if (address.isNotBlank()) payload["address"] = address.trim().take(200)
            if (officialSourceNote.isNotBlank()) payload["officialSourceNote"] = officialSourceNote.trim().take(150)
            db.collection("emergency_contacts").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "emergency_contacts")
            Result.failure(e)
        }
    }

    suspend fun updateEmergencyContact(
        contactId: String,
        serviceType: String,
        name: String,
        profession: String = "",
        phone: String,
        address: String,
        wardNumber: Int,
        officialSourceNote: String,
        active: Boolean = true
    ): Result<Unit> =
        try {
            db.collection("emergency_contacts").document(contactId).update(
                mapOf(
                    "serviceType" to serviceType,
                    "name" to name.trim().take(120),
                    "profession" to profession.trim().take(100),
                    "phone" to phone.trim().take(30),
                    "address" to address.trim().take(200),
                    "wardNumber" to wardNumber.coerceIn(0, 9),
                    "officialSourceNote" to officialSourceNote.trim().take(150),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "emergency_contacts/$contactId")
            Result.failure(e)
        }

    suspend fun deleteEmergencyContact(contactId: String): Result<Unit> =
        try {
            db.collection("emergency_contacts").document(contactId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "emergency_contacts/$contactId")
            Result.failure(e)
        }

    suspend fun createDirectoryEntry(
        domain: String,
        subCategory: String,
        name: String,
        description: String,
        wardNumber: Int,
        villageName: String,
        contactPhone: String,
        headOrContactName: String = "",
        hoursOrSeason: String = "",
        extraNote: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "domain" to domain,
                "subCategory" to subCategory.trim().take(60),
                "name" to name.trim().take(120),
                "description" to description.trim().take(800),
                "wardNumber" to wardNumber.coerceIn(0, 9),
                "active" to true,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (headOrContactName.isNotBlank()) payload["headOrContactName"] = headOrContactName.trim().take(100)
            if (hoursOrSeason.isNotBlank()) payload["hoursOrSeason"] = hoursOrSeason.trim().take(100)
            if (extraNote.isNotBlank()) payload["extraNote"] = extraNote.trim().take(150)
            if (villageName.isNotBlank()) payload["villageName"] = villageName.trim().take(80)
            if (contactPhone.isNotBlank()) payload["contactPhone"] = contactPhone.trim().take(30)
            db.collection("local_directory").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "local_directory")
            Result.failure(e)
        }
    }

    suspend fun updateDirectoryEntry(
        entryId: String,
        domain: String,
        subCategory: String,
        name: String,
        description: String,
        wardNumber: Int,
        villageName: String,
        contactPhone: String,
        headOrContactName: String = "",
        hoursOrSeason: String = "",
        extraNote: String = "",
        active: Boolean = true
    ): Result<Unit> =
        try {
            db.collection("local_directory").document(entryId).update(
                mapOf(
                    "domain" to domain,
                    "subCategory" to subCategory.trim().take(60),
                    "name" to name.trim().take(120),
                    "description" to description.trim().take(800),
                    "headOrContactName" to headOrContactName.trim().take(100),
                    "hoursOrSeason" to hoursOrSeason.trim().take(100),
                    "extraNote" to extraNote.trim().take(150),
                    "wardNumber" to wardNumber.coerceIn(0, 9),
                    "villageName" to villageName.trim().take(80),
                    "contactPhone" to contactPhone.trim().take(30),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "local_directory/$entryId")
            Result.failure(e)
        }

    suspend fun deleteDirectoryEntry(entryId: String): Result<Unit> =
        try {
            db.collection("local_directory").document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "local_directory/$entryId")
            Result.failure(e)
        }

    suspend fun createCommunityNotice(
        noticeType: String,
        title: String,
        body: String,
        wardNumber: Int,
        eventDate: String,
        pinned: Boolean,
        venue: String = "",
        organizerOrContact: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "noticeType" to noticeType,
                "title" to title.trim().take(150),
                "body" to body.trim().take(1500),
                "wardNumber" to wardNumber.coerceIn(0, 9),
                "pinned" to pinned,
                "active" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (eventDate.isNotBlank()) payload["eventDate"] = eventDate.trim().take(40)
            if (venue.isNotBlank()) payload["venue"] = venue.trim().take(150)
            if (organizerOrContact.isNotBlank()) payload["organizerOrContact"] = organizerOrContact.trim().take(120)
            db.collection("community_notices").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "community_notices")
            Result.failure(e)
        }
    }

    suspend fun updateCommunityNotice(
        noticeId: String,
        noticeType: String,
        title: String,
        body: String,
        wardNumber: Int,
        eventDate: String,
        pinned: Boolean,
        venue: String = "",
        organizerOrContact: String = "",
        active: Boolean = true
    ): Result<Unit> =
        try {
            db.collection("community_notices").document(noticeId).update(
                mapOf(
                    "noticeType" to noticeType,
                    "title" to title.trim().take(150),
                    "body" to body.trim().take(1500),
                    "wardNumber" to wardNumber.coerceIn(0, 9),
                    "eventDate" to eventDate.trim().take(40),
                    "venue" to venue.trim().take(150),
                    "organizerOrContact" to organizerOrContact.trim().take(120),
                    "pinned" to pinned,
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "community_notices/$noticeId")
            Result.failure(e)
        }

    suspend fun deleteCommunityNotice(noticeId: String): Result<Unit> =
        try {
            db.collection("community_notices").document(noticeId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "community_notices/$noticeId")
            Result.failure(e)
        }

    // --- NOTIFICATIONS ---
    fun observeNotifications(uid: String): Flow<List<AppNotification>> =
        db.collection("notifications")
            .whereIn("recipientId", listOf(uid, "ALL"))
            .snapshots()
            .map { snap ->
                snap.toObjects(AppNotification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun sendNotification(
        recipientId: String,
        type: String,
        title: String,
        message: String,
        targetRoute: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            val payload = mutableMapOf<String, Any>(
                "recipientId" to recipientId,
                "senderId" to uid,
                "type" to type,
                "title" to title.trim().take(120),
                "message" to message.trim().take(500),
                "read" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (targetRoute.isNotBlank()) payload["targetRoute"] = targetRoute.take(100)
            db.collection("notifications").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "notifications")
            Result.failure(e)
        }
    }

    suspend fun markNotificationRead(notificationId: String): Result<Unit> =
        try {
            db.collection("notifications").document(notificationId)
                .update("read", true)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, "notifications/$notificationId")
            Result.failure(e)
        }

    // --- COMPLAINTS & CORRUPTION REPORTS ---
    fun observeOwnComplaints(uid: String): Flow<List<Complaint>> =
        db.collection("complaints")
            .whereEqualTo("authorId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeAllComplaintsAdmin(): Flow<List<Complaint>> =
        db.collection("complaints")
            .snapshots()
            .map { snap ->
                snap.toObjects(Complaint::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun submitComplaint(
        authorName: String,
        targetType: String,
        targetName: String,
        departmentOrCategory: String,
        wardNumber: Int,
        locationDetails: String,
        subject: String,
        description: String,
        corruptionRelated: Boolean,
        attachmentName: String,
        attachmentMimeType: String,
        attachmentDataBase64: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        return try {
            require(targetName.trim().length >= 2) { "Shop, organization, or employee name is required" }
            require(subject.trim().length >= 3) { "Complaint subject must be at least 3 characters" }
            require(description.trim().length >= 5) { "Complaint description must be at least 5 characters" }
            require(attachmentDataBase64.length <= 400_000) { "Attachment exceeds maximum size (300 KB)" }

            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to authorName.trim().ifBlank { "Resident" }.take(80),
                "targetType" to targetType,
                "targetName" to targetName.trim().take(120),
                "wardNumber" to wardNumber.coerceIn(0, 9),
                "subject" to subject.trim().take(150),
                "description" to description.trim().take(2000),
                "corruptionRelated" to corruptionRelated,
                "status" to "SUBMITTED",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (departmentOrCategory.isNotBlank()) payload["departmentOrCategory"] = departmentOrCategory.trim().take(80)
            if (locationDetails.isNotBlank()) payload["locationDetails"] = locationDetails.trim().take(200)
            if (attachmentDataBase64.isNotBlank()) {
                payload["attachmentName"] = attachmentName.trim().ifBlank { "attachment" }.take(150)
                payload["attachmentMimeType"] = attachmentMimeType.trim().ifBlank { "application/octet-stream" }.take(80)
                payload["attachmentDataBase64"] = attachmentDataBase64
            }
            db.collection("complaints").document().set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "complaints")
            Result.failure(e)
        }
    }

    suspend fun reviewComplaint(
        complaintId: String,
        status: String,
        adminResponse: String
    ): Result<Unit> {
        val actorUid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "complaints/$complaintId"
        return try {
            val update = mutableMapOf<String, Any>(
                "status" to status,
                "reviewedBy" to actorUid,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (adminResponse.isNotBlank()) update["adminResponse"] = adminResponse.trim().take(500)
            db.collection("complaints").document(complaintId).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteComplaint(complaintId: String): Result<Unit> =
        try {
            db.collection("complaints").document(complaintId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "complaints/$complaintId")
            Result.failure(e)
        }
}
