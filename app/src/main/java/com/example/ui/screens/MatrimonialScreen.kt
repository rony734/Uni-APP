package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Send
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.MarriageProfile
import com.example.data.model.MarriageRequest
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.UiStateView
import com.example.ui.components.VillageSelectorField
import com.example.ui.components.WardSelectorDropdown

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MatrimonialScreen(
    lang: AppLang,
    currentUserId: String,
    profile: UserProfile?,
    villages: List<Village>,
    approvedProfilesState: UiState<List<MarriageProfile>>,
    ownProfiles: List<MarriageProfile>,
    requests: List<MarriageRequest>,
    onBack: () -> Unit,
    onCreateProfile: (String, String, Int, String, String, String, String, String, Int, String, String, String) -> Unit,
    onSendRequest: (MarriageProfile, String, String, String) -> Unit,
    onRespondRequest: (String, String, String) -> Unit,
    onReport: (String, String, String) -> Unit
) {
    var tabIndex by remember { mutableIntStateOf(0) }
    var typeFilter by remember { mutableStateOf("ALL") }
    var eduFilter by remember { mutableStateOf("") }
    var wardFilter by remember { mutableIntStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    var contactTarget by remember { mutableStateOf<MarriageProfile?>(null) }
    var respondTarget by remember { mutableStateOf<MarriageRequest?>(null) }
    var reportTarget by remember { mutableStateOf<MarriageProfile?>(null) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(AppStrings.svcMatrimonial.get(lang)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Create marriage profile")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (lang == AppLang.BN) "গোপনীয়তা সুরক্ষিত: ফোন নম্বর ও ব্যক্তিগত তথ্য সরাসরি প্রকাশ করা হয় না এবং প্রতিটি প্রোফাইল অ্যাডমিন অনুমোদনের পর প্রকাশিত হয়।" else "Privacy Protected: Phone & family contact details stay private until a contact request is accepted. Admin approval required.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            TabRow(selectedTabIndex = tabIndex) {
                Tab(selected = tabIndex == 0, onClick = { tabIndex = 0 }, text = { Text(if (lang == AppLang.BN) "পাত্র-পাত্রী" else "Browse") })
                Tab(selected = tabIndex == 1, onClick = { tabIndex = 1 }, text = { Text(if (lang == AppLang.BN) "অনুরোধসমূহ (${requests.size})" else "Requests (${requests.size})") })
                Tab(selected = tabIndex == 2, onClick = { tabIndex = 2 }, text = { Text(if (lang == AppLang.BN) "আমার প্রোফাইল" else "My Profiles") })
            }

            when (tabIndex) {
                0 -> {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(selected = typeFilter == "ALL", onClick = { typeFilter = "ALL" }, label = { Text(if (lang == AppLang.BN) "সকল" else "All") })
                            FilterChip(selected = typeFilter == "BRIDE", onClick = { typeFilter = "BRIDE" }, label = { Text(if (lang == AppLang.BN) "পাত্রী" else "Bride") })
                            FilterChip(selected = typeFilter == "GROOM", onClick = { typeFilter = "GROOM" }, label = { Text(if (lang == AppLang.BN) "পাত্র" else "Groom") })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            WardSelectorDropdown(selectedWard = wardFilter, includeAllOption = true, lang = lang, onSelect = { wardFilter = it }, modifier = Modifier.weight(1f))
                            OutlinedTextField(
                                value = eduFilter,
                                onValueChange = { eduFilter = it },
                                placeholder = { Text(if (lang == AppLang.BN) "শিক্ষা / পেশা..." else "Education / Job...") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    UiStateView(state = approvedProfilesState, lang = lang) { list ->
                        val filtered = list.filter { item ->
                            (typeFilter == "ALL" || item.profileType == typeFilter) &&
                                (wardFilter == 0 || item.wardNumber == wardFilter) &&
                                (eduFilter.isBlank() || item.education.contains(eduFilter.trim(), true) || item.occupation.contains(eduFilter.trim(), true))
                        }
                        if (filtered.isEmpty()) {
                            Box(Modifier.padding(16.dp)) {
                                EmptyCommunityState(
                                    title = if (lang == AppLang.BN) "কোনো অনুমোদিত প্রোফাইল নেই" else "No approved profiles yet",
                                    subtitle = if (lang == AppLang.BN) "+ বাটনে ট্যাপ করে প্রোফাইল জমা দিন।" else "Tap + to submit a matrimonial proposal for admin review.",
                                    showIllustration = false
                                )
                            }
                        } else {
                            LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                items(filtered, key = { it.id }) { item ->
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                                    Text(
                                                        text = if (item.profileType == "BRIDE") (if (lang == AppLang.BN) "পাত্রী" else "Bride") else (if (lang == AppLang.BN) "পাত্র" else "Groom"),
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp),
                                                        style = MaterialTheme.typography.labelSmall
                                                    )
                                                }
                                                Text("${item.age} yrs • ${AppStrings.wardLabel(item.wardNumber, lang)}", style = MaterialTheme.typography.bodySmall)
                                            }
                                            Text(item.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text("${item.education} • ${item.occupation}", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
                                            Text("${item.maritalStatus}${if (item.height.isNotBlank()) " • ${item.height}" else ""} • ${item.villageName}", style = MaterialTheme.typography.bodySmall)
                                            Text(item.about, style = MaterialTheme.typography.bodyMedium)
                                            if (item.partnerPreferences.isNotBlank()) {
                                                Text("${if (lang == AppLang.BN) "প্রত্যাশা:" else "Preferences:"} ${item.partnerPreferences}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                                if (item.authorId != currentUserId) {
                                                    Button(onClick = { contactTarget = item }) {
                                                        Icon(Icons.Filled.Send, contentDescription = null)
                                                        Spacer(Modifier.width(6.dp))
                                                        Text(if (lang == AppLang.BN) "যোগাযোগের অনুরোধ" else "Send Contact Request")
                                                    }
                                                } else {
                                                    Text(if (lang == AppLang.BN) "আপনার প্রোফাইল" else "Your profile", style = MaterialTheme.typography.labelMedium)
                                                }
                                                IconButton(onClick = { reportTarget = item }) {
                                                    Icon(Icons.Filled.Flag, contentDescription = "Report")
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                1 -> {
                    if (requests.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyCommunityState(
                                title = if (lang == AppLang.BN) "কোনো যোগাযোগ অনুরোধ নেই" else "No contact requests",
                                subtitle = if (lang == AppLang.BN) "পাঠানো ও প্রাপ্ত অনুরোধ এখানে দেখা যাবে।" else "Sent and received matrimonial contact requests appear here.",
                                showIllustration = false
                            )
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(requests, key = { it.id }) { req ->
                                val incomingReq = req.profileOwnerId == currentUserId
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(
                                                text = if (incomingReq) "${req.senderName} → ${req.profileDisplayName}" else "To: ${req.profileDisplayName}",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                                                Text(req.status, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp), style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                        Text(req.message, style = MaterialTheme.typography.bodyMedium)
                                        if (req.senderContactInfo.isNotBlank() && (incomingReq || req.senderId == currentUserId)) {
                                            Text("Sender Contact: ${req.senderContactInfo}", style = MaterialTheme.typography.bodySmall)
                                        }
                                        if (req.status == "ACCEPTED" && req.ownerContactReply.isNotBlank()) {
                                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.primaryContainer) {
                                                Text(
                                                    text = "Accepted Contact: ${req.ownerContactReply}",
                                                    modifier = Modifier.padding(10.dp),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                        if (incomingReq && req.status == "PENDING") {
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = { respondTarget = req }) {
                                                    Icon(Icons.Filled.Check, contentDescription = null)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(AppStrings.approve.get(lang))
                                                }
                                                OutlinedButton(onClick = { onRespondRequest(req.id, "REJECTED", "") }) {
                                                    Icon(Icons.Filled.Close, contentDescription = null)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(AppStrings.reject.get(lang))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    if (ownProfiles.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyCommunityState(
                                title = if (lang == AppLang.BN) "আপনার কোনো প্রোফাইল নেই" else "No submitted profiles",
                                subtitle = if (lang == AppLang.BN) "+ বাটনে ট্যাপ করে নতুন প্রোফাইল তৈরি করুন।" else "Tap + to submit a profile.",
                                showIllustration = false
                            )
                        }
                    } else {
                        LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            items(ownProfiles, key = { it.id }) { item ->
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Text(item.displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(item.status, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                        }
                                        Text("${item.education} • ${item.occupation}", style = MaterialTheme.typography.bodySmall)
                                        if (item.moderationNote.isNotBlank()) {
                                            Text("Admin Note: ${item.moderationNote}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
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

    if (showCreate) {
        CreateMarriageProfileDialog(
            lang = lang,
            defaultWard = profile?.wardNumber?.takeIf { it in 1..9 } ?: 1,
            defaultVillage = profile?.villageName ?: "",
            villages = villages,
            onDismiss = { showCreate = false },
            onSubmit = { type, name, age, height, edu, occ, marital, rel, ward, village, about, pref ->
                onCreateProfile(type, name, age, height, edu, occ, marital, rel, ward, village, about, pref)
                showCreate = false
            }
        )
    }

    if (contactTarget != null) {
        var msg by remember { mutableStateOf("") }
        var contact by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { contactTarget = null },
            title = { Text(if (lang == AppLang.BN) "যোগাযোগের অনুরোধ পাঠান" else "Send Contact Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = msg, onValueChange = { msg = it }, label = { Text(if (lang == AppLang.BN) "পরিবার ও প্রস্তাব সম্পর্কে" else "Message") }, minLines = 2)
                    OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text(if (lang == AppLang.BN) "আপনার যোগাযোগ (গোপন থাকবে)" else "Your Contact (kept private)") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        contactTarget?.let { onSendRequest(it, profile?.fullName ?: "Resident", msg, contact) }
                        contactTarget = null
                    },
                    enabled = msg.isNotBlank()
                ) { Text(AppStrings.submit.get(lang)) }
            },
            dismissButton = { TextButton(onClick = { contactTarget = null }) { Text(AppStrings.cancel.get(lang)) } }
        )
    }

    if (respondTarget != null) {
        var replyContact by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { respondTarget = null },
            title = { Text(if (lang == AppLang.BN) "যোগাযোগ গ্রহণ ও নম্বর শেয়ার" else "Accept & Share Contact") },
            text = {
                OutlinedTextField(
                    value = replyContact,
                    onValueChange = { replyContact = it },
                    label = { Text(if (lang == AppLang.BN) "অভিভাবকের ফোন/যোগাযোগ" else "Guardian Phone / Contact Note") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        respondTarget?.let { onRespondRequest(it.id, "ACCEPTED", replyContact) }
                        respondTarget = null
                    },
                    enabled = replyContact.isNotBlank()
                ) { Text(AppStrings.approve.get(lang)) }
            },
            dismissButton = { TextButton(onClick = { respondTarget = null }) { Text(AppStrings.cancel.get(lang)) } }
        )
    }

    if (reportTarget != null) {
        ReportContentDialog(
            lang = lang,
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                reportTarget?.let { onReport("MARRIAGE", it.id, reason) }
                reportTarget = null
            }
        )
    }
}

@Composable
private fun CreateMarriageProfileDialog(
    lang: AppLang,
    defaultWard: Int,
    defaultVillage: String,
    villages: List<Village>,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Int, String, String, String, String, String, Int, String, String, String) -> Unit
) {
    var profileType by remember { mutableStateOf("BRIDE") }
    var name by remember { mutableStateOf("") }
    var age by remember { mutableStateOf("23") }
    var height by remember { mutableStateOf("") }
    var education by remember { mutableStateOf("") }
    var occupation by remember { mutableStateOf("") }
    var maritalStatus by remember { mutableStateOf("Never Married") }
    var religion by remember { mutableStateOf("") }
    var ward by remember { mutableIntStateOf(defaultWard) }
    var village by remember { mutableStateOf(defaultVillage) }
    var about by remember { mutableStateOf("") }
    var preferences by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (lang == AppLang.BN) "বিবাহ প্রোফাইল জমা দিন" else "Submit Matrimonial Profile") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selected = profileType == "BRIDE", onClick = { profileType = "BRIDE" }, label = { Text(if (lang == AppLang.BN) "পাত্রী" else "Bride") })
                    FilterChip(selected = profileType == "GROOM", onClick = { profileType = "GROOM" }, label = { Text(if (lang == AppLang.BN) "পাত্র" else "Groom") })
                }
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(if (lang == AppLang.BN) "নাম / পরিচিতি" else "Display Name") }, singleLine = true)
                OutlinedTextField(value = age, onValueChange = { age = it.filter { c -> c.isDigit() } }, label = { Text(if (lang == AppLang.BN) "বয়স (১৮+)" else "Age (18+)") }, singleLine = true)
                OutlinedTextField(value = height, onValueChange = { height = it }, label = { Text(if (lang == AppLang.BN) "উচ্চতা" else "Height") }, singleLine = true)
                OutlinedTextField(value = education, onValueChange = { education = it }, label = { Text(if (lang == AppLang.BN) "শিক্ষাগত যোগ্যতা" else "Education") }, singleLine = true)
                OutlinedTextField(value = occupation, onValueChange = { occupation = it }, label = { Text(if (lang == AppLang.BN) "পেশা" else "Occupation") }, singleLine = true)
                OutlinedTextField(value = maritalStatus, onValueChange = { maritalStatus = it }, label = { Text(if (lang == AppLang.BN) "বৈবাহিক অবস্থা" else "Marital Status") }, singleLine = true)
                OutlinedTextField(value = religion, onValueChange = { religion = it }, label = { Text(if (lang == AppLang.BN) "ধর্ম (ঐচ্ছিক)" else "Religion (optional)") }, singleLine = true)
                WardSelectorDropdown(selectedWard = ward, includeAllOption = false, lang = lang, onSelect = { ward = it })
                VillageSelectorField(wardNumber = ward, villages = villages, selectedVillage = village, lang = lang, onVillageChange = { village = it })
                OutlinedTextField(value = about, onValueChange = { about = it }, label = { Text(if (lang == AppLang.BN) "বিস্তারিত" else "About") }, minLines = 2)
                OutlinedTextField(value = preferences, onValueChange = { preferences = it }, label = { Text(if (lang == AppLang.BN) "পাত্র/পাত্রীর প্রত্যাশা" else "Partner Preferences") }, minLines = 2)
            }
        },
        confirmButton = {
            val ageInt = age.toIntOrNull() ?: 0
            Button(
                onClick = { onSubmit(profileType, name, ageInt, height, education, occupation, maritalStatus, religion, ward, village, about, preferences) },
                enabled = name.isNotBlank() && ageInt >= 18 && education.isNotBlank() && occupation.isNotBlank() && about.isNotBlank()
            ) { Text(AppStrings.submit.get(lang)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) } }
    )
}
