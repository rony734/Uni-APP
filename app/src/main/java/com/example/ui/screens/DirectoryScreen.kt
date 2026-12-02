package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.CommunityNotice
import com.example.data.model.EmergencyContact
import com.example.data.model.LocalDirectoryEntry
import com.example.data.model.UiState
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.UiStateView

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
    onCreateEmergency: (String, String, String, String, String, Int, String) -> Unit,
    onUpdateEmergency: (String, String, String, String, String, String, Int, String) -> Unit,
    onDeleteEmergency: (String) -> Unit,
    onCreateDirectory: (String, String, String, String, Int, String, String, String, String, String) -> Unit,
    onUpdateDirectory: (String, String, String, String, String, Int, String, String, String, String, String) -> Unit,
    onDeleteDirectory: (String) -> Unit,
    onCreateNotice: (String, String, String, Int, String, Boolean, String, String) -> Unit,
    onUpdateNotice: (String, String, String, String, Int, String, Boolean, String, String) -> Unit,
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
                        EmergencyContactsContent(
                            lang = lang,
                            contacts = list,
                            canManage = canManageEmergency,
                            onCall = { phone ->
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                            },
                            onEdit = { editingEmergency = it },
                            onDelete = onDeleteEmergency
                        )
                    }
                }

                DirectorySection.INSTITUTION,
                DirectorySection.BUSINESS,
                DirectorySection.AGRICULTURE -> {
                    UiStateView(state = directoryState, lang = lang) { all ->
                        LocalDirectorySectionContent(
                            section = section,
                            lang = lang,
                            allEntries = all,
                            canManage = canManageInfo,
                            onCall = { phone ->
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                            },
                            onEdit = { editingDirectory = it },
                            onDelete = onDeleteDirectory
                        )
                    }
                }

                DirectorySection.NOTICES -> {
                    UiStateView(state = noticesState, lang = lang) { notices ->
                        NoticesAndEventsContent(
                            lang = lang,
                            notices = notices,
                            canManage = canManageInfo,
                            onCall = { phone ->
                                context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone")))
                            },
                            onEdit = { editingNotice = it },
                            onDelete = onDeleteNotice
                        )
                    }
                }
            }
        }
    }

    if (showAddDialog || editingEmergency != null || editingDirectory != null || editingNotice != null) {
        when {
            editingEmergency != null || (showAddDialog && section == DirectorySection.EMERGENCY) -> {
                val editing = editingEmergency
                EmergencyContactFormDialog(
                    lang = lang,
                    editing = editing,
                    onDismiss = { showAddDialog = false; editingEmergency = null },
                    onSave = { type, name, profession, phone, address, ward, sourceNote ->
                        if (editing == null) {
                            onCreateEmergency(type, name, profession, phone, address, ward, sourceNote)
                        } else {
                            onUpdateEmergency(editing.id, type, name, profession, phone, address, ward, sourceNote)
                        }
                        showAddDialog = false
                        editingEmergency = null
                    }
                )
            }

            editingDirectory != null || (showAddDialog && section.domain != null) -> {
                val editing = editingDirectory
                val domain = editing?.domain ?: section.domain ?: "INSTITUTION"
                LocalDirectoryFormDialog(
                    lang = lang,
                    domain = domain,
                    editing = editing,
                    onDismiss = { showAddDialog = false; editingDirectory = null },
                    onSave = { saveDomain, subCat, name, desc, ward, village, phone, headOrContact, hoursOrSeason, extraNote ->
                        if (editing == null) {
                            onCreateDirectory(saveDomain, subCat, name, desc, ward, village, phone, headOrContact, hoursOrSeason, extraNote)
                        } else {
                            onUpdateDirectory(editing.id, saveDomain, subCat, name, desc, ward, village, phone, headOrContact, hoursOrSeason, extraNote)
                        }
                        showAddDialog = false
                        editingDirectory = null
                    }
                )
            }

            else -> {
                val editing = editingNotice
                CommunityNoticeFormDialog(
                    lang = lang,
                    editing = editing,
                    onDismiss = { showAddDialog = false; editingNotice = null },
                    onSave = { type, title, body, ward, eventDate, pinned, venue, organizerOrContact ->
                        if (editing == null) {
                            onCreateNotice(type, title, body, ward, eventDate, pinned, venue, organizerOrContact)
                        } else {
                            onUpdateNotice(editing.id, type, title, body, ward, eventDate, pinned, venue, organizerOrContact)
                        }
                        showAddDialog = false
                        editingNotice = null
                    }
                )
            }
        }
    }
}
