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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sell
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.MarketplaceCategory
import com.example.data.model.MarketplaceListing
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.model.Village
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.ReportContentDialog
import com.example.ui.components.UiStateView
import com.example.ui.components.VerifiedResidentBadge
import com.example.ui.components.VillageSelectorField
import com.example.ui.components.WardSelectorDropdown

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketplaceScreen(
    lang: AppLang,
    currentUserId: String,
    profile: UserProfile?,
    adminSession: AdminSession,
    villages: List<Village>,
    listingsState: UiState<List<MarketplaceListing>>,
    ownListings: List<MarketplaceListing>,
    onBack: () -> Unit,
    onCreateListing: (String, String, MarketplaceCategory, Long, Int, String, String) -> Unit,
    onUpdateListing: (String, String, String, MarketplaceCategory, Long, Int, String, String) -> Unit,
    onMarkSold: (String) -> Unit,
    onDeleteListing: (String) -> Unit,
    onReport: (String, String, String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("ALL") }
    var maxPriceInput by remember { mutableStateOf("") }
    var wardFilter by remember { mutableIntStateOf(0) }
    var showCreate by remember { mutableStateOf(false) }
    var editingListing by remember { mutableStateOf<MarketplaceListing?>(null) }
    var reportTarget by remember { mutableStateOf<MarketplaceListing?>(null) }
    val canModerateMarketplace = adminSession.hasPermission("MANAGE_MARKETPLACE", AdminRole.MARKETPLACE_MANAGER)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(AppStrings.svcMarketplace.get(lang)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showCreate = true }) {
                Icon(Icons.Filled.Add, contentDescription = "Create listing")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    placeholder = { Text(if (lang == AppLang.BN) "পণ্য বা সম্পত্তি খুঁজুন..." else "Search products, land, rentals...") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    WardSelectorDropdown(
                        selectedWard = wardFilter,
                        includeAllOption = true,
                        lang = lang,
                        onSelect = { wardFilter = it },
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = maxPriceInput,
                        onValueChange = { maxPriceInput = it.filter { c -> c.isDigit() } },
                        placeholder = { Text(if (lang == AppLang.BN) "সর্বোচ্চ মূল্য ৳" else "Max ৳") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(selected = selectedCategory == "ALL", onClick = { selectedCategory = "ALL" }, label = { Text(if (lang == AppLang.BN) "সকল" else "All") })
                    }
                    item {
                        FilterChip(selected = selectedCategory == "MINE", onClick = { selectedCategory = "MINE" }, label = { Text(if (lang == AppLang.BN) "আমার বিজ্ঞাপন" else "My Listings") })
                    }
                    items(MarketplaceCategory.entries) { cat ->
                        FilterChip(selected = selectedCategory == cat.name, onClick = { selectedCategory = cat.name }, label = { Text(cat.label(lang)) })
                    }
                }
            }

            UiStateView(state = listingsState, lang = lang) { approved ->
                val maxPrice = maxPriceInput.toLongOrNull()
                val source = if (selectedCategory == "MINE") ownListings else approved
                val filtered = source.filter { item ->
                    (selectedCategory == "ALL" || selectedCategory == "MINE" || item.category == selectedCategory) &&
                        (wardFilter == 0 || item.wardNumber == wardFilter) &&
                        (maxPrice == null || item.priceBdt <= maxPrice) &&
                        (searchQuery.isBlank() || item.title.contains(searchQuery.trim(), true) || item.description.contains(searchQuery.trim(), true))
                }

                if (filtered.isEmpty()) {
                    Box(Modifier.padding(16.dp)) {
                        EmptyCommunityState(
                            title = if (lang == AppLang.BN) "কোনো পণ্য বা বিজ্ঞাপন নেই" else "No marketplace listings found",
                            subtitle = if (lang == AppLang.BN) "+ বাটনে ট্যাপ করে বিনামূল্যে বিজ্ঞাপন দিন।" else "Tap + to list an item for free.",
                            showIllustration = false
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(filtered, key = { it.id }) { item ->
                            val catLabel = MarketplaceCategory.entries.firstOrNull { it.name == item.category }?.label(lang) ?: item.category
                            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                            Text(catLabel, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp), style = MaterialTheme.typography.labelSmall)
                                        }
                                        Text(
                                            text = "৳ ${item.priceBdt}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Text(item.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    Text(item.description, style = MaterialTheme.typography.bodyMedium)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("${item.sellerName} • ${AppStrings.wardLabel(item.wardNumber, lang)}", style = MaterialTheme.typography.bodySmall)
                                        if (item.sellerVerified) {
                                            Spacer(Modifier.width(6.dp))
                                            VerifiedResidentBadge(lang = lang, compact = true)
                                        }
                                    }
                                    if (item.contactNote.isNotBlank()) {
                                        Text(
                                            text = "${if (lang == AppLang.BN) "যোগাযোগ:" else "Contact:"} ${item.contactNote}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    if (item.status != "APPROVED") {
                                        Text("Status: ${item.status}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.tertiary)
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        val isOwnerOrMod = item.sellerId == currentUserId || canModerateMarketplace
                                        if (isOwnerOrMod) {
                                            if (item.status == "APPROVED") {
                                                TextButton(onClick = { onMarkSold(item.id) }) {
                                                    Icon(Icons.Filled.Sell, contentDescription = null)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (lang == AppLang.BN) "বিক্রিত" else "Mark Sold")
                                                }
                                            }
                                            IconButton(onClick = { editingListing = item }) {
                                                Icon(Icons.Filled.Edit, contentDescription = "Edit Listing")
                                            }
                                            IconButton(onClick = { onDeleteListing(item.id) }) {
                                                Icon(Icons.Filled.Delete, contentDescription = "Delete")
                                            }
                                        } else {
                                            IconButton(onClick = { reportTarget = item }) {
                                                Icon(Icons.Filled.Flag, contentDescription = "Report")
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item { Spacer(Modifier.height(72.dp)) }
                    }
                }
            }
        }
    }

    if (showCreate || editingListing != null) {
        val editing = editingListing
        CreateListingDialog(
            lang = lang,
            editing = editing,
            defaultWard = editing?.wardNumber?.takeIf { it in 1..9 } ?: (profile?.wardNumber?.takeIf { it in 1..9 } ?: 1),
            defaultVillage = editing?.villageName ?: (profile?.villageName ?: ""),
            villages = villages,
            onDismiss = { showCreate = false; editingListing = null },
            onSubmit = { title, desc, cat, price, ward, village, contact ->
                if (editing == null) {
                    onCreateListing(title, desc, cat, price, ward, village, contact)
                } else {
                    onUpdateListing(editing.id, title, desc, cat, price, ward, village, contact)
                }
                showCreate = false
                editingListing = null
            }
        )
    }

    if (reportTarget != null) {
        ReportContentDialog(
            lang = lang,
            onDismiss = { reportTarget = null },
            onSubmit = { reason ->
                reportTarget?.let { onReport("MARKETPLACE", it.id, reason) }
                reportTarget = null
            }
        )
    }
}

@Composable
private fun CreateListingDialog(
    lang: AppLang,
    editing: MarketplaceListing? = null,
    defaultWard: Int,
    defaultVillage: String,
    villages: List<Village>,
    onDismiss: () -> Unit,
    onSubmit: (String, String, MarketplaceCategory, Long, Int, String, String) -> Unit
) {
    var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
    var description by remember(editing) { mutableStateOf(editing?.description ?: "") }
    var category by remember(editing) {
        mutableStateOf(
            MarketplaceCategory.entries.firstOrNull { it.name == editing?.category } ?: MarketplaceCategory.AGRICULTURE
        )
    }
    var price by remember(editing) { mutableStateOf(editing?.priceBdt?.toString() ?: "") }
    var ward by remember(editing) { mutableIntStateOf(defaultWard) }
    var village by remember(editing) { mutableStateOf(defaultVillage) }
    var contact by remember(editing) { mutableStateOf(editing?.contactNote ?: "") }
    var catMenu by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editing == null) {
                    if (lang == AppLang.BN) "নতুন বিজ্ঞাপন দিন" else "New Marketplace Listing"
                } else {
                    if (lang == AppLang.BN) "বিজ্ঞাপন আপডেট করুন" else "Update Marketplace Listing"
                }
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Box {
                    OutlinedButton(onClick = { catMenu = true }, modifier = Modifier.fillMaxWidth()) {
                        Text(category.label(lang))
                    }
                    DropdownMenu(expanded = catMenu, onDismissRequest = { catMenu = false }) {
                        MarketplaceCategory.entries.forEach { cat ->
                            DropdownMenuItem(text = { Text(cat.label(lang)) }, onClick = { category = cat; catMenu = false })
                        }
                    }
                }
                if (category.requiresApproval) {
                    Text(
                        text = if (lang == AppLang.BN) "এই বিভাগের জন্য অ্যাডমিন অনুমোদন প্রয়োজন।" else "Requires admin approval before publishing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text(if (lang == AppLang.BN) "পণ্যের শিরোনাম" else "Title") }, singleLine = true)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text(if (lang == AppLang.BN) "বিবরণ" else "Description") }, minLines = 2)
                OutlinedTextField(value = price, onValueChange = { price = it.filter { c -> c.isDigit() } }, label = { Text(if (lang == AppLang.BN) "মূল্য (টাকা)" else "Price (BDT)") }, singleLine = true)
                WardSelectorDropdown(selectedWard = ward, includeAllOption = false, lang = lang, onSelect = { ward = it })
                VillageSelectorField(wardNumber = ward, villages = villages, selectedVillage = village, lang = lang, onVillageChange = { village = it })
                OutlinedTextField(value = contact, onValueChange = { contact = it }, label = { Text(if (lang == AppLang.BN) "যোগাযোগ তথ্য" else "Contact Note / Phone") }, singleLine = true)
            }
        },
        confirmButton = {
            Button(
                onClick = { onSubmit(title, description, category, price.toLongOrNull() ?: 0L, ward, village, contact) },
                enabled = title.isNotBlank() && description.isNotBlank()
            ) { Text(AppStrings.submit.get(lang)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(AppStrings.cancel.get(lang)) } }
    )
}
