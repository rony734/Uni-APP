package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.EducationNotice
import com.example.data.model.JobPost
import com.example.data.model.UiState
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.UiStateView
import com.example.ui.components.WardSelectorDropdown

enum class JobsEduSection(val routeKey: String) {
    JOBS("jobs"),
    EDUCATION("education");

    fun title(lang: AppLang): String = when (this) {
        JOBS -> AppStrings.svcJobs.get(lang)
        EDUCATION -> AppStrings.svcEducation.get(lang)
    }

    companion object {
        fun fromRouteKey(key: String?): JobsEduSection =
            entries.firstOrNull { it.routeKey.equals(key, ignoreCase = true) } ?: JOBS
    }
}

private enum class EduCategoryFilter(val bn: String, val en: String) {
    ALL("সকল", "All"),
    LOOKING_FOR_TUTOR("টিউটর খুঁজছি", "Looking for Tutor"),
    LOOKING_FOR_TUITION("টিউশন খুঁজছি", "Looking for Tuition"),
    OFFICIAL("নোটিশ ও বৃত্তি", "Notices & Others")
}

private enum class EduMatchStatusFilter(val bn: String, val en: String) {
    ALL("সকল অবস্থা", "All"),
    OPEN("চলমান", "Open"),
    FULFILLED("সম্পন্ন", "Got Tutor / Tuition")
}

private val TUTOR_TUITION_CATEGORIES = setOf(
    "LOOKING_FOR_TUTOR",
    "LOOKING_FOR_TUITION",
    "TUITION"
)

private val RESIDENT_TUTOR_CATEGORIES = listOf(
    "LOOKING_FOR_TUTOR",
    "LOOKING_FOR_TUITION"
)

private val ADMIN_EDU_CATEGORIES = listOf(
    "LOOKING_FOR_TUTOR",
    "LOOKING_FOR_TUITION",
    "NOTICE",
    "TUITION",
    "SCHOLARSHIP",
    "ADMISSION"
)

