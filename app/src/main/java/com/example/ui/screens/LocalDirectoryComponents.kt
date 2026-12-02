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
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Grass
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Spa
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Water
import androidx.compose.material.icons.filled.WaterDrop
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
import com.example.data.model.LocalDirectoryEntry
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.WardSelectorDropdown

internal data class DirectorySubCategorySpec(
    val code: String,
    val bn: String,
    val en: String,
    val icon: ImageVector
) {
    fun label(lang: AppLang): String = if (lang == AppLang.BN) bn else en
}

private val institutionCategories = listOf(
    DirectorySubCategorySpec("SCHOOL", "স্কুল / প্রাথমিক ও উচ্চ বিদ্যালয়", "Primary / High School", Icons.Filled.School),
    DirectorySubCategorySpec("COLLEGE_MADRASA", "কলেজ / মাদ্রাসা", "College / Madrasa", Icons.Filled.MenuBook),
    DirectorySubCategorySpec("MOSQUE_TEMPLE", "মসজিদ / মন্দির / ধর্মীয় প্রতিষ্ঠান", "Mosque / Temple / Religious", Icons.Filled.AccountBalance),
    DirectorySubCategorySpec("GOVT_OFFICE", "ইউনিয়ন / সরকারি অফিস", "Union / Govt Office", Icons.Filled.LocationCity),
    DirectorySubCategorySpec("HEALTH_CENTER", "স্বাস্থ্য কেন্দ্র / ক্লিনিক", "Health Center / Clinic", Icons.Filled.LocalHospital),
    DirectorySubCategorySpec("BANK_POST", "ব্যাংক / পোস্ট অফিস / এনজিও", "Bank / Post Office / NGO", Icons.Filled.AccountBalance),
    DirectorySubCategorySpec("CLUB_LIBRARY", "ক্লাব / পাঠাগার / সংগঠন", "Club / Library / Youth Org", Icons.Filled.Groups)
)

private val businessCategories = listOf(
    DirectorySubCategorySpec("GROCERY_BAZAR", "মুদি দোকান ও বাজার", "Grocery & Daily Needs", Icons.Filled.Storefront),
    DirectorySubCategorySpec("PHARMACY_HEALTH", "ফার্মেসি ও ডায়াগনস্টিক", "Pharmacy & Diagnostic", Icons.Filled.Medication),
    DirectorySubCategorySpec("AGRO_HARDWARE", "সার, বীজ ও হার্ডওয়্যার", "Agro Inputs & Hardware", Icons.Filled.Hardware),
    DirectorySubCategorySpec("ELECTRONICS_MOBILE", "মোবাইল, ইলেকট্রনিক্স ও বিকাশ", "Mobile, Electronics & bKash", Icons.Filled.PhoneAndroid),
    DirectorySubCategorySpec("TAILOR_SALON", "টেইলার্স, সেলুন ও সেবা", "Tailor, Salon & Services", Icons.Filled.ContentCut),
    DirectorySubCategorySpec("RESTAURANT_TEA", "হোটেল, মিষ্টি ও চা স্টল", "Restaurant, Sweets & Tea", Icons.Filled.Restaurant),
    DirectorySubCategorySpec("WORKSHOP_TRANSPORT", "ওয়ার্কশপ, গ্যারেজ ও পরিবহন", "Workshop & Transport", Icons.Filled.Build),
    DirectorySubCategorySpec("OTHER_BUSINESS", "অন্যান্য ব্যবসা প্রতিষ্ঠান", "Other Business", Icons.Filled.Business)
)

