package com.example.ui.screens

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
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MedicalServices
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.EmergencyContact
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.NonGovtDisclaimerBanner
import com.example.ui.components.WardSelectorDropdown

internal enum class EmergencyCategory(
    val code: String,
    val bn: String,
    val en: String,
    val icon: ImageVector
) {
    PERSON("PERSON", "গুরুত্বপূর্ণ ব্যক্তি", "Person", Icons.Filled.Person),
    OTHER("OTHER", "অন্যান্য ও প্রতিষ্ঠান", "Other / Institute", Icons.Filled.AccountBalance),
    AMBULANCE("AMBULANCE", "অ্যাম্বুলেন্স", "Ambulance", Icons.Filled.LocalHospital),
    HOSPITAL("HOSPITAL", "হাসপাতাল", "Hospital", Icons.Filled.LocalHospital),
    CLINIC("CLINIC", "ক্লিনিক", "Clinic", Icons.Filled.MedicalServices),
    DOCTOR("DOCTOR", "ডাক্তার", "Doctor", Icons.Filled.MedicalServices),
    PHARMACY("PHARMACY", "ফার্মেসি", "Pharmacy", Icons.Filled.Medication),
    BLOOD_BANK("BLOOD_BANK", "ব্লাড ব্যাংক", "Blood Bank", Icons.Filled.Bloodtype),
    FIRE_DISASTER("FIRE_DISASTER", "ফায়ার ও দুর্যোগ", "Fire & Disaster", Icons.Filled.LocalFireDepartment),
    HELPLINE("HELPLINE", "জরুরি হেল্পলাইন", "Helpline / Police", Icons.Filled.SupportAgent);

    fun label(lang: AppLang): String = if (lang == AppLang.BN) bn else en

    companion object {
        fun fromCode(code: String): EmergencyCategory =
            entries.firstOrNull { it.code == code } ?: OTHER
    }
}

private enum class EmergencyFilterTab(val bn: String, val en: String) {
    ALL("সকল", "All"),
    PERSON("ব্যক্তি", "Persons"),
    MEDICAL("চিকিৎসা", "Medical"),
    SAFETY("নিরাপত্তা ও ফায়ার", "Safety"),
    OTHER("প্রতিষ্ঠান ও অন্যান্য", "Other / Institute")
}

@Composable
private fun categoryToneColors(cat: EmergencyCategory): Pair<Color, Color> = when (cat) {
    EmergencyCategory.PERSON -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
    EmergencyCategory.OTHER -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    EmergencyCategory.PHARMACY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
}

