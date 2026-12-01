package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Base64
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.data.model.Complaint
import com.example.data.model.ComplaintTargetType
import com.example.data.model.LocalDirectoryEntry
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.NonGovtDisclaimerBanner
import com.example.ui.components.UiStateView
import com.example.ui.components.WardSelectorDropdown
import com.example.ui.components.formatTimestamp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

private const val MAX_ATTACHMENT_BYTES = 260 * 1024

private enum class ComplaintSubjectOption(
    val bn: String,
    val en: String,
    val categoryEn: String,
    val defaultCorruption: Boolean
) {
    BRIBERY("ঘুষ দাবি / অতিরিক্ত টাকা আদায়", "Bribe Demand / Illegal Fee", "Corruption / Bribery", true),
    CORRUPTION("দুর্নীতি ও ক্ষমতার অপব্যবহার", "Corruption / Abuse of Power", "Corruption / Bribery", true),
    OVERPRICING("অতিরিক্ত দাম / ওজনে কম দেওয়া", "Overpricing / Weight Fraud", "Overpricing / Scam", false),
    SERVICE_DELAY("কাজে বিলম্ব ও অবহেলা", "Service Delay / Negligence", "Service Delay / Negligence", false),
    MISBEHAVIOR("খারাপ আচরণ / হয়রানি", "Misbehavior / Harassment", "Misbehavior / Harassment", false),
    ADULTERATION("ভেজাল বা নিম্নমানের পণ্য / সেবা", "Adulterated / Substandard Goods", "Quality / Adulteration", false),
    FAVORITISM("স্বজনপ্রীতি ও অনিয়ম", "Favoritism / Irregularity", "Corruption / Bribery", true),
    OTHER("অন্যান্য (নিজে লিখুন)", "Other (Write custom subject)", "Other", false);

    fun label(lang: AppLang) = if (lang == AppLang.BN) bn else en
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ComplaintScreen(
    lang: AppLang,
    profile: UserProfile?,
    directoryEntries: List<LocalDirectoryEntry>,
    complaintsState: UiState<List<Complaint>>,
    onBack: () -> Unit,
    onSubmitComplaint: (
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
    ) -> Unit,
    onDeleteComplaint: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var typeFilter by remember { mutableStateOf("ALL") }
    var wardFilter by remember { mutableIntStateOf(0) }
    var showCreateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = AppStrings.svcComplaint.get(lang),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("complaint_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateDialog = true },
                modifier = Modifier.testTag("new_complaint_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Submit Complaint")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (lang == AppLang.BN) {
                                "আপনার অভিযোগ ও সংযুক্ত প্রমাণ সম্পূর্ণ গোপনীয় — শুধুমাত্র আপনি ও অনুমোদিত অ্যাডমিন তা দেখতে পারবেন।"
                            } else {
                                "Confidential Submission: Complaints and uploaded evidence are private and visible only to you and authorized reviewers."
                            },
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear search")
                            }
                        }
                    },
                    placeholder = {
                        Text(
                            if (lang == AppLang.BN) "দোকান, অফিস, কর্মচারী বা বিষয় লিখে খুঁজুন..." else "Type & find shop, govt org, employee, or keyword..."
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complaint_search_input")
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val filterOptions = remember(lang) {
                        listOf("ALL" to (if (lang == AppLang.BN) "সকল ধরন" else "All Types")) +
                            ComplaintTargetType.entries.map { it.name to it.label(lang) }
                    }
                    val selectedFilterLabel = filterOptions.firstOrNull { it.first == typeFilter }?.second
                        ?: (if (lang == AppLang.BN) "সকল ধরন" else "All Types")
                    Box(modifier = Modifier.weight(1f)) {
                        var filterExpanded by remember { mutableStateOf(false) }
                        OutlinedButton(
                            onClick = { filterExpanded = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("complaint_type_filter_dropdown")
                        ) {
                            Text(
                                text = selectedFilterLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                        }
                        DropdownMenu(expanded = filterExpanded, onDismissRequest = { filterExpanded = false }) {
                            filterOptions.forEach { (key, label) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        typeFilter = key
                                        filterExpanded = false
                                    }
                                )
                            }
                        }
                    }

                    WardSelectorDropdown(
                        selectedWard = wardFilter,
                        includeAllOption = true,
                        lang = lang,
                        onSelect = { wardFilter = it },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            UiStateView(state = complaintsState, lang = lang) { list ->
                val q = searchQuery.trim()
                val filtered = remember(list, q, typeFilter, wardFilter) {
                    list.filter { item ->
                        (typeFilter == "ALL" || item.targetType == typeFilter) &&
                            (wardFilter == 0 || item.wardNumber == wardFilter) &&
                            (q.isBlank() ||
                                item.targetName.contains(q, true) ||
                                item.subject.contains(q, true) ||
                                item.description.contains(q, true) ||
                                item.departmentOrCategory.contains(q, true) ||
                                item.locationDetails.contains(q, true))
                    }
                }

                if (filtered.isEmpty()) {
                    LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            EmptyCommunityState(
                                title = if (lang == AppLang.BN) "কোনো অভিযোগ পাওয়া যায়নি" else "No complaints found",
                                subtitle = if (lang == AppLang.BN) {
                                    "দোকান, সরকারি প্রতিষ্ঠান বা কর্মচারীর অনিয়ম/দুর্নীতির বিরুদ্ধে ছবি বা নথি যুক্ত করে অভিযোগ জমা দিতে (+) বাটনে চাপুন।"
                                } else {
                                    "Tap (+) to submit a complaint about a shop, government organization, or government employee with photo or document evidence."
                                },
                                showIllustration = false
                            )
                        }
                        item { NonGovtDisclaimerBanner(lang = lang) }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            ComplaintCard(
                                lang = lang,
                                complaint = item,
                                onDelete = { onDeleteComplaint(item.id) }
                            )
                        }
                        item {
                            NonGovtDisclaimerBanner(lang = lang)
                            Spacer(Modifier.height(60.dp))
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        SubmitComplaintDialog(
            lang = lang,
            profile = profile,
            directoryEntries = directoryEntries,
            onDismiss = { showCreateDialog = false },
            onSubmit = { targetType, targetName, category, ward, location, subject, desc, corruption, attName, attMime, attBase64 ->
                onSubmitComplaint(
                    profile?.fullName ?: "Resident",
                    targetType,
                    targetName,
                    category,
                    ward,
                    location,
                    subject,
                    desc,
                    corruption,
                    attName,
                    attMime,
                    attBase64
                )
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun ComplaintCard(
    lang: AppLang,
    complaint: Complaint,
    onDelete: () -> Unit
) {
    val typeLabel = ComplaintTargetType.entries.firstOrNull { it.name == complaint.targetType }?.label(lang)
        ?: complaint.targetType
    val statusColor = when (complaint.status) {
        "RESOLVED" -> MaterialTheme.colorScheme.primaryContainer
        "DISMISSED" -> MaterialTheme.colorScheme.errorContainer
        "UNDER_REVIEW" -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }

    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                    Text(
                        text = typeLabel,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Surface(shape = RoundedCornerShape(999.dp), color = statusColor) {
                    Text(
                        text = complaint.status,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Text(complaint.targetName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            if (complaint.corruptionRelated) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.ReportProblem, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (lang == AppLang.BN) "দুর্নীতি / ঘুষ / অনিয়ম প্রতিবেদন" else "Corruption / Irregularity Report",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            if (complaint.departmentOrCategory.isNotBlank()) {
                Text(
                    text = "${complaint.departmentOrCategory} • ${AppStrings.wardLabel(complaint.wardNumber, lang)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            } else {
                Text(
                    text = AppStrings.wardLabel(complaint.wardNumber, lang),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            if (complaint.locationDetails.isNotBlank()) {
                Text("Location: ${complaint.locationDetails}", style = MaterialTheme.typography.bodySmall)
            }
            Text(complaint.subject, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(complaint.description, style = MaterialTheme.typography.bodyMedium)

            if (complaint.attachmentDataBase64.isNotBlank()) {
                ComplaintAttachmentPreview(complaint = complaint, lang = lang)
            }

            if (complaint.adminResponse.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = if (lang == AppLang.BN) "অ্যাডমিন প্রতিক্রিয়া:" else "Reviewer Response:",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(complaint.adminResponse, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formatTimestamp(complaint.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (complaint.status == "SUBMITTED") {
                    TextButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(AppStrings.delete.get(lang))
                    }
                }
            }
        }
    }
}

@Composable
fun ComplaintAttachmentPreview(
    complaint: Complaint,
    lang: AppLang
) {
    val context = LocalContext.current
    var showFullImage by remember { mutableStateOf(false) }

    val isImage = complaint.attachmentMimeType.startsWith("image/")
    val decodedBytesState by androidx.compose.runtime.produceState<ByteArray?>(
        initialValue = null,
        complaint.attachmentDataBase64
    ) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            try {
                if (complaint.attachmentDataBase64.isBlank()) null
                else Base64.decode(complaint.attachmentDataBase64, Base64.DEFAULT)
            } catch (_: Exception) {
                null
            }
        }
    }
    val decodedBytes = decodedBytesState

    val bitmapState by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        initialValue = null,
        decodedBytes,
        isImage
    ) {
        value = if (isImage && decodedBytes != null) {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                BitmapFactory.decodeByteArray(decodedBytes, 0, decodedBytes.size)
            }
        } else null
    }
    val bitmap = bitmapState

    if (bitmap != null) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = complaint.attachmentName.ifBlank { "Complaint evidence photo" },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { showFullImage = true },
                contentScale = ContentScale.Crop
            )
            Text(
                text = if (lang == AppLang.BN) "ছবি বড় করে দেখতে ট্যাপ করুন (${complaint.attachmentName})" else "Tap image to enlarge (${complaint.attachmentName})",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        if (showFullImage) {
            AlertDialog(
                onDismissRequest = { showFullImage = false },
                title = { Text(complaint.attachmentName.ifBlank { "Attachment" }, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                text = {
                    Image(
                        bitmap = bitmap.asImageBitmap(),
                        contentDescription = complaint.attachmentName,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(320.dp)
                            .clip(RoundedCornerShape(12.dp)),
                        contentScale = ContentScale.Fit
                    )
                },
                confirmButton = {
                    TextButton(onClick = { showFullImage = false }) { Text("Close") }
                }
            )
        }
    } else if (decodedBytes != null) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Column {
                        Text(
                            text = complaint.attachmentName.ifBlank { "Document Attachment" },
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${decodedBytes.size / 1024} KB • ${complaint.attachmentMimeType}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        openAttachmentExternally(
                            context = context,
                            bytes = decodedBytes,
                            fileName = complaint.attachmentName.ifBlank { "evidence.pdf" },
                            mimeType = complaint.attachmentMimeType.ifBlank { "*/*" }
                        )
                    }
                ) {
                    Icon(Icons.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (lang == AppLang.BN) "খুলুন" else "Open")
                }
            }
        }
    }
}

private fun openAttachmentExternally(
    context: Context,
    bytes: ByteArray,
    fileName: String,
    mimeType: String
) {
    try {
        val dir = File(context.cacheDir, "attachments").apply { mkdirs() }
        val safeName = fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "attachment.bin" }
        val file = File(dir, safeName)
        file.writeBytes(bytes)
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, mimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, safeName))
    } catch (_: Exception) {
        Toast.makeText(context, "No viewer app found for $fileName", Toast.LENGTH_SHORT).show()
    }
}

@Composable
private fun <T> LabeledDropdownField(
    label: String,
    selectedText: String,
    options: List<T>,
    optionLabel: (T) -> String,
    onSelect: (T) -> Unit,
    testTag: String
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier = Modifier.fillMaxWidth()) {
        OutlinedTextField(
            value = selectedText,
            onValueChange = {},
            readOnly = true,
            label = { Text(label) },
            trailingIcon = {
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag(testTag)
        )
        Box(
            modifier = Modifier
                .matchParentSize()
                .clickable(onClick = { expanded = true })
        )
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(optionLabel(option)) },
                    onClick = {
                        onSelect(option)
                        expanded = false
                    }
                )
            }
        }
    }
}

