package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Logout
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.firebase.signOutUser
import com.example.data.model.AdminSession
import com.example.data.model.BlockedUser
import com.example.data.model.ResidentVerification
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.i18n.ThemeMode
import com.example.i18n.UserPrefs
import com.example.ui.components.NonGovtDisclaimerBanner
import com.example.ui.components.UiStateView
import com.example.ui.components.VerifiedResidentBadge
import com.example.ui.components.VillageSelectorField
import com.example.ui.components.WardSelectorDropdown

@Composable
fun ProfileScreen(
    lang: AppLang,
    prefs: UserPrefs,
    profileState: UiState<UserProfile?>,
    verificationState: UiState<ResidentVerification?>,
    adminSession: AdminSession,
    villages: List<Village>,
    blockedUsers: List<BlockedUser>,
    onLangChange: (AppLang) -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onUpdateProfile: (String, String, String, String, Int, String, String, String) -> Unit,
    onSubmitVerification: (String, Int, String, String, String, String) -> Unit,
    onUnblockUser: (String) -> Unit,
    onSubmitDeletionRequest: (String) -> Unit,
    onOpenAdminPanel: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var showEditProfile by remember { mutableStateOf(false) }
    var showVerificationDialog by remember { mutableStateOf(false) }
    var showDeletionDialog by remember { mutableStateOf(false) }

    UiStateView(state = profileState, lang = lang) { profile ->
        val verification = (verificationState as? UiState.Success)?.data

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile?.fullName ?: "Resident",
                                    style = MaterialTheme.typography.headlineSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = profile?.email ?: "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (profile?.verifiedResident == true) {
                                VerifiedResidentBadge(lang = lang)
                            }
                        }

                        if (profile != null) {
                            Text(
                                text = "${AppStrings.wardLabel(profile.wardNumber, lang)}${if (profile.villageName.isNotBlank()) " • ${profile.villageName}" else ""}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (profile.phone.isNotBlank()) Text("Phone: ${profile.phone}", style = MaterialTheme.typography.bodySmall)
                            if (profile.bio.isNotBlank()) Text(profile.bio, style = MaterialTheme.typography.bodyMedium)
                        }

                        Spacer(Modifier.height(4.dp))
                        OutlinedButton(onClick = { showEditProfile = true }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Filled.Edit, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(if (lang == AppLang.BN) "প্রোফাইল সম্পাদনা করুন" else "Edit Profile")
                        }
                    }
                }
            }

            if (adminSession.isAnyAdmin) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = if (adminSession.isOwner) {
                                    if (lang == AppLang.BN) "স্বত্বাধিকারী ও সুপার অ্যাডমিন" else "Sole Owner & Super Admin"
                                } else {
                                    "Admin Role: ${adminSession.adminAccount?.role ?: ""}"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Button(
                                onClick = onOpenAdminPanel,
                                modifier = Modifier.fillMaxWidth().testTag("open_admin_panel_button")
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text(if (lang == AppLang.BN) "অ্যাডমিন কন্ট্রোল প্যানেল খুলুন" else "Open Admin Control Panel")
                            }
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (lang == AppLang.BN) "বাসিন্দা যাচাইকরণ (Resident Verification)" else "Resident Verification",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        val statusText = verification?.status ?: profile?.verificationStatus ?: "NOT_SUBMITTED"
                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                            Text(
                                text = "Status: $statusText",
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (!verification?.reviewNote.isNullOrBlank()) {
                            Text("Review Note: ${verification?.reviewNote}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = AppStrings.verificationDisclaimer.get(lang),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (statusText != "APPROVED") {
                            Button(onClick = { showVerificationDialog = true }, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    if (statusText == "NOT_SUBMITTED") {
                                        if (lang == AppLang.BN) "যাচাইয়ের আবেদন করুন" else "Request Verification"
                                    } else {
                                        if (lang == AppLang.BN) "আবেদন পুনরায় জমা দিন" else "Update / Resubmit Request"
                                    }
                                )
                            }
                        }
                    }
                }
            }

            item {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(if (lang == AppLang.BN) "ভাষা ও থিম" else "Language & Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AppLang.entries.forEach { option ->
                                FilterChip(selected = prefs.lang == option, onClick = { onLangChange(option) }, label = { Text(option.label) })
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(selected = prefs.themeMode == mode, onClick = { onThemeChange(mode) }, label = { Text(mode.name) })
                            }
                        }
                    }
                }
            }

            if (blockedUsers.isNotEmpty()) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(if (lang == AppLang.BN) "ব্লক করা ব্যবহারকারী" else "Blocked Users", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            blockedUsers.forEach { b ->
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(b.blockedName, style = MaterialTheme.typography.bodyMedium)
                                    TextButton(onClick = { onUnblockUser(b.blockedUid) }) {
                                        Text(if (lang == AppLang.BN) "আনব্লক" else "Unblock")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                NonGovtDisclaimerBanner(lang = lang)
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { showDeletionDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.DeleteForever, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (lang == AppLang.BN) "অ্যাকাউন্ট মুছুন" else "Delete Account")
                    }
                    Button(
                        onClick = { signOutUser(credentialManager, scope) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary),
                        modifier = Modifier.weight(1f).testTag("sign_out_button")
                    ) {
                        Icon(Icons.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(if (lang == AppLang.BN) "লগআউট" else "Sign Out")
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }

        if (showEditProfile && profile != null) {
            EditProfileDialog(
                lang = lang,
                profile = profile,
                villages = villages,
                onDismiss = { showEditProfile = false },
                onSave = { name, phone, gender, dob, ward, village, address, bio ->
                    onUpdateProfile(name, phone, gender, dob, ward, village, address, bio)
                    showEditProfile = false
                }
            )
        }

        if (showVerificationDialog) {
            VerificationRequestDialog(
                lang = lang,
                defaultName = profile?.fullName ?: "",
                defaultWard = profile?.wardNumber?.takeIf { it in 1..9 } ?: 1,
                defaultVillage = profile?.villageName ?: "",
                villages = villages,
                onDismiss = { showVerificationDialog = false },
                onSubmit = { name, ward, village, address, idRef, note ->
                    onSubmitVerification(name, ward, village, address, idRef, note)
                    showVerificationDialog = false
                }
            )
        }

        if (showDeletionDialog) {
            var reason by remember { mutableStateOf("") }
            AlertDialog(
                onDismissRequest = { showDeletionDialog = false },
                title = { Text(if (lang == AppLang.BN) "অ্যাকাউন্ট মুছে ফেলার অনুরোধ" else "Account Deletion Request") },
                text = {
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it },
                        label = { Text(if (lang == AppLang.BN) "কারণ লিখুন" else "Reason") },
                        minLines = 2
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            onSubmitDeletionRequest(reason)
                            showDeletionDialog = false
                        },
                        enabled = reason.trim().length >= 3
                    ) { Text(AppStrings.submit.get(lang)) }
                },
                dismissButton = { TextButton(onClick = { showDeletionDialog = false }) { Text(AppStrings.cancel.get(lang)) } }
            )
        }
    }
}