@Composable
internal fun EmergencyContactsContent(
    lang: AppLang,
    contacts: List<EmergencyContact>,
    canManage: Boolean,
    onCall: (String) -> Unit,
    onEdit: (EmergencyContact) -> Unit,
    onDelete: (String) -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf(EmergencyFilterTab.ALL) }
    var wardFilter by remember { mutableIntStateOf(0) }
    var copiedId by remember { mutableStateOf<String?>(null) }

    val personsCount = remember(contacts) { contacts.count { it.serviceType == "PERSON" } }
    val institutesOtherCount = remember(contacts) { contacts.count { it.serviceType == "OTHER" } }
    val serviceCount = remember(contacts) { contacts.size - personsCount - institutesOtherCount }

    val filtered = remember(contacts, query, filterTab, wardFilter) {
        val q = query.trim()
        contacts.filter { item ->
            val matchesTab = when (filterTab) {
                EmergencyFilterTab.ALL -> true
                EmergencyFilterTab.PERSON -> item.serviceType == "PERSON"
                EmergencyFilterTab.MEDICAL -> item.serviceType in setOf(
                    "AMBULANCE", "HOSPITAL", "CLINIC", "DOCTOR", "PHARMACY", "BLOOD_BANK"
                )
                EmergencyFilterTab.SAFETY -> item.serviceType in setOf("FIRE_DISASTER", "HELPLINE")
                EmergencyFilterTab.OTHER -> item.serviceType == "OTHER"
            }
            val matchesWard = wardFilter == 0 || item.wardNumber == wardFilter || item.wardNumber == 0
            val matchesQuery = q.isBlank() ||
                item.name.contains(q, true) ||
                item.profession.contains(q, true) ||
                item.phone.contains(q, true) ||
                item.address.contains(q, true) ||
                EmergencyCategory.fromCode(item.serviceType).en.contains(q, true) ||
                EmergencyCategory.fromCode(item.serviceType).bn.contains(q, true)
            matchesTab && matchesWard && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            EmergencyHeroBanner(
                lang = lang,
                totalCount = contacts.size,
                personsCount = personsCount,
                institutesOtherCount = institutesOtherCount,
                servicesCount = serviceCount
            )
        }

        item {
            NonGovtDisclaimerBanner(lang = lang)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = {
                        Text(
                            if (lang == AppLang.BN) "নাম, পেশা, প্রতিষ্ঠান বা নম্বর খুঁজুন"
                            else "Search name, profession, institute, or phone..."
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emergency_search_input")
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(EmergencyFilterTab.entries) { tab ->
                        FilterChip(
                            selected = filterTab == tab,
                            onClick = { filterTab = tab },
                            label = { Text(if (lang == AppLang.BN) tab.bn else tab.en) },
                            modifier = Modifier.testTag("emergency_filter_${tab.name.lowercase()}")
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
            }
        }

        if (filtered.isEmpty()) {
            item {
                EmptyCommunityState(
                    title = if (lang == AppLang.BN) "কোনো জরুরি যোগাযোগ পাওয়া যায়নি" else "No matching emergency contacts",
                    subtitle = if (lang == AppLang.BN) {
                        "জরুরি সেবা, গুরুত্বপূর্ণ ব্যক্তি ও প্রতিষ্ঠানের নম্বর এখানে যুক্ত করা হয়।"
                    } else {
                        "Important persons, institutions, medical services & emergency numbers appear here."
                    },
                    showIllustration = false
                )
            }
        } else {
            items(filtered, key = { it.id }) { contact ->
                EmergencyContactCard(
                    contact = contact,
                    lang = lang,
                    canManage = canManage,
                    isCopied = copiedId == contact.id,
                    onCall = { onCall(contact.phone) },
                    onCopy = {
                        clipboard.setText(AnnotatedString(contact.phone))
                        copiedId = contact.id
                    },
                    onEdit = { onEdit(contact) },
                    onDelete = { onDelete(contact.id) }
                )
            }
        }
    }
}

@Composable
private fun EmergencyHeroBanner(
    lang: AppLang,
    totalCount: Int,
    personsCount: Int,
    institutesOtherCount: Int,
    servicesCount: Int
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.42f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (lang == AppLang.BN) {
                    "জরুরি সেবা, গুরুত্বপূর্ণ ব্যক্তি ও প্রতিষ্ঠান"
                } else {
                    "Emergency Services, Key Persons & Institutes"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EmergencyStatChip(
                    count = totalCount,
                    label = if (lang == AppLang.BN) "মোট নম্বর" else "Total",
                    modifier = Modifier.weight(1f)
                )
                EmergencyStatChip(
                    count = personsCount,
                    label = if (lang == AppLang.BN) "ব্যক্তি" else "Persons",
                    modifier = Modifier.weight(1f)
                )
                EmergencyStatChip(
                    count = servicesCount,
                    label = if (lang == AppLang.BN) "জরুরি সেবা" else "Services",
                    modifier = Modifier.weight(1f)
                )
                EmergencyStatChip(
                    count = institutesOtherCount,
                    label = if (lang == AppLang.BN) "প্রতিষ্ঠান" else "Institutes",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EmergencyStatChip(
    count: Int,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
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
private fun EmergencyContactCard(
    contact: EmergencyContact,
    lang: AppLang,
    canManage: Boolean,
    isCopied: Boolean,
    onCall: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val category = EmergencyCategory.fromCode(contact.serviceType)
    val (badgeBg, badgeTint) = categoryToneColors(category)

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                        Icon(
                            imageVector = category.icon,
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(20.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = badgeBg.copy(alpha = 0.7f)) {
                        Text(
                            text = category.label(lang),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (contact.wardNumber > 0) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = AppStrings.wardLabel(contact.wardNumber, lang),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
                if (canManage) {
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Emergency Contact")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(
                                Icons.Filled.Delete,
                                contentDescription = "Delete Emergency Contact",
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                if (contact.profession.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Work,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = contact.profession,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                if (contact.address.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = contact.address,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (contact.officialSourceNote.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Verified,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = contact.officialSourceNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onCall,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (category == EmergencyCategory.PERSON || category == EmergencyCategory.OTHER) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.error
                        }
                    ),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (lang == AppLang.BN) "কল করুন: ${contact.phone}" else "Call ${contact.phone}",
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                FilledTonalIconButton(onClick = onCopy) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = if (lang == AppLang.BN) "নম্বর কপি করুন" else "Copy phone number"
                    )
                }
                if (isCopied) {
                    Text(
                        text = if (lang == AppLang.BN) "কপি হয়েছে" else "Copied",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
internal fun EmergencyContactFormDialog(
    lang: AppLang,
    editing: EmergencyContact?,
    onDismiss: () -> Unit,
    onSave: (
        serviceType: String,
        name: String,
        profession: String,
        phone: String,
        address: String,
        wardNumber: Int,
        officialSourceNote: String
    ) -> Unit
) {
    var selectedCategory by remember(editing) {
        mutableStateOf(
            if (editing != null) EmergencyCategory.fromCode(editing.serviceType)
            else EmergencyCategory.PERSON
        )
    }
    var categoryDropdownExpanded by remember { mutableStateOf(false) }
    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var profession by remember(editing) { mutableStateOf(editing?.profession ?: "") }
    var phone by remember(editing) { mutableStateOf(editing?.phone ?: "") }
    var address by remember(editing) { mutableStateOf(editing?.address ?: "") }
    var ward by remember(editing) { mutableIntStateOf(editing?.wardNumber ?: 0) }
    var sourceNote by remember(editing) {
        mutableStateOf(editing?.officialSourceNote ?: "Community-verified contact")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editing == null) {
                    if (lang == AppLang.BN) "জরুরি যোগাযোগ / ব্যক্তি / প্রতিষ্ঠান যুক্ত করুন" else "Add Emergency Contact"
                } else {
                    if (lang == AppLang.BN) "জরুরি যোগাযোগ আপডেট করুন" else "Update Emergency Contact"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (lang == AppLang.BN) "মূল ধরন / শিরোনাম নির্বাচন করুন" else "Main Title / Category",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { categoryDropdownExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emergency_category_dropdown_btn")
                    ) {
                        Icon(
                            imageVector = selectedCategory.icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = selectedCategory.label(lang),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = categoryDropdownExpanded,
                        onDismissRequest = { categoryDropdownExpanded = false }
                    ) {
                        EmergencyCategory.entries.forEach { cat ->
                            DropdownMenuItem(
                                leadingIcon = {
                                    Icon(cat.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
                                text = { Text(cat.label(lang)) },
                                onClick = {
                                    selectedCategory = cat
                                    categoryDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = {
                        Text(
                            when (selectedCategory) {
                                EmergencyCategory.PERSON ->
                                    if (lang == AppLang.BN) "ব্যক্তির নাম" else "Person Name"
                                EmergencyCategory.OTHER ->
                                    if (lang == AppLang.BN) "প্রতিষ্ঠান বা সেবার নাম" else "Institute / Service Name"
                                else ->
                                    if (lang == AppLang.BN) "সেবা / ব্যক্তি / প্রতিষ্ঠানের নাম" else "Service / Institute / Person Name"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = profession,
                    onValueChange = { profession = it },
                    label = {
                        Text(
                            when (selectedCategory) {
                                EmergencyCategory.PERSON ->
                                    if (lang == AppLang.BN) "পেশা / পদবি (যেমন: ইউপি চেয়ারম্যান, মেম্বার, ইমাম)" else "Profession / Designation (e.g. UP Chairman, Officer)"
                                EmergencyCategory.OTHER ->
                                    if (lang == AppLang.BN) "প্রতিষ্ঠানের ধরন / ভূমিকা (যেমন: থানা, ভূমি অফিস, ব্যাংক)" else "Profession / Institute Type (e.g. Police Station, Bank)"
                                else ->
                                    if (lang == AppLang.BN) "পেশা / বিভাগ (ঐচ্ছিক)" else "Profession / Department (Optional)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emergency_profession_input")
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (lang == AppLang.BN) "ফোন / জরুরি নম্বর" else "Phone / Hotline Number") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text(if (lang == AppLang.BN) "ঠিকানা / অবস্থান" else "Address / Location") },
                    singleLine = true,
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
                    value = sourceNote,
                    onValueChange = { sourceNote = it },
                    label = { Text(if (lang == AppLang.BN) "উৎস বা সময়সূচী নোট" else "Source / Duty Hours Note") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedCategory.code,
                        name,
                        profession,
                        phone,
                        address,
                        ward,
                        sourceNote
                    )
                },
                enabled = name.isNotBlank() && phone.trim().length >= 3,
                modifier = Modifier.testTag("emergency_save_btn")
            ) {
                Text(AppStrings.save.get(lang))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(AppStrings.cancel.get(lang))
            }
        }
    )
}
