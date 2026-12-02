package com.example.ui.screens.admin

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminAccount
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.CommunityPost
import com.example.data.model.Complaint
import com.example.data.model.ComplaintTargetType
import com.example.data.model.ContentReport
import com.example.data.model.MarketplaceListing
import com.example.data.model.MarriageProfile
import com.example.data.model.PostCategory
import com.example.data.model.ResidentVerification
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.formatTimestamp
import com.example.ui.screens.ComplaintAttachmentPreview

@Composable
internal fun AdminDashboardTab(
    lang: AppLang,
    session: AdminSession,
    allUsers: List<UserProfile>,
    verifications: List<ResidentVerification>,
    pendingPosts: List<CommunityPost>,
    pendingMarriage: List<MarriageProfile>,
    pendingMarketplace: List<MarketplaceListing>,
    reports: List<ContentReport>,
    complaints: List<Complaint>,
    allVillages: List<Village>,
    admins: List<AdminAccount>,
    onSelectTab: (AdminTab) -> Unit,
    onNavigateToRoute: (String) -> Unit
) {
    val pendingVerifCount = verifications.count { it.status == "PENDING" }
    val openComplaintsCount = complaints.count { it.status == "SUBMITTED" || it.status == "UNDER_REVIEW" }
    val corruptionCount = complaints.count { it.corruptionRelated && it.status != "RESOLVED" && it.status != "DISMISSED" }
    val openReportsCount = reports.count { it.status == "OPEN" }
    val verifiedUsersCount = allUsers.count { it.verifiedResident }
    val restrictedUsersCount = allUsers.count { it.accountStatus != "ACTIVE" }
    val activeVillagesCount = allVillages.count { it.active }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            AdminRoleHeroCard(lang = lang, session = session)
        }

        if (session.isOwner) {
            item {
                AdminMetricTile(
                    title = if (lang == AppLang.BN) "সুপার অ্যাডমিন সেবা প্রতিবেদন" else "Super Admin Service Reports",
                    value = if (lang == AppLang.BN) "রিপোর্ট" else "OPEN",
                    subtitle = if (lang == AppLang.BN) "রক্তদান, টিউটর/টিউশন, বাজার, অভিযোগ ও ওয়ার্ড ভিত্তিক সম্পূর্ণ বিশ্লেষণ" else "Full status analytics: Blood, Tutor/Tuition, Market, Complaints & Wards",
                    icon = Icons.Filled.Assessment,
                    highlight = true,
                    onClick = { onSelectTab(AdminTab.SERVICE_REPORTS) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile(
                        title = if (lang == AppLang.BN) "যাচাই অপেক্ষমান" else "Verifications",
                        value = pendingVerifCount.toString(),
                        subtitle = if (lang == AppLang.BN) "মোট আবেদন ${verifications.size}" else "${verifications.size} total requests",
                        icon = Icons.Filled.VerifiedUser,
                        highlight = pendingVerifCount > 0,
                        onClick = { onSelectTab(AdminTab.VERIFICATIONS) },
                        modifier = Modifier.weight(1f)
                    )
                    AdminMetricTile(
                        title = if (lang == AppLang.BN) "খোলা অভিযোগ" else "Open Complaints",
                        value = openComplaintsCount.toString(),
                        subtitle = if (corruptionCount > 0) {
                            if (lang == AppLang.BN) "দুর্নীতি চিহ্নিত: $corruptionCount" else "$corruptionCount corruption flagged"
                        } else {
                            if (lang == AppLang.BN) "মোট অভিযোগ ${complaints.size}" else "${complaints.size} total filed"
                        },
                        icon = Icons.Filled.ReportProblem,
                        highlight = openComplaintsCount > 0,
                        onClick = { onSelectTab(AdminTab.COMPLAINTS) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile(
                        title = if (lang == AppLang.BN) "অপেক্ষমান পোস্ট" else "Pending Posts",
                        value = pendingPosts.size.toString(),
                        subtitle = if (lang == AppLang.BN) "প্রকাশের অপেক্ষায়" else "Tap to review & publish",
                        icon = Icons.Filled.Article,
                        highlight = pendingPosts.isNotEmpty(),
                        onClick = { onSelectTab(AdminTab.MODERATION) },
                        modifier = Modifier.weight(1f)
                    )
                    AdminMetricTile(
                        title = if (lang == AppLang.BN) "বিবাহ ও বাজার" else "Marriage / Market",
                        value = "${pendingMarriage.size} / ${pendingMarketplace.size}",
                        subtitle = if (lang == AppLang.BN) "খোলা রিপোর্ট: $openReportsCount" else "$openReportsCount open reports",
                        icon = Icons.Filled.Storefront,
                        highlight = (pendingMarriage.size + pendingMarketplace.size + openReportsCount) > 0,
                        onClick = { onSelectTab(AdminTab.MODERATION) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AdminMetricTile(
                        title = if (lang == AppLang.BN) "মোট সদস্য" else "Registered Users",
                        value = allUsers.size.toString(),
                        subtitle = if (lang == AppLang.BN) "যাচাইকৃত: $verifiedUsersCount" else "$verifiedUsersCount verified",
                        icon = Icons.Filled.People,
                        onClick = { onSelectTab(AdminTab.USERS_VILLAGES) },
                        modifier = Modifier.weight(1f)
                    )
                    AdminMetricTile(
                        title = if (lang == AppLang.BN) "খোলা রিপোর্ট" else "Open Reports",
                        value = openReportsCount.toString(),
                        subtitle = if (lang == AppLang.BN) "মোট রিপোর্ট ${reports.size}" else "${reports.size} total logged",
                        icon = Icons.Filled.Flag,
                        highlight = openReportsCount > 0,
                        onClick = { onSelectTab(AdminTab.MODERATION) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            CommunityHealthCard(
                lang = lang,
                totalUsers = allUsers.size,
                verifiedUsers = verifiedUsersCount,
                restrictedUsers = restrictedUsersCount,
                corruptionComplaints = corruptionCount,
                activeVillages = activeVillagesCount,
                appointedAdmins = admins.count { it.active }
            )
        }

        if (
            session.hasPermission("MANAGE_INFO", AdminRole.INFO_MANAGER) ||
            session.hasPermission("MANAGE_EMERGENCY", AdminRole.EMERGENCY_MANAGER) ||
            session.hasPermission("MANAGE_JOBS_EDU", AdminRole.JOB_EDUCATION_MANAGER) ||
            session.hasPermission("MANAGE_MARKETPLACE", AdminRole.MARKETPLACE_MANAGER)
        ) {
            item {
                QuickDataManagementCard(
                    lang = lang,
                    session = session,
                    onNavigateToRoute = onNavigateToRoute,
                    onOpenServiceReports = if (session.isOwner) {
                        { onSelectTab(AdminTab.SERVICE_REPORTS) }
                    } else {
                        null
                    }
                )
            }
        }
    }
}

@Composable
internal fun AdminVerificationsTab(
    lang: AppLang,
    verifications: List<ResidentVerification>,
    onReviewAction: (ResidentVerification, String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf("ALL") }

    val filtered = remember(verifications, query, statusFilter) {
        val q = query.trim()
        verifications.filter { req ->
            val matchesStatus = statusFilter == "ALL" || req.status == statusFilter
            val matchesQuery = q.isBlank() ||
                req.fullName.contains(q, true) ||
                req.villageName.contains(q, true) ||
                req.addressDetails.contains(q, true) ||
                req.identityReference.contains(q, true)
            matchesStatus && matchesQuery
        }
    }

    val pendingCount = remember(verifications) { verifications.count { it.status == "PENDING" } }
    val approvedCount = remember(verifications) { verifications.count { it.status == "APPROVED" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text(if (lang == AppLang.BN) "নাম, গ্রাম বা আইডি সূত্র খুঁজুন" else "Search name, village, or ID ref") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val chips = listOf(
                        "ALL" to (if (lang == AppLang.BN) "সব (${verifications.size})" else "All (${verifications.size})"),
                        "PENDING" to (if (lang == AppLang.BN) "অপেক্ষমান ($pendingCount)" else "Pending ($pendingCount)"),
                        "RESUBMISSION_REQUIRED" to (if (lang == AppLang.BN) "পুনঃজমা" else "Resubmit"),
                        "APPROVED" to (if (lang == AppLang.BN) "অনুমোদিত ($approvedCount)" else "Approved ($approvedCount)"),
                        "REJECTED" to (if (lang == AppLang.BN) "বাতিল" else "Rejected")
                    )
                    items(chips, key = { it.first }) { (key, label) ->
                        FilterChip(
                            selected = statusFilter == key,
                            onClick = { statusFilter = key },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyCommunityState(
                    title = if (lang == AppLang.BN) "কোনো যাচাই আবেদন পাওয়া যায়নি" else "No matching verification requests",
                    subtitle = if (lang == AppLang.BN) "ফিল্টার পরিবর্তন করে আবার দেখুন।" else "Resident badge requests will appear here.",
                    showIllustration = false
                )
            }
        } else {
            items(filtered, key = { it.userId.ifBlank { it.id } }) { req ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                AvatarMonogram(name = req.fullName, verified = req.status == "APPROVED")
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = req.fullName.ifBlank { "Resident" },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${AppStrings.wardLabel(req.wardNumber, lang)} • ${req.villageName.ifBlank { "—" }}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            StatusPill(req.status)
                        }

                        MetadataBox {
                            InfoRow(
                                label = if (lang == AppLang.BN) "ঠিকানা" else "Address",
                                value = req.addressDetails
                            )
                            InfoRow(
                                label = if (lang == AppLang.BN) "আইডি সূত্র" else "Private ID Ref",
                                value = req.identityReference
                            )
                            if (req.createdAt != null) {
                                InfoRow(
                                    label = if (lang == AppLang.BN) "আবেদনের সময়" else "Submitted",
                                    value = formatTimestamp(req.createdAt)
                                )
                            }
                            if (req.note.isNotBlank()) {
                                InfoRow(
                                    label = if (lang == AppLang.BN) "বাসিন্দার নোট" else "Applicant Note",
                                    value = req.note
                                )
                            }
                            if (req.reviewNote.isNotBlank()) {
                                InfoRow(
                                    label = if (lang == AppLang.BN) "সর্বশেষ মন্তব্য" else "Review Note",
                                    value = req.reviewNote,
                                    valueColor = MaterialTheme.colorScheme.primary
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onReviewAction(req, "APPROVED") },
                                contentPadding = CompactActionPadding,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(AppStrings.approve.get(lang), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onReviewAction(req, "RESUBMISSION_REQUIRED") },
                                contentPadding = CompactActionPadding,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (lang == AppLang.BN) "পুনঃজমা" else "Resubmit", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onReviewAction(req, "REJECTED") },
                                contentPadding = CompactActionPadding,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(0.9f)
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(AppStrings.reject.get(lang), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminComplaintsTab(
    lang: AppLang,
    complaints: List<Complaint>,
    onReviewAction: (Complaint, String) -> Unit
) {
    var complaintQuery by remember { mutableStateOf("") }
    var filterMode by remember { mutableStateOf("ALL") }

    val filteredComplaints = remember(complaints, complaintQuery, filterMode) {
        val q = complaintQuery.trim()
        complaints.filter { cmp ->
            val matchesFilter = when (filterMode) {
                "SUBMITTED" -> cmp.status == "SUBMITTED"
                "UNDER_REVIEW" -> cmp.status == "UNDER_REVIEW"
                "CORRUPTION" -> cmp.corruptionRelated
                "RESOLVED" -> cmp.status == "RESOLVED" || cmp.status == "DISMISSED"
                else -> true
            }
            val matchesQuery = q.isBlank() ||
                cmp.targetName.contains(q, true) ||
                cmp.subject.contains(q, true) ||
                cmp.description.contains(q, true) ||
                cmp.authorName.contains(q, true) ||
                cmp.departmentOrCategory.contains(q, true)
            matchesFilter && matchesQuery
        }
    }

    val openCount = remember(complaints) { complaints.count { it.status == "SUBMITTED" } }
    val reviewCount = remember(complaints) { complaints.count { it.status == "UNDER_REVIEW" } }
    val corruptionCount = remember(complaints) { complaints.count { it.corruptionRelated } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = complaintQuery,
                    onValueChange = { complaintQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = { Text(if (lang == AppLang.BN) "অভিযোগ খুঁজুন (নাম, বিষয়, বিভাগ)" else "Search shop, office, subject, or author...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val filters = listOf(
                        "ALL" to (if (lang == AppLang.BN) "সব (${complaints.size})" else "All (${complaints.size})"),
                        "SUBMITTED" to (if (lang == AppLang.BN) "নতুন ($openCount)" else "Submitted ($openCount)"),
                        "UNDER_REVIEW" to (if (lang == AppLang.BN) "তদন্তাধীন ($reviewCount)" else "Reviewing ($reviewCount)"),
                        "CORRUPTION" to (if (lang == AppLang.BN) "দুর্নীতি ($corruptionCount)" else "Corruption ($corruptionCount)"),
                        "RESOLVED" to (if (lang == AppLang.BN) "নিষ্পত্তি" else "Closed")
                    )
                    items(filters, key = { it.first }) { (key, label) ->
                        FilterChip(
                            selected = filterMode == key,
                            onClick = { filterMode = key },
                            label = { Text(label, maxLines = 1) }
                        )
                    }
                }
            }
        }

        if (filteredComplaints.isEmpty()) {
            item {
                EmptyCommunityState(
                    title = if (lang == AppLang.BN) "কোনো অভিযোগ নেই" else "No matching complaints",
                    subtitle = if (lang == AppLang.BN) "বাসিন্দাদের অভিযোগ এখানে দেখা যাবে।" else "Submitted shop or govt complaints will appear here.",
                    showIllustration = false
                )
            }
        } else {
            items(filteredComplaints, key = { "cmp_${it.id}" }) { cmp ->
                val typeLabel = ComplaintTargetType.entries.firstOrNull { it.name == cmp.targetType }?.label(lang) ?: cmp.targetType
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = typeLabel,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1
                                    )
                                }
                                if (cmp.corruptionRelated) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.Warning,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(12.dp)
                                            )
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                text = if (lang == AppLang.BN) "দুর্নীতি" else "Corruption",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.error,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(Modifier.width(6.dp))
                            StatusPill(cmp.status)
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = cmp.targetName,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = cmp.subject,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }

                        Text(
                            text = cmp.description,
                            style = MaterialTheme.typography.bodyMedium
                        )

                        MetadataBox {
                            InfoRow(
                                label = if (lang == AppLang.BN) "বিভাগ/ধরন" else "Category",
                                value = cmp.departmentOrCategory
                            )
                            InfoRow(
                                label = if (lang == AppLang.BN) "এলাকা/অবস্থান" else "Location",
                                value = "${AppStrings.wardLabel(cmp.wardNumber, lang)}${if (cmp.locationDetails.isNotBlank()) " • ${cmp.locationDetails}" else ""}"
                            )
                            InfoRow(
                                label = if (lang == AppLang.BN) "অভিযোগকারী" else "Filed By",
                                value = "${cmp.authorName} • ${formatTimestamp(cmp.createdAt)}"
                            )
                        }

                        if (cmp.attachmentDataBase64.isNotBlank()) {
                            ComplaintAttachmentPreview(complaint = cmp, lang = lang)
                        }

                        if (cmp.adminResponse.isNotBlank()) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(
                                        text = if (lang == AppLang.BN) "প্রশাসনিক উত্তর:" else "Official Response:",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(cmp.adminResponse, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onReviewAction(cmp, "UNDER_REVIEW") },
                                contentPadding = CompactActionPadding,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (lang == AppLang.BN) "পর্যালোচনা" else "Review", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            Button(
                                onClick = { onReviewAction(cmp, "RESOLVED") },
                                contentPadding = CompactActionPadding,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(if (lang == AppLang.BN) "সমাধান" else "Resolve", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            OutlinedButton(
                                onClick = { onReviewAction(cmp, "DISMISSED") },
                                contentPadding = CompactActionPadding,
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                modifier = Modifier.weight(0.9f)
                            ) {
                                Text(if (lang == AppLang.BN) "খারিজ" else "Dismiss", maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminModerationTab(
    lang: AppLang,
    session: AdminSession,
    pendingPosts: List<CommunityPost>,
    pendingMarriage: List<MarriageProfile>,
    pendingMarketplace: List<MarketplaceListing>,
    reports: List<ContentReport>,
    onNavigateToRoute: (String) -> Unit,
    onModeratePost: (CommunityPost, String, String) -> Unit,
    onModerateMarriage: (MarriageProfile, String, String) -> Unit,
    onModerateMarketplace: (MarketplaceListing, String, String) -> Unit,
    onResolveReport: (String, String) -> Unit
) {
    val canContent = session.hasPermission("MODERATE_CONTENT", AdminRole.CONTENT_MODERATOR)
    val canMarriage = session.hasPermission("MANAGE_MARRIAGE", AdminRole.MARRIAGE_MANAGER)
    val canMarket = session.hasPermission("MANAGE_MARKETPLACE", AdminRole.MARKETPLACE_MANAGER)

    var sectionFilter by remember { mutableStateOf("ALL") }
    val openReportsCount = remember(reports) { reports.count { it.status == "OPEN" } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val options = buildList {
                    add("ALL" to (if (lang == AppLang.BN) "সব সারি" else "All Queues"))
                    if (canContent) add("POSTS" to (if (lang == AppLang.BN) "পোস্ট (${pendingPosts.size})" else "Posts (${pendingPosts.size})"))
                    if (canMarriage) add("MARRIAGE" to (if (lang == AppLang.BN) "বিবাহ (${pendingMarriage.size})" else "Marriage (${pendingMarriage.size})"))
                    if (canMarket) add("MARKET" to (if (lang == AppLang.BN) "বাজার (${pendingMarketplace.size})" else "Market (${pendingMarketplace.size})"))
                    if (canContent) add("REPORTS" to (if (lang == AppLang.BN) "রিপোর্ট ($openReportsCount)" else "Reports ($openReportsCount)"))
                }
                items(options, key = { it.first }) { (key, label) ->
                    FilterChip(
                        selected = sectionFilter == key,
                        onClick = { sectionFilter = key },
                        label = { Text(label, maxLines = 1) }
                    )
                }
            }
        }

        if (
            sectionFilter == "ALL" &&
            (session.hasPermission("MANAGE_INFO", AdminRole.INFO_MANAGER) ||
                session.hasPermission("MANAGE_EMERGENCY", AdminRole.EMERGENCY_MANAGER) ||
                session.hasPermission("MANAGE_JOBS_EDU", AdminRole.JOB_EDUCATION_MANAGER) ||
                canMarket)
        ) {
            item {
                QuickDataManagementCard(
                    lang = lang,
                    session = session,
                    onNavigateToRoute = onNavigateToRoute
                )
            }
        }

        if (canContent && (sectionFilter == "ALL" || sectionFilter == "POSTS")) {
            item {
                SectionCountHeader(
                    icon = Icons.Filled.Article,
                    title = if (lang == AppLang.BN) "অপেক্ষমান পোস্ট (${pendingPosts.size})" else "Pending Posts (${pendingPosts.size})"
                )
            }
            if (pendingPosts.isEmpty()) {
                item {
                    EmptyQueueNote(if (lang == AppLang.BN) "কোনো অপেক্ষমান পোস্ট নেই।" else "No pending posts in queue.")
                }
            } else {
                items(pendingPosts, key = { "post_${it.id}" }) { post ->
                    val catLabel = PostCategory.entries.firstOrNull { it.name == post.category }?.label(lang) ?: post.category
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(post.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusPill(catLabel)
                            }
                            if (post.title.isNotBlank()) {
                                Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(post.content, style = MaterialTheme.typography.bodyMedium)
                            MetadataBox {
                                InfoRow(
                                    label = if (lang == AppLang.BN) "ওয়ার্ড/গ্রাম" else "Location",
                                    value = "${AppStrings.wardLabel(post.wardNumber, lang)}${if (post.villageName.isNotBlank()) " • ${post.villageName}" else ""}"
                                )
                                InfoRow(
                                    label = if (lang == AppLang.BN) "জমা দেওয়ার সময়" else "Submitted",
                                    value = formatTimestamp(post.createdAt)
                                )
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onModeratePost(post, "PUBLISHED", "") },
                                    contentPadding = CompactActionPadding,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (lang == AppLang.BN) "প্রকাশ করুন" else "Publish", maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onModeratePost(post, "REJECTED", "Policy review") },
                                    contentPadding = CompactActionPadding,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Filled.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(AppStrings.reject.get(lang), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canMarriage && (sectionFilter == "ALL" || sectionFilter == "MARRIAGE")) {
            item {
                SectionCountHeader(
                    icon = Icons.Filled.Favorite,
                    title = if (lang == AppLang.BN) "অপেক্ষমান বিবাহ প্রোফাইল (${pendingMarriage.size})" else "Pending Matrimonial Profiles (${pendingMarriage.size})"
                )
            }
            if (pendingMarriage.isEmpty()) {
                item {
                    EmptyQueueNote(if (lang == AppLang.BN) "কোনো অপেক্ষমান বিবাহ প্রোফাইল নেই।" else "No pending matrimonial profiles.")
                }
            } else {
                items(pendingMarriage, key = { "marr_${it.id}" }) { mp ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${mp.displayName} (${mp.age} yrs)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                StatusPill(mp.profileType)
                            }
                            Text(mp.about, style = MaterialTheme.typography.bodyMedium)
                            MetadataBox {
                                InfoRow(label = if (lang == AppLang.BN) "শিক্ষা" else "Education", value = mp.education)
                                InfoRow(label = if (lang == AppLang.BN) "পেশা" else "Occupation", value = mp.occupation)
                                InfoRow(label = if (lang == AppLang.BN) "ওয়ার্ড" else "Ward", value = AppStrings.wardLabel(mp.wardNumber, lang))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onModerateMarriage(mp, "APPROVED", "") },
                                    contentPadding = CompactActionPadding,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(AppStrings.approve.get(lang), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onModerateMarriage(mp, "REJECTED", "Needs revision") },
                                    contentPadding = CompactActionPadding,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(AppStrings.reject.get(lang), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canMarket && (sectionFilter == "ALL" || sectionFilter == "MARKET")) {
            item {
                SectionCountHeader(
                    icon = Icons.Filled.Storefront,
                    title = if (lang == AppLang.BN) "অপেক্ষমান হাট-বাজার বিজ্ঞাপন (${pendingMarketplace.size})" else "Pending Marketplace Listings (${pendingMarketplace.size})"
                )
            }
            if (pendingMarketplace.isEmpty()) {
                item {
                    EmptyQueueNote(if (lang == AppLang.BN) "কোনো অপেক্ষমান বাজার বিজ্ঞাপন নেই।" else "No pending marketplace listings.")
                }
            } else {
                items(pendingMarketplace, key = { "mkt_${it.id}" }) { item ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                StatusPill("৳${item.priceBdt}")
                            }
                            Text(item.description, style = MaterialTheme.typography.bodyMedium)
                            MetadataBox {
                                InfoRow(label = if (lang == AppLang.BN) "বিক্রেতা" else "Seller", value = item.sellerName)
                                InfoRow(label = if (lang == AppLang.BN) "ধরন" else "Category", value = item.category)
                                InfoRow(label = if (lang == AppLang.BN) "অবস্থান" else "Location", value = AppStrings.wardLabel(item.wardNumber, lang))
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { onModerateMarketplace(item, "APPROVED", "") },
                                    contentPadding = CompactActionPadding,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(AppStrings.approve.get(lang), maxLines = 1)
                                }
                                OutlinedButton(
                                    onClick = { onModerateMarketplace(item, "REJECTED", "Listing rejected") },
                                    contentPadding = CompactActionPadding,
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(AppStrings.reject.get(lang), maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        if (canContent && (sectionFilter == "ALL" || sectionFilter == "REPORTS")) {
            item {
                SectionCountHeader(
                    icon = Icons.Filled.Flag,
                    title = if (lang == AppLang.BN) "ব্যবহারকারীর রিপোর্ট ($openReportsCount)" else "Content Reports ($openReportsCount Open)"
                )
            }
            if (reports.isEmpty()) {
                item {
                    EmptyQueueNote(if (lang == AppLang.BN) "কোনো কন্টেন্ট রিপোর্ট নেই।" else "No content reports submitted.")
                }
            } else {
                items(reports, key = { "rep_${it.id}" }) { rep ->
                    Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text("${rep.targetType} • ${rep.targetId}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                                StatusPill(rep.status)
                            }
                            Text(rep.reason, style = MaterialTheme.typography.bodyMedium)
                            if (rep.status == "OPEN") {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { onResolveReport(rep.id, "RESOLVED") },
                                        contentPadding = CompactActionPadding,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (lang == AppLang.BN) "সমাধান" else "Resolve", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { onResolveReport(rep.id, "DISMISSED") },
                                        contentPadding = CompactActionPadding,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Text(if (lang == AppLang.BN) "বাতিল" else "Dismiss", maxLines = 1)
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

@Composable
private fun SectionCountHeader(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
        Icon(imageVector = icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun EmptyQueueNote(text: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(14.dp),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