private val agricultureCategories = listOf(
    DirectorySubCategorySpec("CROP_ADVICE", "ফসল ও মৌসুমি পরামর্শ", "Crop & Seasonal Advisory", Icons.Filled.Spa),
    DirectorySubCategorySpec("FERTILIZER_SEED", "সার, বীজ ও কীটনাশক ডিলার", "Seed, Fertilizer & Pesticide", Icons.Filled.Grass),
    DirectorySubCategorySpec("IRRIGATION_MACHINERY", "সেচ, গভীর নলকূপ ও যন্ত্রপাতি", "Irrigation & Machinery", Icons.Filled.WaterDrop),
    DirectorySubCategorySpec("LIVESTOCK_VET", "পশুপালন ও প্রাণিসম্পদ চিকিৎসা", "Livestock & Vet Support", Icons.Filled.Pets),
    DirectorySubCategorySpec("FISHERIES", "মৎস্য চাষ ও হ্যাচারি", "Fisheries & Hatchery", Icons.Filled.Water),
    DirectorySubCategorySpec("MARKET_PRICE_BUYER", "কৃষিপণ্যের দর ও আড়ত", "Crop Market & Buyers", Icons.Filled.Storefront),
    DirectorySubCategorySpec("AGRI_OFFICER", "কৃষি কর্মকর্তা ও সরকারি সহায়তা", "Agri Officer & Govt Support", Icons.Filled.Agriculture)
)

private fun categoriesForDomain(domain: String): List<DirectorySubCategorySpec> = when (domain) {
    "INSTITUTION" -> institutionCategories
    "BUSINESS" -> businessCategories
    else -> agricultureCategories
}

private fun resolveSubCategory(domain: String, raw: String): DirectorySubCategorySpec {
    val list = categoriesForDomain(domain)
    list.firstOrNull { it.code.equals(raw, ignoreCase = true) }?.let { return it }
    val low = raw.lowercase()
    return when (domain) {
        "INSTITUTION" -> when {
            "school" in low || "স্কুল" in low || "বিদ্যালয়" in low -> list[0]
            "college" in low || "madrasa" in low || "মাদ্রাসা" in low || "কলেজ" in low -> list[1]
            "mosque" in low || "temple" in low || "মসজিদ" in low || "মন্দির" in low -> list[2]
            "office" in low || "parishad" in low || "অফিস" in low -> list[3]
            "health" in low || "clinic" in low || "ক্লিনিক" in low -> list[4]
            "bank" in low || "post" in low || "ngo" in low -> list[5]
            "club" in low || "library" in low || "পাঠাগার" in low -> list[6]
            else -> DirectorySubCategorySpec(raw, raw.ifBlank { "প্রতিষ্ঠান" }, raw.ifBlank { "Institution" }, Icons.Filled.School)
        }
        "BUSINESS" -> when {
            "grocery" in low || "shop" in low || "bazar" in low || "মুদি" in low || "দোকান" in low -> list[0]
            "pharmacy" in low || "medicine" in low || "ফার্মেসি" in low -> list[1]
            "hardware" in low || "agro" in low || "সার" in low -> list[2]
            "mobile" in low || "electronic" in low || "bkash" in low -> list[3]
            "tailor" in low || "salon" in low -> list[4]
            "hotel" in low || "tea" in low || "restaurant" in low -> list[5]
            "workshop" in low || "garage" in low || "transport" in low -> list[6]
            else -> DirectorySubCategorySpec(raw, raw.ifBlank { "ব্যবসা" }, raw.ifBlank { "Business" }, Icons.Filled.Business)
        }
        else -> when {
            "crop" in low || "advice" in low || "farming" in low || "ফসল" in low -> list[0]
            "seed" in low || "fertilizer" in low || "সার" in low || "বীজ" in low -> list[1]
            "irrigat" in low || "machin" in low || "সেচ" in low -> list[2]
            "livestock" in low || "vet" in low || "পশু" in low -> list[3]
            "fish" in low || "মৎস্য" in low -> list[4]
            "price" in low || "market" in low || "বাজার" in low -> list[5]
            "officer" in low || "কৃষি" in low -> list[6]
            else -> DirectorySubCategorySpec(raw, raw.ifBlank { "কৃষি তথ্য" }, raw.ifBlank { "Agriculture" }, Icons.Filled.Agriculture)
        }
    }
}

