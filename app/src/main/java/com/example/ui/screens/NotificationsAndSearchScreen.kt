package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
import com.example.data.model.AppNotification
import com.example.data.model.BloodDonor
import com.example.data.model.CommunityNotice
import com.example.data.model.CommunityPost
import com.example.data.model.EmergencyContact
import com.example.data.model.JobPost
import com.example.data.model.LocalDirectoryEntry
import com.example.data.model.MarketplaceListing
import com.example.data.model.MarriageProfile
import com.example.data.model.UiState
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.i18n.UserPrefs
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.UiStateView
import com.example.ui.components.WardSelectorDropdown
import com.example.ui.components.formatTimestamp

@Composable
fun NotificationsScreen(
    lang: AppLang,
    prefs: UserPrefs,
    notificationsState: UiState<List<AppNotification>>,
    onMarkRead: (String) -> Unit,
    onUpdatePref: (Boolean?, Boolean?, Boolean?, Boolean?) -> Unit,
    onNavigate: (String) -> Unit
) {
    var showPrefs by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(AppStrings.navNotifications.get(lang), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            IconButton(onClick = { showPrefs = true }) {
                Icon(Icons.Filled.Tune, contentDescription = "Notification Preferences")
            }
        }

        UiStateView(state = notificationsState, lang = lang) { list ->
            if (list.isEmpty()) {
                Box(Modifier.padding(16.dp)) {
                    EmptyCommunityState(
                        title = if (lang == AppLang.BN) "কোনো বিজ্ঞপ্তি নেই" else "All caught up",
                        subtitle = if (lang == AppLang.BN) "গুরুত্বপূর্ণ ঘোষণা, পোস্ট অনুমোদন এবং বিবাহ অনুরোধের বিজ্ঞপ্তি এখানে দেখা যাবে।" else "Announcements, approvals, emergency alerts, and requests will appear here.",
                        showIllustration = false
                    )
                }
            } else {
                LazyColumn(contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(list, key = { it.id }) { item ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    if (!item.read && item.recipientId != "ALL") {
                                        onMarkRead(item.id)
                                    }
                                    if (item.targetRoute.isNotBlank() && item.targetRoute != "notifications") {
                                        onNavigate(item.targetRoute)
                                    }
                                },
                            colors = CardDefaults.cardColors(
                                containerColor = if (item.read) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                            )
                        ) {
                            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                                Icon(
                                    Icons.Filled.Notifications,
                                    contentDescription = null,
                                    tint = if (item.read) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(item.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Text(item.message, style = MaterialTheme.typography.bodyMedium)
                                    Spacer(Modifier.height(4.dp))
                                    Text(formatTimestamp(item.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPrefs) {
        AlertDialog(
            onDismissRequest = { showPrefs = false },
            title = { Text(if (lang == AppLang.BN) "বিজ্ঞপ্তি সেটিংস" else "Notification Preferences") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PrefToggle(if (lang == AppLang.BN) "মন্তব্য ও রিঅ্যাকশন" else "Comments & Reactions", prefs.notifyComments) {
                        onUpdatePref(it, null, null, null)
                    }
                    PrefToggle(if (lang == AppLang.BN) "কমিউনিটি ঘোষণা" else "Union Announcements", prefs.notifyAnnouncements) {
                        onUpdatePref(null, it, null, null)
                    }
                    PrefToggle(if (lang == AppLang.BN) "জরুরি রক্তের সতর্কতা" else "Emergency Blood Alerts", prefs.notifyBloodEmergency) {
                        onUpdatePref(null, null, it, null)
                    }
                    PrefToggle(if (lang == AppLang.BN) "বিবাহ যোগাযোগ অনুরোধ" else "Matrimonial Requests", prefs.notifyMarriage) {
                        onUpdatePref(null, null, null, it)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrefs = false }) { Text("OK") }
            }
        )
    }
}

@Composable
private fun PrefToggle(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalSearchScreen(
    lang: AppLang,
    posts: List<CommunityPost>,
    donors: List<BloodDonor>,
    marketplace: List<MarketplaceListing>,
    marriage: List<MarriageProfile>,
    jobs: List<JobPost>,
    directory: List<LocalDirectoryEntry>,
    emergency: List<EmergencyContact>,
    notices: List<CommunityNotice>,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var wardFilter by remember { mutableIntStateOf(0) }

    val q = query.trim()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (lang == AppLang.BN) "সর্বজনীন অনুসন্ধান" else "Global Search") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text(AppStrings.searchPlaceholder.get(lang)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            WardSelectorDropdown(selectedWard = wardFilter, includeAllOption = true, lang = lang, onSelect = { wardFilter = it })

            val matchedResults = remember(q, wardFilter, posts, donors, marketplace, marriage, jobs, directory, emergency, notices) {
                val results = mutableListOf<Triple<String, String, String>>()
                posts.filter { (wardFilter == 0 || it.wardNumber == wardFilter) && (q.isBlank() || it.title.contains(q, true) || it.content.contains(q, true)) }
                    .forEach { results.add(Triple("Post • ${it.authorName}", it.title.ifBlank { it.content.take(60) }, "community")) }
                donors.filter { (wardFilter == 0 || it.wardNumber == wardFilter) && (q.isBlank() || it.name.contains(q, true) || it.bloodGroup.contains(q, true) || it.villageName.contains(q, true)) }
                    .forEach { results.add(Triple("Blood Donor (${it.bloodGroup})", "${it.name} • ${it.villageName}", "services/blood")) }
                marketplace.filter { (wardFilter == 0 || it.wardNumber == wardFilter) && (q.isBlank() || it.title.contains(q, true) || it.description.contains(q, true)) }
                    .forEach { results.add(Triple("Marketplace • ৳${it.priceBdt}", it.title, "services/marketplace")) }
                marriage.filter { (wardFilter == 0 || it.wardNumber == wardFilter) && (q.isBlank() || it.displayName.contains(q, true) || it.education.contains(q, true) || it.occupation.contains(q, true)) }
                    .forEach { results.add(Triple("Matrimonial (${it.profileType})", "${it.displayName} • ${it.education}", "services/matrimonial")) }
                jobs.filter { q.isBlank() || it.title.contains(q, true) || it.organization.contains(q, true) }
                    .forEach { results.add(Triple("Job • ${it.organization}", it.title, "services/jobs/jobs")) }
                directory.filter {
                    (wardFilter == 0 || it.wardNumber == wardFilter) &&
                        (q.isBlank() || it.name.contains(q, true) || it.description.contains(q, true) || it.headOrContactName.contains(q, true) || it.extraNote.contains(q, true))
                }.forEach { entry ->
                    val route = when (entry.domain) {
                        "INSTITUTION" -> "services/directory/institutions"
                        "BUSINESS" -> "services/directory/businesses"
                        else -> "services/directory/agriculture"
                    }
                    val detailSuffix = if (entry.headOrContactName.isNotBlank()) " • ${entry.headOrContactName}" else ""
                    results.add(Triple(entry.domain, "${entry.name}$detailSuffix", route))
                }
                emergency.filter {
                    (wardFilter == 0 || it.wardNumber == wardFilter) &&
                        (q.isBlank() || it.name.contains(q, true) || it.profession.contains(q, true) || it.serviceType.contains(q, true))
                }.forEach {
                    val roleSuffix = if (it.profession.isNotBlank()) " • ${it.profession}" else ""
                    results.add(Triple("Emergency • ${it.serviceType}", "${it.name}$roleSuffix (${it.phone})", "services/directory/emergency"))
                }
                notices.filter {
                    (wardFilter == 0 || it.wardNumber == wardFilter) &&
                        (q.isBlank() || it.title.contains(q, true) || it.body.contains(q, true) || it.venue.contains(q, true) || it.organizerOrContact.contains(q, true))
                }.forEach {
                    val venueSuffix = if (it.venue.isNotBlank()) " • ${it.venue}" else ""
                    results.add(Triple("Notice • ${it.noticeType}", "${it.title}$venueSuffix", "services/directory/notices"))
                }
                results
            }

            if (matchedResults.isEmpty()) {
                EmptyCommunityState(
                    title = if (lang == AppLang.BN) "কোনো ফলাফল পাওয়া যায়নি" else "No matching results",
                    subtitle = if (lang == AppLang.BN) "অন্য শব্দ বা ওয়ার্ড দিয়ে অনুসন্ধান করুন।" else "Try another keyword or clear the ward filter.",
                    showIllustration = false
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(matchedResults.take(40)) { (badge, title, route) ->
                        Card(
                            modifier = Modifier.fillMaxWidth().clickable { onNavigate(route) },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(badge, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                Spacer(Modifier.height(2.dp))
                                Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }
    }
}
