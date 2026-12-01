package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Comment
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.BlockedUser
import com.example.data.model.CommunityPost
import com.example.data.model.PlatformSettings
import com.example.data.model.PostCategory
import com.example.data.model.PostComment
import com.example.data.model.SavedPost
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.UiStateView
import com.example.ui.components.VerifiedResidentBadge
import com.example.ui.components.VillageSelectorField
import com.example.ui.components.WardSelectorDropdown
import com.example.ui.components.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommunityScreen(
    lang: AppLang,
    currentUserId: String,
    profile: UserProfile?,
    villages: List<Village>,
    settings: PlatformSettings,
    postsState: UiState<List<CommunityPost>>,
    ownPosts: List<CommunityPost>,
    savedPosts: List<SavedPost>,
    blockedUsers: List<BlockedUser>,
    selectedPostForComments: CommunityPost?,
    commentsState: UiState<List<PostComment>>,
    onCreatePost: (PostCategory, String, String, Int, String, String) -> Unit,
    onToggleLike: (CommunityPost) -> Unit,
    onOpenComments: (CommunityPost?) -> Unit,
    onAddComment: (CommunityPost, String, String) -> Unit,
    onToggleSave: (CommunityPost) -> Unit,
    onReport: (String, String, String) -> Unit,
    onBlockUser: (String, String) -> Unit,
    onDeletePost: (String) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String>("ALL") }
    var sortByPopular by remember { mutableStateOf(false) }
    var wardFilter by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var reportPostTarget by remember { mutableStateOf<CommunityPost?>(null) }

    val blockedSet = remember(blockedUsers) { blockedUsers.map { it.blockedUid }.toSet() }
    val savedIds = remember(savedPosts) { savedPosts.map { it.postId }.toSet() }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("create_post_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = if (lang == AppLang.BN) "পোস্ট লিখুন" else "Create Post")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text(if (lang == AppLang.BN) "পোস্ট খুঁজুন..." else "Search community posts...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !sortByPopular,
                        onClick = { sortByPopular = false },
                        label = { Text(if (lang == AppLang.BN) "সাম্প্রতিক" else "Recent") }
                    )
                    FilterChip(
                        selected = sortByPopular,
                        onClick = { sortByPopular = true },
                        label = { Text(if (lang == AppLang.BN) "জনপ্রিয়" else "Popular") }
                    )
                    WardSelectorDropdown(
                        selectedWard = wardFilter,
                        includeAllOption = true,
                        lang = lang,
                        onSelect = { wardFilter = it },
                        modifier = Modifier.weight(1f)
                    )
                }

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCategory == "ALL",
                            onClick = { selectedCategory = "ALL" },
                            label = { Text(if (lang == AppLang.BN) "সকল" else "All") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == "SAVED",
                            onClick = { selectedCategory = "SAVED" },
                            label = { Text(if (lang == AppLang.BN) "সংরক্ষিত" else "Saved") }
                        )
                    }
                    item {
                        FilterChip(
                            selected = selectedCategory == "MINE",
                            onClick = { selectedCategory = "MINE" },
                            label = { Text(if (lang == AppLang.BN) "আমার পোস্ট" else "My Posts") }
                        )
                    }
                    items(PostCategory.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat.name,
                            onClick = { selectedCategory = cat.name },
                            label = { Text(cat.label(lang)) }
                        )
                    }
                }
            }

            UiStateView(state = postsState, lang = lang) { published ->
                val baseList = if (selectedCategory == "MINE") ownPosts else published
                val filtered = baseList
                    .filter { it.authorId !in blockedSet }
                    .filter { post ->
                        when (selectedCategory) {
                            "ALL", "MINE" -> true
                            "SAVED" -> post.id in savedIds
                            else -> post.category == selectedCategory
                        }
                    }
                    .filter { wardFilter == 0 || it.wardNumber == wardFilter }
                    .filter {
                        val q = searchQuery.trim()
                        q.isBlank() || it.title.contains(q, ignoreCase = true) ||
                            it.content.contains(q, ignoreCase = true) ||
                            it.authorName.contains(q, ignoreCase = true)
                    }
                    .let { list ->
                        if (sortByPopular) list.sortedByDescending { it.likesCount + it.commentsCount }
                        else list
                    }

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        EmptyCommunityState(
                            title = if (lang == AppLang.BN) "কোনো পোস্ট পাওয়া যায়নি" else "No matching posts",
                            subtitle = if (lang == AppLang.BN) "+ বাটনে ট্যাপ করে নতুন পোস্ট লিখুন।" else "Tap + to share something with Trilochonpur Union."
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { post ->
                            PostCard(
                                post = post,
                                lang = lang,
                                currentUserId = currentUserId,
                                saved = post.id in savedIds,
                                onLike = { onToggleLike(post) },
                                onComment = { onOpenComments(post) },
                                onToggleSave = { onToggleSave(post) },
                                onShare = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, "${post.title}\n${post.content}\n— ${post.authorName} (6 No. Trilochonpur Union)")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Post"))
                                },
                                onReport = { reportPostTarget = post },
                                onBlock = { onBlockUser(post.authorId, post.authorName) },
                                onDelete = { onDeletePost(post.id) }
                            )
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        CreatePostDialog(
            lang = lang,
            defaultWard = profile?.wardNumber ?: 1,
            defaultVillage = profile?.villageName ?: "",
            villages = villages,
            settings = settings,
            onDismiss = { showCreateDialog = false },
            onSubmit = { cat, title, content, ward, village, imgUrl ->
                onCreatePost(cat, title, content, ward, village, imgUrl)
                showCreateDialog = false
            }
        )
    }

    if (reportPostTarget != null) {
        ReportContentDialog(
            lang = lang,
            onDismiss = { reportPostTarget = null },
            onSubmit = { reason ->
                reportPostTarget?.let { onReport("POST", it.id, reason) }
                reportPostTarget = null
            }
        )
    }

    if (selectedPostForComments != null) {
        CommentsSheet(
            post = selectedPostForComments,
            lang = lang,
            commentsState = commentsState,
            onDismiss = { onOpenComments(null) },
            onAddComment = { text, parentId ->
                onAddComment(selectedPostForComments, text, parentId)
            }
        )
    }
}

