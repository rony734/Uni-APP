package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.BLOOD_GROUPS
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
import com.example.data.model.CommunityNotice
import com.example.data.model.CommunityPost
import com.example.data.model.Complaint
import com.example.data.model.ComplaintTargetType
import com.example.data.model.EducationNotice
import com.example.data.model.EmergencyContact
import com.example.data.model.JobPost
import com.example.data.model.LocalDirectoryEntry
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceListing
import com.example.data.model.MarriageProfile
import com.example.data.model.MarriageRequest
import com.example.data.model.PostCategory
import com.example.data.model.ResidentVerification
import com.example.data.model.UserProfile
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.WardSelectorDropdown
import com.example.ui.components.formatTimestamp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServiceReportsScreen(
    lang: AppLang,
    currentUserId: String,
    adminSession: AdminSession,
    bloodRequests: List<BloodRequest>,
    bloodDonors: List<BloodDonor>,
    marketplaceListings: List<MarketplaceListing>,
    complaints: List<Complaint>,
    isComplaintFullScope: Boolean,
    communityPosts: List<CommunityPost>,
    marriageProfiles: List<MarriageProfile>,
    marriageRequests: List<MarriageRequest>,
    jobs: List<JobPost>,
    educationNotices: List<EducationNotice>,
    emergencyContacts: List<EmergencyContact>,
    directoryEntries: List<LocalDirectoryEntry>,
    communityNotices: List<CommunityNotice>,
    verifications: List<ResidentVerification>,
    allUsers: List<UserProfile>,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit,
    onMarkBloodFulfilled: (String) -> Unit
) {
    var wardFilter by remember { mutableIntStateOf(0) }
    var sectionFilter by remember { mutableStateOf(ReportSectionFilter.ALL) }
    var bloodStatusFilter by remember { mutableStateOf(BloodStatusFilter.ALL) }
    var showAllBloodItems by remember { mutableStateOf(false) }

    val canManageEmergency = adminSession.hasPermission("MANAGE_EMERGENCY", AdminRole.EMERGENCY_MANAGER)
    val canManageVerifications = adminSession.hasPermission("MANAGE_VERIFICATIONS", AdminRole.VERIFICATION_MANAGER)

    val filteredBloodRequests = remember(bloodRequests, wardFilter) {
        if (wardFilter == 0) bloodRequests else bloodRequests.filter { it.wardNumber == wardFilter }
    }
    val filteredDonors = remember(bloodDonors, wardFilter) {
        if (wardFilter == 0) bloodDonors else bloodDonors.filter { it.wardNumber == wardFilter }
    }
    val filteredMarketplace = remember(marketplaceListings, wardFilter) {
        if (wardFilter == 0) marketplaceListings else marketplaceListings.filter { it.wardNumber == wardFilter }
    }
    val filteredComplaints = remember(complaints, wardFilter) {
        if (wardFilter == 0) complaints else complaints.filter { it.wardNumber == wardFilter }
    }
    val filteredPosts = remember(communityPosts, wardFilter) {
        if (wardFilter == 0) communityPosts else communityPosts.filter { it.wardNumber == wardFilter || it.wardNumber == 0 }
    }
    val filteredMarriage = remember(marriageProfiles, wardFilter) {
        if (wardFilter == 0) marriageProfiles else marriageProfiles.filter { it.wardNumber == wardFilter }
    }
    val filteredEducation = remember(educationNotices, wardFilter) {
        if (wardFilter == 0) educationNotices else educationNotices.filter { it.wardNumber == wardFilter || it.wardNumber == 0 }
    }
    val filteredEmergency = remember(emergencyContacts, wardFilter) {
        if (wardFilter == 0) emergencyContacts else emergencyContacts.filter { it.wardNumber == wardFilter || it.wardNumber == 0 }
    }
    val filteredDirectory = remember(directoryEntries, wardFilter) {
        if (wardFilter == 0) directoryEntries else directoryEntries.filter { it.wardNumber == wardFilter || it.wardNumber == 0 }
    }
    val filteredNotices = remember(communityNotices, wardFilter) {
        if (wardFilter == 0) communityNotices else communityNotices.filter { it.wardNumber == wardFilter || it.wardNumber == 0 }
    }
    val filteredVerifications = remember(verifications, wardFilter) {
        if (wardFilter == 0) verifications else verifications.filter { it.wardNumber == wardFilter }
    }
    val filteredUsers = remember(allUsers, wardFilter) {
        if (wardFilter == 0) allUsers else allUsers.filter { it.wardNumber == wardFilter }
    }

    // Key aggregated counters
    val bloodActive = filteredBloodRequests.count { it.status == "ACTIVE" }
    val bloodDone = filteredBloodRequests.count { it.status == "FULFILLED" }
    val bloodCancelled = filteredBloodRequests.count { it.status == "CANCELLED" }
    val bloodTotalUnits = filteredBloodRequests.sumOf { it.unitsNeeded }

    val marketApproved = filteredMarketplace.count { it.status == "APPROVED" }
    val marketSold = filteredMarketplace.count { it.status == "SOLD" }
    val marketPending = filteredMarketplace.count { it.status == "PENDING" }
    val marketRejected = filteredMarketplace.count { it.status == "REJECTED" || it.status == "HIDDEN" }

    val compSubmitted = filteredComplaints.count { it.status == "SUBMITTED" }
    val compUnderReview = filteredComplaints.count { it.status == "UNDER_REVIEW" }
    val compResolved = filteredComplaints.count { it.status == "RESOLVED" }
    val compDismissed = filteredComplaints.count { it.status == "DISMISSED" }

    val postPublished = filteredPosts.count { it.status == "PUBLISHED" }
    val postPending = filteredPosts.count { it.status == "PENDING" }
    val postHiddenOrRejected = filteredPosts.count { it.status == "REJECTED" || it.status == "HIDDEN" }
    val postDraft = filteredPosts.count { it.status == "DRAFT" }

    val marriageApproved = filteredMarriage.count { it.status == "APPROVED" }
    val marriagePending = filteredMarriage.count { it.status == "PENDING" }
    val marriageOther = filteredMarriage.count { it.status == "REJECTED" || it.status == "ARCHIVED" }

    val totalTracked = filteredBloodRequests.size +
        filteredDonors.size +
        filteredMarketplace.size +
        filteredComplaints.size +
        filteredPosts.size +
        filteredMarriage.size +
        jobs.size +
        filteredEducation.size +
        filteredEmergency.size +
        filteredDirectory.size +
        filteredNotices.size

    val totalDoneActions = bloodDone + marketSold + compResolved
    val totalActiveItems = bloodActive + marketApproved + postPublished + marriageApproved + jobs.size + filteredEducation.size
    val totalPendingItems = marketPending + postPending + marriagePending + compSubmitted + compUnderReview

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(AppStrings.svcReports.get(lang)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("reports_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    WardSelectorDropdown(
                        selectedWard = wardFilter,
                        includeAllOption = true,
                        lang = lang,
                        onSelect = { wardFilter = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(ReportSectionFilter.entries) { filter ->
                            FilterChip(
                                selected = sectionFilter == filter,
                                onClick = { sectionFilter = filter },
                                label = { Text(if (lang == AppLang.BN) filter.bn else filter.en) },
                                modifier = Modifier.testTag("report_section_chip_${filter.name.lowercase()}")
                            )
                        }
                    }
                }
            }

            item {
                ReportHeroSummaryCard(
                    lang = lang,
                    isAdminScope = adminSession.isAnyAdmin,
                    wardNumber = wardFilter,
                    totalTrackedRecords = totalTracked,
                    completedActions = totalDoneActions,
                    activeItems = totalActiveItems,
                    pendingItems = totalPendingItems
                )
            }

            if (sectionFilter == ReportSectionFilter.ALL || sectionFilter == ReportSectionFilter.BLOOD) {
                item {
                    val displayedBlood = remember(filteredBloodRequests, bloodStatusFilter, showAllBloodItems) {
                        val list = when (bloodStatusFilter) {
                            BloodStatusFilter.ALL -> filteredBloodRequests
                            BloodStatusFilter.ACTIVE -> filteredBloodRequests.filter { it.status == "ACTIVE" }
                            BloodStatusFilter.DONE -> filteredBloodRequests.filter { it.status == "FULFILLED" }
                            BloodStatusFilter.CANCELLED -> filteredBloodRequests.filter { it.status == "CANCELLED" }
                        }
                        if (showAllBloodItems) list else list.take(6)
                    }
                    val totalFilteredStatusCount = when (bloodStatusFilter) {
                        BloodStatusFilter.ALL -> filteredBloodRequests.size
                        BloodStatusFilter.ACTIVE -> bloodActive
                        BloodStatusFilter.DONE -> bloodDone
                        BloodStatusFilter.CANCELLED -> bloodCancelled
                    }
                    val donorsAvailable = filteredDonors.count { it.available }
                    val donorsBusy = filteredDonors.count { !it.available }
                    val groupBreakdown = remember(filteredDonors) {
                        BLOOD_GROUPS.mapNotNull { bg ->
                            val cnt = filteredDonors.count { it.bloodGroup == bg }
                            if (cnt > 0) bg to cnt else null
                        }
                    }

                    ReportServiceCard(
                        title = if (lang == AppLang.BN) "রক্তের অনুরোধ ও দাতা প্রতিবেদন" else "Blood Requests & Donors",
                        subtitle = if (lang == AppLang.BN) "অবস্থা অনুযায়ী অনুরোধ, সম্পন্ন (Done) ও দাতা পরিসংখ্যান" else "Status-wise blood requests, completed donations & donor availability",
                        icon = Icons.Filled.Bloodtype,
                        tone = StatTone.ERROR,
                        actionLabel = if (lang == AppLang.BN) "খুলুন" else "Open",
                        onAction = { onNavigate("services/blood") }
                    ) {
                        val bloodTiles = buildList {
                            add(Triple(if (lang == AppLang.BN) "চলমান" else "Active", bloodActive, StatTone.ERROR))
                            add(Triple(if (lang == AppLang.BN) "সম্পন্ন" else "Done", bloodDone, StatTone.PRIMARY))
                            if (bloodCancelled > 0 || canManageEmergency) {
                                add(Triple(if (lang == AppLang.BN) "বাতিল" else "Cancelled", bloodCancelled, StatTone.NEUTRAL))
                            }
                            add(Triple(if (lang == AppLang.BN) "মোট ব্যাগ" else "Units", bloodTotalUnits, StatTone.TERTIARY))
                        }
                        StatusMetricRow(items = bloodTiles)

                        CompletionBarRow(
                            label = if (lang == AppLang.BN) "রক্তের অনুরোধ সম্পন্ন (Done) হার" else "Blood Request Completion Rate",
                            doneCount = bloodDone,
                            totalCount = (bloodActive + bloodDone),
                            tone = StatTone.PRIMARY
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Text(
                            text = if (lang == AppLang.BN) {
                                "নিবন্ধিত রক্তদাতা: ${filteredDonors.size} জন (উপলব্ধ: $donorsAvailable, ব্যস্ত: $donorsBusy)"
                            } else {
                                "Listed Blood Donors: ${filteredDonors.size} (Available: $donorsAvailable, Busy: $donorsBusy)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        BreakdownBadgeWrap(entries = groupBreakdown)

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))

                        Text(
                            text = if (lang == AppLang.BN) "অবস্থা অনুযায়ী রক্তের অনুরোধ তালিকা" else "Status-Wise Blood Requests",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(BloodStatusFilter.entries) { st ->
                                FilterChip(
                                    selected = bloodStatusFilter == st,
                                    onClick = {
                                        bloodStatusFilter = st
                                        showAllBloodItems = false
                                    },
                                    label = {
                                        val cnt = when (st) {
                                            BloodStatusFilter.ALL -> filteredBloodRequests.size
                                            BloodStatusFilter.ACTIVE -> bloodActive
                                            BloodStatusFilter.DONE -> bloodDone
                                            BloodStatusFilter.CANCELLED -> bloodCancelled
                                        }
                                        Text("${if (lang == AppLang.BN) st.bn else st.en} ($cnt)")
                                    },
                                    modifier = Modifier.testTag("blood_status_filter_${st.name.lowercase()}")
                                )
                            }
                        }

                        if (displayedBlood.isEmpty()) {
                            EmptyCommunityState(
                                title = if (lang == AppLang.BN) "এই অবস্থায় কোনো রক্তের অনুরোধ নেই" else "No blood requests in this status",
                                subtitle = if (lang == AppLang.BN) "অন্য অবস্থা বা ওয়ার্ড নির্বাচন করে দেখুন।" else "Try switching the status filter or ward above.",
                                showIllustration = false
                            )
                        } else {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                displayedBlood.forEach { req ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))
                                    ) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(8.dp),
                                                        color = MaterialTheme.colorScheme.errorContainer
                                                    ) {
                                                        Text(
                                                            text = req.bloodGroup,
                                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = MaterialTheme.colorScheme.error
                                                        )
                                                    }
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = "${req.patientName} • ${req.unitsNeeded} ${if (lang == AppLang.BN) "ব্যাগ" else "unit(s)"}",
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        fontWeight = FontWeight.SemiBold,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(Modifier.width(6.dp))
                                                BloodRequestStatusBadge(status = req.status, lang = lang)
                                            }
                                            Text(
                                                text = "${req.hospitalOrLocation} • ${AppStrings.wardLabel(req.wardNumber, lang)}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Text(
                                                    text = formatTimestamp(req.createdAt).ifBlank { req.urgency },
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                if (req.status == "ACTIVE" && (req.requesterId == currentUserId || canManageEmergency)) {
                                                    TextButton(onClick = { onMarkBloodFulfilled(req.id) }) {
                                                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (lang == AppLang.BN) "সম্পন্ন করুন" else "Mark Done")
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                                if (totalFilteredStatusCount > displayedBlood.size) {
                                    OutlinedButton(
                                        onClick = { showAllBloodItems = true },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            if (lang == AppLang.BN) "সব $totalFilteredStatusCount টি অনুরোধ দেখুন" else "Show all $totalFilteredStatusCount requests"
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (sectionFilter == ReportSectionFilter.ALL || sectionFilter == ReportSectionFilter.MARKETPLACE) {
                item {
                    val topCats = remember(filteredMarketplace) {
                        MarketplaceCategory.entries.mapNotNull { cat ->
                            val cnt = filteredMarketplace.count { it.category == cat.name }
                            if (cnt > 0) cat.label(lang) to cnt else null
                        }.sortedByDescending { it.second }.take(6)
                    }
                    ReportServiceCard(
                        title = AppStrings.svcMarketplace.get(lang),
                        subtitle = if (lang == AppLang.BN) "অনুমোদিত, বিক্রিত (Done) ও অপেক্ষমান বিজ্ঞাপন" else "Approved, sold & pending marketplace listings",
                        icon = Icons.Filled.Storefront,
                        tone = StatTone.TERTIARY,
                        actionLabel = if (lang == AppLang.BN) "খুলুন" else "Open",
                        onAction = { onNavigate("services/marketplace") }
                    ) {
                        StatusMetricRow(
                            items = listOf(
                                Triple(if (lang == AppLang.BN) "সক্রিয়" else "Active", marketApproved, StatTone.PRIMARY),
                                Triple(if (lang == AppLang.BN) "বিক্রিত" else "Sold", marketSold, StatTone.TERTIARY),
                                Triple(if (lang == AppLang.BN) "অপেক্ষমান" else "Pending", marketPending, StatTone.SECONDARY),
                                Triple(if (lang == AppLang.BN) "বাতিল" else "Rejected", marketRejected, StatTone.ERROR)
                            )
                        )
                        CompletionBarRow(
                            label = if (lang == AppLang.BN) "পণ্য বিক্রি (Done) হার" else "Listings Sold Rate",
                            doneCount = marketSold,
                            totalCount = (marketApproved + marketSold),
                            tone = StatTone.TERTIARY
                        )
                        BreakdownBadgeWrap(entries = topCats)
                    }
                }
            }

            if (sectionFilter == ReportSectionFilter.ALL || sectionFilter == ReportSectionFilter.COMPLAINTS) {
                item {
                    val corruptionCount = filteredComplaints.count { it.corruptionRelated }
                    val targetBreakdown = remember(filteredComplaints, lang) {
                        ComplaintTargetType.entries.mapNotNull { t ->
                            val cnt = filteredComplaints.count { it.targetType == t.name }
                            if (cnt > 0) t.label(lang) to cnt else null
                        }
                    }
                    ReportServiceCard(
                        title = AppStrings.svcComplaint.get(lang),
                        subtitle = if (isComplaintFullScope) {
                            if (lang == AppLang.BN) "ইউনিয়নের সকল অভিযোগ ও দুর্নীতি প্রতিবেদন" else "All union complaints & corruption reports"
                        } else {
                            if (lang == AppLang.BN) "আপনার জমাকৃত গোপন অভিযোগসমূহ" else "Your confidentially submitted complaints"
                        },
                        icon = Icons.Filled.ReportProblem,
                        tone = StatTone.ERROR,
                        actionLabel = if (lang == AppLang.BN) "খুলুন" else "Open",
                        onAction = { onNavigate("services/complaint") }
                    ) {
                        StatusMetricRow(
                            items = listOf(
                                Triple(if (lang == AppLang.BN) "জমা" else "Submitted", compSubmitted, StatTone.SECONDARY),
                                Triple(if (lang == AppLang.BN) "পর্যালোচনা" else "Reviewing", compUnderReview, StatTone.TERTIARY),
                                Triple(if (lang == AppLang.BN) "সমাধান" else "Resolved", compResolved, StatTone.PRIMARY),
                                Triple(if (lang == AppLang.BN) "খারিজ" else "Dismissed", compDismissed, StatTone.NEUTRAL)
                            )
                        )
                        CompletionBarRow(
                            label = if (lang == AppLang.BN) "অভিযোগ নিষ্পত্তি (Resolved) হার" else "Complaint Resolution Rate",
                            doneCount = compResolved,
                            totalCount = filteredComplaints.size,
                            tone = StatTone.PRIMARY
                        )
                        val extraPills = buildList {
                            if (corruptionCount > 0) {
                                add((if (lang == AppLang.BN) "দুর্নীতি সংশ্লিষ্ট" else "Corruption Related") to corruptionCount)
                            }
                            addAll(targetBreakdown)
                        }
                        BreakdownBadgeWrap(entries = extraPills)
                    }
                }
            }

            if (sectionFilter == ReportSectionFilter.ALL || sectionFilter == ReportSectionFilter.COMMUNITY) {
                item {
                    val totalLikes = filteredPosts.sumOf { it.likesCount }
                    val totalComments = filteredPosts.sumOf { it.commentsCount }
                    val postCategories = remember(filteredPosts, lang) {
                        PostCategory.entries.mapNotNull { cat ->
                            val cnt = filteredPosts.count { it.category == cat.name }
                            if (cnt > 0) cat.label(lang) to cnt else null
                        }.sortedByDescending { it.second }.take(6)
                    }
                    ReportServiceCard(
                        title = if (lang == AppLang.BN) "কমিউনিটি পোস্ট প্রতিবেদন" else "Community Posts",
                        subtitle = if (lang == AppLang.BN) "প্রকাশিত, অপেক্ষমান ও বাতিল পোস্টের পরিসংখ্যান" else "Published, pending & moderated posts breakdown",
                        icon = Icons.Filled.Forum,
                        tone = StatTone.PRIMARY,
                        actionLabel = if (lang == AppLang.BN) "খুলুন" else "Open",
                        onAction = { onNavigate("community") }
                    ) {
                        StatusMetricRow(
                            items = listOf(
                                Triple(if (lang == AppLang.BN) "প্রকাশিত" else "Published", postPublished, StatTone.PRIMARY),
                                Triple(if (lang == AppLang.BN) "অপেক্ষমান" else "Pending", postPending, StatTone.TERTIARY),
                                Triple(if (lang == AppLang.BN) "বাতিল/গোপন" else "Rejected", postHiddenOrRejected, StatTone.ERROR),
                                Triple(if (lang == AppLang.BN) "খসড়া" else "Draft", postDraft, StatTone.NEUTRAL)
                            )
                        )
                        Text(
                            text = if (lang == AppLang.BN) {
                                "মোট প্রতিক্রিয়া: $totalLikes লাইক • $totalComments মন্তব্য"
                            } else {
                                "Engagement: $totalLikes likes • $totalComments comments"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        BreakdownBadgeWrap(entries = postCategories)
                    }
                }
            }

            if (sectionFilter == ReportSectionFilter.ALL || sectionFilter == ReportSectionFilter.MATRIMONIAL) {
                item {
                    val brides = filteredMarriage.count { it.status == "APPROVED" && it.profileType == "BRIDE" }
                    val grooms = filteredMarriage.count { it.status == "APPROVED" && it.profileType == "GROOM" }
                    val reqAccepted = marriageRequests.count { it.status == "ACCEPTED" }
                    val reqPending = marriageRequests.count { it.status == "PENDING" }
                    val reqRejected = marriageRequests.count { it.status == "REJECTED" }

                    ReportServiceCard(
                        title = AppStrings.svcMatrimonial.get(lang),
                        subtitle = if (lang == AppLang.BN) "পাত্র-পাত্রী প্রোফাইল ও যোগাযোগ অনুরোধের অবস্থা" else "Matrimonial profiles & contact request status",
                        icon = Icons.Filled.Favorite,
                        tone = StatTone.PRIMARY,
                        actionLabel = if (lang == AppLang.BN) "খুলুন" else "Open",
                        onAction = { onNavigate("services/matrimonial") }
                    ) {
                        StatusMetricRow(
                            items = listOf(
                                Triple(if (lang == AppLang.BN) "অনুমোদিত" else "Approved", marriageApproved, StatTone.PRIMARY),
                                Triple(if (lang == AppLang.BN) "অপেক্ষমান" else "Pending", marriagePending, StatTone.TERTIARY),
                                Triple(if (lang == AppLang.BN) "অন্যান্য" else "Other", marriageOther, StatTone.NEUTRAL)
                            )
                        )
                        BreakdownBadgeWrap(
                            entries = listOf(
                                (if (lang == AppLang.BN) "পাত্রী (অনুমোদিত)" else "Bride (Approved)") to brides,
                                (if (lang == AppLang.BN) "পাত্র (অনুমোদিত)" else "Groom (Approved)") to grooms,
                                (if (lang == AppLang.BN) "গৃহীত অনুরোধ" else "Requests Accepted") to reqAccepted,
                                (if (lang == AppLang.BN) "অপেক্ষমান অনুরোধ" else "Requests Pending") to reqPending,
                                (if (lang == AppLang.BN) "বাতিল অনুরোধ" else "Requests Rejected") to reqRejected
                            )
                        )
                    }
                }
            }

            if (sectionFilter == ReportSectionFilter.ALL || sectionFilter == ReportSectionFilter.JOBS_EDU) {
                item {
                    val jobTypes = remember(jobs) {
                        jobs.groupBy { it.jobType }.map { it.key to it.value.size }.sortedByDescending { it.second }
                    }
                    val eduCategories = remember(filteredEducation) {
                        filteredEducation.groupBy { it.category }.map { it.key to it.value.size }.sortedByDescending { it.second }
                    }

                    ReportServiceCard(
                        title = AppStrings.svcJobsEdu.get(lang),
                        subtitle = if (lang == AppLang.BN) "সক্রিয় চাকরি বিজ্ঞপ্তি ও শিক্ষা/টিউশন তথ্য" else "Active job circulars & education notices",
                        icon = Icons.Filled.Work,
                        tone = StatTone.SECONDARY,
                        actionLabel = if (lang == AppLang.BN) "চাকরি" else "Jobs",
                        onAction = { onNavigate("services/jobs/jobs") }
                    ) {
                        StatusMetricRow(
                            items = listOf(
                                Triple(if (lang == AppLang.BN) "সক্রিয় চাকরি" else "Active Jobs", jobs.size, StatTone.SECONDARY),
                                Triple(if (lang == AppLang.BN) "শিক্ষা ও টিউশন" else "Edu Notices", filteredEducation.size, StatTone.PRIMARY)
                            )
                        )
                        BreakdownBadgeWrap(entries = jobTypes + eduCategories)
                        TextButton(onClick = { onNavigate("services/jobs/education") }) {
                            Icon(Icons.Filled.MenuBook, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.svcEducation.get(lang))
                        }
                    }
                }
            }

            if (sectionFilter == ReportSectionFilter.ALL || sectionFilter == ReportSectionFilter.DIRECTORY) {
                item {
                    val institutions = filteredDirectory.count { it.domain == "INSTITUTION" }
                    val businesses = filteredDirectory.count { it.domain == "BUSINESS" }
                    val agriculture = filteredDirectory.count { it.domain == "AGRICULTURE" }
                    val pinnedNotices = filteredNotices.count { it.pinned }

                    ReportServiceCard(
                        title = if (lang == AppLang.BN) "জরুরি সেবা, ডিরেক্টরি ও নোটিশ" else "Emergency, Directory & Notices",
                        subtitle = if (lang == AppLang.BN) "প্রতিষ্ঠান, ব্যবসা, কৃষি, জরুরি নম্বর ও ঘোষণা" else "Emergency numbers, institutions, businesses, farm & notices",
                        icon = Icons.Filled.Campaign,
                        tone = StatTone.SECONDARY,
                        actionLabel = if (lang == AppLang.BN) "নোটিশ" else "Notices",
                        onAction = { onNavigate("services/directory/notices") }
                    ) {
                        StatusMetricRow(
                            items = listOf(
                                Triple(if (lang == AppLang.BN) "জরুরি" else "Emergency", filteredEmergency.size, StatTone.ERROR),
                                Triple(if (lang == AppLang.BN) "প্রতিষ্ঠান" else "Institutions", institutions, StatTone.PRIMARY),
                                Triple(if (lang == AppLang.BN) "ব্যবসা" else "Business", businesses, StatTone.TERTIARY),
                                Triple(if (lang == AppLang.BN) "কৃষি" else "Agri", agriculture, StatTone.SECONDARY)
                            )
                        )
                        BreakdownBadgeWrap(
                            entries = listOf(
                                (if (lang == AppLang.BN) "সক্রিয় নোটিশ" else "Active Notices") to filteredNotices.size,
                                (if (lang == AppLang.BN) "পিন করা নোটিশ" else "Pinned Notices") to pinnedNotices
                            )
                        )
                    }
                }
            }

            if (sectionFilter == ReportSectionFilter.ALL && (canManageVerifications || (adminSession.isAnyAdmin && filteredUsers.isNotEmpty()))) {
                item {
                    val verApproved = filteredVerifications.count { it.status == "APPROVED" }
                    val verPending = filteredVerifications.count { it.status == "PENDING" }
                    val verOther = filteredVerifications.count { it.status == "REJECTED" || it.status == "RESUBMISSION_REQUIRED" }
                    val verifiedMembers = filteredUsers.count { it.verifiedResident }
                    val restrictedMembers = filteredUsers.count { it.accountStatus != "ACTIVE" }

                    ReportServiceCard(
                        title = if (lang == AppLang.BN) "বাসিন্দা যাচাই ও সদস্য পরিসংখ্যান" else "Resident Verifications & Members",
                        subtitle = if (lang == AppLang.BN) "অ্যাডমিন প্যানেল ভিত্তিক যাচাই ও সদস্য অবস্থা" else "Admin verification & member account breakdown",
                        icon = Icons.Filled.VerifiedUser,
                        tone = StatTone.PRIMARY,
                        actionLabel = if (lang == AppLang.BN) "অ্যাডমিন" else "Admin",
                        onAction = { onNavigate("admin") }
                    ) {
                        if (canManageVerifications) {
                            StatusMetricRow(
                                items = listOf(
                                    Triple(if (lang == AppLang.BN) "অনুমোদিত" else "Verified", verApproved, StatTone.PRIMARY),
                                    Triple(if (lang == AppLang.BN) "অপেক্ষমান" else "Pending", verPending, StatTone.TERTIARY),
                                    Triple(if (lang == AppLang.BN) "বাতিল/পুনঃজমা" else "Rejected", verOther, StatTone.ERROR)
                                )
                            )
                        }
                        if (filteredUsers.isNotEmpty()) {
                            BreakdownBadgeWrap(
                                entries = listOf(
                                    (if (lang == AppLang.BN) "মোট সদস্য" else "Total Members") to filteredUsers.size,
                                    (if (lang == AppLang.BN) "যাচাইকৃত সদস্য" else "Verified Members") to verifiedMembers,
                                    (if (lang == AppLang.BN) "স্থগিত/নিষিদ্ধ" else "Restricted") to restrictedMembers
                                )
                            )
                        }
                    }
                }
            }

            item {
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
