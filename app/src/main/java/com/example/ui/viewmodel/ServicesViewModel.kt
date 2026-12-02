package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.ServicesRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class ServicesViewModel(
    private val repo: ServicesRepository,
    private val currentUserId: String
) : ViewModel() {

    private val _events = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val events = _events.asSharedFlow()

    val bloodDonorsState: StateFlow<UiState<List<BloodDonor>>> = repo.observeBloodDonors().toUiState("blood_donors")
    val bloodRequestsState: StateFlow<UiState<List<BloodRequest>>> = repo.observeActiveBloodRequests().toUiState("blood_requests")
    val marketplaceState: StateFlow<UiState<List<MarketplaceListing>>> = repo.observeApprovedMarketplace().toUiState("marketplace")
    val ownMarketplace: StateFlow<List<MarketplaceListing>> = repo.observeOwnMarketplace(currentUserId)
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val marriageProfilesState: StateFlow<UiState<List<MarriageProfile>>> = repo.observeApprovedMarriageProfiles().toUiState("marriage_profiles")
    val ownMarriageProfiles: StateFlow<List<MarriageProfile>> = repo.observeOwnMarriageProfiles(currentUserId)
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())
    val marriageRequests: StateFlow<List<MarriageRequest>> = repo.observeMarriageRequests(currentUserId)
        .catch { if (it is CancellationException) throw it }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val jobsState: StateFlow<UiState<List<JobPost>>> = repo.observeJobs().toUiState("jobs")
    val educationState: StateFlow<UiState<List<EducationNotice>>> = repo.observeEducationNotices().toUiState("education")
    val emergencyContactsState: StateFlow<UiState<List<EmergencyContact>>> = repo.observeEmergencyContacts().toUiState("emergency")
    val localDirectoryState: StateFlow<UiState<List<LocalDirectoryEntry>>> = repo.observeLocalDirectory().toUiState("directory")
    val communityNoticesState: StateFlow<UiState<List<CommunityNotice>>> = repo.observeCommunityNotices().toUiState("notices")
    val notificationsState: StateFlow<UiState<List<AppNotification>>> = repo.observeNotifications(currentUserId).toUiState("notifications")
    val ownComplaintsState: StateFlow<UiState<List<Complaint>>> = repo.observeOwnComplaints(currentUserId).toUiState("complaints")

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("ServicesVM", "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun saveDonor(
        name: String,
        bloodGroup: String,
        wardNumber: Int,
        villageName: String,
        lastDonationDate: String,
        available: Boolean,
        listed: Boolean,
        consentToShareContact: Boolean,
        contactPhone: String
    ) {
        viewModelScope.launch {
            repo.saveBloodDonorProfile(name, bloodGroup, wardNumber, villageName, lastDonationDate, available, listed, consentToShareContact, contactPhone)
                .onSuccess { _events.tryEmit("Blood donor profile saved") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to save donor") }
        }
    }

    fun createBloodRequest(
        requesterName: String,
        patientName: String,
        bloodGroup: String,
        unitsNeeded: Int,
        hospitalOrLocation: String,
        wardNumber: Int,
        contactPhone: String,
        urgency: String
    ) {
        viewModelScope.launch {
            repo.createBloodRequest(requesterName, patientName, bloodGroup, unitsNeeded, hospitalOrLocation, wardNumber, contactPhone, urgency)
                .onSuccess { _events.tryEmit("Emergency blood request posted") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to post blood request") }
        }
    }

    fun markBloodRequestFulfilled(requestId: String) {
        viewModelScope.launch {
            repo.markBloodRequestFulfilled(requestId)
                .onSuccess { _events.tryEmit("Blood request marked fulfilled") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun createListing(
        seller: UserProfile,
        title: String,
        description: String,
        category: MarketplaceCategory,
        priceBdt: Long,
        wardNumber: Int,
        villageName: String,
        contactNote: String
    ) {
        viewModelScope.launch {
            repo.createMarketplaceListing(seller, title, description, category, priceBdt, wardNumber, villageName, contactNote)
                .onSuccess { status ->
                    _events.tryEmit(if (status == "APPROVED") "Listing published" else "Listing submitted for admin approval")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Listing failed") }
        }
    }

    fun markListingSold(listingId: String) {
        viewModelScope.launch {
            repo.updateMarketplaceStatus(listingId, "SOLD")
                .onSuccess { _events.tryEmit("Marked as sold") }
        }
    }

    fun updateListing(
        listingId: String,
        title: String,
        description: String,
        category: MarketplaceCategory,
        priceBdt: Long,
        wardNumber: Int,
        villageName: String,
        contactNote: String
    ) {
        viewModelScope.launch {
            repo.updateMarketplaceListing(listingId, title, description, category, priceBdt, wardNumber, villageName, contactNote)
                .onSuccess { _events.tryEmit("Marketplace listing updated") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun deleteListing(listingId: String) {
        viewModelScope.launch {
            repo.deleteMarketplaceListing(listingId)
                .onSuccess { _events.tryEmit("Listing deleted") }
        }
    }

    fun createMarriageProfile(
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
    ) {
        viewModelScope.launch {
            repo.createMarriageProfile(profileType, displayName, age, height, education, occupation, maritalStatus, religion, wardNumber, villageName, about, partnerPreferences)
                .onSuccess { _events.tryEmit("Matrimonial profile submitted for admin approval") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Submission failed") }
        }
    }

    fun sendMarriageRequest(profile: MarriageProfile, senderName: String, message: String, senderContactInfo: String) {
        viewModelScope.launch {
            repo.sendMarriageContactRequest(profile, senderName, message, senderContactInfo)
                .onSuccess { _events.tryEmit("Contact request sent privately") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to send request") }
        }
    }

    fun respondMarriageRequest(requestId: String, status: String, ownerContactReply: String) {
        viewModelScope.launch {
            repo.respondMarriageRequest(requestId, status, ownerContactReply)
                .onSuccess { _events.tryEmit("Response sent") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to respond") }
        }
    }

    fun createJobPost(
        title: String,
        organization: String,
        jobType: String,
        location: String,
        salaryOrNote: String,
        applicationInfo: String,
        contactInfo: String,
        expiryDate: String
    ) {
        viewModelScope.launch {
            repo.createJobPost(title, organization, jobType, location, salaryOrNote, applicationInfo, contactInfo, expiryDate)
                .onSuccess { _events.tryEmit("Job circular published") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to publish job") }
        }
    }

    fun updateJobPost(
        jobId: String,
        title: String,
        organization: String,
        jobType: String,
        location: String,
        salaryOrNote: String,
        applicationInfo: String,
        contactInfo: String,
        expiryDate: String
    ) {
        viewModelScope.launch {
            repo.updateJobPost(jobId, title, organization, jobType, location, salaryOrNote, applicationInfo, contactInfo, expiryDate)
                .onSuccess { _events.tryEmit("Job circular updated") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update job") }
        }
    }

    fun deleteJobPost(jobId: String) {
        viewModelScope.launch {
            repo.deleteJobPost(jobId)
                .onSuccess { _events.tryEmit("Job circular deleted") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete job") }
        }
    }

    fun createEducationNotice(
        category: String,
        title: String,
        details: String,
        wardNumber: Int,
        contactInfo: String,
        authorName: String = "",
        subjectOrClass: String = "",
        scheduleOrFee: String = ""
    ) {
        viewModelScope.launch {
            repo.createEducationNotice(category, title, details, wardNumber, contactInfo, authorName, subjectOrClass, scheduleOrFee)
                .onSuccess { _events.tryEmit("Published successfully") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to publish") }
        }
    }

    fun updateEducationNotice(
        noticeId: String,
        category: String,
        title: String,
        details: String,
        wardNumber: Int,
        contactInfo: String,
        subjectOrClass: String = "",
        scheduleOrFee: String = ""
    ) {
        viewModelScope.launch {
            repo.updateEducationNotice(noticeId, category, title, details, wardNumber, contactInfo, subjectOrClass, scheduleOrFee)
                .onSuccess { _events.tryEmit("Updated successfully") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update") }
        }
    }

    fun markEducationTuitionFulfilled(noticeId: String, fulfilled: Boolean = true) {
        viewModelScope.launch {
            repo.markEducationTuitionFulfilled(noticeId, fulfilled)
                .onSuccess {
                    _events.tryEmit(if (fulfilled) "Marked as matched / got tutor or tuition" else "Reopened post")
                }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to update status") }
        }
    }

    fun deleteEducationNotice(noticeId: String) {
        viewModelScope.launch {
            repo.deleteEducationNotice(noticeId)
                .onSuccess { _events.tryEmit("Deleted successfully") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete") }
        }
    }

    fun createEmergencyContact(serviceType: String, name: String, profession: String, phone: String, address: String, wardNumber: Int, officialSourceNote: String) {
        viewModelScope.launch {
            repo.createEmergencyContact(serviceType, name, profession, phone, address, wardNumber, officialSourceNote)
                .onSuccess { _events.tryEmit("Emergency contact saved") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Save failed") }
        }
    }

    fun updateEmergencyContact(contactId: String, serviceType: String, name: String, profession: String, phone: String, address: String, wardNumber: Int, officialSourceNote: String) {
        viewModelScope.launch {
            repo.updateEmergencyContact(contactId, serviceType, name, profession, phone, address, wardNumber, officialSourceNote)
                .onSuccess { _events.tryEmit("Emergency contact updated") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun deleteEmergencyContact(contactId: String) {
        viewModelScope.launch {
            repo.deleteEmergencyContact(contactId)
                .onSuccess { _events.tryEmit("Emergency contact removed") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun createDirectoryEntry(
        domain: String,
        subCategory: String,
        name: String,
        description: String,
        wardNumber: Int,
        villageName: String,
        contactPhone: String,
        headOrContactName: String,
        hoursOrSeason: String,
        extraNote: String
    ) {
        viewModelScope.launch {
            repo.createDirectoryEntry(domain, subCategory, name, description, wardNumber, villageName, contactPhone, headOrContactName, hoursOrSeason, extraNote)
                .onSuccess { _events.tryEmit("Directory entry saved") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Save failed") }
        }
    }

    fun updateDirectoryEntry(
        entryId: String,
        domain: String,
        subCategory: String,
        name: String,
        description: String,
        wardNumber: Int,
        villageName: String,
        contactPhone: String,
        headOrContactName: String,
        hoursOrSeason: String,
        extraNote: String
    ) {
        viewModelScope.launch {
            repo.updateDirectoryEntry(entryId, domain, subCategory, name, description, wardNumber, villageName, contactPhone, headOrContactName, hoursOrSeason, extraNote)
                .onSuccess { _events.tryEmit("Directory entry updated") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun deleteDirectoryEntry(entryId: String) {
        viewModelScope.launch {
            repo.deleteDirectoryEntry(entryId)
                .onSuccess { _events.tryEmit("Directory entry deleted") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun createCommunityNotice(
        noticeType: String,
        title: String,
        body: String,
        wardNumber: Int,
        eventDate: String,
        pinned: Boolean,
        venue: String,
        organizerOrContact: String
    ) {
        viewModelScope.launch {
            repo.createCommunityNotice(noticeType, title, body, wardNumber, eventDate, pinned, venue, organizerOrContact)
                .onSuccess { _events.tryEmit("Notice published") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to publish") }
        }
    }

    fun updateCommunityNotice(
        noticeId: String,
        noticeType: String,
        title: String,
        body: String,
        wardNumber: Int,
        eventDate: String,
        pinned: Boolean,
        venue: String,
        organizerOrContact: String
    ) {
        viewModelScope.launch {
            repo.updateCommunityNotice(noticeId, noticeType, title, body, wardNumber, eventDate, pinned, venue, organizerOrContact)
                .onSuccess { _events.tryEmit("Notice updated") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Update failed") }
        }
    }

    fun deleteCommunityNotice(noticeId: String) {
        viewModelScope.launch {
            repo.deleteCommunityNotice(noticeId)
                .onSuccess { _events.tryEmit("Notice deleted") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch { repo.markNotificationRead(notificationId) }
    }

    fun submitComplaint(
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
    ) {
        viewModelScope.launch {
            repo.submitComplaint(
                authorName, targetType, targetName, departmentOrCategory,
                wardNumber, locationDetails, subject, description,
                corruptionRelated, attachmentName, attachmentMimeType, attachmentDataBase64
            ).onSuccess {
                _events.tryEmit("Complaint submitted confidentially")
            }.onFailure {
                _events.tryEmit(it.localizedMessage ?: "Failed to submit complaint")
            }
        }
    }

    fun deleteComplaint(complaintId: String) {
        viewModelScope.launch {
            repo.deleteComplaint(complaintId)
                .onSuccess { _events.tryEmit("Complaint withdrawn") }
                .onFailure { _events.tryEmit(it.localizedMessage ?: "Failed to delete") }
        }
    }
}
