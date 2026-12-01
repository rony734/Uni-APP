package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminAccount
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.CommunityNotice
import com.example.data.model.CommunityPost
import com.example.data.model.Complaint
import com.example.data.model.ContentReport
import com.example.data.model.EducationNotice
import com.example.data.model.EmergencyContact
import com.example.data.model.JobPost
import com.example.data.model.LocalDirectoryEntry
import com.example.data.model.MarketplaceListing
import com.example.data.model.MarriageProfile
import com.example.data.model.MarriageRequest
import com.example.data.model.PlatformSettings
import com.example.data.model.ResidentVerification
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.data.repository.CommunityRepository
import com.example.data.repository.ServicesRepository
import com.example.data.repository.UserAndAdminRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class SuperAdminReportData(
    val bloodRequests: List<BloodRequest> = emptyList(),
    val bloodDonors: List<BloodDonor> = emptyList(),
    val marketplaceListings: List<MarketplaceListing> = emptyList(),
    val communityPosts: List<CommunityPost> = emptyList(),
    val marriageProfiles: List<MarriageProfile> = emptyList(),
    val marriageRequests: List<MarriageRequest> = emptyList(),
    val jobs: List<JobPost> = emptyList(),
    val educationNotices: List<EducationNotice> = emptyList(),
    val emergencyContacts: List<EmergencyContact> = emptyList(),
    val directoryEntries: List<LocalDirectoryEntry> = emptyList(),
    val communityNotices: List<CommunityNotice> = emptyList()
)

