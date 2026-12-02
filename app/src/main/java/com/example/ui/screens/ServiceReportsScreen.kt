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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BLOOD_GROUPS
import com.example.data.model.Complaint
import com.example.data.model.ComplaintTargetType
import com.example.data.model.ContentReport
import com.example.data.model.MarketplaceCategory
import com.example.data.model.PostCategory
import com.example.data.model.ResidentVerification
import com.example.data.model.UserProfile
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.WardSelectorDropdown
import com.example.ui.components.formatTimestamp
import com.example.ui.screens.admin.AdminTab
import com.example.ui.viewmodel.SuperAdminReportData
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.util.Locale

private val TUTOR_CATEGORIES = setOf("LOOKING_FOR_TUTOR", "LOOKING_FOR_TUITION", "TUITION")

private fun matchesTimeWindow(ts: Timestamp?, cutoffMs: Long?): Boolean {
    if (cutoffMs == null) return true
    val time = ts?.toDate()?.time ?: return false
    return time >= cutoffMs
}

private fun formatBdt(amount: Long): String =
    "৳" + NumberFormat.getIntegerInstance(Locale("en", "IN")).format(amount)

@Composable
internal fun AdminServiceReportsTab(
    lang: AppLang,
    reportData: SuperAdminReportData,
    complaints: List<Complaint>,
    reports: List<ContentReport>,
    verifications: List<ResidentVerification>,
    allUsers: List<UserProfile>,
    onSelectTab: (AdminTab) -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onMarkBloodFulfilled: (String) -> Unit
) {
    var timeFilter by remember { mutableStateOf(ReportTimeFilter.ALL_TIME) }
    var wardFilter by remember { mutableIntStateOf(0) }
    var sectionFilter by remember { mutableStateOf(ReportSectionFilter.ALL) }
    var bloodStatusFilter by remember { mutableStateOf(BloodStatusFilter.ALL) }
    var showAllBloodItems by remember { mutableStateOf(false) }

    val cutoffMs = remember(timeFilter) {
        timeFilter.days?.let { days ->
            System.currentTimeMillis() - (days * 86_400_000L)
        }
    }

    val filteredBloodRequests = remember(reportData.bloodRequests, wardFilter, cutoffMs) {
        reportData.bloodRequests.filter {
            (wardFilter == 0 || it.wardNumber == wardFilter) &&
                matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs)
        }
    }
    val filteredDonors = remember(reportData.bloodDonors, wardFilter, cutoffMs) {
        reportData.bloodDonors.filter {
            (wardFilter == 0 || it.wardNumber == wardFilter) &&
                matchesTimeWindow(it.updatedAt, cutoffMs)
        }
    }
    val filteredMarketplace = remember(reportData.marketplaceListings, wardFilter, cutoffMs) {
        reportData.marketplaceListings.filter {
            (wardFilter == 0 || it.wardNumber == wardFilter) &&
                matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs)
        }
    }
    val filteredComplaints = remember(complaints, wardFilter, cutoffMs) {
        complaints.filter {
            (wardFilter == 0 || it.wardNumber == wardFilter) &&
                matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs)
        }
    }
    val filteredContentReports = remember(reports, cutoffMs) {
        reports.filter { matchesTimeWindow(it.createdAt, cutoffMs) }
    }
    val filteredPosts = remember(reportData.communityPosts, wardFilter, cutoffMs) {
        reportData.communityPosts.filter {
            (wardFilter == 0 || it.wardNumber == wardFilter || it.wardNumber == 0) &&
                matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs)
        }
    }
    val filteredMarriage = remember(reportData.marriageProfiles, wardFilter, cutoffMs) {
        reportData.marriageProfiles.filter {
            (wardFilter == 0 || it.wardNumber == wardFilter) &&
                matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs)
        }
    }
    val filteredMarriageReqs = remember(reportData.marriageRequests, cutoffMs) {
        reportData.marriageRequests.filter { matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs) }
    }
    val filteredJobs = remember(reportData.jobs, cutoffMs) {
        reportData.jobs.filter { matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs) }
    }
    val filteredEducation = remember(reportData.educationNotices, wardFilter, cutoffMs) {
        reportData.educationNotices.filter {
            (wardFilter == 0 || it.wardNumber == wardFilter || it.wardNumber == 0) &&
                matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs)
        }
    }
    val filteredEmergency = remember(reportData.emergencyContacts, wardFilter) {
        if (wardFilter == 0) reportData.emergencyContacts
        else reportData.emergencyContacts.filter { it.wardNumber == wardFilter || it.wardNumber == 0 }
    }
    val filteredDirectory = remember(reportData.directoryEntries, wardFilter) {
        if (wardFilter == 0) reportData.directoryEntries
        else reportData.directoryEntries.filter { it.wardNumber == wardFilter || it.wardNumber == 0 }
    }
    val filteredNotices = remember(reportData.communityNotices, wardFilter, cutoffMs) {
        reportData.communityNotices.filter {
            (wardFilter == 0 || it.wardNumber == wardFilter || it.wardNumber == 0) &&
                matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs)
        }
    }
    val filteredVerifications = remember(verifications, wardFilter, cutoffMs) {
        verifications.filter {
            (wardFilter == 0 || it.wardNumber == wardFilter) &&
                matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs)
        }
    }
    val filteredUsers = remember(allUsers, wardFilter) {
        if (wardFilter == 0) allUsers else allUsers.filter { it.wardNumber == wardFilter }
    }

    // Core counts
    val bloodActive = filteredBloodRequests.count { it.status == "ACTIVE" }
    val bloodDone = filteredBloodRequests.count { it.status == "FULFILLED" }
    val bloodCancelled = filteredBloodRequests.count { it.status == "CANCELLED" }
    val bloodTotalUnits = filteredBloodRequests.sumOf { it.unitsNeeded }

    val marketApproved = filteredMarketplace.count { it.status == "APPROVED" }
    val marketSold = filteredMarketplace.count { it.status == "SOLD" }
    val marketPending = filteredMarketplace.count { it.status == "PENDING" }
    val marketRejected = filteredMarketplace.count { it.status == "REJECTED" || it.status == "HIDDEN" }
    val marketActiveValue = filteredMarketplace.filter { it.status == "APPROVED" }.sumOf { it.priceBdt }
    val marketSoldValue = filteredMarketplace.filter { it.status == "SOLD" }.sumOf { it.priceBdt }

    val compSubmitted = filteredComplaints.count { it.status == "SUBMITTED" }
    val compUnderReview = filteredComplaints.count { it.status == "UNDER_REVIEW" }
    val compResolved = filteredComplaints.count { it.status == "RESOLVED" }
    val compDismissed = filteredComplaints.count { it.status == "DISMISSED" }

    val postPublished = filteredPosts.count { it.status == "PUBLISHED" }
    val postPending = filteredPosts.count { it.status == "PENDING" }
    val postRejected = filteredPosts.count { it.status == "REJECTED" || it.status == "HIDDEN" }
    val postDraft = filteredPosts.count { it.status == "DRAFT" }

    val marriageApproved = filteredMarriage.count { it.status == "APPROVED" }
    val marriagePending = filteredMarriage.count { it.status == "PENDING" }
    val marriageOther = filteredMarriage.count { it.status == "REJECTED" || it.status == "ARCHIVED" }

    // Education & Tuition stats
    val tutorNeededList = filteredEducation.filter { it.category == "LOOKING_FOR_TUTOR" }
    val tuitionNeededList = filteredEducation.filter { it.category == "LOOKING_FOR_TUITION" }
    val legacyTuitionList = filteredEducation.filter { it.category == "TUITION" }
    val allTutorTuition = tutorNeededList + tuitionNeededList + legacyTuitionList
    val tutorGotCount = tutorNeededList.count { it.status == "FULFILLED" }
    val tuitionGotCount = tuitionNeededList.count { it.status == "FULFILLED" } + legacyTuitionList.count { it.status == "FULFILLED" }
    val totalGotTutorOrTuition = tutorGotCount + tuitionGotCount
    val tutorTuitionOpenCount = allTutorTuition.count { it.status != "FULFILLED" }
    val officialEduNoticesCount = filteredEducation.count { it.category !in TUTOR_CATEGORIES }

    val pendingModerationAll = postPending + marriagePending + marketPending + filteredContentReports.count { it.status == "OPEN" }
    val pendingVerifCount = filteredVerifications.count { it.status == "PENDING" }
    val openComplaintsCount = compSubmitted + compUnderReview

    val totalTracked = filteredBloodRequests.size +
        filteredDonors.size +
        filteredMarketplace.size +
        filteredComplaints.size +
        filteredContentReports.size +
        filteredPosts.size +
        filteredMarriage.size +
        filteredJobs.size +
        filteredEducation.size +
        filteredEmergency.size +
        filteredDirectory.size +
        filteredNotices.size

    val totalDoneActions = bloodDone + marketSold + compResolved + totalGotTutorOrTuition
    val totalActiveItems = bloodActive + marketApproved + postPublished + marriageApproved +
        filteredJobs.count { it.active } + tutorTuitionOpenCount
    val totalPendingItems = pendingModerationAll + openComplaintsCount + pendingVerifCount
    val totalClosedOrRejected = bloodCancelled + marketRejected + compDismissed + postRejected + marriageOther

    val wardRows = remember(
        reportData.bloodRequests,
        reportData.educationNotices,
        reportData.marketplaceListings,
        complaints,
        cutoffMs
    ) {
        (1..9).map { w ->
            val wBlood = reportData.bloodRequests.filter { it.wardNumber == w && matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs) }
            val wEdu = reportData.educationNotices.filter { it.wardNumber == w && it.category in TUTOR_CATEGORIES && matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs) }
            val wMkt = reportData.marketplaceListings.filter { it.wardNumber == w && matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs) }
            val wCmp = complaints.filter { it.wardNumber == w && matchesTimeWindow(it.createdAt ?: it.updatedAt, cutoffMs) }
            WardSummaryRow(
                wardNumber = w,
                bloodActive = wBlood.count { it.status == "ACTIVE" },
                bloodDone = wBlood.count { it.status == "FULFILLED" },
                tutorPosts = wEdu.size,
                tutorMatched = wEdu.count { it.status == "FULFILLED" },
                marketActive = wMkt.count { it.status == "APPROVED" },
                marketSold = wMkt.count { it.status == "SOLD" },
                openComplaints = wCmp.count { it.status == "SUBMITTED" || it.status == "UNDER_REVIEW" }
            )
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ReportTimeFilter.entries) { tf ->
                        FilterChip(
                            selected = timeFilter == tf,
                            onClick = { timeFilter = tf },
                            label = { Text(if (lang == AppLang.BN) tf.bn else tf.en) },
                            modifier = Modifier.testTag("report_time_${tf.name.lowercase()}")
                        )
                    }
                }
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
            SuperAdminReportHeroCard(
                lang = lang,
                wardNumber = wardFilter,
                timeFilter = timeFilter,
                totalTrackedRecords = totalTracked,
                completedActions = totalDoneActions,
                activeItems = totalActiveItems,
                pendingItems = totalPendingItems,
                closedOrRejectedItems = totalClosedOrRejected
            )
        }

        item {
            AttentionAlertStrip(
                lang = lang,
                pendingVerifications = pendingVerifCount,
                openComplaints = openComplaintsCount,
                pendingModeration = pendingModerationAll,
                activeBloodRequests = bloodActive,
                onJumpVerifications = { onSelectTab(AdminTab.VERIFICATIONS) },
                onJumpComplaints = { onSelectTab(AdminTab.COMPLAINTS) },
                onJumpModeration = { onSelectTab(AdminTab.MODERATION) },
                onFocusBlood = { sectionFilter = ReportSectionFilter.BLOOD }
            )
        }

        if (sectionFilter == ReportSectionFilter.ALL && wardFilter == 0) {
            item {
                WardOverviewMatrixCard(
                    lang = lang,
                    rows = wardRows,
                    onSelectWard = { wardFilter = it }
                )
            }
        }

        if (sectionFilter == ReportSectionFilter.ALL || sectionFilter == ReportSectionFilter.JOBS_EDU) {
            item {
                val activeJobs = filteredJobs.count { it.active }
                val inactiveJobs = filteredJobs.size - activeJobs
                val jobTypes = remember(filteredJobs) {
                    filteredJobs.groupBy { it.jobType }.map { it.key to it.value.size }.sortedByDescending { it.second }
                }

                ReportServiceCard(
                    title = if (lang == AppLang.BN) "শিক্ষা, টিউশন ও চাকরি প্রতিবেদন" else "Education, Tuition & Jobs Report",
                    subtitle = if (lang == AppLang.BN) "টিউটর ও টিউশন পোস্ট, ম্যাচ (পেয়েছেন ✓) এবং চাকরির তথ্য" else "Tutor & tuition posts, Got Tutor/Tuition matches & job circulars",
                    icon = Icons.Filled.MenuBook,
                    tone = StatTone.PRIMARY,
                    actionLabel = if (lang == AppLang.BN) "টিউশন" else "Tuition",
                    onAction = { onNavigateToRoute("services/jobs/education") }
                ) {
                    StatusMetricRow(
                        items = listOf(
                            Triple(if (lang == AppLang.BN) "টিউশন/টিউটর পোস্ট" else "Tutor/Tuition", allTutorTuition.size, StatTone.PRIMARY),
                            Triple(if (lang == AppLang.BN) "টিউটর পেয়েছেন" else "Got Tutor ✓", tutorGotCount, StatTone.TERTIARY),
                            Triple(if (lang == AppLang.BN) "টিউশন পেয়েছেন" else "Got Tuition ✓", tuitionGotCount, StatTone.TERTIARY),
                            Triple(if (lang == AppLang.BN) "চলমান" else "Open", tutorTuitionOpenCount, StatTone.SECONDARY)
                        )
                    )
                    CompletionBarRow(
                        label = if (lang == AppLang.BN) "সফল টিউটর/টিউশন ম্যাচ হার (মোট পেয়েছেন: $totalGotTutorOrTuition জন)" else "Tutor & Tuition Match Rate (Total Matched: $totalGotTutorOrTuition)",
                        doneCount = totalGotTutorOrTuition,
                        totalCount = allTutorTuition.size,
                        tone = StatTone.PRIMARY
                    )
                    BreakdownBadgeWrap(
                        entries = listOf(
                            (if (lang == AppLang.BN) "টিউটর খুঁজছেন (মোট)" else "Looking for Tutor (Total)") to tutorNeededList.size,
                            (if (lang == AppLang.BN) "টিউটর চলমান" else "Looking for Tutor (Open)") to tutorNeededList.count { it.status != "FULFILLED" },
                            (if (lang == AppLang.BN) "টিউশন খুঁজছেন (মোট)" else "Looking for Tuition (Total)") to tuitionNeededList.size,
                            (if (lang == AppLang.BN) "টিউশন চলমান" else "Looking for Tuition (Open)") to tuitionNeededList.count { it.status != "FULFILLED" },
                            (if (lang == AppLang.BN) "অন্যান্য শিক্ষা নোটিশ" else "Official Edu Notices") to officialEduNoticesCount,
                            (if (lang == AppLang.BN) "সক্রিয় চাকরি" else "Active Jobs") to activeJobs,
                            (if (lang == AppLang.BN) "বন্ধ চাকরি" else "Inactive Jobs") to inactiveJobs
                        ) + jobTypes
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { onNavigateToRoute("services/jobs/jobs") }) {
                            Icon(Icons.Filled.Work, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(AppStrings.svcJobs.get(lang))
                        }
                    }
                }
            }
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
                val donorByGroup = remember(filteredDonors) {
                    BLOOD_GROUPS.associateWith { bg -> filteredDonors.count { it.bloodGroup == bg && it.listed } }
                }
                val activeDemandByGroup = remember(filteredBloodRequests) {
                    BLOOD_GROUPS.associateWith { bg ->
                        filteredBloodRequests.count { it.status == "ACTIVE" && it.bloodGroup == bg }
                    }
                }
                val criticalCount = filteredBloodRequests.count { it.status == "ACTIVE" && it.urgency == "CRITICAL" }
                val urgentCount = filteredBloodRequests.count { it.status == "ACTIVE" && it.urgency == "URGENT" }

                ReportServiceCard(
                    title = if (lang == AppLang.BN) "রক্তের অনুরোধ ও দাতা প্রতিবেদন" else "Blood Requests & Donors",
                    subtitle = if (lang == AppLang.BN) "অবস্থা, জরুরি মাত্রা, সম্পন্ন (Done) ও গ্রুপ ভিত্তিক চাহিদা" else "Status, urgency, completed donations & group supply vs demand",
                    icon = Icons.Filled.Bloodtype,
                    tone = StatTone.ERROR,
                    actionLabel = if (lang == AppLang.BN) "খুলুন" else "Open",
                    onAction = { onNavigateToRoute("services/blood") }
                ) {
                    StatusMetricRow(
                        items = listOf(
                            Triple(if (lang == AppLang.BN) "চলমান" else "Active", bloodActive, StatTone.ERROR),
                            Triple(if (lang == AppLang.BN) "সম্পন্ন" else "Done", bloodDone, StatTone.PRIMARY),
                            Triple(if (lang == AppLang.BN) "বাতিল" else "Cancelled", bloodCancelled, StatTone.NEUTRAL),
                            Triple(if (lang == AppLang.BN) "মোট ব্যাগ" else "Units", bloodTotalUnits, StatTone.TERTIARY)
                        )
                    )
                    CompletionBarRow(
                        label = if (lang == AppLang.BN) "রক্তের অনুরোধ সম্পন্ন (Done) হার" else "Blood Request Completion Rate",
                        doneCount = bloodDone,
                        totalCount = (bloodActive + bloodDone),
                        tone = StatTone.PRIMARY
                    )
                    Text(
                        text = if (lang == AppLang.BN) {
                            "দাতা: ${filteredDonors.size} (উপলব্ধ: $donorsAvailable, ব্যস্ত: $donorsBusy) • জরুরি চলমান: ক্রিটিক্যাল $criticalCount, আর্জেন্ট $urgentCount"
                        } else {
                            "Donors: ${filteredDonors.size} (Available: $donorsAvailable, Busy: $donorsBusy) • Active Critical: $criticalCount, Urgent: $urgentCount"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    BloodGroupMatrixGrid(
                        lang = lang,
                        donorCountByGroup = donorByGroup,
                        activeDemandByGroup = activeDemandByGroup
                    )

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
                            subtitle = if (lang == AppLang.BN) "অন্য অবস্থা, সময় বা ওয়ার্ড নির্বাচন করুন।" else "Try switching the status, time window, or ward filter.",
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
                                                text = "${req.urgency} • ${formatTimestamp(req.createdAt).ifBlank { req.requesterName }}",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (req.status == "ACTIVE") {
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
                val topCats = remember(filteredMarketplace, lang) {
                    MarketplaceCategory.entries.mapNotNull { cat ->
                        val cnt = filteredMarketplace.count { it.category == cat.name }
                        if (cnt > 0) cat.label(lang) to cnt else null
                    }.sortedByDescending { it.second }.take(6)
                }
                ReportServiceCard(
                    title = AppStrings.svcMarketplace.get(lang),
                    subtitle = if (lang == AppLang.BN) "অনুমোদিত, বিক্রিত (Done), অপেক্ষমান ও বাজার মূল্য" else "Approved, sold, pending listings & total market value",
                    icon = Icons.Filled.Storefront,
                    tone = StatTone.TERTIARY,
                    actionLabel = if (lang == AppLang.BN) "খুলুন" else "Open",
                    onAction = { onNavigateToRoute("services/marketplace") }
                ) {
                    StatusMetricRow(
                        items = listOf(
                            Triple(if (lang == AppLang.BN) "সক্রিয়" else "Active", marketApproved, StatTone.PRIMARY),
                            Triple(if (lang == AppLang.BN) "বিক্রিত" else "Sold", marketSold, StatTone.TERTIARY),
                            Triple(if (lang == AppLang.BN) "অপেক্ষমান" else "Pending", marketPending, StatTone.SECONDARY),
                            Triple(if (lang == AppLang.BN) "বাতিল" else "Rejected", marketRejected, StatTone.ERROR)
                        )
                    )
                    Text(
                        text = if (lang == AppLang.BN) {
                            "মোট মূল্য: সক্রিয় ${formatBdt(marketActiveValue)} • বিক্রিত ${formatBdt(marketSoldValue)}"
                        } else {
                            "Market Value: Active ${formatBdt(marketActiveValue)} • Sold ${formatBdt(marketSoldValue)}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary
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
                val reportsOpen = filteredContentReports.count { it.status == "OPEN" }
                val reportsResolved = filteredContentReports.count { it.status == "RESOLVED" }
                val reportsDismissed = filteredContentReports.count { it.status == "DISMISSED" }
                val targetBreakdown = remember(filteredComplaints, lang) {
                    ComplaintTargetType.entries.mapNotNull { t ->
                        val cnt = filteredComplaints.count { it.targetType == t.name }
                        if (cnt > 0) t.label(lang) to cnt else null
                    }
                }
                ReportServiceCard(
                    title = if (lang == AppLang.BN) "অভিযোগ ও কন্টেন্ট রিপোর্ট" else "Complaints & Content Reports",
                    subtitle = if (lang == AppLang.BN) "সকল গোপন অভিযোগ, দুর্নীতি ফ্ল্যাগ ও কন্টেন্ট মডারেশন রিপোর্ট" else "All union complaints, corruption flags & moderation reports",
                    icon = Icons.Filled.ReportProblem,
                    tone = StatTone.ERROR,
                    actionLabel = if (lang == AppLang.BN) "অভিযোগ ট্যাব" else "Complaints",
                    onAction = { onSelectTab(AdminTab.COMPLAINTS) }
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
                            add((if (lang == AppLang.BN) "দুর্নীতি সংশ্লিষ্ট" else "Corruption") to corruptionCount)
                        }
                        add((if (lang == AppLang.BN) "রিপোর্ট খোলা" else "Reports Open") to reportsOpen)
                        add((if (lang == AppLang.BN) "রিপোর্ট সমাধান" else "Reports Resolved") to reportsResolved)
                        add((if (lang == AppLang.BN) "রিপোর্ট বাতিল" else "Reports Dismissed") to reportsDismissed)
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
                    onAction = { onNavigateToRoute("community") }
                ) {
                    StatusMetricRow(
                        items = listOf(
                            Triple(if (lang == AppLang.BN) "প্রকাশিত" else "Published", postPublished, StatTone.PRIMARY),
                            Triple(if (lang == AppLang.BN) "অপেক্ষমান" else "Pending", postPending, StatTone.TERTIARY),
                            Triple(if (lang == AppLang.BN) "বাতিল/গোপন" else "Rejected", postRejected, StatTone.ERROR),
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
                val reqAccepted = filteredMarriageReqs.count { it.status == "ACCEPTED" }
                val reqPending = filteredMarriageReqs.count { it.status == "PENDING" }
                val reqRejected = filteredMarriageReqs.count { it.status == "REJECTED" }

                ReportServiceCard(
                    title = AppStrings.svcMatrimonial.get(lang),
                    subtitle = if (lang == AppLang.BN) "সকল পাত্র-পাত্রী প্রোফাইল ও যোগাযোগ অনুরোধ" else "All matrimonial profiles & contact request outcomes",
                    icon = Icons.Filled.Favorite,
                    tone = StatTone.PRIMARY,
                    actionLabel = if (lang == AppLang.BN) "খুলুন" else "Open",
                    onAction = { onNavigateToRoute("services/matrimonial") }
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

        if (sectionFilter == ReportSectionFilter.ALL || sectionFilter == ReportSectionFilter.DIRECTORY) {
            item {
                val activeEmergency = filteredEmergency.count { it.active }
                val institutions = filteredDirectory.count { it.domain == "INSTITUTION" && it.active }
                val businesses = filteredDirectory.count { it.domain == "BUSINESS" && it.active }
                val agriculture = filteredDirectory.count { it.domain == "AGRICULTURE" && it.active }
                val inactiveDir = filteredDirectory.count { !it.active }
                val activeNotices = filteredNotices.count { it.active }
                val pinnedNotices = filteredNotices.count { it.active && it.pinned }

                ReportServiceCard(
                    title = if (lang == AppLang.BN) "জরুরি সেবা, ডিরেক্টরি ও নোটিশ" else "Emergency, Directory & Notices",
                    subtitle = if (lang == AppLang.BN) "সক্রিয় ও নিষ্ক্রিয় প্রতিষ্ঠান, ব্যবসা, কৃষি, জরুরি নম্বর ও ঘোষণা" else "Emergency contacts, directory entries & union announcements",
                    icon = Icons.Filled.Campaign,
                    tone = StatTone.SECONDARY,
                    actionLabel = if (lang == AppLang.BN) "নোটিশ" else "Notices",
                    onAction = { onNavigateToRoute("services/directory/notices") }
                ) {
                    StatusMetricRow(
                        items = listOf(
                            Triple(if (lang == AppLang.BN) "জরুরি" else "Emergency", activeEmergency, StatTone.ERROR),
                            Triple(if (lang == AppLang.BN) "প্রতিষ্ঠান" else "Institutions", institutions, StatTone.PRIMARY),
                            Triple(if (lang == AppLang.BN) "ব্যবসা" else "Business", businesses, StatTone.TERTIARY),
                            Triple(if (lang == AppLang.BN) "কৃষি" else "Agri", agriculture, StatTone.SECONDARY)
                        )
                    )
                    BreakdownBadgeWrap(
                        entries = listOf(
                            (if (lang == AppLang.BN) "সক্রিয় নোটিশ" else "Active Notices") to activeNotices,
                            (if (lang == AppLang.BN) "পিন করা নোটিশ" else "Pinned Notices") to pinnedNotices,
                            (if (lang == AppLang.BN) "নিষ্ক্রিয় ডিরেক্টরি" else "Inactive Directory") to inactiveDir
                        )
                    )
                }
            }
        }

        if (sectionFilter == ReportSectionFilter.ALL || sectionFilter == ReportSectionFilter.MEMBERS) {
            item {
                val verApproved = filteredVerifications.count { it.status == "APPROVED" }
                val verPending = filteredVerifications.count { it.status == "PENDING" }
                val verOther = filteredVerifications.count { it.status == "REJECTED" || it.status == "RESUBMISSION_REQUIRED" }
                val verifiedMembers = filteredUsers.count { it.verifiedResident }
                val restrictedMembers = filteredUsers.count { it.accountStatus != "ACTIVE" }

                ReportServiceCard(
                    title = if (lang == AppLang.BN) "বাসিন্দা যাচাই ও সদস্য পরিসংখ্যান" else "Resident Verifications & Members",
                    subtitle = if (lang == AppLang.BN) "যাচাই আবেদন ও নিবন্ধিত সদস্যদের অবস্থা" else "Verification funnel & registered resident breakdown",
                    icon = Icons.Filled.VerifiedUser,
                    tone = StatTone.PRIMARY,
                    actionLabel = if (lang == AppLang.BN) "যাচাই" else "Review",
                    onAction = { onSelectTab(AdminTab.VERIFICATIONS) }
                ) {
                    StatusMetricRow(
                        items = listOf(
                            Triple(if (lang == AppLang.BN) "অনুমোদিত" else "Verified", verApproved, StatTone.PRIMARY),
                            Triple(if (lang == AppLang.BN) "অপেক্ষমান" else "Pending", verPending, StatTone.TERTIARY),
                            Triple(if (lang == AppLang.BN) "বাতিল/পুনঃজমা" else "Rejected", verOther, StatTone.ERROR)
                        )
                    )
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

        item {
            Spacer(Modifier.height(16.dp))
        }
    }
}
