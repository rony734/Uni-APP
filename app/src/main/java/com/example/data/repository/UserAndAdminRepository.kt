package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.AdminAccount
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.OWNER_EMAIL
import com.example.data.model.isOwnerEmail
import com.example.data.model.PlatformSettings
import com.example.data.model.ResidentVerification
import com.example.data.model.UserBadge
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.data.model.Ward
import com.google.firebase.Firebase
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

class UserAndAdminRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    fun isCurrentOwner(): Boolean {
        val u = auth.currentUser ?: return false
        return u.isEmailVerified && isOwnerEmail(u.email)
    }

    suspend fun ensureProfileInitialized(): Result<Unit> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val userRef = db.collection("users").document(uid)
            val snap = userRef.get().await()
            if (!snap.exists()) {
                val name = user.displayName?.takeIf { it.isNotBlank() } ?: "Trilochonpur Resident"
                val email = user.email ?: ""
                val photo = user.photoUrl?.toString() ?: ""
                val profileMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "fullName" to name.take(80),
                    "email" to email.take(120),
                    "wardNumber" to 0,
                    "verificationStatus" to "NOT_SUBMITTED",
                    "verifiedResident" to false,
                    "accountStatus" to "ACTIVE",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (photo.isNotBlank()) profileMap["photoUrl"] = photo.take(500)
                userRef.set(profileMap).await()

                val badgeMap = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "displayName" to name.take(80),
                    "wardNumber" to 0,
                    "verifiedResident" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (photo.isNotBlank()) badgeMap["photoUrl"] = photo.take(500)
                db.collection("user_badges").document(uid).set(badgeMap).await()
            }

            if (isCurrentOwner()) {
                seedInitialConfigurationIfNeeded()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    private suspend fun seedInitialConfigurationIfNeeded() {
        val settingsRef = db.collection("platform_settings").document("config")
        if (!settingsRef.get().await().exists()) {
            val defaults = PlatformSettings()
            settingsRef.set(
                mapOf(
                    "appTitleBn" to defaults.appTitleBn,
                    "appTitleEn" to defaults.appTitleEn,
                    "aboutTextBn" to defaults.aboutTextBn,
                    "aboutTextEn" to defaults.aboutTextEn,
                    "contactEmail" to OWNER_EMAIL,
                    "directPublishCategories" to defaults.directPublishCategories,
                    "approvalRequiredCategories" to defaults.approvalRequiredCategories,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        val existingWards = db.collection("wards").whereGreaterThanOrEqualTo("wardNumber", 1).get().await()
        if (existingWards.isEmpty) {
            val batch = db.batch()
            for (w in 1..9) {
                val ref = db.collection("wards").document("ward_$w")
                batch.set(
                    ref,
                    mapOf(
                        "wardNumber" to w,
                        "nameBn" to "ওয়ার্ড নং $w",
                        "nameEn" to "Ward No. $w",
                        "active" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
        }
    }

    fun observeOwnProfile(uid: String): Flow<UserProfile?> = flow {
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid).snapshots()
                .map { it.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeAdminSession(uid: String): Flow<AdminSession> = flow {
        val path = "admins/$uid"
        val owner = isCurrentOwner()
        emitAll(
            db.collection("admins").document(uid).snapshots()
                .map { snap ->
                    val adminAcc = if (snap.exists()) {
                        snap.toObject(AdminAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                    AdminSession(isOwner = owner, adminAccount = adminAcc)
                }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (fe?.code == FirebaseFirestoreException.Code.PERMISSION_DENIED) {
                        emit(AdminSession(isOwner = owner, adminAccount = null))
                    } else {
                        if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.GET, path)
                        throw error
                    }
                }
        )
    }

    fun observeOwnVerification(uid: String): Flow<ResidentVerification?> = flow {
        val path = "resident_verifications/$uid"
        emitAll(
            db.collection("resident_verifications").document(uid).snapshots()
                .map { if (it.exists()) it.toObject(ResidentVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) else null }
                .catch { error ->
                    val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fe == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) handleFirestoreError(fe ?: error, OperationType.GET, path)
                    throw error
                }
        )
    }

    fun observeWards(): Flow<List<Ward>> =
        db.collection("wards").whereGreaterThanOrEqualTo("wardNumber", 1).snapshots()
            .map { snap -> snap.toObjects(Ward::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.wardNumber } }

    fun observeActiveVillages(): Flow<List<Village>> =
        db.collection("villages").whereEqualTo("active", true).snapshots()
            .map { snap -> snap.toObjects(Village::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.wardNumber } }

    fun observeAllVillagesAdmin(): Flow<List<Village>> =
        db.collection("villages").snapshots()
            .map { snap -> snap.toObjects(Village::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE).sortedBy { it.wardNumber } }

    fun observePlatformSettings(): Flow<PlatformSettings> =
        db.collection("platform_settings").document("config").snapshots()
            .map { snap ->
                snap.toObject(PlatformSettings::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: PlatformSettings()
            }

    fun observeAllUsersAdmin(): Flow<List<UserProfile>> =
        db.collection("users").snapshots()
            .map { snap -> snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observePendingVerificationsAdmin(): Flow<List<ResidentVerification>> =
        db.collection("resident_verifications").snapshots()
            .map { snap ->
                snap.toObjects(ResidentVerification::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeAdminsOwner(): Flow<List<AdminAccount>> =
        db.collection("admins").snapshots()
            .map { snap -> snap.toObjects(AdminAccount::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeAuditLogs(): Flow<List<AdminAuditLog>> =
        db.collection("admin_audit_logs").snapshots()
            .map { snap ->
                snap.toObjects(AdminAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun updateProfile(
        fullName: String,
        phone: String,
        gender: String,
        dob: String,
        wardNumber: Int,
        villageName: String,
        address: String,
        bio: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "users/$uid"
        return try {
            require(fullName.isNotBlank()) { "Full name is required" }
            require(wardNumber in 0..9) { "Ward must be 0..9" }
            val userUpdate = mapOf(
                "fullName" to fullName.trim().take(80),
                "phone" to phone.trim().take(25),
                "gender" to gender,
                "dob" to dob.trim().take(20),
                "wardNumber" to wardNumber,
                "villageName" to villageName.trim().take(80),
                "address" to address.trim().take(200),
                "bio" to bio.trim().take(300),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val badgeUpdate = mapOf(
                "displayName" to fullName.trim().take(80),
                "wardNumber" to wardNumber,
                "villageName" to villageName.trim().take(80),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            val batch = db.batch()
            batch.update(db.collection("users").document(uid), userUpdate)
            batch.update(db.collection("user_badges").document(uid), badgeUpdate)
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun submitVerificationRequest(
        fullName: String,
        wardNumber: Int,
        villageName: String,
        addressDetails: String,
        identityReference: String,
        note: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "resident_verifications/$uid"
        return try {
            require(fullName.isNotBlank()) { "Name required" }
            require(wardNumber in 1..9) { "Select Ward 1-9" }
            require(villageName.isNotBlank()) { "Village name required" }
            require(addressDetails.trim().length >= 3) { "Address details too short" }
            require(identityReference.trim().length >= 3) { "Reference required" }

            val ref = db.collection("resident_verifications").document(uid)
            val exists = ref.get().await().exists()
            if (!exists) {
                val payload = mutableMapOf<String, Any>(
                    "userId" to uid,
                    "fullName" to fullName.trim().take(80),
                    "wardNumber" to wardNumber,
                    "villageName" to villageName.trim().take(80),
                    "addressDetails" to addressDetails.trim().take(300),
                    "identityReference" to identityReference.trim().take(120),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (note.isNotBlank()) payload["note"] = note.trim().take(300)
                ref.set(payload).await()
            } else {
                val update = mutableMapOf<String, Any>(
                    "fullName" to fullName.trim().take(80),
                    "wardNumber" to wardNumber,
                    "villageName" to villageName.trim().take(80),
                    "addressDetails" to addressDetails.trim().take(300),
                    "identityReference" to identityReference.trim().take(120),
                    "status" to "PENDING",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (note.isNotBlank()) update["note"] = note.trim().take(300)
                ref.update(update).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewVerification(
        targetUserId: String,
        newStatus: String,
        reviewNote: String
    ): Result<Unit> {
        val actor = auth.currentUser ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "resident_verifications/$targetUserId"
        return try {
            val isApproved = newStatus == "APPROVED"
            val batch = db.batch()
            batch.update(
                db.collection("resident_verifications").document(targetUserId),
                mapOf(
                    "status" to newStatus,
                    "reviewNote" to reviewNote.trim().take(300),
                    "reviewedBy" to actor.uid,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("users").document(targetUserId),
                mapOf(
                    "verificationStatus" to newStatus,
                    "verifiedResident" to isApproved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                db.collection("user_badges").document(targetUserId),
                mapOf(
                    "verifiedResident" to isApproved,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            logAdminAction("REVIEW_VERIFICATION_$newStatus", "resident_verifications", targetUserId, reviewNote)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateUserAccountStatus(targetUserId: String, status: String): Result<Unit> {
        val path = "users/$targetUserId"
        return try {
            db.collection("users").document(targetUserId)
                .update(mapOf("accountStatus" to status, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            logAdminAction("SET_ACCOUNT_$status", "users", targetUserId, "")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveVillage(
        villageId: String?,
        wardNumber: Int,
        nameBn: String,
        nameEn: String,
        description: String,
        active: Boolean
    ): Result<Unit> {
        val path = "villages/${villageId ?: "new"}"
        return try {
            require(wardNumber in 1..9) { "Ward must be 1..9" }
            require(nameBn.isNotBlank() && nameEn.isNotBlank()) { "Names required" }
            if (villageId.isNullOrBlank()) {
                val payload = mutableMapOf<String, Any>(
                    "wardNumber" to wardNumber,
                    "nameBn" to nameBn.trim().take(80),
                    "nameEn" to nameEn.trim().take(80),
                    "active" to active,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (description.isNotBlank()) payload["description"] = description.trim().take(300)
                db.collection("villages").document().set(payload).await()
                logAdminAction("CREATE_VILLAGE", "villages", nameEn, "Ward $wardNumber")
            } else {
                val update = mutableMapOf<String, Any>(
                    "wardNumber" to wardNumber,
                    "nameBn" to nameBn.trim().take(80),
                    "nameEn" to nameEn.trim().take(80),
                    "active" to active,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (description.isNotBlank()) update["description"] = description.trim().take(300)
                db.collection("villages").document(villageId).update(update).await()
                logAdminAction("UPDATE_VILLAGE", "villages", villageId, "active=$active")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun appointOrUpdateAdmin(
        adminUid: String,
        email: String,
        displayName: String,
        role: AdminRole,
        permissions: List<String>,
        active: Boolean
    ): Result<Unit> {
        val ownerUid = requireUserId()
        val path = "admins/$adminUid"
        return try {
            require(adminUid.isNotBlank() && email.isNotBlank()) { "Admin UID and email required" }
            require(!isOwnerEmail(email)) { "Owner account cannot be modified here" }
            val docRef = db.collection("admins").document(adminUid)
            val exists = docRef.get().await().exists()
            if (!exists) {
                docRef.set(
                    mapOf(
                        "adminUid" to adminUid.trim().take(128),
                        "email" to email.trim().take(120),
                        "displayName" to displayName.trim().ifBlank { email }.take(80),
                        "role" to role.name,
                        "permissions" to permissions.take(15),
                        "active" to active,
                        "assignedBy" to ownerUid,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logAdminAction("APPOINT_ADMIN", "admins", adminUid, "${role.name} ($email)")
            } else {
                docRef.update(
                    mapOf(
                        "email" to email.trim().take(120),
                        "displayName" to displayName.trim().ifBlank { email }.take(80),
                        "role" to role.name,
                        "permissions" to permissions.take(15),
                        "active" to active,
                        "assignedBy" to ownerUid,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                logAdminAction("UPDATE_ADMIN", "admins", adminUid, "${role.name} active=$active")
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun removeAdmin(adminUid: String): Result<Unit> {
        val path = "admins/$adminUid"
        return try {
            db.collection("admins").document(adminUid).delete().await()
            logAdminAction("REMOVE_ADMIN", "admins", adminUid, "")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePlatformSettings(settings: PlatformSettings): Result<Unit> {
        val path = "platform_settings/config"
        return try {
            db.collection("platform_settings").document("config").set(
                mapOf(
                    "appTitleBn" to settings.appTitleBn.take(100),
                    "appTitleEn" to settings.appTitleEn.take(100),
                    "aboutTextBn" to settings.aboutTextBn.take(1000),
                    "aboutTextEn" to settings.aboutTextEn.take(1000),
                    "contactEmail" to settings.contactEmail.take(120),
                    "contactPhone" to settings.contactPhone.take(30),
                    "directPublishCategories" to settings.directPublishCategories.take(20),
                    "approvalRequiredCategories" to settings.approvalRequiredCategories.take(20),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            logAdminAction("UPDATE_PLATFORM_SETTINGS", "platform_settings", "config", "")
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun submitAccountDeletionRequest(reason: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "account_deletion_requests"
        return try {
            require(reason.trim().length >= 3) { "Please provide a brief reason" }
            db.collection("account_deletion_requests").document().set(
                mapOf(
                    "userId" to uid,
                    "reason" to reason.trim().take(400),
                    "status" to "PENDING",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun logAdminAction(
        action: String,
        targetCollection: String,
        targetId: String,
        details: String
    ) {
        val actor = auth.currentUser ?: return
        try {
            val payload = mutableMapOf<String, Any>(
                "actorUid" to actor.uid,
                "actorEmail" to (actor.email ?: ""),
                "action" to action.take(100),
                "targetCollection" to targetCollection.take(60),
                "targetId" to targetId.take(128),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (details.isNotBlank()) payload["details"] = details.take(400)
            db.collection("admin_audit_logs").document().set(payload).await()
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "admin_audit_logs")
        }
    }
}