class AdminViewModel(
    private val userRepo: UserAndAdminRepository,
    private val communityRepo: CommunityRepository,
    private val servicesRepo: ServicesRepository,
    private val session: AdminSession
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val allUsers: StateFlow<List<UserProfile>> =
        (if (session.isAnyAdmin) userRepo.observeAllUsersAdmin() else flowOf(emptyList()))
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val verifications: StateFlow<List<ResidentVerification>> =
        (if (session.hasPermission("MANAGE_VERIFICATIONS", AdminRole.VERIFICATION_MANAGER)) userRepo.observePendingVerificationsAdmin() else flowOf(emptyList()))
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pendingPosts: StateFlow<List<CommunityPost>> =
        (if (session.hasPermission("MODERATE_CONTENT", AdminRole.CONTENT_MODERATOR)) communityRepo.observePendingPostsAdmin() else flowOf(emptyList()))
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pendingMarriage: StateFlow<List<MarriageProfile>> =
        (if (session.hasPermission("MANAGE_MARRIAGE", AdminRole.MARRIAGE_MANAGER)) servicesRepo.observePendingMarriageAdmin() else flowOf(emptyList()))
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val pendingMarketplace: StateFlow<List<MarketplaceListing>> =
        (if (session.hasPermission("MANAGE_MARKETPLACE", AdminRole.MARKETPLACE_MANAGER)) servicesRepo.observePendingMarketplaceAdmin() else flowOf(emptyList()))
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val reports: StateFlow<List<ContentReport>> =
        (if (session.hasPermission("MODERATE_CONTENT", AdminRole.CONTENT_MODERATOR)) communityRepo.observeReportsAdmin() else flowOf(emptyList()))
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val complaints: StateFlow<List<Complaint>> =
        (if (session.hasPermission("MODERATE_CONTENT", AdminRole.CONTENT_MODERATOR) || session.hasPermission("MANAGE_COMPLAINTS")) servicesRepo.observeAllComplaintsAdmin() else flowOf(emptyList()))
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val allVillages: StateFlow<List<Village>> =
        (if (session.isGeneralAdmin) userRepo.observeAllVillagesAdmin() else flowOf(emptyList()))
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val admins: StateFlow<List<AdminAccount>> =
        (if (session.isOwner) userRepo.observeAdminsOwner() else flowOf(emptyList()))
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val auditLogs: StateFlow<List<AdminAuditLog>> =
        (if (session.isGeneralAdmin) userRepo.observeAuditLogs() else flowOf(emptyList()))
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val superAdminReportData: StateFlow<SuperAdminReportData> =
        if (!session.isOwner) {
            flowOf(SuperAdminReportData())
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SuperAdminReportData())
        } else {
            val coreFlow = combine(
                servicesRepo.observeBloodRequestsReport("", isEmergencyManager = true),
                servicesRepo.observeAllBloodDonorsAdmin(),
                servicesRepo.observeMarketplaceReport(isMarketplaceManager = true),
                communityRepo.observeAllPostsAdmin()
            ) { bloodReqs, donors, market, posts ->
                SuperAdminReportData(
                    bloodRequests = bloodReqs,
                    bloodDonors = donors,
                    marketplaceListings = market,
                    communityPosts = posts
                )
            }
            val socialAndJobsFlow = combine(
                servicesRepo.observeAllMarriageProfilesAdmin(),
                servicesRepo.observeAllMarriageRequestsAdmin(),
                servicesRepo.observeAllJobsAdmin(),
                servicesRepo.observeAllEducationAdmin()
            ) { mProfiles, mReqs, jobs, edu ->
                SuperAdminReportData(
                    marriageProfiles = mProfiles,
                    marriageRequests = mReqs,
                    jobs = jobs,
                    educationNotices = edu
                )
            }
            val directoryFlow = combine(
                servicesRepo.observeAllEmergencyAdmin(),
                servicesRepo.observeAllDirectoryAdmin(),
                servicesRepo.observeAllNoticesAdmin()
            ) { emergency, directory, notices ->
                Triple(emergency, directory, notices)
            }
            combine(coreFlow, socialAndJobsFlow, directoryFlow) { core, social, dir ->
                core.copy(
                    marriageProfiles = social.marriageProfiles,
                    marriageRequests = social.marriageRequests,
                    jobs = social.jobs,
                    educationNotices = social.educationNotices,
                    emergencyContacts = dir.first,
                    directoryEntries = dir.second,
                    communityNotices = dir.third
                )
            }
                .catch { if (it is CancellationException) throw it }
                .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), SuperAdminReportData())
        }

    fun reviewVerification(userId: String, status: String, note: String) {
        viewModelScope.launch {
            userRepo.reviewVerification(userId, status, note)
                .onSuccess {
                    servicesRepo.sendNotification(
                        recipientId = userId,
                        type = "VERIFICATION",
                        title = "Resident Verification: $status",
                        message = note.ifBlank { "Your resident verification status was updated to $status." },
                        targetRoute = "profile"
                    )
                    _events.tryEmit("Verification $status")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed") }
        }
    }

    fun moderatePost(post: CommunityPost, newStatus: String, note: String = "") {
        viewModelScope.launch {
            communityRepo.moderatePost(post.id, newStatus, note)
                .onSuccess {
                    userRepo.logAdminAction("MODERATE_POST_$newStatus", "posts", post.id, note)
                    servicesRepo.sendNotification(
                        recipientId = post.authorId,
                        type = if (newStatus == "PUBLISHED") "POST_APPROVED" else "POST_REJECTED",
                        title = "Post $newStatus",
                        message = note.ifBlank { "Your post status changed to $newStatus." },
                        targetRoute = "community"
                    )
                    _events.tryEmit("Post marked $newStatus")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }

    fun moderateMarriage(profile: MarriageProfile, status: String, note: String = "") {
        viewModelScope.launch {
            servicesRepo.moderateMarriageProfile(profile.id, status, note)
                .onSuccess {
                    userRepo.logAdminAction("MODERATE_MARRIAGE_$status", "marriage_profiles", profile.id, note)
                    _events.tryEmit("Matrimonial profile $status")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }

    fun moderateMarketplace(listing: MarketplaceListing, status: String, note: String = "") {
        viewModelScope.launch {
            servicesRepo.updateMarketplaceStatus(listing.id, status, note)
                .onSuccess {
                    userRepo.logAdminAction("MODERATE_MARKET_$status", "marketplace_listings", listing.id, note)
                    _events.tryEmit("Listing $status")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Action failed") }
        }
    }

    fun resolveReport(reportId: String, status: String) {
        viewModelScope.launch {
            communityRepo.resolveReport(reportId, status)
                .onSuccess {
                    userRepo.logAdminAction("RESOLVE_REPORT_$status", "reports", reportId, "")
                    _events.tryEmit("Report $status")
                }
        }
    }

    fun reviewComplaint(complaint: Complaint, status: String, response: String) {
        viewModelScope.launch {
            servicesRepo.reviewComplaint(complaint.id, status, response)
                .onSuccess {
                    userRepo.logAdminAction("REVIEW_COMPLAINT_$status", "complaints", complaint.id, complaint.targetName)
                    servicesRepo.sendNotification(
                        recipientId = complaint.authorId,
                        type = "ANNOUNCEMENT",
                        title = "Complaint Update: $status",
                        message = response.ifBlank { "Your complaint against ${complaint.targetName} is now $status." },
                        targetRoute = "services/complaint"
                    )
                    _events.tryEmit("Complaint marked $status")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update complaint") }
        }
    }

    fun setUserAccountStatus(userId: String, status: String) {
        viewModelScope.launch {
            userRepo.updateUserAccountStatus(userId, status)
                .onSuccess { _events.tryEmit("User status updated to $status") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed") }
        }
    }

    fun saveVillage(villageId: String?, wardNumber: Int, nameBn: String, nameEn: String, description: String, active: Boolean) {
        viewModelScope.launch {
            userRepo.saveVillage(villageId, wardNumber, nameBn, nameEn, description, active)
                .onSuccess { _events.tryEmit("Village saved") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Save failed") }
        }
    }

    fun appointAdmin(uid: String, email: String, name: String, role: AdminRole, permissions: List<String>, active: Boolean) {
        viewModelScope.launch {
            userRepo.appointOrUpdateAdmin(uid, email, name, role, permissions, active)
                .onSuccess { _events.tryEmit("Administrator updated") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed") }
        }
    }

    fun removeAdmin(uid: String) {
        viewModelScope.launch {
            userRepo.removeAdmin(uid)
                .onSuccess { _events.tryEmit("Administrator removed") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed") }
        }
    }

    fun updatePlatformSettings(settings: PlatformSettings) {
        viewModelScope.launch {
            userRepo.updatePlatformSettings(settings)
                .onSuccess { _events.tryEmit("Platform settings updated") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun sendBroadcastNotification(title: String, message: String, type: String = "ANNOUNCEMENT") {
        viewModelScope.launch {
            servicesRepo.sendNotification("ALL", type, title, message, "notifications")
                .onSuccess {
                    userRepo.logAdminAction("BROADCAST_NOTIFICATION", "notifications", "ALL", title)
                    _events.tryEmit("Broadcast notification sent")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Broadcast failed") }
        }
    }

    fun markBloodRequestFulfilled(requestId: String) {
        viewModelScope.launch {
            servicesRepo.markBloodRequestFulfilled(requestId)
                .onSuccess {
                    userRepo.logAdminAction("MARK_BLOOD_FULFILLED", "blood_requests", requestId, "Marked done from Service Reports")
                    _events.tryEmit("Blood request marked done")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }
}
