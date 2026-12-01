package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.CommunityNotice
import com.example.data.model.EmergencyContact
import com.example.data.model.LocalDirectoryEntry
import com.example.data.model.UiState
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.NonGovtDisclaimerBanner
import com.example.ui.components.UiStateView
import com.example.ui.components.WardSelectorDropdown

enum class DirectorySection(val routeKey: String, val domain: String?) {
    EMERGENCY("emergency", null),
    INSTITUTION("institutions", "INSTITUTION"),
    BUSINESS("businesses", "BUSINESS"),
    AGRICULTURE("agriculture", "AGRICULTURE"),
    NOTICES("notices", null);

    fun title(lang: AppLang): String = when (this) {
        EMERGENCY -> AppStrings.svcEmergency.get(lang)
        INSTITUTION -> AppStrings.svcInstitutions.get(lang)
        BUSINESS -> AppStrings.svcBusinesses.get(lang)
        AGRICULTURE -> AppStrings.svcAgriculture.get(lang)
        NOTICES -> AppStrings.svcNotices.get(lang)
    }

    companion object {
        fun fromRouteKey(key: String?): DirectorySection =
            entries.firstOrNull { it.routeKey.equals(key, ignoreCase = true) } ?: EMERGENCY
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DirectoryScreen(
    lang: AppLang,
    section: DirectorySection = DirectorySection.EMERGENCY,
    adminSession: AdminSession,
    emergencyState: UiState<List<EmergencyContact>>,
    directoryState: UiState<List<LocalDirectoryEntry>>,
    noticesState: UiState<List<CommunityNotice>>,
    onBack: () -> Unit,
    onCreateEmergency: (String, String, String, String, Int, String) -> Unit,
    onUpdateEmergency: (String, String, String, String, String, Int, String) -> Unit,
    onDeleteEmergency: (String) -> Unit,
    onCreateDirectory: (String, String, String, String, Int, String, String) -> Unit,
    onUpdateDirectory: (String, String, String, String, String, Int, String, String) -> Unit,
    onDeleteDirectory: (String) -> Unit,
    onCreateNotice: (String, String, String, Int, String, Boolean) -> Unit,
    onUpdateNotice: (String, String, String, String, Int, String, Boolean) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    val context = LocalContext.current
    var showAddDialog by remember { mutableStateOf(false) }
    var editingEmergency by remember { mutableStateOf<EmergencyContact?>(null) }
    var editingDirectory by remember { mutableStateOf<LocalDirectoryEntry?>(null) }
    var editingNotice by remember { mutableStateOf<CommunityNotice?>(null) }

    val canManageEmergency = adminSession.hasPermission("MANAGE_EMERGENCY", AdminRole.EMERGENCY_MANAGER)
    val canManageInfo = adminSession.hasPermission("MANAGE_INFO", AdminRole.INFO_MANAGER)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(section.title(lang)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("directory_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            val allowed = (section == DirectorySection.EMERGENCY && canManageEmergency) ||
                (section != DirectorySection.EMERGENCY && canManageInfo)
            if (allowed) {
                FloatingActionButton(
                    onClick = { showAddDialog = true },
                    modifier = Modifier.testTag("directory_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add entry")
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (section) {
                DirectorySection.EMERGENCY -> {
                    UiStateView(state = emergencyState, lang = lang) { list ->
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            item { NonGovtDisclaimerBanner(lang = lang) }
                            if (list.isEmpty()) {
                                item {
                                    EmptyCommunityState(
                                        title = if (lang == AppLang.BN) "জরুরি নম্বর যুক্ত করা হয়নি" else "No emergency contacts listed yet",
                                        subtitle = if (lang == AppLang.BN) "অ্যাডমিন প্যানেল থেকে অ্যাম্বুলেন্স, হাসপাতাল ও ফায়ার সার্ভিস নম্বর যুক্ত করুন।" else "Admins can add ambulance, hospital, clinic, doctor, and fire service contacts.",
                                        showIllustration = false
                                    )
                                }
                            } else {
                                items(list, key = { it.id }) { contact ->
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                Text(contact.serviceType, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                                                Text(contact.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                if (contact.address.isNotBlank()) Text(contact.address, style = MaterialTheme.typography.bodySmall)
                                                if (contact.officialSourceNote.isNotBlank()) {
                                                    Text(contact.officialSourceNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                                }
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Column(horizontalAlignment = Alignment.End) {
                                                Button(onClick = {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${contact.phone}")))
                                                }) {
                                                    Icon(Icons.Filled.Call, contentDescription = null)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(contact.phone)
                                                }
                                                if (canManageEmergency) {
                                                    Row {
                                                        IconButton(onClick = { editingEmergency = contact }) {
                                                            Icon(Icons.Filled.Edit, contentDescription = "Edit Emergency Contact")
                                                        }
                                                        IconButton(onClick = { onDeleteEmergency(contact.id) }) {
                                                            Icon(Icons.Filled.Delete, contentDescription = "Delete Emergency Contact", tint = MaterialTheme.colorScheme.error)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DirectorySection.INSTITUTION,
                DirectorySection.BUSINESS,
                DirectorySection.AGRICULTURE -> {
                    val domain = section.domain ?: "INSTITUTION"
                    UiStateView(state = directoryState, lang = lang) { all ->
                        val items = all.filter { it.domain == domain }
                        if (items.isEmpty()) {
                            val (emptyTitle, emptySubtitle) = when (section) {
                                DirectorySection.INSTITUTION -> Pair(
                                    if (lang == AppLang.BN) "কোনো প্রতিষ্ঠান যুক্ত করা হয়নি" else "No institutions listed yet",
                                    if (lang == AppLang.BN) "স্কুল, কলেজ, মাদ্রাসা ও ধর্মীয় প্রতিষ্ঠানের তথ্য এখানে দেখা যাবে।" else "Verified schools, colleges, mosques, and community institutions appear here."
                                )
                                DirectorySection.BUSINESS -> Pair(
                                    if (lang == AppLang.BN) "কোনো ব্যবসা প্রতিষ্ঠান যুক্ত করা হয়নি" else "No local businesses listed yet",
                                    if (lang == AppLang.BN) "স্থানীয় দোকান, ফার্মেসি ও বাজারের তথ্য এখানে যুক্ত হবে।" else "Verified shops, pharmacies, and local markets appear here."
                                )
                                else -> Pair(
                                    if (lang == AppLang.BN) "কোনো কৃষি তথ্য যুক্ত করা হয়নি" else "No agriculture updates yet",
                                    if (lang == AppLang.BN) "মৌসুমি চাষাবাদ, সার ও কৃষি পরামর্শ এখানে যুক্ত হবে।" else "Seasonal farming advice, crop tips, and agriculture support appear here."
                                )
                            }
                            Box(Modifier.padding(16.dp)) {
                                EmptyCommunityState(
                                    title = emptyTitle,
                                    subtitle = emptySubtitle,
                                    showIllustration = false
                                )
                            }
                        } else {
                            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(items, key = { it.id }) { entry ->
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                                    Text(entry.subCategory, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                                                }
                                                if (canManageInfo) {
                                                    Row {
                                                        IconButton(onClick = { editingDirectory = entry }) {
                                                            Icon(Icons.Filled.Edit, contentDescription = "Edit Entry")
                                                        }
                                                        IconButton(onClick = { onDeleteDirectory(entry.id) }) {
                                                            Icon(Icons.Filled.Delete, contentDescription = "Delete Entry", tint = MaterialTheme.colorScheme.error)
                                                        }
                                                    }
                                                }
                                            }
                                            Text(entry.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(entry.description, style = MaterialTheme.typography.bodyMedium)
                                            Text(
                                                text = "${AppStrings.wardLabel(entry.wardNumber, lang)}${if (entry.villageName.isNotBlank()) " • ${entry.villageName}" else ""}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (entry.contactPhone.isNotBlank()) {
                                                TextButton(onClick = {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${entry.contactPhone}")))
                                                }) {
                                                    Icon(Icons.Filled.Call, contentDescription = null)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(entry.contactPhone)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                DirectorySection.NOTICES -> {
                    UiStateView(state = noticesState, lang = lang) { notices ->
                        if (notices.isEmpty()) {
                            Box(Modifier.padding(16.dp)) {
                                EmptyCommunityState(
                                    title = if (lang == AppLang.BN) "কোনো নোটিশ বা ইভেন্ট নেই" else "No community notices yet",
                                    subtitle = if (lang == AppLang.BN) "স্থানীয় ঘোষণা ও ইভেন্ট এখানে দেখা যাবে।" else "Local community announcements and events appear here.",
                                    showIllustration = false
                                )
                            }
                        } else {
                            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(notices, key = { it.id }) { notice ->
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                                        Text(notice.noticeType, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                                                    }
                                                    if (notice.pinned) {
                                                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                                            Text("PINNED", modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                                                        }
                                                    }
                                                }
                                                if (canManageInfo) {
                                                    Row {
                                                        IconButton(onClick = { editingNotice = notice }) {
                                                            Icon(Icons.Filled.Edit, contentDescription = "Edit Notice")
                                                        }
                                                        IconButton(onClick = { onDeleteNotice(notice.id) }) {
                                                            Icon(Icons.Filled.Delete, contentDescription = "Delete Notice", tint = MaterialTheme.colorScheme.error)
                                                        }
                                                    }
                                                }
                                            }
                                            Text(notice.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(notice.body, style = MaterialTheme.typography.bodyMedium)
                                            if (notice.eventDate.isNotBlank()) {
                                                Text("Date: ${notice.eventDate}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddDialog || editingEmergency != null || editingDirectory != null || editingNotice != null) {
        when {
            editingEmergency != null || (showAddDialog && section == DirectorySection.EMERGENCY) -> {
                val editing = editingEmergency
                var type by remember(editing) { mutableStateOf(editing?.serviceType ?: "AMBULANCE") }
                var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
                var phone by remember(editing) { mutableStateOf(editing?.phone ?: "") }
                var address by remember(editing) { mutableStateOf(editing?.address ?: "") }
                var ward by remember(editing) { mutableIntStateOf(editing?.wardNumber ?: 0) }
                var sourceNote by remember(editing) { mutableStateOf(editing?.officialSourceNote ?: "Community-verified contact") }

                AlertDialog(
                    onDismissRequest = { showAddDialog = false; editingEmergency = null },
                    title = { Text(if (editing == null) "Add Emergency Contact" else "Update Emergency Contact") },
                    text = {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("AMBULANCE", "HOSPITAL", "DOCTOR", "FIRE_DISASTER").forEach { t ->
                                    FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                                }
                            }
                            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Service / Person Name") }, singleLine = true)
                            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone Number") }, singleLine = true)
                            OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true)
                            WardSelectorDropdown(selectedWard = ward, includeAllOption = true, lang = lang, onSelect = { ward = it })
                            OutlinedTextField(value = sourceNote, onValueChange = { sourceNote = it }, label = { Text("Source / Govt vs Private Note") }, singleLine = true)
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (editing == null) {
                                    onCreateEmergency(type, name, phone, address, ward, sourceNote)
                                } else {
                                    onUpdateEmergency(editing.id, type, name, phone, address, ward, sourceNote)
                                }
                                showAddDialog = false
                                editingEmergency = null
                            },
                            enabled = name.isNotBlank() && phone.length >= 3
                        ) { Text(AppStrings.save.get(lang)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddDialog = false; editingEmergency = null }) {
                            Text(AppStrings.cancel.get(lang))
                        }
                    }
                )
            }

            editingDirectory != null || (showAddDialog && section.domain != null) -> {
                val editing = editingDirectory
                val domain = editing?.domain ?: section.domain ?: "INSTITUTION"
                var subCat by remember(editing) { mutableStateOf(editing?.subCategory ?: "") }
                var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
                var desc by remember(editing) { mutableStateOf(editing?.description ?: "") }
                var ward by remember(editing) { mutableIntStateOf(editing?.wardNumber ?: 0) }
                var village by remember(editing) { mutableStateOf(editing?.villageName ?: "") }
                var phone by remember(editing) { mutableStateOf(editing?.contactPhone ?: "") }

                AlertDialog(
                    onDismissRequest = { showAddDialog = false; editingDirectory = null },
                    title = { Text(if (editing == null) "Add $domain Entry" else "Update $domain Entry") },
                    text = {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedTextField(value = subCat, onValueChange = { subCat = it }, label = { Text("Sub-category (School/Shop/Farming)") }, singleLine = true)
                            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Name / Title") }, singleLine = true)
                            OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description / Advice") }, minLines = 2)
                            WardSelectorDropdown(selectedWard = ward, includeAllOption = true, lang = lang, onSelect = { ward = it })
                            OutlinedTextField(value = village, onValueChange = { village = it }, label = { Text("Village") }, singleLine = true)
                            OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone (optional)") }, singleLine = true)
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (editing == null) {
                                    onCreateDirectory(domain, subCat, name, desc, ward, village, phone)
                                } else {
                                    onUpdateDirectory(editing.id, domain, subCat, name, desc, ward, village, phone)
                                }
                                showAddDialog = false
                                editingDirectory = null
                            },
                            enabled = subCat.isNotBlank() && name.isNotBlank() && desc.isNotBlank()
                        ) { Text(AppStrings.save.get(lang)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddDialog = false; editingDirectory = null }) {
                            Text(AppStrings.cancel.get(lang))
                        }
                    }
                )
            }

            else -> {
                val editing = editingNotice
                var type by remember(editing) { mutableStateOf(editing?.noticeType ?: "ANNOUNCEMENT") }
                var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
                var body by remember(editing) { mutableStateOf(editing?.body ?: "") }
                var ward by remember(editing) { mutableIntStateOf(editing?.wardNumber ?: 0) }
                var eventDate by remember(editing) { mutableStateOf(editing?.eventDate ?: "") }
                var pinned by remember(editing) { mutableStateOf(editing?.pinned ?: false) }

                AlertDialog(
                    onDismissRequest = { showAddDialog = false; editingNotice = null },
                    title = { Text(if (editing == null) "Publish Community Notice" else "Update Community Notice") },
                    text = {
                        Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("ANNOUNCEMENT", "EVENT", "IMPORTANT", "AWARENESS").forEach { t ->
                                    FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                                }
                            }
                            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                            OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Details") }, minLines = 2)
                            WardSelectorDropdown(selectedWard = ward, includeAllOption = true, lang = lang, onSelect = { ward = it })
                            OutlinedTextField(value = eventDate, onValueChange = { eventDate = it }, label = { Text("Event Date (optional)") }, singleLine = true)
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("Pin to Home")
                                Switch(checked = pinned, onCheckedChange = { pinned = it })
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                if (editing == null) {
                                    onCreateNotice(type, title, body, ward, eventDate, pinned)
                                } else {
                                    onUpdateNotice(editing.id, type, title, body, ward, eventDate, pinned)
                                }
                                showAddDialog = false
                                editingNotice = null
                            },
                            enabled = title.isNotBlank() && body.isNotBlank()
                        ) { Text(AppStrings.save.get(lang)) }
                    },
                    dismissButton = {
                        TextButton(onClick = { showAddDialog = false; editingNotice = null }) {
                            Text(AppStrings.cancel.get(lang))
                        }
                    }
                )
            }
        }
    }
}
