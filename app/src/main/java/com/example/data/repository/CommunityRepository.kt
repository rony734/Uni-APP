package com.example.data.repository

import com.example.data.firebase.OperationType
import com.example.data.firebase.handleFirestoreError
import com.example.data.model.BlockedUser
import com.example.data.model.CommunityPost
import com.example.data.model.ContentReport
import com.example.data.model.PostCategory
import com.example.data.model.PostComment
import com.example.data.model.SavedPost
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class CommunityRepository(
    private val db: FirebaseFirestore
) {
    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid ?: throw IllegalStateException("User must be signed in.")

    fun observePublishedPosts(): Flow<List<CommunityPost>> =
        db.collection("posts")
            .whereEqualTo("status", "PUBLISHED")
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeOwnPosts(uid: String): Flow<List<CommunityPost>> =
        db.collection("posts")
            .whereEqualTo("authorId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observePendingPostsAdmin(): Flow<List<CommunityPost>> =
        db.collection("posts")
            .whereEqualTo("status", "PENDING")
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeAllPostsAdmin(): Flow<List<CommunityPost>> =
        db.collection("posts")
            .snapshots()
            .map { snap ->
                snap.toObjects(CommunityPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    fun observeComments(postId: String): Flow<List<PostComment>> =
        db.collection("posts").document(postId).collection("comments")
            .whereEqualTo("postStatus", "PUBLISHED")
            .snapshots()
            .map { snap ->
                snap.toObjects(PostComment::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedBy { it.createdAt?.seconds ?: 0L }
            }

    fun observeSavedPosts(uid: String): Flow<List<SavedPost>> =
        db.collection("users").document(uid).collection("saved_posts")
            .snapshots()
            .map { snap ->
                snap.toObjects(SavedPost::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.savedAt?.seconds ?: 0L }
            }

    fun observeBlockedUsers(uid: String): Flow<List<BlockedUser>> =
        db.collection("users").document(uid).collection("blocked_users")
            .snapshots()
            .map { snap -> snap.toObjects(BlockedUser::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    fun observeReportsAdmin(): Flow<List<ContentReport>> =
        db.collection("reports")
            .snapshots()
            .map { snap ->
                snap.toObjects(ContentReport::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }

    suspend fun createPost(
        author: UserProfile,
        category: PostCategory,
        title: String,
        content: String,
        wardNumber: Int,
        villageName: String,
        imageUrl: String,
        directPublish: Boolean
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "posts"
        return try {
            require(content.isNotBlank()) { "Post content cannot be empty" }
            val status = if (directPublish && category.defaultDirect) "PUBLISHED" else "PENDING"
            val docRef = db.collection("posts").document()
            val payload = mutableMapOf<String, Any>(
                "authorId" to uid,
                "authorName" to author.fullName.ifBlank { "Resident" }.take(80),
                "authorVerified" to author.verifiedResident,
                "authorWard" to author.wardNumber.coerceIn(0, 9),
                "category" to category.name,
                "content" to content.trim().take(2000),
                "wardNumber" to wardNumber.coerceIn(0, 9),
                "status" to status,
                "likesCount" to 0L,
                "commentsCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (title.isNotBlank()) payload["title"] = title.trim().take(150)
            if (villageName.isNotBlank()) payload["villageName"] = villageName.trim().take(80)
            if (imageUrl.isNotBlank()) payload["imageUrl"] = imageUrl.trim().take(500)
            docRef.set(payload).await()
            Result.success(status)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleLike(post: CommunityPost): Result<Boolean> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val postRef = db.collection("posts").document(post.id)
        val likeRef = postRef.collection("likes").document(uid)
        return try {
            val likeDoc = likeRef.get().await()
            val currentlyLiked = likeDoc.exists()
            val batch = db.batch()
            if (currentlyLiked) {
                batch.delete(likeRef)
                val nextCount = (post.likesCount - 1L).coerceAtLeast(0L)
                batch.update(postRef, mapOf("likesCount" to nextCount, "updatedAt" to FieldValue.serverTimestamp()))
            } else {
                batch.set(likeRef, mapOf("userId" to uid, "createdAt" to FieldValue.serverTimestamp()))
                batch.update(postRef, mapOf("likesCount" to post.likesCount + 1L, "updatedAt" to FieldValue.serverTimestamp()))
            }
            batch.commit().await()
            Result.success(!currentlyLiked)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, postRef.path)
            Result.failure(e)
        }
    }

    suspend fun addComment(
        post: CommunityPost,
        author: UserProfile,
        content: String,
        parentCommentId: String = ""
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "posts/${post.id}/comments"
        return try {
            require(content.isNotBlank()) { "Comment cannot be empty" }
            val postRef = db.collection("posts").document(post.id)
            val commentRef = postRef.collection("comments").document()
            val payload = mutableMapOf<String, Any>(
                "postId" to post.id,
                "postStatus" to "PUBLISHED",
                "authorId" to uid,
                "authorName" to author.fullName.ifBlank { "Resident" }.take(80),
                "authorVerified" to author.verifiedResident,
                "content" to content.trim().take(600),
                "createdAt" to FieldValue.serverTimestamp()
            )
            if (parentCommentId.isNotBlank()) payload["parentCommentId"] = parentCommentId
            val batch = db.batch()
            batch.set(commentRef, payload)
            batch.update(postRef, mapOf("commentsCount" to post.commentsCount + 1L, "updatedAt" to FieldValue.serverTimestamp()))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleSavePost(post: CommunityPost, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val ref = db.collection("users").document(uid).collection("saved_posts").document(post.id)
        return try {
            if (currentlySaved) {
                ref.delete().await()
            } else {
                val payload = mutableMapOf<String, Any>(
                    "postId" to post.id,
                    "authorName" to post.authorName.take(80),
                    "category" to post.category,
                    "savedAt" to FieldValue.serverTimestamp()
                )
                if (post.title.isNotBlank()) payload["title"] = post.title.take(150)
                ref.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun blockUser(targetUid: String, targetName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val ref = db.collection("users").document(uid).collection("blocked_users").document(targetUid)
        return try {
            require(targetUid != uid) { "Cannot block yourself" }
            ref.set(
                mapOf(
                    "blockedUid" to targetUid,
                    "blockedName" to targetName.take(80),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun unblockUser(targetUid: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val ref = db.collection("users").document(uid).collection("blocked_users").document(targetUid)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun reportContent(targetType: String, targetId: String, reason: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Unauthenticated"))
        val path = "reports"
        return try {
            require(reason.trim().length >= 3) { "Please explain the reason (min 3 chars)" }
            db.collection("reports").document().set(
                mapOf(
                    "reporterId" to uid,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "reason" to reason.trim().take(500),
                    "status" to "OPEN",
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

    suspend fun moderatePost(postId: String, newStatus: String, note: String = ""): Result<Unit> {
        val path = "posts/$postId"
        return try {
            val update = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (note.isNotBlank()) update["moderationNote"] = note.trim().take(300)
            db.collection("posts").document(postId).update(update).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePost(postId: String): Result<Unit> {
        val path = "posts/$postId"
        return try {
            db.collection("posts").document(postId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveReport(reportId: String, status: String): Result<Unit> {
        val uid = requireUserId()
        val path = "reports/$reportId"
        return try {
            db.collection("reports").document(reportId)
                .update(mapOf("status" to status, "resolvedBy" to uid))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }
}
