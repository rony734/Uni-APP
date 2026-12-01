package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun JobsEducationScreen(
    lang: AppLang,
    section: JobsEduSection = JobsEduSection.JOBS,
    adminSession: AdminSession,
    jobsState: UiState<List<JobPost>>,
    educationState: UiState<List<EducationNotice>>,
    onBack: () -> Unit,
    onCreateJob: (String, String, String, String, String, String, String, String) -> Unit,
    onUpdateJob: (String, String, String, String, String, String, String, String, String) -> Unit,
    onDeleteJob: (String) -> Unit,
    onCreateEducation: (String, String, String, Int, String) -> Unit,
    onUpdateEducation: (String, String, String, String, Int, String) -> Unit,
    onDeleteEducation: (String) -> Unit
) {
    var showCreateJob by remember { mutableStateOf(false) }
    var showCreateEdu by remember { mutableStateOf(false) }
    var editingJob by remember { mutableStateOf<JobPost?>(null) }
    var editingEdu by remember { mutableStateOf<EducationNotice?>(null) }
    val canManage = adminSession.hasPermission("MANAGE_JOBS_EDU", AdminRole.JOB_EDUCATION_MANAGER)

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
            if (canManage) {
                FloatingActionButton(
                    onClick = { if (section == JobsEduSection.JOBS) showCreateJob = true else showCreateEdu = true },
                    modifier = Modifier.testTag("jobs_edu_add_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add")
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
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
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(jobs, key = { it.id }) { job ->
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                                Text(job.jobType, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                                            }
                                            if (job.expiryDate.isNotBlank()) {
                                                Text("Deadline: ${job.expiryDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                                            }
                                        }
                                        Text(job.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text("${job.organization} • ${job.location}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        if (job.salaryOrNote.isNotBlank()) Text(job.salaryOrNote, style = MaterialTheme.typography.bodySmall)
                                        Text(job.applicationInfo, style = MaterialTheme.typography.bodyMedium)
                                        if (job.contactInfo.isNotBlank()) Text("Contact: ${job.contactInfo}", style = MaterialTheme.typography.bodySmall)
                                        if (canManage) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                IconButton(onClick = { editingJob = job }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Job")
                                                }
                                                IconButton(onClick = { onDeleteJob(job.id) }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Job", tint = MaterialTheme.colorScheme.error)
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
                    if (notices.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyCommunityState(
                                title = if (lang == AppLang.BN) "কোনো শিক্ষা তথ্য নেই" else "No education updates yet",
                                subtitle = if (lang == AppLang.BN) "স্কুল/কলেজ নোটিশ, টিউশন ও বৃত্তির তথ্য এখানে যুক্ত হবে।" else "School notices, tuition opportunities, and scholarships appear here.",
                                showIllustration = false
                            )
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(notices, key = { it.id }) { item ->
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                            Text(item.category, modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                        Text(item.details, style = MaterialTheme.typography.bodyMedium)
                                        if (item.wardNumber > 0) {
                                            Text(AppStrings.wardLabel(item.wardNumber, lang), style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (item.contactInfo.isNotBlank()) {
                                            Text("Contact: ${item.contactInfo}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                        if (canManage) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                                IconButton(onClick = { editingEdu = item }) {
                                                    Icon(Icons.Filled.Edit, contentDescription = "Edit Education Notice")
                                                }
                                                IconButton(onClick = { onDeleteEducation(item.id) }) {
                                                    Icon(Icons.Filled.Delete, contentDescription = "Delete Education Notice", tint = MaterialTheme.colorScheme.error)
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
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("LOCAL", "PRIVATE", "GOVERNMENT", "PART_TIME").forEach { jt ->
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
        var category by remember(editing) { mutableStateOf(editing?.category ?: "NOTICE") }
        var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
        var details by remember(editing) { mutableStateOf(editing?.details ?: "") }
        var ward by remember(editing) { mutableIntStateOf(editing?.wardNumber ?: 0) }
        var contact by remember(editing) { mutableStateOf(editing?.contactInfo ?: "") }

        AlertDialog(
            onDismissRequest = { showCreateEdu = false; editingEdu = null },
            title = { Text(if (editing == null) "Publish Education Notice" else "Update Education Notice") },
            text = {
                Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("NOTICE", "TUITION", "SCHOLARSHIP", "ADMISSION").forEach { c ->
                            FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c) })
                        }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = details, onValueChange = { details = it }, label = { Text("Details") }, minLines = 2)
                    WardSelectorDropdown(selectedWard = ward, includeAllOption = true, lang = lang, onSelect = { ward = it })
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text("Contact Info") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (editing == null) {
                            onCreateEducation(category, title, details, ward, contact)
                        } else {
                            onUpdateEducation(editing.id, category, title, details, ward, contact)
                        }
                        showCreateEdu = false
                        editingEdu = null
                    },
                    enabled = title.isNotBlank() && details.isNotBlank()
                ) { Text(AppStrings.save.get(lang)) }
            },
            dismissButton = { TextButton(onClick = { showCreateEdu = false; editingEdu = null }) { Text(AppStrings.cancel.get(lang)) } }
        )
    }
}
