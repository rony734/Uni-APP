package com.example.ui.screens.admin

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ADMIN_PERMISSION_CATALOG
import com.example.data.model.AdminAccount
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.PlatformSettings
import com.example.data.model.PostCategory
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.data.model.isOwnerEmail
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.VerifiedResidentBadge
import com.example.ui.components.WardSelectorDropdown
import com.example.ui.components.formatTimestamp

@Composable
internal fun AdminUsersVillagesTab(
    lang: AppLang,
    session: AdminSession,
    allUsers: List<UserProfile>,
    allVillages: List<Village>,
    onSetUserAccountStatus: (String, String) -> Unit,
    onAddVillage: () -> Unit,
    onEditVillage: (Village) -> Unit
) {
    var subTab by remember(session.isGeneralAdmin) { mutableIntStateOf(0) }
    var userQuery by remember { mutableStateOf("") }
    var userFilter by remember { mutableStateOf("ALL") }
    var villageWardFilter by remember { mutableIntStateOf(0) }

    val filteredUsers = remember(allUsers, userQuery, userFilter) {
        val q = userQuery.trim()
        allUsers.filter { u ->
            val matchesFilter = when (userFilter) {
                "VERIFIED" -> u.verifiedResident
                "RESTRICTED" -> u.accountStatus != "ACTIVE"
                "ACTIVE" -> u.accountStatus == "ACTIVE"
                else -> true
            }
            val matchesQuery = q.isBlank() ||
                u.fullName.contains(q, true) ||
                u.email.contains(q, true) ||
                u.phone.contains(q, true) ||
                u.villageName.contains(q, true)
            matchesFilter && matchesQuery
        }
    }

    val filteredVillages = remember(allVillages, villageWardFilter) {
        if (villageWardFilter == 0) allVillages else allVillages.filter { it.wardNumber == villageWardFilter }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (session.isGeneralAdmin) {
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = subTab == 0,
                        onClick = { subTab = 0 },
                        label = {
                            Text(
                                if (lang == AppLang.BN) "বাসিন্দা (${allUsers.size})" else "Residents (${allUsers.size})",
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                    FilterChip(
                        selected = subTab == 1,
                        onClick = { subTab = 1 },
                        label = {
                            Text(
                                if (lang == AppLang.BN) "গ্রামসমূহ (${allVillages.size})" else "Villages (${allVillages.size})",
                                maxLines = 1
                            )
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        if (subTab == 1 && session.isGeneralAdmin) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    WardSelectorDropdown(
                        selectedWard = villageWardFilter,
                        includeAllOption = true,
                        lang = lang,
                        onSelect = { villageWardFilter = it },
                        modifier = Modifier.weight(1f)
                    )
                    Button(
                        onClick = onAddVillage,
                        modifier = Modifier.testTag("add_village_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (lang == AppLang.BN) "গ্রাম যোগ" else "Add Village", maxLines = 1)
                    }
                }
            }
            if (filteredVillages.isEmpty()) {
                item {
                    EmptyCommunityState(
                        title = if (lang == AppLang.BN) "কোনো গ্রাম নেই" else "No villages configured",
                        subtitle = if (lang == AppLang.BN) "ওয়ার্ড ১-৯ এর জন্য গ্রাম যোগ করুন।" else "Add villages for Wards 1–9.",
                        showIllustration = false
                    )
                }
            } else {
                items(filteredVillages, key = { "vil_${it.id}" }) { village ->
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        text = "${village.nameBn} (${village.nameEn})",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    StatusPill(if (village.active) "ACTIVE" else "HIDDEN")
                                }
                                Text(
                                    text = AppStrings.wardLabel(village.wardNumber, lang),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                if (village.description.isNotBlank()) {
                                    Text(village.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            IconButton(onClick = { onEditVillage(village) }) {
                                Icon(Icons.Filled.Edit, contentDescription = "Edit Village")
                            }
                        }
                    }
                }
            }
        } else {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = userQuery,
                        onValueChange = { userQuery = it },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                        label = { Text(if (lang == AppLang.BN) "নাম, ইমেইল, ফোন বা গ্রাম খুঁজুন" else "Search name, email, phone, or village") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val chips = listOf(
                            "ALL" to (if (lang == AppLang.BN) "সব (${allUsers.size})" else "All (${allUsers.size})"),
                            "VERIFIED" to (if (lang == AppLang.BN) "যাচাইকৃত" else "Verified"),
                            "ACTIVE" to (if (lang == AppLang.BN) "সক্রিয়" else "Active"),
                            "RESTRICTED" to (if (lang == AppLang.BN) "স্থগিত/নিষিদ্ধ" else "Restricted")
                        )
                        items(chips, key = { it.first }) { (key, label) ->
                            FilterChip(
                                selected = userFilter == key,
                                onClick = { userFilter = key },
                                label = { Text(label, maxLines = 1) }
                            )
                        }
                    }
                }
            }

            if (filteredUsers.isEmpty()) {
                item {
                    EmptyCommunityState(
                        title = if (lang == AppLang.BN) "কোনো সদস্য পাওয়া যায়নি" else "No matching residents",
                        subtitle = if (lang == AppLang.BN) "সার্চ বা ফিল্টার পরিবর্তন করুন।" else "Try clearing search or filter.",
                        showIllustration = false
                    )
                }
            } else {
                items(filteredUsers, key = { "usr_${it.userId.ifBlank { it.id }}" }) { user ->
                    val isOwnerAccount = isOwnerEmail(user.email)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                                    AvatarMonogram(name = user.fullName, verified = user.verifiedResident)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = user.fullName.ifBlank { "Resident" },
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (user.verifiedResident) {
                                                Spacer(Modifier.width(4.dp))
                                                VerifiedResidentBadge(lang = lang, compact = true)
                                            }
                                        }
                                        Text(
                                            text = user.email.ifBlank { user.phone },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Spacer(Modifier.width(6.dp))
                                StatusPill(user.accountStatus)
                            }

                            MetadataBox {
                                InfoRow(
                                    label = if (lang == AppLang.BN) "ওয়ার্ড ও গ্রাম" else "Ward & Village",
                                    value = "${AppStrings.wardLabel(user.wardNumber, lang)}${if (user.villageName.isNotBlank()) " • ${user.villageName}" else ""}"
                                )
                                InfoRow(
                                    label = if (lang == AppLang.BN) "যাচাই অবস্থা" else "Verification",
                                    value = user.verificationStatus.replace("_", " ")
                                )
                                InfoRow(label = "UID", value = user.userId)
                            }

                            if (session.isGeneralAdmin && !isOwnerAccount) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (user.accountStatus != "ACTIVE") {
                                        OutlinedButton(
                                            onClick = { onSetUserAccountStatus(user.userId, "ACTIVE") },
                                            contentPadding = CompactActionPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(if (lang == AppLang.BN) "সক্রিয় করুন" else "Restore Active", maxLines = 1)
                                        }
                                    }
                                    if (user.accountStatus == "ACTIVE") {
                                        OutlinedButton(
                                            onClick = { onSetUserAccountStatus(user.userId, "SUSPENDED") },
                                            contentPadding = CompactActionPadding,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(if (lang == AppLang.BN) "সাময়িক স্থগিত" else "Suspend", maxLines = 1)
                                        }
                                        OutlinedButton(
                                            onClick = { onSetUserAccountStatus(user.userId, "BANNED") },
                                            contentPadding = CompactActionPadding,
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Text(if (lang == AppLang.BN) "স্থায়ী নিষিদ্ধ" else "Ban", maxLines = 1)
                                        }
                                    }
                                }
                            } else if (isOwnerAccount) {
                                Text(
                                    text = if (lang == AppLang.BN) "স্বত্বাধিকারী অ্যাকাউন্ট (সুরক্ষিত)" else "Sole Owner Account (Protected)",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminGovernanceTab(
    lang: AppLang,
    session: AdminSession,
    admins: List<AdminAccount>,
    auditLogs: List<AdminAuditLog>,
    platformSettings: PlatformSettings,
    onOpenAppointAdmin: () -> Unit,
    onEditAdmin: (AdminAccount) -> Unit,
    onRemoveAdmin: (String) -> Unit,
    onUpdateSettings: (PlatformSettings) -> Unit
) {
    var titleBn by remember(platformSettings) { mutableStateOf(platformSettings.appTitleBn) }
    var titleEn by remember(platformSettings) { mutableStateOf(platformSettings.appTitleEn) }
    var aboutBn by remember(platformSettings) { mutableStateOf(platformSettings.aboutTextBn) }
    var aboutEn by remember(platformSettings) { mutableStateOf(platformSettings.aboutTextEn) }
    var contactEmail by remember(platformSettings) { mutableStateOf(platformSettings.contactEmail) }
    var contactPhone by remember(platformSettings) { mutableStateOf(platformSettings.contactPhone) }
    var directCats by remember(platformSettings) { mutableStateOf(platformSettings.directPublishCategories.toSet()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (session.isOwner) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (lang == AppLang.BN) "মডারেটর ও অ্যাডমিন (${admins.size})" else "Staff & Moderators (${admins.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Button(onClick = onOpenAppointAdmin, modifier = Modifier.testTag("appoint_admin_button")) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (lang == AppLang.BN) "নিয়োগ দিন" else "Appoint", maxLines = 1)
                    }
                }
            }

            if (admins.isEmpty()) {
                item {
                    EmptyCommunityState(
                        title = if (lang == AppLang.BN) "কোনো মডারেটর বা সহ-অ্যাডমিন নেই" else "No appointed moderators yet",
                        subtitle = if (lang == AppLang.BN) "উপরের বোতামে ট্যাপ করে মডারেটর নিয়োগ করুন।" else "Tap Appoint to assign a Moderator with custom permissions.",
                        showIllustration = false
                    )
                }
            } else {
                items(admins, key = { "adm_${it.adminUid.ifBlank { it.id }}" }) { adm ->
                    val roleLabel = AdminRole.entries.firstOrNull { it.name == adm.role }?.label(lang) ?: adm.role
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(adm.displayName.ifBlank { adm.email }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text("${adm.email} • $roleLabel", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    StatusPill(if (adm.active) "ACTIVE" else "INACTIVE")
                                    IconButton(onClick = { onEditAdmin(adm) }) {
                                        Icon(Icons.Filled.Edit, contentDescription = "Edit Admin")
                                    }
                                    IconButton(onClick = { onRemoveAdmin(adm.adminUid) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Remove Admin", tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                            if (adm.permissions.isNotEmpty()) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    adm.permissions.forEach { key ->
                                        val label = ADMIN_PERMISSION_CATALOG.firstOrNull { it.key == key }?.label(lang) ?: key
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                        ) {
                                            Text(
                                                text = label,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (lang == AppLang.BN) "প্ল্যাটফর্ম সেটিংস ও প্রকাশ নীতি" else "Platform Settings & Publishing Policy",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        OutlinedTextField(value = titleBn, onValueChange = { titleBn = it }, label = { Text("App Title (Bengali)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = titleEn, onValueChange = { titleEn = it }, label = { Text("App Title (English)") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = aboutBn, onValueChange = { aboutBn = it }, label = { Text("About Text (Bengali)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = aboutEn, onValueChange = { aboutEn = it }, label = { Text("About Text (English)") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactEmail, onValueChange = { contactEmail = it }, label = { Text("Owner Contact Email") }, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text("Contact Phone (Optional)") }, modifier = Modifier.fillMaxWidth())

                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = if (lang == AppLang.BN) "সরাসরি প্রকাশযোগ্য পোস্ট ক্যাটাগরি" else "Direct Publish Categories (Checked = Auto-Publish)",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        PostCategory.entries.filter { it.defaultDirect }.forEach { cat ->
                            val checked = cat.name in directCats
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        directCats = if (checked) directCats - cat.name else directCats + cat.name
                                    },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = { isChecked ->
                                        directCats = if (isChecked) directCats + cat.name else directCats - cat.name
                                    }
                                )
                                Text(cat.label(lang), style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                        Button(
                            onClick = {
                                val approvalCats = PostCategory.entries.map { it.name }.filter { it !in directCats }
                                onUpdateSettings(
                                    platformSettings.copy(
                                        appTitleBn = titleBn,
                                        appTitleEn = titleEn,
                                        aboutTextBn = aboutBn,
                                        aboutTextEn = aboutEn,
                                        contactEmail = contactEmail,
                                        contactPhone = contactPhone,
                                        directPublishCategories = directCats.toList(),
                                        approvalRequiredCategories = approvalCats
                                    )
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(AppStrings.save.get(lang))
                        }
                    }
                }
            }
        }

        if (session.isGeneralAdmin) {
            item {
                Text(
                    text = if (lang == AppLang.BN) "সাম্প্রতিক অডিট লগ (${auditLogs.size})" else "Recent Audit Logs (${auditLogs.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            if (auditLogs.isEmpty()) {
                item {
                    EmptyCommunityState(
                        title = if (lang == AppLang.BN) "এখনও কোনো অডিট লগ নেই" else "No audit entries yet",
                        subtitle = if (lang == AppLang.BN) "প্রশাসনিক কার্যক্রম এখানে রেকর্ড হবে।" else "Administrative actions will appear here.",
                        showIllustration = false
                    )
                }
            } else {
                items(auditLogs.take(40), key = { "log_${it.id}" }) { log ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(log.action)
                                Text(
                                    text = formatTimestamp(log.createdAt),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text("${log.actorEmail} → ${log.targetCollection}/${log.targetId}", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Medium)
                            if (log.details.isNotBlank()) {
                                Text(log.details, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }
    }
}
