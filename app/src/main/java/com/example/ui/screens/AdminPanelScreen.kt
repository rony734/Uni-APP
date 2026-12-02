package com.example.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Gavel
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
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
import com.example.data.model.AdminAccount
import com.example.data.model.AdminAuditLog
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.CommunityPost
import com.example.data.model.Complaint
import com.example.data.model.ContentReport
import com.example.data.model.MarketplaceListing
import com.example.data.model.MarriageProfile
import com.example.data.model.PlatformSettings
import com.example.data.model.ResidentVerification
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.i18n.AppLang
import com.example.ui.screens.admin.AdminComplaintsTab
import com.example.ui.screens.admin.AdminDashboardTab
import com.example.ui.screens.admin.AdminGovernanceTab
import com.example.ui.screens.admin.AdminModerationTab
import com.example.ui.screens.admin.AdminTab
import com.example.ui.screens.admin.AdminUsersVillagesTab
import com.example.ui.screens.admin.AdminVerificationsTab
import com.example.ui.screens.admin.AppointAdminDialog
import com.example.ui.screens.admin.BroadcastNotificationDialog
import com.example.ui.screens.admin.ComplaintReviewDialog
import com.example.ui.screens.admin.VerificationReviewDialog
import com.example.ui.screens.admin.VillageEditDialog
import com.example.ui.viewmodel.SuperAdminReportData

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminPanelScreen(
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
    auditLogs: List<AdminAuditLog>,
    platformSettings: PlatformSettings,
    superAdminReportData: SuperAdminReportData = SuperAdminReportData(),
    onBack: () -> Unit,
    onNavigateToRoute: (String) -> Unit = {},
    onMarkBloodFulfilled: (String) -> Unit = {},
    onReviewVerification: (String, String, String) -> Unit,
    onModeratePost: (CommunityPost, String, String) -> Unit,
    onModerateMarriage: (MarriageProfile, String, String) -> Unit,
    onModerateMarketplace: (MarketplaceListing, String, String) -> Unit,
    onResolveReport: (String, String) -> Unit,
    onReviewComplaint: (Complaint, String, String) -> Unit,
    onSetUserAccountStatus: (String, String) -> Unit,
    onSaveVillage: (String?, Int, String, String, String, Boolean) -> Unit,
    onAppointAdmin: (String, String, String, AdminRole, List<String>, Boolean) -> Unit,
    onRemoveAdmin: (String) -> Unit,
    onUpdateSettings: (PlatformSettings) -> Unit,
    onSendBroadcast: (String, String, String) -> Unit
) {
    val visibleTabs = remember(session) {
        buildList {
            add(AdminTab.DASHBOARD)
            if (session.isOwner) {
                add(AdminTab.SERVICE_REPORTS)
            }
            if (session.hasPermission("MANAGE_VERIFICATIONS", AdminRole.VERIFICATION_MANAGER)) {
                add(AdminTab.VERIFICATIONS)
            }
            if (session.hasPermission("MODERATE_CONTENT", AdminRole.CONTENT_MODERATOR) || session.hasPermission("MANAGE_COMPLAINTS")) {
                add(AdminTab.COMPLAINTS)
            }
            if (
                session.hasPermission("MODERATE_CONTENT", AdminRole.CONTENT_MODERATOR) ||
                session.hasPermission("MANAGE_MARRIAGE", AdminRole.MARRIAGE_MANAGER) ||
                session.hasPermission("MANAGE_MARKETPLACE", AdminRole.MARKETPLACE_MANAGER)
            ) {
                add(AdminTab.MODERATION)
            }
            if (session.isAnyAdmin) {
                add(AdminTab.USERS_VILLAGES)
            }
            if (session.isGeneralAdmin || session.isOwner || session.isAnyAdmin) {
                add(AdminTab.GOVERNANCE)
            }
        }
    }

    var selectedTabIndex by remember { mutableIntStateOf(0) }
    val activeTab = visibleTabs.getOrElse(selectedTabIndex) { AdminTab.DASHBOARD }

    val pendingVerifCount = remember(verifications) { verifications.count { it.status == "PENDING" } }
    val openComplaintCount = remember(complaints) { complaints.count { it.status == "SUBMITTED" || it.status == "UNDER_REVIEW" } }
    val pendingModerationCount = remember(pendingPosts, pendingMarriage, pendingMarketplace, reports) {
        pendingPosts.size + pendingMarriage.size + pendingMarketplace.size + reports.count { it.status == "OPEN" }
    }

    var verificationReviewTarget by remember { mutableStateOf<Pair<ResidentVerification, String>?>(null) }
    var complaintReviewTarget by remember { mutableStateOf<Pair<Complaint, String>?>(null) }
    var villageDialogTarget by remember { mutableStateOf<Village?>(null) }
    var showNewVillageDialog by remember { mutableStateOf(false) }
    var adminDialogTarget by remember { mutableStateOf<AdminAccount?>(null) }
    var showAppointAdminDialog by remember { mutableStateOf(false) }
    var showBroadcastDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = if (lang == AppLang.BN) "অ্যাডমিন কন্ট্রোল প্যানেল" else "Admin Control Panel",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (session.isOwner) {
                                if (lang == AppLang.BN) "সুপার অ্যাডমিন" else "Super Admin Console"
                            } else {
                                if (lang == AppLang.BN) "মডারেটর ও ব্যবস্থাপনা" else "Moderator & Management Console"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showBroadcastDialog = true }, modifier = Modifier.testTag("admin_broadcast_button")) {
                        Icon(Icons.Filled.Campaign, contentDescription = "Broadcast Notice")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            ScrollableTabRow(
                selectedTabIndex = selectedTabIndex.coerceIn(0, (visibleTabs.size - 1).coerceAtLeast(0)),
                edgePadding = 12.dp
            ) {
                visibleTabs.forEachIndexed { idx, tab ->
                    val icon = when (tab) {
                        AdminTab.DASHBOARD -> Icons.Filled.Dashboard
                        AdminTab.SERVICE_REPORTS -> Icons.Filled.Assessment
                        AdminTab.VERIFICATIONS -> Icons.Filled.VerifiedUser
                        AdminTab.COMPLAINTS -> Icons.Filled.ReportProblem
                        AdminTab.MODERATION -> Icons.Filled.Gavel
                        AdminTab.USERS_VILLAGES -> Icons.Filled.People
                        AdminTab.GOVERNANCE -> Icons.Filled.AdminPanelSettings
                    }
                    val badgeCount = when (tab) {
                        AdminTab.VERIFICATIONS -> pendingVerifCount
                        AdminTab.COMPLAINTS -> openComplaintCount
                        AdminTab.MODERATION -> pendingModerationCount
                        else -> 0
                    }
                    Tab(
                        selected = selectedTabIndex == idx,
                        onClick = { selectedTabIndex = idx },
                        text = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(if (lang == AppLang.BN) tab.bn else tab.en, maxLines = 1)
                                if (badgeCount > 0) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = MaterialTheme.colorScheme.errorContainer
                                    ) {
                                        Text(
                                            text = badgeCount.toString(),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.error
                                        )
                                    }
                                }
                            }
                        }
                    )
                }
            }

            when (activeTab) {
                AdminTab.DASHBOARD -> AdminDashboardTab(
                    lang = lang,
                    session = session,
                    allUsers = allUsers,
                    verifications = verifications,
                    pendingPosts = pendingPosts,
                    pendingMarriage = pendingMarriage,
                    pendingMarketplace = pendingMarketplace,
                    reports = reports,
                    complaints = complaints,
                    allVillages = allVillages,
                    admins = admins,
                    onSelectTab = { target ->
                        val idx = visibleTabs.indexOf(target)
                        if (idx >= 0) selectedTabIndex = idx
                    },
                    onNavigateToRoute = onNavigateToRoute
                )

                AdminTab.SERVICE_REPORTS -> AdminServiceReportsTab(
                    lang = lang,
                    reportData = superAdminReportData,
                    complaints = complaints,
                    reports = reports,
                    verifications = verifications,
                    allUsers = allUsers,
                    onSelectTab = { target ->
                        val idx = visibleTabs.indexOf(target)
                        if (idx >= 0) selectedTabIndex = idx
                    },
                    onNavigateToRoute = onNavigateToRoute,
                    onMarkBloodFulfilled = onMarkBloodFulfilled
                )

                AdminTab.VERIFICATIONS -> AdminVerificationsTab(
                    lang = lang,
                    verifications = verifications,
                    onReviewAction = { req, status -> verificationReviewTarget = req to status }
                )

                AdminTab.COMPLAINTS -> AdminComplaintsTab(
                    lang = lang,
                    complaints = complaints,
                    onReviewAction = { cmp, status -> complaintReviewTarget = cmp to status }
                )

                AdminTab.MODERATION -> AdminModerationTab(
                    lang = lang,
                    session = session,
                    pendingPosts = pendingPosts,
                    pendingMarriage = pendingMarriage,
                    pendingMarketplace = pendingMarketplace,
                    reports = reports,
                    onNavigateToRoute = onNavigateToRoute,
                    onModeratePost = onModeratePost,
                    onModerateMarriage = onModerateMarriage,
                    onModerateMarketplace = onModerateMarketplace,
                    onResolveReport = onResolveReport
                )

                AdminTab.USERS_VILLAGES -> AdminUsersVillagesTab(
                    lang = lang,
                    session = session,
                    allUsers = allUsers,
                    allVillages = allVillages,
                    onSetUserAccountStatus = onSetUserAccountStatus,
                    onAddVillage = { showNewVillageDialog = true },
                    onEditVillage = { villageDialogTarget = it }
                )

                AdminTab.GOVERNANCE -> AdminGovernanceTab(
                    lang = lang,
                    session = session,
                    admins = admins,
                    auditLogs = auditLogs,
                    platformSettings = platformSettings,
                    onOpenAppointAdmin = { showAppointAdminDialog = true },
                    onEditAdmin = { adminDialogTarget = it },
                    onRemoveAdmin = onRemoveAdmin,
                    onUpdateSettings = onUpdateSettings
                )
            }
        }
    }

    verificationReviewTarget?.let { (req, targetStatus) ->
        VerificationReviewDialog(
            lang = lang,
            req = req,
            targetStatus = targetStatus,
            onDismiss = { verificationReviewTarget = null },
            onConfirm = { note ->
                onReviewVerification(req.userId, targetStatus, note)
                verificationReviewTarget = null
            }
        )
    }

    complaintReviewTarget?.let { (cmp, targetStatus) ->
        ComplaintReviewDialog(
            lang = lang,
            complaint = cmp,
            targetStatus = targetStatus,
            onDismiss = { complaintReviewTarget = null },
            onConfirm = { response ->
                onReviewComplaint(cmp, targetStatus, response)
                complaintReviewTarget = null
            }
        )
    }

    if (showNewVillageDialog || villageDialogTarget != null) {
        val editing = villageDialogTarget
        VillageEditDialog(
            lang = lang,
            editing = editing,
            onDismiss = {
                showNewVillageDialog = false
                villageDialogTarget = null
            },
            onSave = { ward, nameBn, nameEn, desc, active ->
                onSaveVillage(editing?.id, ward, nameBn, nameEn, desc, active)
                showNewVillageDialog = false
                villageDialogTarget = null
            }
        )
    }

    if (showAppointAdminDialog || adminDialogTarget != null) {
        AppointAdminDialog(
            lang = lang,
            editing = adminDialogTarget,
            allUsers = allUsers,
            onDismiss = {
                showAppointAdminDialog = false
                adminDialogTarget = null
            },
            onSave = { uid, email, displayName, role, permissions, active ->
                onAppointAdmin(uid, email, displayName, role, permissions, active)
                showAppointAdminDialog = false
                adminDialogTarget = null
            }
        )
    }

    if (showBroadcastDialog) {
        BroadcastNotificationDialog(
            lang = lang,
            onDismiss = { showBroadcastDialog = false },
            onSend = { title, msg, type ->
                onSendBroadcast(title, msg, type)
                showBroadcastDialog = false
            }
        )
    }
}
