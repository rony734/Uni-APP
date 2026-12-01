package com.example.ui.screens.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ADMIN_PERMISSION_CATALOG
import com.example.data.model.AdminAccount
import com.example.data.model.AdminRole
import com.example.data.model.Complaint
import com.example.data.model.ResidentVerification
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.data.model.isOwnerEmail
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.WardSelectorDropdown

@Composable
internal fun VerificationReviewDialog(
    lang: AppLang,
    req: ResidentVerification,
    targetStatus: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(req.fullName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(targetStatus.replace("_", " "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text(if (lang == AppLang.BN) "মন্তব্য (ঐচ্ছিক)" else "Review Note (optional)") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(note) }) { Text(AppStrings.submit.get(lang)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) }
        }
    )
}

@Composable
internal fun ComplaintReviewDialog(
    lang: AppLang,
    complaint: Complaint,
    targetStatus: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var response by remember { mutableStateOf(complaint.adminResponse) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Column {
                Text(complaint.targetName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(targetStatus.replace("_", " "), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        },
        text = {
            OutlinedTextField(
                value = response,
                onValueChange = { response = it },
                label = { Text(if (lang == AppLang.BN) "অ্যাডমিন উত্তর / গৃহীত পদক্ষেপ" else "Official Admin Response / Action Taken") },
                minLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(response) }) { Text(AppStrings.submit.get(lang)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) }
        }
    )
}

@Composable
internal fun VillageEditDialog(
    lang: AppLang,
    editing: Village?,
    onDismiss: () -> Unit,
    onSave: (Int, String, String, String, Boolean) -> Unit
) {
    var ward by remember { mutableIntStateOf(editing?.wardNumber ?: 1) }
    var nameBn by remember { mutableStateOf(editing?.nameBn ?: "") }
    var nameEn by remember { mutableStateOf(editing?.nameEn ?: "") }
    var desc by remember { mutableStateOf(editing?.description ?: "") }
    var active by remember { mutableStateOf(editing?.active ?: true) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editing == null) {
                    if (lang == AppLang.BN) "নতুন গ্রাম যোগ করুন" else "Add Village"
                } else {
                    if (lang == AppLang.BN) "গ্রামের তথ্য আপডেট" else "Edit Village"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                WardSelectorDropdown(selectedWard = ward, includeAllOption = false, lang = lang, onSelect = { ward = it })
                OutlinedTextField(value = nameBn, onValueChange = { nameBn = it }, label = { Text("Village Name (Bengali)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = nameEn, onValueChange = { nameEn = it }, label = { Text("Village Name (English)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description (optional)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (lang == AppLang.BN) "সক্রিয়" else "Active")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(ward, nameBn, nameEn, desc, active) },
                enabled = nameBn.isNotBlank() && nameEn.isNotBlank()
            ) { Text(AppStrings.save.get(lang)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) }
        }
    )
}