@Composable
private fun SubmitComplaintDialog(
    lang: AppLang,
    profile: UserProfile?,
    directoryEntries: List<LocalDirectoryEntry>,
    onDismiss: () -> Unit,
    onSubmit: (
        targetType: String,
        targetName: String,
        category: String,
        ward: Int,
        location: String,
        subject: String,
        desc: String,
        corruption: Boolean,
        attName: String,
        attMime: String,
        attBase64: String
    ) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var targetType by remember { mutableStateOf(ComplaintTargetType.SHOP) }
    var targetName by remember { mutableStateOf("") }
    var selectedSubjectOption by remember { mutableStateOf(ComplaintSubjectOption.BRIBERY) }
    var customSubject by remember { mutableStateOf("") }
    var ward by remember { mutableIntStateOf(profile?.wardNumber?.takeIf { it in 0..9 } ?: 0) }
    var location by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var corruptionRelated by remember { mutableStateOf(true) }

    var attachmentName by remember { mutableStateOf("") }
    var attachmentMime by remember { mutableStateOf("") }
    var attachmentBase64 by remember { mutableStateOf("") }
    var attachmentError by remember { mutableStateOf<String?>(null) }
    var isProcessingAttachment by remember { mutableStateOf(false) }

    val effectiveSubject = if (selectedSubjectOption == ComplaintSubjectOption.OTHER) {
        customSubject.trim()
    } else {
        selectedSubjectOption.label(lang)
    }

    // Type & Find suggestions from local directory entries matching targetName
    val suggestions = remember(targetName, targetType, directoryEntries) {
        val q = targetName.trim()
        val domainFiltered = directoryEntries.filter { entry ->
            when (targetType) {
                ComplaintTargetType.SHOP -> entry.domain == "BUSINESS" || entry.domain == "AGRICULTURE"
                ComplaintTargetType.GOVT_ORG -> entry.domain == "INSTITUTION" || entry.domain == "EMERGENCY"
                ComplaintTargetType.GOVT_EMPLOYEE -> entry.domain == "INSTITUTION"
            }
        }
        val exactMatch = domainFiltered.any { it.name.equals(q, ignoreCase = true) }
        if (exactMatch) {
            emptyList()
        } else if (q.isBlank()) {
            domainFiltered.take(3)
        } else {
            domainFiltered.filter {
                it.name.contains(q, true) || it.subCategory.contains(q, true) || it.description.contains(q, true)
            }.take(4)
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingAttachment = true
            attachmentError = null
            scope.launch {
                val res = encodeImageUriToBase64(context, uri)
                isProcessingAttachment = false
                res.onSuccess { (name, mime, b64) ->
                    attachmentName = name
                    attachmentMime = mime
                    attachmentBase64 = b64
                }.onFailure {
                    attachmentError = it.localizedMessage ?: "Failed to attach photo"
                }
            }
        }
    }

    val docPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            isProcessingAttachment = true
            attachmentError = null
            scope.launch {
                val res = encodeDocumentUriToBase64(context, uri)
                isProcessingAttachment = false
                res.onSuccess { (name, mime, b64) ->
                    attachmentName = name
                    attachmentMime = mime
                    attachmentBase64 = b64
                }.onFailure {
                    attachmentError = it.localizedMessage ?: "Failed to attach document"
                }
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (lang == AppLang.BN) "নতুন অভিযোগ জমা দিন" else "Submit Complaint") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LabeledDropdownField(
                    label = if (lang == AppLang.BN) "অভিযোগের ধরন নির্বাচন করুন" else "Complaint Against",
                    selectedText = targetType.label(lang),
                    options = ComplaintTargetType.entries,
                    optionLabel = { it.label(lang) },
                    onSelect = { targetType = it },
                    testTag = "complaint_target_type_dropdown"
                )

                OutlinedTextField(
                    value = targetName,
                    onValueChange = { targetName = it },
                    label = {
                        Text(
                            when (targetType) {
                                ComplaintTargetType.SHOP -> if (lang == AppLang.BN) "দোকান / ব্যবসার নাম (লিখে খুঁজুন)" else "Shop / Business Name (Type & Find)"
                                ComplaintTargetType.GOVT_ORG -> if (lang == AppLang.BN) "সরকারি প্রতিষ্ঠানের নাম (লিখে খুঁজুন)" else "Govt Organization Name (Type & Find)"
                                ComplaintTargetType.GOVT_EMPLOYEE -> if (lang == AppLang.BN) "কর্মচারী / কর্মকর্তার নাম ও পদবি" else "Govt Employee Name & Role"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("complaint_target_name_input")
                )

                if (suggestions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(vertical = 4.dp)) {
                            Text(
                                text = if (lang == AppLang.BN) "তালিকাভুক্ত ম্যাচ (ট্যাপ করে নির্বাচন করুন):" else "Type & Find Matches (Tap to select):",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                            )
                            suggestions.forEachIndexed { index, s ->
                                if (index > 0) HorizontalDivider(thickness = 0.5.dp)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            targetName = s.name
                                            if (s.wardNumber in 1..9) ward = s.wardNumber
                                            if (location.isBlank() && s.villageName.isNotBlank()) location = s.villageName
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = s.name,
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = FontWeight.Medium,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (s.wardNumber in 1..9) {
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            text = AppStrings.wardLabel(s.wardNumber, lang),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                LabeledDropdownField(
                    label = if (lang == AppLang.BN) "অভিযোগের বিষয় নির্বাচন করুন" else "Complaint Subject",
                    selectedText = selectedSubjectOption.label(lang),
                    options = ComplaintSubjectOption.entries,
                    optionLabel = { it.label(lang) },
                    onSelect = { option ->
                        selectedSubjectOption = option
                        if (option != ComplaintSubjectOption.OTHER) {
                            corruptionRelated = option.defaultCorruption
                        }
                    },
                    testTag = "complaint_subject_dropdown"
                )

                AnimatedVisibility(visible = selectedSubjectOption == ComplaintSubjectOption.OTHER) {
                    OutlinedTextField(
                        value = customSubject,
                        onValueChange = { customSubject = it },
                        label = { Text(if (lang == AppLang.BN) "অন্যান্য বিষয় লিখুন *" else "Enter Custom Subject *") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("complaint_custom_subject_input")
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (lang == AppLang.BN) "দুর্নীতি / ঘুষ সংক্রান্ত অভিযোগ" else "Corruption / Bribery Report",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = corruptionRelated, onCheckedChange = { corruptionRelated = it })
                }

                WardSelectorDropdown(selectedWard = ward, includeAllOption = true, lang = lang, onSelect = { ward = it })

                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text(if (lang == AppLang.BN) "বাজার / অফিস / ঠিকানা" else "Market / Office / Address") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (lang == AppLang.BN) "বিস্তারিত বিবরণ (তারিখ, ঘটনা, প্রমাণ)" else "Detailed Description (dates, facts, details)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = if (lang == AppLang.BN) "ছবি বা ডকুমেন্ট প্রমাণ যুক্ত করুন (সর্বোচ্চ ২৫০ KB):" else "Upload Photo or Document Evidence (optional, <= 250 KB):",
                    style = MaterialTheme.typography.labelMedium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isProcessingAttachment,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (lang == AppLang.BN) "ছবি" else "Photo")
                    }
                    OutlinedButton(
                        onClick = {
                            docPicker.launch(arrayOf("application/pdf", "image/*", "text/plain"))
                        },
                        enabled = !isProcessingAttachment,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.AttachFile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (lang == AppLang.BN) "ডকুমেন্ট" else "Document")
                    }
                }

                if (attachmentError != null) {
                    Text(
                        text = attachmentError ?: "",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                if (attachmentBase64.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "Attached: $attachmentName",
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            IconButton(
                                onClick = {
                                    attachmentName = ""
                                    attachmentMime = ""
                                    attachmentBase64 = ""
                                }
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove attachment", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSubmit(
                        targetType.name,
                        targetName,
                        selectedSubjectOption.categoryEn,
                        ward,
                        location,
                        effectiveSubject,
                        description,
                        corruptionRelated,
                        attachmentName,
                        attachmentMime,
                        attachmentBase64
                    )
                },
                enabled = !isProcessingAttachment && targetName.trim().length >= 2 && effectiveSubject.length >= 3 && description.trim().length >= 5,
                modifier = Modifier.testTag("submit_complaint_confirm")
            ) {
                Text(AppStrings.submit.get(lang))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) }
        }
    )
}

private suspend fun encodeImageUriToBase64(
    context: Context,
    uri: Uri
): Result<Triple<String, String, String>> = withContext(Dispatchers.IO) {
    try {
        val rawName = queryDisplayName(context, uri) ?: "evidence_photo.jpg"
        val original = context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        } ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image"))

        val maxSide = 900
        val ratio = minOf(maxSide.toFloat() / original.width, maxSide.toFloat() / original.height, 1f)
        val scaled = if (ratio < 1f) {
            Bitmap.createScaledBitmap(
                original,
                (original.width * ratio).toInt().coerceAtLeast(1),
                (original.height * ratio).toInt().coerceAtLeast(1),
                true
            )
        } else original

        val out = ByteArrayOutputStream()
        var quality = 78
        scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        while (out.size() > MAX_ATTACHMENT_BYTES && quality > 30) {
            out.reset()
            quality -= 15
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
        }
        val bytes = out.toByteArray()
        if (bytes.size > MAX_ATTACHMENT_BYTES) {
            return@withContext Result.failure(IllegalArgumentException("Compressed photo still exceeds 260 KB"))
        }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        Result.success(Triple(rawName, "image/jpeg", b64))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private suspend fun encodeDocumentUriToBase64(
    context: Context,
    uri: Uri
): Result<Triple<String, String, String>> = withContext(Dispatchers.IO) {
    try {
        val mime = context.contentResolver.getType(uri) ?: "application/octet-stream"
        if (mime.startsWith("image/")) {
            return@withContext encodeImageUriToBase64(context, uri)
        }
        val name = queryDisplayName(context, uri) ?: "evidence_document.pdf"
        val bytes = context.contentResolver.openInputStream(uri)?.use { it.readBytes() }
            ?: return@withContext Result.failure(IllegalArgumentException("Unable to read document"))
        if (bytes.size > MAX_ATTACHMENT_BYTES) {
            return@withContext Result.failure(IllegalArgumentException("Document must be 250 KB or smaller"))
        }
        val b64 = Base64.encodeToString(bytes, Base64.NO_WRAP)
        Result.success(Triple(name, mime, b64))
    } catch (e: Exception) {
        Result.failure(e)
    }
}

private fun queryDisplayName(context: Context, uri: Uri): String? {
    context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
        if (idx >= 0 && cursor.moveToFirst()) return cursor.getString(idx)
    }
    return null
}