@Composable
private fun PostCard(
    post: CommunityPost,
    lang: AppLang,
    currentUserId: String,
    saved: Boolean,
    onLike: () -> Unit,
    onComment: () -> Unit,
    onToggleSave: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit,
    onBlock: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val catLabel = PostCategory.entries.firstOrNull { it.name == post.category }?.label(lang) ?: post.category

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(post.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        if (post.authorVerified) {
                            Spacer(Modifier.width(6.dp))
                            VerifiedResidentBadge(lang = lang, compact = true)
                        }
                    }
                    Text(
                        text = buildString {
                            append(AppStrings.wardLabel(post.wardNumber, lang))
                            if (post.villageName.isNotBlank()) append(" • ${post.villageName}")
                            append(" • ${formatTimestamp(post.createdAt)}")
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More options")
                    }
                    DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
                        DropdownMenuItem(
                            leadingIcon = { Icon(Icons.Filled.Flag, contentDescription = null) },
                            text = { Text(AppStrings.report.get(lang)) },
                            onClick = {
                                menuExpanded = false
                                onReport()
                            }
                        )
                        if (post.authorId != currentUserId) {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Filled.Block, contentDescription = null) },
                                text = { Text(if (lang == AppLang.BN) "ব্যবহারকারী ব্লক করুন" else "Block User") },
                                onClick = {
                                    menuExpanded = false
                                    onBlock()
                                }
                            )
                        } else {
                            DropdownMenuItem(
                                leadingIcon = { Icon(Icons.Filled.Delete, contentDescription = null) },
                                text = { Text(AppStrings.delete.get(lang)) },
                                onClick = {
                                    menuExpanded = false
                                    onDelete()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                    Text(catLabel, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                }
                if (post.status != "PUBLISHED") {
                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                        Text(post.status, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            if (post.title.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.height(6.dp))
            Text(post.content, style = MaterialTheme.typography.bodyLarge)

            Spacer(Modifier.height(10.dp))
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onLike) {
                    Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${post.likesCount}")
                }
                TextButton(onClick = onComment) {
                    Icon(Icons.AutoMirrored.Filled.Comment, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("${post.commentsCount}")
                }
                IconButton(onClick = onToggleSave) {
                    Icon(
                        imageVector = if (saved) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                        contentDescription = "Save post",
                        tint = if (saved) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, contentDescription = "Share post")
                }
            }
        }
    }
}

@Composable
private fun CreatePostDialog(
    lang: AppLang,
    defaultWard: Int,
    defaultVillage: String,
    villages: List<Village>,
    settings: PlatformSettings,
    onDismiss: () -> Unit,
    onSubmit: (PostCategory, String, String, Int, String, String) -> Unit
) {
    var category by remember { mutableStateOf(PostCategory.GENERAL) }
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var ward by remember { mutableIntStateOf(defaultWard.coerceIn(0, 9)) }
    var village by remember { mutableStateOf(defaultVillage) }
    var catMenu by remember { mutableStateOf(false) }

    val directAllowed = category.name in settings.directPublishCategories && category.defaultDirect

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (lang == AppLang.BN) "নতুন পোস্ট লিখুন" else "Create Community Post") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box {
                    TextButton(onClick = { catMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "${if (lang == AppLang.BN) "বিভাগ" else "Category"}: ${category.label(lang)}",
                            modifier = Modifier.weight(1f)
                        )
                    }
                    DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                        PostCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                text = { Text(cat.label(lang)) },
                                onClick = {
                                    category = cat
                                    catMenu = false
                                }
                            )
                        }
                    }
                }
                Text(
                    text = if (directAllowed) {
                        if (lang == AppLang.BN) "এই বিভাগটি সরাসরি প্রকাশিত হবে।" else "Publishes immediately."
                    } else {
                        if (lang == AppLang.BN) "এই বিভাগটির জন্য অ্যাডমিন অনুমোদন প্রয়োজন।" else "Requires administrator approval before publishing."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (lang == AppLang.BN) "শিরোনাম (ঐচ্ছিক)" else "Title (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = { Text(if (lang == AppLang.BN) "বিস্তারিত লিখুন" else "Write your post") },
                    minLines = 3,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("post_content_input")
                )
                WardSelectorDropdown(
                    selectedWard = ward,
                    includeAllOption = true,
                    lang = lang,
                    onSelect = { ward = it }
                )
                VillageSelectorField(
                    wardNumber = ward,
                    villages = villages,
                    selectedVillage = village,
                    lang = lang,
                    onVillageChange = { village = it }
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(category, title, content, ward, village, "") },
                enabled = content.isNotBlank(),
                modifier = Modifier.testTag("submit_post_button")
            ) {
                Text(AppStrings.submit.get(lang))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CommentsSheet(
    post: CommunityPost,
    lang: AppLang,
    commentsState: UiState<List<PostComment>>,
    onDismiss: () -> Unit,
    onAddComment: (String, String) -> Unit
) {
    var commentText by remember { mutableStateOf("") }
    var replyingTo by remember { mutableStateOf<PostComment?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (lang == AppLang.BN) "মন্তব্যসমূহ" else "Comments",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            UiStateView(state = commentsState, lang = lang) { comments ->
                if (comments.isEmpty()) {
                    Text(
                        text = if (lang == AppLang.BN) "প্রথম মন্তব্যটি করুন!" else "Be the first to comment!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.height(260.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = if (comment.parentCommentId.isNotBlank()) 20.dp else 0.dp)
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(comment.authorName, style = MaterialTheme.typography.labelLarge)
                                            if (comment.authorVerified) {
                                                Spacer(Modifier.width(4.dp))
                                                VerifiedResidentBadge(lang = lang, compact = true)
                                            }
                                        }
                                        TextButton(onClick = { replyingTo = comment }) {
                                            Text(if (lang == AppLang.BN) "উত্তর" else "Reply", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                    Text(comment.content, style = MaterialTheme.typography.bodyMedium)
                                }
                            }
                        }
                    }
                }
            }

            if (replyingTo != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (lang == AppLang.BN) "${replyingTo?.authorName}-এর উত্তরে..." else "Replying to ${replyingTo?.authorName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    TextButton(onClick = { replyingTo = null }) { Text(AppStrings.cancel.get(lang)) }
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = commentText,
                    onValueChange = { commentText = it },
                    placeholder = { Text(if (lang == AppLang.BN) "মন্তব্য লিখুন..." else "Write a comment...") },
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                IconButton(
                    onClick = {
                        if (commentText.isNotBlank()) {
                            onAddComment(commentText, replyingTo?.id ?: "")
                            commentText = ""
                            replyingTo = null
                        }
                    },
                    enabled = commentText.isNotBlank()
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send comment")
                }
            }
        }
    }
}
