package com.example.ui.screens

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.rememberDatePickerState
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
import androidx.compose.ui.unit.dp
import com.example.data.model.BLOOD_GROUPS
import com.example.data.model.BloodDonor
import com.example.data.model.BloodRequest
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private fun formatDonationDateUtc(utcMillis: Long): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    sdf.timeZone = TimeZone.getTimeZone("UTC")
    return sdf.format(Date(utcMillis))
}

private fun formatTodayLocalDonationDate(): String {
    val sdf = SimpleDateFormat("dd MMM yyyy", Locale.ENGLISH)
    return sdf.format(Date())
}

private fun parseDonationDateUtcMillis(dateStr: String): Long? {
    val trimmed = dateStr.trim()
    if (trimmed.isEmpty()) return null
    val patterns = listOf("dd MMM yyyy", "yyyy-MM-dd", "dd/MM/yyyy", "dd-MM-yyyy")
    for (pattern in patterns) {
        try {
            val sdf = SimpleDateFormat(pattern, Locale.ENGLISH)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.isLenient = false
            val parsed = sdf.parse(trimmed)
            if (parsed != null) return parsed.time
        } catch (_: Exception) {
        }
    }
    return null
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BloodScreen(
    lang: AppLang,
    currentUserId: String,
    profile: UserProfile?,
    villages: List<Village>,
    donorsState: UiState<List<BloodDonor>>,
    requestsState: UiState<List<BloodRequest>>,
    onBack: () -> Unit,
    onSaveDonor: (String, String, Int, String, String, Boolean, Boolean, Boolean, String) -> Unit,
    onCreateRequest: (String, String, String, Int, String, Int, String, String) -> Unit,
    onMarkFulfilled: (String) -> Unit,
    onReport: (String, String, String) -> Unit
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) }
    var groupFilter by remember { mutableStateOf("ALL") }
    var wardFilter by remember { mutableIntStateOf(0) }
    var villageSearch by remember { mutableStateOf("") }
    var showDonorDialog by remember { mutableStateOf(false) }
    var showRequestDialog by remember { mutableStateOf(false) }
    var reportDonor by remember { mutableStateOf<BloodDonor?>(null) }

    val existingDonor = remember(donorsState, currentUserId) {
        (donorsState as? UiState.Success)?.data?.firstOrNull { it.userId == currentUserId }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(AppStrings.svcBlood.get(lang)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showDonorDialog = true },
                        modifier = Modifier.testTag("open_donor_dialog_button")
                    ) {
                        Icon(
                            imageVector = if (existingDonor != null) Icons.Filled.Edit else Icons.Filled.VolunteerActivism,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            if (existingDonor != null) {
                                if (lang == AppLang.BN) "তথ্য / তারিখ আপডেট" else "Update Donor"
                            } else {
                                if (lang == AppLang.BN) "দাতা হন" else "Be Donor"
                            }
                        )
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
            TabRow(selectedTabIndex = tabIndex) {
                Tab(
                    selected = tabIndex == 0,
                    onClick = { tabIndex = 0 },
                    text = { Text(if (lang == AppLang.BN) "রক্তদাতা তালিকা" else "Blood Donors") }
                )
                Tab(
                    selected = tabIndex == 1,
                    onClick = { tabIndex = 1 },
                    text = { Text(if (lang == AppLang.BN) "জরুরি রক্তের অনুরোধ" else "Emergency Requests") }
                )
            }

            if (tabIndex == 0) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        item {
                            FilterChip(selected = groupFilter == "ALL", onClick = { groupFilter = "ALL" }, label = { Text("All") })
                        }
                        items(BLOOD_GROUPS) { bg ->
                            FilterChip(selected = groupFilter == bg, onClick = { groupFilter = bg }, label = { Text(bg) })
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WardSelectorDropdown(
                            selectedWard = wardFilter,
                            includeAllOption = true,
                            lang = lang,
                            onSelect = { wardFilter = it },
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = villageSearch,
                            onValueChange = { villageSearch = it },
                            placeholder = { Text(if (lang == AppLang.BN) "গ্রাম..." else "Village...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                UiStateView(state = donorsState, lang = lang) { donors ->
                    val filtered = donors.filter {
                        (groupFilter == "ALL" || it.bloodGroup == groupFilter) &&
                            (wardFilter == 0 || it.wardNumber == wardFilter) &&
                            (villageSearch.isBlank() || it.villageName.contains(villageSearch.trim(), ignoreCase = true))
                    }
                    if (filtered.isEmpty()) {
                        Box(Modifier.padding(16.dp)) {
                            EmptyCommunityState(
                                title = if (lang == AppLang.BN) "কোনো রক্তদাতা পাওয়া যায়নি" else "No blood donors matched",
                                subtitle = if (lang == AppLang.BN) "উপরের 'দাতা হন' বাটনে ট্যাপ করে নিবন্ধন করুন।" else "Tap 'Be Donor' above to volunteer.",
                                showIllustration = false
                            )
                        }
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(filtered, key = { it.id }) { donor ->
                                val isOwnCard = donor.userId == currentUserId
                                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = MaterialTheme.colorScheme.errorContainer
                                                ) {
                                                    Text(
                                                        text = donor.bloodGroup,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                        style = MaterialTheme.typography.titleMedium,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.error
                                                    )
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Column {
                                                    Text(donor.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                    Text(
                                                        text = "${AppStrings.wardLabel(donor.wardNumber, lang)} • ${donor.villageName}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(999.dp),
                                                color = if (donor.available) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                            ) {
                                                Text(
                                                    text = if (donor.available) (if (lang == AppLang.BN) "উপলব্ধ" else "Available") else (if (lang == AppLang.BN) "ব্যস্ত" else "Unavailable"),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            }
                                        }
                                        if (donor.lastDonationDate.isNotBlank()) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "${if (lang == AppLang.BN) "শেষ রক্তদান:" else "Last donated:"} ${donor.lastDonationDate}",
                                                style = MaterialTheme.typography.bodySmall
                                            )
                                        }
                                        Spacer(Modifier.height(8.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (donor.consentToShareContact && donor.contactPhone.isNotBlank()) {
                                                Button(onClick = {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${donor.contactPhone}")))
                                                }) {
                                                    Icon(Icons.Filled.Call, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(donor.contactPhone)
                                                }
                                            } else {
                                                Text(
                                                    text = if (lang == AppLang.BN) "দাতার সম্মতিতে নম্বর গোপন রাখা হয়েছে" else "Contact hidden per donor consent",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            if (isOwnCard) {
                                                OutlinedButton(
                                                    onClick = { showDonorDialog = true },
                                                    modifier = Modifier.testTag("edit_own_donor_button")
                                                ) {
                                                    Icon(Icons.Filled.CalendarMonth, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(if (lang == AppLang.BN) "তারিখ / তথ্য বদলান" else "Edit Date / Info")
                                                }
                                            } else {
                                                IconButton(onClick = { reportDonor = donor }) {
                                                    Icon(Icons.Filled.Flag, contentDescription = AppStrings.report.get(lang))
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
                Column(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Button(onClick = { showRequestDialog = true }) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (lang == AppLang.BN) "জরুরি রক্তের অনুরোধ" else "Post Blood Request")
                        }
                    }
                    UiStateView(state = requestsState, lang = lang) { requests ->
                        if (requests.isEmpty()) {
                            Box(Modifier.padding(16.dp)) {
                                EmptyCommunityState(
                                    title = if (lang == AppLang.BN) "বর্তমানে কোনো জরুরি রক্তের অনুরোধ নেই" else "No active blood requests",
                                    subtitle = if (lang == AppLang.BN) "প্রয়োজনে উপরের বাটন থেকে অনুরোধ পোস্ট করুন।" else "Tap above to post an emergency request.",
                                    showIllustration = false
                                )
                            }
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                items(requests, key = { it.id }) { req ->
                                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.4f))) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text("${req.bloodGroup} • ${req.unitsNeeded} bag(s)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                                Text(req.urgency, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                            }
                                            Text("${if (lang == AppLang.BN) "রোগী:" else "Patient:"} ${req.patientName}", style = MaterialTheme.typography.bodyMedium)
                                            Text("${req.hospitalOrLocation} (${AppStrings.wardLabel(req.wardNumber, lang)})", style = MaterialTheme.typography.bodySmall)
                                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Button(onClick = {
                                                    context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${req.contactPhone}")))
                                                }) {
                                                    Icon(Icons.Filled.Call, contentDescription = null)
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(req.contactPhone)
                                                }
                                                if (req.requesterId == currentUserId) {
                                                    OutlinedButton(onClick = { onMarkFulfilled(req.id) }) {
                                                        Icon(Icons.Filled.CheckCircle, contentDescription = null)
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (lang == AppLang.BN) "সম্পন্ন" else "Fulfilled")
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
    }

    if (showDonorDialog) {
        DonorRegistrationDialog(
            lang = lang,
            profile = profile,
            existingDonor = existingDonor,
            villages = villages,
            onDismiss = { showDonorDialog = false },
            onSave = { name, bg, ward, village, lastDate, avail, listed, consent, phone ->
                onSaveDonor(name, bg, ward, village, lastDate, avail, listed, consent, phone)
                showDonorDialog = false
            }
        )
    }

    if (showRequestDialog) {
        BloodRequestDialog(
            lang = lang,
            requesterName = profile?.fullName ?: "Resident",
            defaultWard = profile?.wardNumber?.takeIf { it in 1..9 } ?: 1,
            onDismiss = { showRequestDialog = false },
            onSubmit = { patient, bg, units, location, ward, phone, urgency ->
                onCreateRequest(profile?.fullName ?: "Resident", patient, bg, units, location, ward, phone, urgency)
                showRequestDialog = false
            }
        )
    }

    if (reportDonor != null) {
        ReportContentDialog(
            lang = lang,
            onDismiss = { reportDonor = null },
            onSubmit = { reason ->
                reportDonor?.let { onReport("DONOR", it.id, reason) }
                reportDonor = null
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DonorRegistrationDialog(
    lang: AppLang,
    profile: UserProfile?,
    existingDonor: BloodDonor?,
    villages: List<Village>,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, String, String, Boolean, Boolean, Boolean, String) -> Unit
) {
    var name by remember(existingDonor, profile) {
        mutableStateOf(existingDonor?.name ?: profile?.fullName ?: "")
    }
    var bloodGroup by remember(existingDonor) {
        mutableStateOf(existingDonor?.bloodGroup?.takeIf { it in BLOOD_GROUPS } ?: "O+")
    }
    var ward by remember(existingDonor, profile) {
        mutableIntStateOf(
            existingDonor?.wardNumber?.takeIf { it in 1..9 }
                ?: profile?.wardNumber?.takeIf { it in 1..9 }
                ?: 1
        )
    }
    var village by remember(existingDonor, profile) {
        mutableStateOf(existingDonor?.villageName ?: profile?.villageName ?: "")
    }
    var lastDonation by remember(existingDonor) {
        mutableStateOf(existingDonor?.lastDonationDate ?: "")
    }
    var available by remember(existingDonor) {
        mutableStateOf(existingDonor?.available ?: true)
    }
    var listed by remember(existingDonor) {
        mutableStateOf(existingDonor?.listed ?: true)
    }
    var consent by remember(existingDonor) {
        mutableStateOf(existingDonor?.consentToShareContact ?: false)
    }
    var phone by remember(existingDonor, profile) {
        mutableStateOf(existingDonor?.contactPhone?.ifBlank { profile?.phone ?: "" } ?: profile?.phone ?: "")
    }
    var bgMenu by remember { mutableStateOf(false) }
    var showDatePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (lang == AppLang.BN) "রক্তদাতা নিবন্ধন ও তারিখ আপডেট" else "Blood Donor Profile & Date") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(if (lang == AppLang.BN) "নাম" else "Name") },
                    singleLine = true
                )
                Box {
                    OutlinedButton(onClick = { bgMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("${if (lang == AppLang.BN) "রক্তের গ্রুপ" else "Blood Group"}: $bloodGroup")
                    }
                    DropdownMenu(expanded = bgMenu, onDismissRequest = { bgMenu = false }) {
                        BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { bloodGroup = bg; bgMenu = false })
                        }
                    }
                }
                WardSelectorDropdown(selectedWard = ward, includeAllOption = false, lang = lang, onSelect = { ward = it })
                VillageSelectorField(wardNumber = ward, villages = villages, selectedVillage = village, lang = lang, onVillageChange = { village = it })

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = lastDonation,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(if (lang == AppLang.BN) "শেষ রক্তদানের তারিখ" else "Last Donation Date") },
                        placeholder = { Text(if (lang == AppLang.BN) "তারিখ নির্বাচন করুন" else "Tap to select date") },
                        leadingIcon = {
                            IconButton(onClick = { showDatePicker = true }) {
                                Icon(Icons.Filled.CalendarMonth, contentDescription = "Pick Date")
                            }
                        },
                        trailingIcon = {
                            if (lastDonation.isNotBlank()) {
                                IconButton(
                                    onClick = { lastDonation = "" },
                                    modifier = Modifier.testTag("clear_donation_date_button")
                                ) {
                                    Icon(Icons.Filled.Clear, contentDescription = "Clear Date")
                                }
                            }
                        },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("donation_date_field")
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(end = if (lastDonation.isNotBlank()) 48.dp else 0.dp)
                            .clickable { showDatePicker = true }
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = { showDatePicker = true },
                        label = { Text(if (lang == AppLang.BN) "ক্যালেন্ডার থেকে বাছুন" else "Pick Date") },
                        leadingIcon = { Icon(Icons.Filled.CalendarMonth, contentDescription = null) },
                        modifier = Modifier.testTag("pick_donation_date_chip")
                    )
                    AssistChip(
                        onClick = { lastDonation = formatTodayLocalDonationDate() },
                        label = { Text(if (lang == AppLang.BN) "আজকের তারিখ" else "Today") },
                        leadingIcon = { Icon(Icons.Filled.Today, contentDescription = null) },
                        modifier = Modifier.testTag("today_donation_date_chip")
                    )
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (lang == AppLang.BN) "রক্তদানে প্রস্তুত" else "Available to donate")
                    Switch(checked = available, onCheckedChange = { available = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (lang == AppLang.BN) "তালিকায় প্রদর্শন করুন" else "Show in donor directory")
                    Switch(checked = listed, onCheckedChange = { listed = it })
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(if (lang == AppLang.BN) "ফোন নম্বর প্রকাশের সম্মতি" else "Consent to share phone")
                    Switch(checked = consent, onCheckedChange = { consent = it })
                }
                if (consent) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text(if (lang == AppLang.BN) "যোগাযোগ নম্বর" else "Contact Number") },
                        singleLine = true
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, bloodGroup, ward, village, lastDonation, available, listed, consent, phone) },
                enabled = name.isNotBlank() && (!consent || phone.isNotBlank()),
                modifier = Modifier.testTag("save_donor_button")
            ) { Text(AppStrings.save.get(lang)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) } }
    )

    if (showDatePicker) {
        val initialMillis = remember(lastDonation) {
            parseDonationDateUtcMillis(lastDonation) ?: System.currentTimeMillis()
        }
        val datePickerState = rememberDatePickerState(
            initialSelectedDateMillis = initialMillis,
            selectableDates = object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                    return utcTimeMillis <= System.currentTimeMillis()
                }
            }
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                Button(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { millis ->
                            lastDonation = formatDonationDateUtc(millis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text(if (lang == AppLang.BN) "নির্বাচন করুন" else "Select")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(AppStrings.cancel.get(lang))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }
}

@Composable
private fun BloodRequestDialog(
    lang: AppLang,
    requesterName: String,
    defaultWard: Int,
    onDismiss: () -> Unit,
    onSubmit: (String, String, Int, String, Int, String, String) -> Unit
) {
    var patient by remember { mutableStateOf("") }
    var bloodGroup by remember { mutableStateOf("O+") }
    var units by remember { mutableStateOf("1") }
    var location by remember { mutableStateOf("") }
    var ward by remember { mutableIntStateOf(defaultWard) }
    var phone by remember { mutableStateOf("") }
    var urgency by remember { mutableStateOf("URGENT") }
    var bgMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (lang == AppLang.BN) "জরুরি রক্তের অনুরোধ" else "Emergency Blood Request") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = patient, onValueChange = { patient = it }, label = { Text(if (lang == AppLang.BN) "রোগীর নাম" else "Patient Name") }, singleLine = true)
                Box {
                    OutlinedButton(onClick = { bgMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("Blood Group: $bloodGroup")
                    }
                    DropdownMenu(expanded = bgMenu, onDismissRequest = { bgMenu = false }) {
                        BLOOD_GROUPS.forEach { bg ->
                            DropdownMenuItem(text = { Text(bg) }, onClick = { bloodGroup = bg; bgMenu = false })
                        }
                    }
                }
                OutlinedTextField(value = units, onValueChange = { units = it.filter { ch -> ch.isDigit() } }, label = { Text(if (lang == AppLang.BN) "ব্যাগ সংখ্যা" else "Units Needed") }, singleLine = true)
                OutlinedTextField(value = location, onValueChange = { location = it }, label = { Text(if (lang == AppLang.BN) "হাসপাতাল / স্থান" else "Hospital / Location") }, singleLine = true)
                WardSelectorDropdown(selectedWard = ward, includeAllOption = false, lang = lang, onSelect = { ward = it })
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(if (lang == AppLang.BN) "যোগাযোগ নম্বর" else "Contact Phone") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("CRITICAL", "URGENT", "NORMAL").forEach { u ->
                        FilterChip(selected = urgency == u, onClick = { urgency = u }, label = { Text(u) })
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(patient, bloodGroup, units.toIntOrNull() ?: 1, location, ward, phone, urgency) },
                enabled = patient.isNotBlank() && location.isNotBlank() && phone.length >= 5
            ) { Text(AppStrings.submit.get(lang)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) } }
    )
}