@Composable
private fun domainToneColors(domain: String): Pair<Color, Color> = when (domain) {
    "INSTITUTION" -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    "BUSINESS" -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
    else -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
}

@Composable
internal fun LocalDirectorySectionContent(
    section: DirectorySection,
    lang: AppLang,
    allEntries: List<LocalDirectoryEntry>,
    canManage: Boolean,
    onCall: (String) -> Unit,
    onEdit: (LocalDirectoryEntry) -> Unit,
    onDelete: (String) -> Unit
) {
    val domain = section.domain ?: "INSTITUTION"
    val domainItems = remember(allEntries, domain) { allEntries.filter { it.domain == domain } }
    val categories = remember(domain) { categoriesForDomain(domain) }

    val clipboard = LocalClipboardManager.current
    var query by remember(domain) { mutableStateOf("") }
    var selectedCatCode by remember(domain) { mutableStateOf("ALL") }
    var wardFilter by remember(domain) { mutableIntStateOf(0) }
    var copiedId by remember { mutableStateOf<String?>(null) }

    val filtered = remember(domainItems, query, selectedCatCode, wardFilter) {
        val q = query.trim()
        domainItems.filter { entry ->
            val resolved = resolveSubCategory(domain, entry.subCategory)
            val matchesCat = selectedCatCode == "ALL" || resolved.code == selectedCatCode
            val matchesWard = wardFilter == 0 || entry.wardNumber == wardFilter || entry.wardNumber == 0
            val matchesQuery = q.isBlank() ||
                entry.name.contains(q, true) ||
                entry.description.contains(q, true) ||
                entry.subCategory.contains(q, true) ||
                resolved.bn.contains(q, true) ||
                resolved.en.contains(q, true) ||
                entry.headOrContactName.contains(q, true) ||
                entry.hoursOrSeason.contains(q, true) ||
                entry.extraNote.contains(q, true) ||
                entry.villageName.contains(q, true) ||
                entry.contactPhone.contains(q, true)
            matchesCat && matchesWard && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            DomainDirectoryHeroBanner(domain = domain, lang = lang, items = domainItems)
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = {
                        Text(
                            when (domain) {
                                "INSTITUTION" ->
                                    if (lang == AppLang.BN) "প্রতিষ্ঠানের নাম, প্রধান, গ্রাম বা সেবা খুঁজুন"
                                    else "Search school, mosque, head teacher, village..."
                                "BUSINESS" ->
                                    if (lang == AppLang.BN) "দোকান, মালিক, পণ্য, বাজার বা নম্বর খুঁজুন"
                                    else "Search shop, owner, goods, bazar, phone..."
                                else ->
                                    if (lang == AppLang.BN) "ফসল, সার, বীজ, পশুপালন বা পরামর্শ খুঁজুন"
                                    else "Search crop, fertilizer, vet, fisheries, advice..."
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("directory_search_input_${domain.lowercase()}")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = selectedCatCode == "ALL",
                            onClick = { selectedCatCode = "ALL" },
                            label = { Text(if (lang == AppLang.BN) "সকল" else "All") },
                            modifier = Modifier.testTag("directory_filter_all")
                        )
                    }
                    items(categories) { spec ->
                        FilterChip(
                            selected = selectedCatCode == spec.code,
                            onClick = { selectedCatCode = spec.code },
                            leadingIcon = {
                                Icon(spec.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                            },
                            label = { Text(spec.label(lang)) },
                            modifier = Modifier.testTag("directory_filter_${spec.code.lowercase()}")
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
                val (emptyTitle, emptySubtitle) = when (domain) {
                    "INSTITUTION" -> Pair(
                        if (lang == AppLang.BN) "কোনো স্থানীয় প্রতিষ্ঠান পাওয়া যায়নি" else "No local institutions found",
                        if (lang == AppLang.BN) "স্কুল, কলেজ, মাদ্রাসা, মসজিদ, মন্দির ও ইউনিয়ন অফিসের তথ্য এখানে দেখা যাবে।" else "Schools, colleges, madrasas, mosques, offices, and clinics appear here."
                    )
                    "BUSINESS" -> Pair(
                        if (lang == AppLang.BN) "কোনো ব্যবসা প্রতিষ্ঠান পাওয়া যায়নি" else "No local businesses found",
                        if (lang == AppLang.BN) "স্থানীয় দোকান, ফার্মেসি, বাজার, বিকাশ এজেন্ট ও সেবার তথ্য এখানে যুক্ত হবে।" else "Local shops, pharmacies, bazar traders, and repair services appear here."
                    )
                    else -> Pair(
                        if (lang == AppLang.BN) "কোনো কৃষি তথ্য পাওয়া যায়নি" else "No agriculture updates found",
                        if (lang == AppLang.BN) "মৌসুমি চাষাবাদ, সার-বীজ ডিলার, সেচ, পশুপালন ও মৎস্য পরামর্শ এখানে যুক্ত হবে।" else "Crop guidance, seed/fertilizer dealers, irrigation, livestock & fisheries appear here."
                    )
                }
                EmptyCommunityState(
                    title = emptyTitle,
                    subtitle = emptySubtitle,
                    showIllustration = false
                )
            }
        } else {
            items(filtered, key = { it.id }) { entry ->
                LocalDirectoryCard(
                    entry = entry,
                    lang = lang,
                    canManage = canManage,
                    isCopied = copiedId == entry.id,
                    onCall = { onCall(entry.contactPhone) },
                    onCopy = {
                        clipboard.setText(AnnotatedString(entry.contactPhone))
                        copiedId = entry.id
                    },
                    onEdit = { onEdit(entry) },
                    onDelete = { onDelete(entry.id) }
                )
            }
        }
    }
}

@Composable
private fun DomainDirectoryHeroBanner(
    domain: String,
    lang: AppLang,
    items: List<LocalDirectoryEntry>
) {
    val (bg, tint) = domainToneColors(domain)
    val resolvedCats = remember(items, domain) { items.map { resolveSubCategory(domain, it.subCategory).code } }

    val heading = when (domain) {
        "INSTITUTION" ->
            if (lang == AppLang.BN) "শিক্ষা, ধর্মীয় ও জনসেবামূলক প্রতিষ্ঠান"
            else "Local Institutions & Public Centers"
        "BUSINESS" ->
            if (lang == AppLang.BN) "স্থানীয় বাজার, দোকান ও সেবা প্রতিষ্ঠান"
            else "Local Businesses, Markets & Trades"
        else ->
            if (lang == AppLang.BN) "কৃষি পরামর্শ, উপকরণ ও প্রাণিসম্পদ সহায়তা"
            else "Agriculture, Seeds, Irrigation & Livestock"
    }

    val stats: List<Pair<Int, String>> = when (domain) {
        "INSTITUTION" -> listOf(
            items.size to (if (lang == AppLang.BN) "মোট" else "Total"),
            resolvedCats.count { it == "SCHOOL" || it == "COLLEGE_MADRASA" } to (if (lang == AppLang.BN) "শিক্ষা" else "Edu"),
            resolvedCats.count { it == "MOSQUE_TEMPLE" } to (if (lang == AppLang.BN) "ধর্মীয়" else "Religious"),
            resolvedCats.count { it in setOf("GOVT_OFFICE", "HEALTH_CENTER", "BANK_POST", "CLUB_LIBRARY") } to (if (lang == AppLang.BN) "অফিস/অন্যান্য" else "Public")
        )
        "BUSINESS" -> listOf(
            items.size to (if (lang == AppLang.BN) "মোট" else "Total"),
            resolvedCats.count { it == "GROCERY_BAZAR" || it == "RESTAURANT_TEA" } to (if (lang == AppLang.BN) "বাজার/খাদ্য" else "Bazar"),
            resolvedCats.count { it == "PHARMACY_HEALTH" || it == "AGRO_HARDWARE" } to (if (lang == AppLang.BN) "ওষুধ/কৃষি" else "Health/Agro"),
            resolvedCats.count { it in setOf("ELECTRONICS_MOBILE", "TAILOR_SALON", "WORKSHOP_TRANSPORT", "OTHER_BUSINESS") } to (if (lang == AppLang.BN) "সেবা" else "Services")
        )
        else -> listOf(
            items.size to (if (lang == AppLang.BN) "মোট" else "Total"),
            resolvedCats.count { it == "CROP_ADVICE" || it == "AGRI_OFFICER" } to (if (lang == AppLang.BN) "পরামর্শ" else "Advisory"),
            resolvedCats.count { it == "FERTILIZER_SEED" || it == "IRRIGATION_MACHINERY" || it == "MARKET_PRICE_BUYER" } to (if (lang == AppLang.BN) "বীজ/সেচ" else "Inputs"),
            resolvedCats.count { it == "LIVESTOCK_VET" || it == "FISHERIES" } to (if (lang == AppLang.BN) "পশু/মৎস্য" else "Vet/Fish")
        )
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = bg.copy(alpha = 0.48f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = heading,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                stats.forEach { (count, label) ->
                    Surface(
                        modifier = Modifier.weight(1f),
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
                                color = tint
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
            }
        }
    }
}

@Composable
private fun LocalDirectoryCard(
    entry: LocalDirectoryEntry,
    lang: AppLang,
    canManage: Boolean,
    isCopied: Boolean,
    onCall: () -> Unit,
    onCopy: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val subSpec = resolveSubCategory(entry.domain, entry.subCategory)
    val (badgeBg, badgeTint) = domainToneColors(entry.domain)

    val headPrefix = when (entry.domain) {
        "INSTITUTION" -> if (lang == AppLang.BN) "প্রধান / দায়িত্বপ্রাপ্ত: " else "Head / In-charge: "
        "BUSINESS" -> if (lang == AppLang.BN) "স্বত্বাধিকারী: " else "Proprietor: "
        else -> if (lang == AppLang.BN) "ফসল / বিশেষজ্ঞ: " else "Crop / Specialist: "
    }
    val hoursPrefix = when (entry.domain) {
        "INSTITUTION" -> if (lang == AppLang.BN) "সময়সূচী: " else "Hours: "
        "BUSINESS" -> if (lang == AppLang.BN) "খোলা ও হাটবার: " else "Hours / Haat: "
        else -> if (lang == AppLang.BN) "মৌসুম / সময়: " else "Season / Timing: "
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                            imageVector = subSpec.icon,
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(20.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = badgeBg.copy(alpha = 0.72f)) {
                        Text(
                            text = subSpec.label(lang),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Text(
                            text = AppStrings.wardLabel(entry.wardNumber, lang),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }

                if (canManage) {
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Entry")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Entry", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Text(
                text = entry.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (entry.headOrContactName.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Person, contentDescription = null, modifier = Modifier.size(15.dp), tint = badgeTint)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$headPrefix${entry.headOrContactName}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeTint
                    )
                }
            }

            if (entry.hoursOrSeason.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Schedule, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "$hoursPrefix${entry.hoursOrSeason}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = entry.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (entry.extraNote.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = badgeBg.copy(alpha = 0.35f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(15.dp), tint = badgeTint)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = entry.extraNote,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (entry.villageName.isNotBlank() || entry.wardNumber > 0) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = buildString {
                            append(AppStrings.wardLabel(entry.wardNumber, lang))
                            if (entry.villageName.isNotBlank()) {
                                append(" • ${entry.villageName}")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (entry.contactPhone.isNotBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onCall,
                        colors = ButtonDefaults.buttonColors(containerColor = badgeTint),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (lang == AppLang.BN) "কল করুন: ${entry.contactPhone}" else "Call ${entry.contactPhone}",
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
                            color = badgeTint,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun LocalDirectoryFormDialog(
    lang: AppLang,
    domain: String,
    editing: LocalDirectoryEntry?,
    onDismiss: () -> Unit,
    onSave: (
        domain: String,
        subCategory: String,
        name: String,
        description: String,
        wardNumber: Int,
        villageName: String,
        contactPhone: String,
        headOrContactName: String,
        hoursOrSeason: String,
        extraNote: String
    ) -> Unit
) {
    val categories = remember(domain) { categoriesForDomain(domain) }
    var selectedSpec by remember(editing, domain) {
        mutableStateOf(
            if (editing != null) resolveSubCategory(domain, editing.subCategory)
            else categories.first()
        )
    }
    var dropdownExpanded by remember { mutableStateOf(false) }

    var name by remember(editing) { mutableStateOf(editing?.name ?: "") }
    var headOrContact by remember(editing) { mutableStateOf(editing?.headOrContactName ?: "") }
    var hoursOrSeason by remember(editing) { mutableStateOf(editing?.hoursOrSeason ?: "") }
    var description by remember(editing) { mutableStateOf(editing?.description ?: "") }
    var extraNote by remember(editing) { mutableStateOf(editing?.extraNote ?: "") }
    var ward by remember(editing) { mutableIntStateOf(editing?.wardNumber ?: 0) }
    var village by remember(editing) { mutableStateOf(editing?.villageName ?: "") }
    var phone by remember(editing) { mutableStateOf(editing?.contactPhone ?: "") }

    val dialogTitle = when (domain) {
        "INSTITUTION" ->
            if (editing == null) (if (lang == AppLang.BN) "স্থানীয় প্রতিষ্ঠান যুক্ত করুন" else "Add Local Institution")
            else (if (lang == AppLang.BN) "প্রতিষ্ঠানের তথ্য আপডেট করুন" else "Update Institution")
        "BUSINESS" ->
            if (editing == null) (if (lang == AppLang.BN) "স্থানীয় ব্যবসা যুক্ত করুন" else "Add Local Business")
            else (if (lang == AppLang.BN) "ব্যবসার তথ্য আপডেট করুন" else "Update Business")
        else ->
            if (editing == null) (if (lang == AppLang.BN) "কৃষি তথ্য / পরামর্শ যুক্ত করুন" else "Add Agriculture Info")
            else (if (lang == AppLang.BN) "কৃষি তথ্য আপডেট করুন" else "Update Agriculture Info")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(dialogTitle) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = when (domain) {
                        "INSTITUTION" -> if (lang == AppLang.BN) "প্রতিষ্ঠানের ধরন নির্বাচন করুন" else "Institution Type"
                        "BUSINESS" -> if (lang == AppLang.BN) "ব্যবসার ধরন নির্বাচন করুন" else "Business Category"
                        else -> if (lang == AppLang.BN) "কৃষি বিভাগ নির্বাচন করুন" else "Agriculture Category"
                    },
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { dropdownExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("directory_category_dropdown_btn")
                    ) {
                        Icon(selectedSpec.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = selectedSpec.label(lang),
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(Icons.Filled.ArrowDropDown, contentDescription = null)
                    }
                    DropdownMenu(
                        expanded = dropdownExpanded,
                        onDismissRequest = { dropdownExpanded = false }
                    ) {
                        categories.forEach { spec ->
                            DropdownMenuItem(
                                leadingIcon = { Icon(spec.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                text = { Text(spec.label(lang)) },
                                onClick = {
                                    selectedSpec = spec
                                    dropdownExpanded = false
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
                            when (domain) {
                                "INSTITUTION" -> if (lang == AppLang.BN) "প্রতিষ্ঠানের নাম" else "Institution Name"
                                "BUSINESS" -> if (lang == AppLang.BN) "দোকান / প্রতিষ্ঠানের নাম" else "Shop / Business Name"
                                else -> if (lang == AppLang.BN) "শিরোনাম / কেন্দ্র / ডিলারের নাম" else "Title / Dealer / Center Name"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = headOrContact,
                    onValueChange = { headOrContact = it },
                    label = {
                        Text(
                            when (domain) {
                                "INSTITUTION" -> if (lang == AppLang.BN) "প্রধান / দায়িত্বপ্রাপ্ত ব্যক্তি (ঐচ্ছিক)" else "Principal / Head / Focal Person (Optional)"
                                "BUSINESS" -> if (lang == AppLang.BN) "স্বত্বাধিকারী / মালিকের নাম (ঐচ্ছিক)" else "Owner / Proprietor Name (Optional)"
                                else -> if (lang == AppLang.BN) "সংশ্লিষ্ট ফসল / বিশেষজ্ঞের নাম (ঐচ্ছিক)" else "Target Crop / Officer Name (Optional)"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = hoursOrSeason,
                    onValueChange = { hoursOrSeason = it },
                    label = {
                        Text(
                            when (domain) {
                                "INSTITUTION" -> if (lang == AppLang.BN) "খোলার সময় / নামাজ / অফিস সূচি" else "Office / Prayer / School Hours"
                                "BUSINESS" -> if (lang == AppLang.BN) "খোলার সময় ও সাপ্তাহিক হাটবার" else "Opening Hours & Haat Days"
                                else -> if (lang == AppLang.BN) "মৌসুম / সময়সূচী / দর" else "Season / Timing / Rate"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = {
                        Text(
                            when (domain) {
                                "INSTITUTION" -> if (lang == AppLang.BN) "সেবা, শ্রেণি বা সুবিধার বিবরণ" else "Services, Classes & Facilities"
                                "BUSINESS" -> if (lang == AppLang.BN) "পণ্য ও সেবাসমূহের বিবরণ" else "Products & Services Offered"
                                else -> if (lang == AppLang.BN) "চাষাবাদ নির্দেশনা, মাত্রা বা সেবার বিবরণ" else "Farming Guidance, Dosage or Details"
                            }
                        )
                    },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = extraNote,
                    onValueChange = { extraNote = it },
                    label = {
                        Text(
                            when (domain) {
                                "INSTITUTION" -> if (lang == AppLang.BN) "অতিরিক্ত তথ্য (যেমন: EIIN, ভর্তি বা লাইব্রেরি)" else "Highlight / EIIN / Facility Note (Optional)"
                                "BUSINESS" -> if (lang == AppLang.BN) "বিশেষ সুবিধা (যেমন: বিকাশ/নগদ, হোম ডেলিভারি)" else "Highlights (e.g. bKash, Home Delivery)"
                                else -> if (lang == AppLang.BN) "জরুরি কৃষি সতর্কতা বা মাঠ টিপস (ঐচ্ছিক)" else "Field Tip / Caution Note (Optional)"
                            }
                        )
                    },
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
                    value = village,
                    onValueChange = { village = it },
                    label = {
                        Text(
                            when (domain) {
                                "BUSINESS" -> if (lang == AppLang.BN) "বাজার / গ্রামের নাম" else "Bazar / Village Name"
                                else -> if (lang == AppLang.BN) "গ্রাম / এলাকা" else "Village / Area"
                            }
                        )
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text(if (lang == AppLang.BN) "ফোন নম্বর (ঐচ্ছিক)" else "Contact Phone (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        domain,
                        selectedSpec.code,
                        name,
                        description,
                        ward,
                        village,
                        phone,
                        headOrContact,
                        hoursOrSeason,
                        extraNote
                    )
                },
                enabled = name.isNotBlank() && description.isNotBlank(),
                modifier = Modifier.testTag("directory_save_btn")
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
