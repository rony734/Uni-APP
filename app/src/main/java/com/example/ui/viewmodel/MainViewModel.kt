package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AdminSession
import com.example.data.model.BlockedUser
import com.example.data.model.CommunityPost
import com.example.data.model.PlatformSettings
import com.example.data.model.PostCategory
import com.example.data.model.PostComment
import com.example.data.model.ResidentVerification
import com.example.data.model.SavedPost
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.data.model.Ward
import com.example.data.repository.CommunityRepository
import com.example.data.repository.UserAndAdminRepository
import com.example.i18n.AppLang
import com.example.i18n.PreferencesManager
import com.example.i18n.ThemeMode
import com.example.i18n.UserPrefs
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val userRepo: UserAndAdminRepository,
    private val communityRepo: CommunityRepository,
    private val prefsManager: PreferencesManager,
    private val currentUserId: String
) : ViewModel() {

    private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val toastEvents = _toastEvents.asSharedFlow()

    private val _selectedPostForComments = MutableStateFlow<CommunityPost?>(null)
    val selectedPostForComments = _selectedPostForComments.asStateFlow()

    val userPrefs: StateFlow<UserPrefs> = prefsManager.prefsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UserPrefs())

    val profileState: StateFlow<UiState<UserProfile?>> =
        userRepo.observeOwnProfile(currentUserId).toUiState("profile")

    val adminSession: StateFlow<AdminSession> =
        userRepo.observeAdminSession(currentUserId)
            .catch { error ->
                if (error is CancellationException) throw error
                emit(AdminSession(isOwner = userRepo.isCurrentOwner()))
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000L),
                AdminSession(isOwner = userRepo.isCurrentOwner())
            )

    val verificationState: StateFlow<UiState<ResidentVerification?>> =
        userRepo.observeOwnVerification(currentUserId).toUiState("verification")

    val wards: StateFlow<List<Ward>> =
        userRepo.observeWards()
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val villages: StateFlow<List<Village>> =
        userRepo.observeActiveVillages()
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val platformSettings: StateFlow<PlatformSettings> =
        userRepo.observePlatformSettings()
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), PlatformSettings())

    val publishedPostsState: StateFlow<UiState<List<CommunityPost>>> =
        communityRepo.observePublishedPosts().toUiState("posts")

    val ownPosts: StateFlow<List<CommunityPost>> =
        communityRepo.observeOwnPosts(currentUserId)
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedPosts: StateFlow<List<SavedPost>> =
        communityRepo.observeSavedPosts(currentUserId)
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val blockedUsers: StateFlow<List<BlockedUser>> =
        communityRepo.observeBlockedUsers(currentUserId)
            .catch { if (it is CancellationException) throw it }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val commentsForSelectedPost: StateFlow<UiState<List<PostComment>>> =
        _selectedPostForComments.flatMapLatest { post ->
            if (post == null) flowOf(UiState.Success(emptyList()))
            else communityRepo.observeComments(post.id).map<List<PostComment>, UiState<List<PostComment>>> {
                UiState.Success(it)
            }.catch { error ->
                val fe = generateSequence(error) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                if (fe == null && error is CancellationException) throw error
                emit(UiState.Error((fe ?: error).localizedMessage ?: "Failed to load comments"))
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Success(emptyList()))

    init {
        viewModelScope.launch {
            userRepo.ensureProfileInitialized()
        }
    }

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val root = firestoreError ?: error
                Log.w("MainVM", "Error observing $label", root)
                emit(UiState.Error(root.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    fun setLanguage(lang: AppLang) {
        viewModelScope.launch { prefsManager.setLanguage(lang) }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsManager.setThemeMode(mode) }
    }

    fun setNotificationPref(
        comments: Boolean? = null,
        announcements: Boolean? = null,
        blood: Boolean? = null,
        marriage: Boolean? = null
    ) {
        viewModelScope.launch {
            prefsManager.setNotificationPref(comments, announcements, blood, marriage)
        }
    }

    fun updateProfile(
        fullName: String,
        phone: String,
        gender: String,
        dob: String,
        wardNumber: Int,
        villageName: String,
        address: String,
        bio: String
    ) {
        viewModelScope.launch {
            val res = userRepo.updateProfile(fullName, phone, gender, dob, wardNumber, villageName, address, bio)
            res.onSuccess { _toastEvents.tryEmit("Profile updated") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to update profile") }
        }
    }

    fun submitVerification(
        fullName: String,
        wardNumber: Int,
        villageName: String,
        addressDetails: String,
        identityReference: String,
        note: String
    ) {
        viewModelScope.launch {
            val res = userRepo.submitVerificationRequest(fullName, wardNumber, villageName, addressDetails, identityReference, note)
            res.onSuccess { _toastEvents.tryEmit("Verification request submitted") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Submission failed") }
        }
    }

    fun createPost(
        category: PostCategory,
        title: String,
        content: String,
        wardNumber: Int,
        villageName: String,
        imageUrl: String
    ) {
        val profile = (profileState.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
        val settings = platformSettings.value
        val direct = category.name in settings.directPublishCategories
        viewModelScope.launch {
            val res = communityRepo.createPost(profile, category, title, content, wardNumber, villageName, imageUrl, direct)
            res.onSuccess { status ->
                if (status == "PUBLISHED") _toastEvents.tryEmit("Post published")
                else _toastEvents.tryEmit("Post submitted for admin approval")
            }.onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Failed to publish post")
            }
        }
    }

    fun toggleLike(post: CommunityPost) {
        viewModelScope.launch {
            communityRepo.toggleLike(post).onFailure {
                _toastEvents.tryEmit(it.localizedMessage ?: "Could not update like")
            }
        }
    }

    fun openComments(post: CommunityPost?) {
        _selectedPostForComments.value = post
    }

    fun addComment(post: CommunityPost, content: String, parentCommentId: String = "") {
        val profile = (profileState.value as? UiState.Success)?.data ?: UserProfile(userId = currentUserId)
        viewModelScope.launch {
            communityRepo.addComment(post, profile, content, parentCommentId)
                .onSuccess { _toastEvents.tryEmit("Comment posted") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Failed to comment") }
        }
    }

    fun toggleSavePost(post: CommunityPost) {
        val currentlySaved = savedPosts.value.any { it.postId == post.id }
        viewModelScope.launch {
            communityRepo.toggleSavePost(post, currentlySaved)
                .onSuccess { _toastEvents.tryEmit(if (currentlySaved) "Removed from saved" else "Post saved") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Could not save post") }
        }
    }

    fun reportContent(targetType: String, targetId: String, reason: String) {
        viewModelScope.launch {
            communityRepo.reportContent(targetType, targetId, reason)
                .onSuccess { _toastEvents.tryEmit("Report submitted for moderation") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Report failed") }
        }
    }

    fun blockUser(targetUid: String, targetName: String) {
        viewModelScope.launch {
            communityRepo.blockUser(targetUid, targetName)
                .onSuccess { _toastEvents.tryEmit("User blocked") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Could not block user") }
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            communityRepo.unblockUser(targetUid)
                .onSuccess { _toastEvents.tryEmit("User unblocked") }
        }
    }

    fun deleteOwnPost(postId: String) {
        viewModelScope.launch {
            communityRepo.deletePost(postId)
                .onSuccess { _toastEvents.tryEmit("Post deleted") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Delete failed") }
        }
    }

    fun submitAccountDeletion(reason: String) {
        viewModelScope.launch {
            userRepo.submitAccountDeletionRequest(reason)
                .onSuccess { _toastEvents.tryEmit("Deletion request submitted to Owner") }
                .onFailure { _toastEvents.tryEmit(it.localizedMessage ?: "Request failed") }
        }
    }
}