@Composable
private fun EditProfileDialog(
    lang: AppLang,
    profile: UserProfile,
    villages: List<Village>,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, Int, String, String, String) -> Unit
) {
    var fullName by remember { mutableStateOf(profile.fullName) }
    var phone by remember { mutableStateOf(profile.phone) }
    var gender by remember { mutableStateOf(profile.gender) }
    var dob by remember { mutableStateOf(profile.dob) }
    var ward by remember { mutableIntStateOf(profile.wardNumber) }
    var village by remember { mutableStateOf(profile.villageName) }
    var address by remember { mutableStateOf(profile.address) }
    var bio by remember { mutableStateOf(profile.bio) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (lang == AppLang.BN) "প্রোফাইল সম্পাদনা" else "Edit Profile") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("MALE", "FEMALE", "OTHER").forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g) })
                    }
                }
                OutlinedTextField(value = dob, onValueChange = { dob = it }, label = { Text("Date of Birth") }, singleLine = true)
                WardSelectorDropdown(selectedWard = ward, includeAllOption = true, lang = lang, onSelect = { ward = it })
                VillageSelectorField(wardNumber = ward, villages = villages, selectedVillage = village, lang = lang, onVillageChange = { village = it })
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Address") }, singleLine = true)
                OutlinedTextField(value = bio, onValueChange = { bio = it }, label = { Text("Short Bio") }, minLines = 2)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(fullName, phone, gender, dob, ward, village, address, bio) },
                enabled = fullName.isNotBlank()
            ) { Text(AppStrings.save.get(lang)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) } }
    )
}

@Composable
private fun VerificationRequestDialog(
    lang: AppLang,
    defaultName: String,
    defaultWard: Int,
    defaultVillage: String,
    villages: List<Village>,
    onDismiss: () -> Unit,
    onSubmit: (String, Int, String, String, String, String) -> Unit
) {
    var name by remember { mutableStateOf(defaultName) }
    var ward by remember { mutableIntStateOf(defaultWard) }
    var village by remember { mutableStateOf(defaultVillage) }
    var address by remember { mutableStateOf("") }
    var idRef by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (lang == AppLang.BN) "বাসিন্দা যাচাইয়ের আবেদন" else "Resident Verification") },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (lang == AppLang.BN) "আপনার তথ্য সম্পূর্ণ গোপন রাখা হবে এবং শুধুমাত্র যাচাইয়ের কাজে ব্যবহৃত হবে।" else "Verification details are strictly private and visible only to authorized reviewers.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary
                )
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Full Name") }, singleLine = true)
                WardSelectorDropdown(selectedWard = ward, includeAllOption = false, lang = lang, onSelect = { ward = it })
                VillageSelectorField(wardNumber = ward, villages = villages, selectedVillage = village, lang = lang, onVillageChange = { village = it })
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Detailed Address / Para") }, minLines = 2)
                OutlinedTextField(value = idRef, onValueChange = { idRef = it }, label = { Text("NID / Birth Reg / Holding Ref (Private)") }, singleLine = true)
                OutlinedTextField(value = note, onValueChange = { note = it }, label = { Text("Additional Note (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(name, ward, village, address, idRef, note) },
                enabled = name.isNotBlank() && village.isNotBlank() && address.trim().length >= 3 && idRef.trim().length >= 3
            ) { Text(AppStrings.submit.get(lang)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) } }
    )
}