@Composable
internal fun AppointAdminDialog(
    lang: AppLang,
    editing: AdminAccount?,
    allUsers: List<UserProfile>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, AdminRole, List<String>, Boolean) -> Unit
) {
    var uid by remember(editing?.adminUid) { mutableStateOf(editing?.adminUid ?: "") }
    var email by remember(editing?.adminUid) { mutableStateOf(editing?.email ?: "") }
    var displayName by remember(editing?.adminUid) { mutableStateOf(editing?.displayName ?: "") }
    var selectedRole by remember(editing?.adminUid) {
        mutableStateOf(
            AdminRole.entries.firstOrNull { it.name == editing?.role } ?: AdminRole.CONTENT_MODERATOR
        )
    }
    var selectedPermissions by remember(editing?.adminUid) {
        mutableStateOf(
            editing?.permissions?.takeIf { it.isNotEmpty() }?.toSet()
                ?: selectedRole.defaultPermissions.toSet()
        )
    }
    var active by remember(editing?.adminUid) { mutableStateOf(editing?.active ?: true) }
    var userSearchQuery by remember(editing?.adminUid) { mutableStateOf("") }
    var roleMenuExpanded by remember { mutableStateOf(false) }

    val nonOwnerUsers = remember(allUsers) { allUsers.filter { !isOwnerEmail(it.email) } }
    val filteredNonOwnerUsers = remember(nonOwnerUsers, userSearchQuery) {
        val q = userSearchQuery.trim()
        if (q.isBlank()) nonOwnerUsers
        else nonOwnerUsers.filter {
            it.fullName.contains(q, ignoreCase = true) ||
                it.email.contains(q, ignoreCase = true) ||
                it.phone.contains(q, ignoreCase = true) ||
                it.userId.contains(q, ignoreCase = true)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editing == null) {
                    if (lang == AppLang.BN) "মডারেটর / অ্যাডমিন নিয়োগ দিন" else "Appoint Moderator / Admin"
                } else {
                    if (lang == AppLang.BN) "অ্যাডমিন ও অনুমতি আপডেট করুন" else "Update Admin & Permissions"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (editing == null && nonOwnerUsers.isNotEmpty()) {
                    Text(
                        text = if (lang == AppLang.BN) "নিবন্ধিত ব্যবহারকারী খুঁজুন ও নির্বাচন করুন:" else "Search & Select Registered Resident:",
                        style = MaterialTheme.typography.labelMedium
                    )
                    OutlinedTextField(
                        value = userSearchQuery,
                        onValueChange = { userSearchQuery = it },
                        label = { Text(if (lang == AppLang.BN) "নাম, ইমেইল বা ফোন লিখুন" else "Search name, email or phone") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    filteredNonOwnerUsers.take(15).forEach { u ->
                        FilterChip(
                            selected = uid == u.userId,
                            onClick = {
                                uid = u.userId
                                email = u.email
                                displayName = u.fullName
                            },
                            label = {
                                Text(
                                    "${u.fullName.ifBlank { "User" }} (${u.email.ifBlank { u.phone }})",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
                OutlinedTextField(
                    value = uid,
                    onValueChange = { if (editing == null) uid = it },
                    enabled = editing == null,
                    label = { Text("User UID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = displayName,
                    onValueChange = { displayName = it },
                    label = { Text("Display Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = if (lang == AppLang.BN) "ভূমিকা (Role):" else "Role:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = selectedRole.label(lang),
                        onValueChange = {},
                        readOnly = true,
                        trailingIcon = { Icon(Icons.Filled.ArrowDropDown, contentDescription = null) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { roleMenuExpanded = true }
                    )
                    DropdownMenu(
                        expanded = roleMenuExpanded,
                        onDismissRequest = { roleMenuExpanded = false }
                    ) {
                        AdminRole.entries.forEach { role ->
                            DropdownMenuItem(
                                text = { Text(role.label(lang)) },
                                onClick = {
                                    selectedRole = role
                                    selectedPermissions = role.defaultPermissions.toSet()
                                    roleMenuExpanded = false
                                }
                            )
                        }
                    }
                }

                Text(
                    text = if (lang == AppLang.BN) "অনুমতিসমূহ (কাস্টমাইজ করুন):" else "Permissions (Customize):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold
                )
                ADMIN_PERMISSION_CATALOG.forEach { spec ->
                    val checked = spec.key in selectedPermissions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedPermissions = if (checked) selectedPermissions - spec.key else selectedPermissions + spec.key
                            },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { isChecked ->
                                selectedPermissions = if (isChecked) selectedPermissions + spec.key else selectedPermissions - spec.key
                            }
                        )
                        Text(spec.label(lang), style = MaterialTheme.typography.bodySmall)
                    }
                }

                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (lang == AppLang.BN) "সক্রিয় (Active)" else "Active")
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(uid, email, displayName, selectedRole, selectedPermissions.toList(), active) },
                enabled = uid.isNotBlank() && email.contains("@") && !isOwnerEmail(email) && (!active || selectedPermissions.isNotEmpty())
            ) { Text(AppStrings.save.get(lang)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) }
        }
    )
}

@Composable
internal fun BroadcastNotificationDialog(
    lang: AppLang,
    onDismiss: () -> Unit,
    onSend: (String, String, String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var type by remember { mutableStateOf("ANNOUNCEMENT") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (lang == AppLang.BN) "সকলকে বিজ্ঞপ্তি পাঠান" else "Broadcast Notification") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("ANNOUNCEMENT", "EMERGENCY").forEach { t ->
                        FilterChip(selected = type == t, onClick = { type = t }, label = { Text(t) })
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text("Message") }, minLines = 3, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSend(title, msg, type) },
                enabled = title.isNotBlank() && msg.isNotBlank()
            ) { Text(AppStrings.submit.get(lang)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) }
        }
    )
}