private fun eduCategoryLabel(category: String, lang: AppLang): String = when (category) {
    "LOOKING_FOR_TUTOR" -> if (lang == AppLang.BN) "টিউটর খুঁজছি" else "Looking for Tutor"
    "LOOKING_FOR_TUITION" -> if (lang == AppLang.BN) "টিউশন খুঁজছি" else "Looking for Tuition"
    "NOTICE" -> if (lang == AppLang.BN) "শিক্ষা নোটিশ" else "Notice"
    "TUITION" -> if (lang == AppLang.BN) "টিউশন" else "Tuition"
    "SCHOLARSHIP" -> if (lang == AppLang.BN) "বৃত্তি" else "Scholarship"
    "ADMISSION" -> if (lang == AppLang.BN) "ভর্তি তথ্য" else "Admission"
    "INSTITUTION_INFO" -> if (lang == AppLang.BN) "প্রতিষ্ঠান তথ্য" else "Institution"
    "EXAM_RESULT" -> if (lang == AppLang.BN) "পরীক্ষার ফল" else "Exam Result"
    "SKILL_DEV" -> if (lang == AppLang.BN) "দক্ষতা উন্নয়ন" else "Skill Dev"
    else -> category
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobsEducationScreen(
    lang: AppLang,
    section: JobsEduSection = JobsEduSection.JOBS,
    currentUserId: String,
    currentUserName: String,
    adminSession: AdminSession,
    jobsState: UiState<List<JobPost>>,
    educationState: UiState<List<EducationNotice>>,
    onBack: () -> Unit,
    onCreateJob: (String, String, String, String, String, String, String, String) -> Unit,
    onUpdateJob: (String, String, String, String, String, String, String, String, String) -> Unit,
    onDeleteJob: (String) -> Unit,
    onCreateEducation: (String, String, String, Int, String, String, String, String) -> Unit,
    onUpdateEducation: (String, String, String, String, Int, String, String, String) -> Unit,
    onMarkEducationFulfilled: (String, Boolean) -> Unit,
    onDeleteEducation: (String) -> Unit
) {
    val context = LocalContext.current
    var showCreateJob by remember { mutableStateOf(false) }
    var showCreateEdu by remember { mutableStateOf(false) }
    var editingJob by remember { mutableStateOf<JobPost?>(null) }
    var editingEdu by remember { mutableStateOf<EducationNotice?>(null) }
    val canManage = adminSession.hasPermission("MANAGE_JOBS_EDU", AdminRole.JOB_EDUCATION_MANAGER)

    var eduCategoryFilter by remember { mutableStateOf(EduCategoryFilter.ALL) }
    var eduStatusFilter by remember { mutableStateOf(EduMatchStatusFilter.ALL) }
    var eduWardFilter by remember { mutableIntStateOf(0) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(section.title(lang)) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("jobs_edu_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (section == JobsEduSection.EDUCATION) {
                ExtendedFloatingActionButton(
                    onClick = { showCreateEdu = true },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = {
                        Text(
                            if (lang == AppLang.BN) "টিউটর / টিউশন পোস্ট" else "Post Tutor / Tuition"
                        )
                    },
                    modifier = Modifier.testTag("jobs_edu_add_fab")
                )
            } else if (canManage) {
                FloatingActionButton(
                    onClick = { showCreateJob = true },
                    modifier = Modifier.testTag("jobs_edu_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Job")
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (section == JobsEduSection.JOBS) {
                UiStateView(state = jobsState, lang = lang) { jobs ->
                    if (jobs.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyCommunityState(
                                title = if (lang == AppLang.BN) "কোনো চাকরির বিজ্ঞপ্তি নেই" else "No active job circulars",
                                subtitle = if (lang == AppLang.BN) "অনুমোদিত অ্যাডমিন নতুন চাকরির তথ্য যুক্ত করবেন।" else "Authorized administrators post verified local & govt job updates here.",
                                showIllustration = false
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(jobs, key = { it.id }) { job ->
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = MaterialTheme.colorScheme.primaryContainer
                                            ) {
                                                Text(
                                                    job.jobType,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                            if (job.expiryDate.isNotBlank()) {
                                                Text(
                                                    "Deadline: ${job.expiryDate}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            }
                                        }
                                        Text(job.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(
                                            "${job.organization} • ${job.location}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        if (job.salaryOrNote.isNotBlank()) {
                                            Text(job.salaryOrNote, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text(job.applicationInfo, style = MaterialTheme.typography.bodyMedium)
                                        if (job.contactInfo.isNotBlank()) {
                                            Text("Contact: ${job.contactInfo}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (canManage) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.End
                                            ) {
                                                IconButton(onClick = { editingJob = job }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Job")
                                                }
                                                IconButton(onClick = { onDeleteJob(job.id) }) {
                                                    Icon(
                                                        Icons.Filled.Delete,
                                                        contentDescription = "Delete Job",
                                                        tint = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                UiStateView(state = educationState, lang = lang) { notices ->
                    val tutorRequestsCount = remember(notices) { notices.count { it.category == "LOOKING_FOR_TUTOR" } }
                    val tuitionRequestsCount = remember(notices) { notices.count { it.category == "LOOKING_FOR_TUITION" } }
                    val matchedCount = remember(notices) {
                        notices.count { it.category in TUTOR_TUITION_CATEGORIES && it.status == "FULFILLED" }
                    }

                    val filteredNotices = remember(notices, eduCategoryFilter, eduStatusFilter, eduWardFilter) {
                        notices.filter { item ->
                            val matchesCat = when (eduCategoryFilter) {
                                EduCategoryFilter.ALL -> true
                                EduCategoryFilter.LOOKING_FOR_TUTOR -> item.category == "LOOKING_FOR_TUTOR"
                                EduCategoryFilter.LOOKING_FOR_TUITION -> item.category == "LOOKING_FOR_TUITION"
                                EduCategoryFilter.OFFICIAL -> item.category !in RESIDENT_TUTOR_CATEGORIES
                            }
                            val matchesStatus = when (eduStatusFilter) {
                                EduMatchStatusFilter.ALL -> true
                                EduMatchStatusFilter.OPEN -> item.status != "FULFILLED"
                                EduMatchStatusFilter.FULFILLED -> item.status == "FULFILLED"
                            }
                            val matchesWard = eduWardFilter == 0 || item.wardNumber == eduWardFilter || item.wardNumber == 0
                            matchesCat && matchesStatus && matchesWard
                        }
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        item {
                            EducationSummaryBanner(
                                lang = lang,
                                tutorRequestsCount = tutorRequestsCount,
                                tuitionRequestsCount = tuitionRequestsCount,
                                matchedCount = matchedCount
                            )
                        }

                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(EduCategoryFilter.entries) { filter ->
                                        FilterChip(
                                            selected = eduCategoryFilter == filter,
                                            onClick = { eduCategoryFilter = filter },
                                            label = { Text(if (lang == AppLang.BN) filter.bn else filter.en) },
                                            modifier = Modifier.testTag("edu_cat_filter_${filter.name.lowercase()}")
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    LazyRow(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        items(EduMatchStatusFilter.entries) { st ->
                                            FilterChip(
                                                selected = eduStatusFilter == st,
                                                onClick = { eduStatusFilter = st },
                                                label = { Text(if (lang == AppLang.BN) st.bn else st.en) }
                                            )
                                        }
                                    }
                                    WardSelectorDropdown(
                                        selectedWard = eduWardFilter,
                                        includeAllOption = true,
                                        lang = lang,
                                        onSelect = { eduWardFilter = it },
                                        modifier = Modifier.width(140.dp)
                                    )
                                }
                            }
                        }

                        if (filteredNotices.isEmpty()) {
                            item {
                                EmptyCommunityState(
                                    title = if (lang == AppLang.BN) "কোনো শিক্ষা বা টিউশন পোস্ট পাওয়া যায়নি" else "No matching education or tuition posts",
                                    subtitle = if (lang == AppLang.BN) "টিউটর খুঁজতে বা টিউশন পেতে নিচের বোতামে ট্যাপ করে পোস্ট করুন।" else "Tap Post Tutor / Tuition below to look for a tutor or tuition.",
                                    showIllustration = false
                                )
                            }
                        } else {
                            items(filteredNotices, key = { it.id }) { item ->
                                EducationNoticeCard(
                                    item = item,
                                    lang = lang,
                                    currentUserId = currentUserId,
                                    canManage = canManage,
                                    onCallContact = { phone ->
                                        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$phone"))
                                        context.startActivity(intent)
                                    },
                                    onMarkFulfilled = { fulfilled -> onMarkEducationFulfilled(item.id, fulfilled) },
                                    onEdit = { editingEdu = item },
                                    onDelete = { onDeleteEducation(item.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateJob || editingJob != null) {
        val editing = editingJob
        var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
        var org by remember(editing) { mutableStateOf(editing?.organization ?: "") }
        var type by remember(editing) { mutableStateOf(editing?.jobType ?: "LOCAL") }
        var location by remember(editing) { mutableStateOf(editing?.location ?: "") }
        var salary by remember(editing) { mutableStateOf(editing?.salaryOrNote ?: "") }
        var appInfo by remember(editing) { mutableStateOf(editing?.applicationInfo ?: "") }
        var contact by remember(editing) { mutableStateOf(editing?.contactInfo ?: "") }
        var expiry by remember(editing) { mutableStateOf(editing?.expiryDate ?: "") }

        AlertDialog(
            onDismissRequest = { showCreateJob = false; editingJob = null },
            title = { Text(if (editing == null) "Publish Job Circular" else "Update Job Circular") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf("LOCAL", "PRIVATE", "GOVERNMENT", "PART_TIME")) { jt ->
                            FilterChip(selected = type == jt, onClick = { type = jt }, label = { Text(jt) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Job Title") }, singleLine = true)
                    OutlinedTextField(value = org, onValueChange = { org = it }, label = { Text("Organization") }, singleLine = true)
                    OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text("Location") }, singleLine = true)
                    OutlinedTextField(value = salary, onValueChange = { salary = it }, label = { Text("Salary / Note") }, singleLine = true)
                    OutlinedTextField(value = appInfo, onValueChange = { appInfo = it }, label = { Text("Application Instructions") }, minLines = 2)
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Employer Contact") }, singleLine = true)
                    OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry Date") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editing == null) {
                            onCreateJob(title, org, type, location, salary, appInfo, contact, expiry)
                        } else {
                            onUpdateJob(editing.id, title, org, type, location, salary, appInfo, contact, expiry)
                        }
                        showCreateJob = false
                        editingJob = null
                    },
                    enabled = title.isNotBlank() && org.isNotBlank() && location.isNotBlank() && appInfo.isNotBlank()
                ) { Text(AppStrings.save.get(lang)) }
            },
            dismissButton = { TextButton(onClick = { showCreateJob = false; editingJob = null }) { Text(AppStrings.cancel.get(lang)) } }
        )
    }

    if (showCreateEdu || editingEdu != null) {
        val editing = editingEdu
        val allowedCategories = remember(canManage) {
            if (canManage) ADMIN_EDU_CATEGORIES else RESIDENT_TUTOR_CATEGORIES
        }
        val initialCategory = remember(editing, canManage) {
            val existing = editing?.category
            when {
                existing != null && existing in allowedCategories -> existing
                else -> "LOOKING_FOR_TUTOR"
            }
        }
        var category by remember(editing) { mutableStateOf(initialCategory) }
        var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
        var subjectOrClass by remember(editing) { mutableStateOf(editing?.subjectOrClass ?: "") }
        var scheduleOrFee by remember(editing) { mutableStateOf(editing?.scheduleOrFee ?: "") }
        var details by remember(editing) { mutableStateOf(editing?.details ?: "") }
        var ward by remember(editing) { mutableIntStateOf(editing?.wardNumber ?: 0) }
        var contact by remember(editing) { mutableStateOf(editing?.contactInfo ?: "") }

        val isTutorFlow = category in TUTOR_TUITION_CATEGORIES

        AlertDialog(
            onDismissRequest = { showCreateEdu = false; editingEdu = null },
            title = {
                Text(
                    if (editing == null) {
                        if (lang == AppLang.BN) "টিউটর / টিউশন পোস্ট করুন" else "Post Tutor / Tuition"
                    } else {
                        if (lang == AppLang.BN) "পোস্ট আপডেট করুন" else "Update Post"
                    }
                )
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(allowedCategories) { c ->
                            FilterChip(
                                selected = category == c,
                                onClick = { category = c },
                                label = { Text(eduCategoryLabel(c, lang)) },
                                modifier = Modifier.testTag("edu_dialog_cat_${c.lowercase()}")
                            )
                        }
                    }
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = {
                            Text(
                                when (category) {
                                    "LOOKING_FOR_TUTOR" -> if (lang == AppLang.BN) "শিরোনাম (যেমন: ৮ম শ্রেণির গণিত টিউটর প্রয়োজন)" else "Title (e.g. Need Class 8 Math Tutor)"
                                    "LOOKING_FOR_TUITION" -> if (lang == AppLang.BN) "শিরোনাম (যেমন: বিজ্ঞান ও ইংরেজি টিউশন করাতে চাই)" else "Title (e.g. Available for Science Tuition)"
                                    else -> if (lang == AppLang.BN) "শিরোনাম" else "Title"
                                }
                            )
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (isTutorFlow) {
                        OutlinedTextField(
                            value = subjectOrClass,
                            onValueChange = { subjectOrClass = it },
                            label = { Text(if (lang == AppLang.BN) "শ্রেণি ও বিষয় (যেমন: এসএসসি বিজ্ঞান)" else "Class & Subjects (e.g. Class 9-10 Science)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = scheduleOrFee,
                            onValueChange = { scheduleOrFee = it },
                            label = { Text(if (lang == AppLang.BN) "সময় ও সম্মাননা (যেমন: সপ্তাহে ৪ দিন • ৩,০০০৳)" else "Schedule & Honorarium (e.g. 4 days/wk • 3,000 BDT)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    OutlinedTextField(
                        value = details,
                        onValueChange = { details = it },
                        label = { Text(if (lang == AppLang.BN) "বিস্তারিত বিবরণ" else "Details") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    WardSelectorDropdown(
                        selectedWard = ward,
                        includeAllOption = true,
                        lang = lang,
                        onSelect = { ward = it },
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = contact,
                        onValueChange = { contact = it },
                        label = { Text(if (lang == AppLang.BN) "যোগাযোগের নম্বর" else "Contact Phone / Info") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editing == null) {
                            onCreateEducation(
                                category,
                                title,
                                details,
                                ward,
                                contact,
                                currentUserName,
                                subjectOrClass,
                                scheduleOrFee
                            )
                        } else {
                            onUpdateEducation(
                                editing.id,
                                category,
                                title,
                                details,
                                ward,
                                contact,
                                subjectOrClass,
                                scheduleOrFee
                            )
                        }
                        showCreateEdu = false
                        editingEdu = null
                    },
                    enabled = title.isNotBlank() && details.isNotBlank(),
                    modifier = Modifier.testTag("edu_dialog_save_btn")
                ) { Text(AppStrings.save.get(lang)) }
            },
            dismissButton = {
                TextButton(onClick = { showCreateEdu = false; editingEdu = null }) {
                    Text(AppStrings.cancel.get(lang))
                }
            }
        )
    }
}

@Composable
private fun EducationSummaryBanner(
    lang: AppLang,
    tutorRequestsCount: Int,
    tuitionRequestsCount: Int,
    matchedCount: Int
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            SummaryStatPill(
                count = tutorRequestsCount,
                label = if (lang == AppLang.BN) "টিউটর খুঁজছেন" else "Need Tutor",
                modifier = Modifier.weight(1f)
            )
            SummaryStatPill(
                count = tuitionRequestsCount,
                label = if (lang == AppLang.BN) "টিউশন খুঁজছেন" else "Need Tuition",
                modifier = Modifier.weight(1f)
            )
            SummaryStatPill(
                count = matchedCount,
                label = if (lang == AppLang.BN) "পেয়েছেন ✓" else "Matched ✓",
                highlighted = matchedCount > 0,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryStatPill(
    count: Int,
    label: String,
    highlighted: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.tertiaryContainer
        } else {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (highlighted) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EducationNoticeCard(
    item: EducationNotice,
    lang: AppLang,
    currentUserId: String,
    canManage: Boolean,
    onCallContact: (String) -> Unit,
    onMarkFulfilled: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val isTutorCategory = item.category in TUTOR_TUITION_CATEGORIES
    val isFulfilled = item.status == "FULFILLED"
    val isOwnResidentPost = item.authorId == currentUserId && item.category in RESIDENT_TUTOR_CATEGORIES
    val canModify = canManage || isOwnResidentPost

    val catContainer = when (item.category) {
        "LOOKING_FOR_TUTOR" -> MaterialTheme.colorScheme.primaryContainer
        "LOOKING_FOR_TUITION" -> MaterialTheme.colorScheme.tertiaryContainer
        else -> MaterialTheme.colorScheme.secondaryContainer
    }
    val catContent = when (item.category) {
        "LOOKING_FOR_TUTOR" -> MaterialTheme.colorScheme.onPrimaryContainer
        "LOOKING_FOR_TUITION" -> MaterialTheme.colorScheme.onTertiaryContainer
        else -> MaterialTheme.colorScheme.onSecondaryContainer
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        border = if (isFulfilled) {
            BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
        } else {
            null
        },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(shape = RoundedCornerShape(999.dp), color = catContainer) {
                    Text(
                        text = eduCategoryLabel(item.category, lang),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = catContent
                    )
                }
                if (isTutorCategory) {
                    val statusLabel = when {
                        isFulfilled && item.category == "LOOKING_FOR_TUTOR" ->
                            if (lang == AppLang.BN) "টিউটর পেয়েছেন ✓" else "Got Tutor ✓"
                        isFulfilled ->
                            if (lang == AppLang.BN) "টিউশন পেয়েছেন ✓" else "Got Tuition ✓"
                        else -> if (lang == AppLang.BN) "চলমান" else "Open"
                    }
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (isFulfilled) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
                        }
                    ) {
                        Text(
                            text = statusLabel,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = if (isFulfilled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (item.subjectOrClass.isNotBlank() || item.scheduleOrFee.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (item.subjectOrClass.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.School,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = item.subjectOrClass,
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        if (item.scheduleOrFee.isNotBlank()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Filled.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp),
                                    tint = MaterialTheme.colorScheme.tertiary
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = item.scheduleOrFee,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                }
            }

            Text(item.details, style = MaterialTheme.typography.bodyMedium)

            val metaParts = buildList {
                if (item.authorName.isNotBlank()) add(item.authorName)
                if (item.wardNumber > 0) add(AppStrings.wardLabel(item.wardNumber, lang))
            }
            if (metaParts.isNotEmpty()) {
                Text(
                    text = metaParts.joinToString(" • "),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (isFulfilled && isTutorCategory) {
                Text(
                    text = if (lang == AppLang.BN) "ম্যাচ সম্পন্ন হয়েছে • যোগাযোগ নম্বর গোপন রাখা হয়েছে" else "Matched • Contact info hidden",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else if (item.contactInfo.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${if (lang == AppLang.BN) "যোগাযোগ:" else "Contact:"} ${item.contactInfo}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    if (item.contactInfo.any { it.isDigit() }) {
                        FilledTonalButton(
                            onClick = { onCallContact(item.contactInfo.filter { it.isDigit() || it == '+' }) },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Icon(Icons.Filled.Call, contentDescription = "Call", modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (lang == AppLang.BN) "কল" else "Call", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            if (canModify) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (isTutorCategory) {
                        if (!isFulfilled) {
                            Button(
                                onClick = { onMarkFulfilled(true) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("edu_mark_fulfilled_btn_${item.id}")
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (item.category == "LOOKING_FOR_TUTOR") {
                                        if (lang == AppLang.BN) "টিউটর পেয়েছি" else "Got Tutor"
                                    } else {
                                        if (lang == AppLang.BN) "টিউশন পেয়েছি" else "Got Tuition"
                                    },
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        } else {
                            OutlinedButton(
                                onClick = { onMarkFulfilled(false) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary),
                                modifier = Modifier.testTag("edu_reopen_btn_${item.id}")
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (lang == AppLang.BN) "আবার চালু করুন" else "Reopen",
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.width(1.dp))
                    }

                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Education Notice")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete Education Notice",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }
        }
    }
}
