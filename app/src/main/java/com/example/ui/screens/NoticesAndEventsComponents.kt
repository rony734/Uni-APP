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
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.VolunteerActivism
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.CommunityNotice
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.WardSelectorDropdown

internal enum class NoticeCategorySpec(
    val code: String,
    val bn: String,
    val en: String,
    val icon: ImageVector
) {
    ANNOUNCEMENT("ANNOUNCEMENT", "সাধারণ ঘোষণা", "Announcement", Icons.Filled.Campaign),
    EVENT("EVENT", "কমিউনিটি ইভেন্ট / মেলা", "Community Event", Icons.Filled.Event),
    IMPORTANT("IMPORTANT", "অতীব জরুরি সতর্কতা", "Urgent / Important", Icons.Filled.PriorityHigh),
    AWARENESS("AWARENESS", "সচেতনতা ও স্বাস্থ্য ক্যাম্প", "Awareness / Camp", Icons.Filled.HealthAndSafety),
    HELP("HELP", "ত্রাণ ও মানবিক সহায়তা", "Relief & Community Help", Icons.Filled.VolunteerActivism);

    fun label(lang: AppLang): String = if (lang == AppLang.BN) bn else en

    companion object {
        fun fromCode(code: String): NoticeCategorySpec =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ANNOUNCEMENT
    }
}

private enum class NoticeFilterOption(val bn: String, val en: String) {
    ALL("সকল", "All"),
    PINNED("পিন করা", "Pinned"),
    IMPORTANT("জরুরি", "Urgent"),
    EVENT("ইভেন্ট", "Events"),
    ANNOUNCEMENT("ঘোষণা", "Announcements"),
    AWARENESS_HELP("সচেতনতা ও সহায়তা", "Awareness & Help")
}

@Composable
private fun noticeToneColors(cat: NoticeCategorySpec): Pair<Color, Color> = when (cat) {
    NoticeCategorySpec.IMPORTANT -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
    NoticeCategorySpec.EVENT -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
    NoticeCategorySpec.AWARENESS, NoticeCategorySpec.HELP -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
    NoticeCategorySpec.ANNOUNCEMENT -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
}

@Composable
internal fun NoticesAndEventsContent(
    lang: AppLang,
    notices: List<CommunityNotice>,
    canManage: Boolean,
    onCall: (String) -> Unit,
    onEdit: (CommunityNotice) -> Unit,
    onDelete: (String) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var filterTab by remember { mutableStateOf(NoticeFilterOption.ALL) }
    var wardFilter by remember { mutableIntStateOf(0) }

    val pinnedCount = remember(notices) { notices.count { it.pinned } }
    val eventsCount = remember(notices) { notices.count { it.noticeType == "EVENT" } }
    val urgentCount = remember(notices) { notices.count { it.noticeType == "IMPORTANT" } }

    val filtered = remember(notices, query, filterTab, wardFilter) {
        val q = query.trim()
        notices.filter { item ->
            val matchesTab = when (filterTab) {
                NoticeFilterOption.ALL -> true
                NoticeFilterOption.PINNED -> item.pinned
                NoticeFilterOption.IMPORTANT -> item.noticeType == "IMPORTANT"
                NoticeFilterOption.EVENT -> item.noticeType == "EVENT"
                NoticeFilterOption.ANNOUNCEMENT -> item.noticeType == "ANNOUNCEMENT"
                NoticeFilterOption.AWARENESS_HELP -> item.noticeType == "AWARENESS" || item.noticeType == "HELP"
            }
            val matchesWard = wardFilter == 0 || item.wardNumber == wardFilter || item.wardNumber == 0
            val matchesQuery = q.isBlank() ||
                item.title.contains(q, true) ||
                item.body.contains(q, true) ||
                item.venue.contains(q, true) ||
                item.organizerOrContact.contains(q, true) ||
                item.eventDate.contains(q, true)
            matchesTab && matchesWard && matchesQuery
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 88.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            NoticesHeroBanner(
                lang = lang,
                total = notices.size,
                pinned = pinnedCount,
                events = eventsCount,
                urgent = urgentCount
            )
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    label = {
                        Text(
                            if (lang == AppLang.BN) "নোটিশ, ইভেন্ট, স্থান বা আয়োজক খুঁজুন"
                            else "Search notice, event, venue, or organizer..."
                        )
                    },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("notices_search_input")
                )

                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(NoticeFilterOption.entries) { option ->
                        FilterChip(
                            selected = filterTab == option,
                            onClick = { filterTab = option },
                            label = { Text(if (lang == AppLang.BN) option.bn else option.en) },
                            modifier = Modifier.testTag("notices_filter_${option.name.lowercase()}")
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
                    title = if (lang == AppLang.BN) "কোনো নোটিশ বা ইভেন্ট নেই" else "No notices or events match",
                    subtitle = if (lang == AppLang.BN) {
                        "জরুরি ঘোষণা, স্বাস্থ্য ক্যাম্প, সভার তারিখ ও স্থানীয় অনুষ্ঠান এখানে প্রকাশিত হয়।"
                    } else {
                        "Union announcements, health camps, public meetings, and events appear here."
                    },
                    showIllustration = false
                )
            }
        } else {
            items(filtered, key = { it.id }) { notice ->
                CommunityNoticeCard(
                    notice = notice,
                    lang = lang,
                    canManage = canManage,
                    onCall = onCall,
                    onEdit = { onEdit(notice) },
                    onDelete = { onDelete(notice.id) }
                )
            }
        }
    }
}

@Composable
private fun NoticesHeroBanner(
    lang: AppLang,
    total: Int,
    pinned: Int,
    events: Int,
    urgent: Int
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (lang == AppLang.BN) {
                    "ইউনিয়ন নোটিশ বোর্ড ও আসন্ন ইভেন্ট"
                } else {
                    "Union Bulletin Board & Upcoming Events"
                },
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NoticeStatTile(total, if (lang == AppLang.BN) "মোট" else "Total", MaterialTheme.colorScheme.primary, Modifier.weight(1f))
                NoticeStatTile(pinned, if (lang == AppLang.BN) "পিন করা" else "Pinned", MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
                NoticeStatTile(events, if (lang == AppLang.BN) "ইভেন্ট" else "Events", MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
                NoticeStatTile(urgent, if (lang == AppLang.BN) "জরুরি" else "Urgent", MaterialTheme.colorScheme.error, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun NoticeStatTile(
    count: Int,
    label: String,
    color: Color,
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
                color = color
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
private fun CommunityNoticeCard(
    notice: CommunityNotice,
    lang: AppLang,
    canManage: Boolean,
    onCall: (String) -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cat = NoticeCategorySpec.fromCode(notice.noticeType)
    val (badgeBg, badgeTint) = noticeToneColors(cat)
    val isSpotlight = notice.pinned || cat == NoticeCategorySpec.IMPORTANT
    val detectedPhone = remember(notice.organizerOrContact) {
        Regex("""(\+?88)?0?1[3-9]\d{8}|\b\d{3,5}\b""").find(notice.organizerOrContact)?.value
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(
            width = if (isSpotlight) 1.5.dp else 1.dp,
            color = if (isSpotlight) badgeTint.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)
        ),
        colors = CardDefaults.cardColors(
            containerColor = if (isSpotlight) badgeBg.copy(alpha = 0.16f) else MaterialTheme.colorScheme.surface
        )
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
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(shape = RoundedCornerShape(10.dp), color = badgeBg) {
                        Icon(
                            imageVector = cat.icon,
                            contentDescription = null,
                            tint = badgeTint,
                            modifier = Modifier
                                .padding(7.dp)
                                .size(18.dp)
                        )
                    }
                    Surface(shape = RoundedCornerShape(999.dp), color = badgeBg.copy(alpha = 0.72f)) {
                        Text(
                            text = cat.label(lang),
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = badgeTint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (notice.pinned) {
                        Surface(shape = RoundedCornerShape(999.dp), color = MaterialTheme.colorScheme.tertiaryContainer) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.PushPin, contentDescription = null, modifier = Modifier.size(12.dp), tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = if (lang == AppLang.BN) "পিন" else "Pinned",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                    }
                }
                if (canManage) {
                    Row {
                        IconButton(onClick = onEdit) {
                            Icon(Icons.Filled.Edit, contentDescription = "Edit Notice")
                        }
                        IconButton(onClick = onDelete) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete Notice", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }

            Text(
                text = notice.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            if (notice.eventDate.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.CalendarToday, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (lang == AppLang.BN) "তারিখ ও সময়: ${notice.eventDate}" else "Schedule: ${notice.eventDate}",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Text(
                text = notice.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                if (notice.venue.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Place, contentDescription = null, modifier = Modifier.size(15.dp), tint = badgeTint)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (lang == AppLang.BN) "স্থান: ${notice.venue}" else "Venue: ${notice.venue}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = AppStrings.wardLabel(notice.wardNumber, lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (notice.organizerOrContact.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.Groups, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (lang == AppLang.BN) "আয়োজক: ${notice.organizerOrContact}" else "Organizer: ${notice.organizerOrContact}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (detectedPhone != null) {
                            TextButton(onClick = { onCall(detectedPhone) }) {
                                Icon(Icons.Filled.Call, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (lang == AppLang.BN) "কল" else "Call")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun CommunityNoticeFormDialog(
    lang: AppLang,
    editing: CommunityNotice?,
    onDismiss: () -> Unit,
    onSave: (
        noticeType: String,
        title: String,
        body: String,
        wardNumber: Int,
        eventDate: String,
        pinned: Boolean,
        venue: String,
        organizerOrContact: String
    ) -> Unit
) {
    var selectedType by remember(editing) {
        mutableStateOf(
            if (editing != null) NoticeCategorySpec.fromCode(editing.noticeType)
            else NoticeCategorySpec.ANNOUNCEMENT
        )
    }
    var dropdownExpanded by remember { mutableStateOf(false) }
    var title by remember(editing) { mutableStateOf(editing?.title ?: "") }
    var body by remember(editing) { mutableStateOf(editing?.body ?: "") }
    var ward by remember(editing) { mutableIntStateOf(editing?.wardNumber ?: 0) }
    var eventDate by remember(editing) { mutableStateOf(editing?.eventDate ?: "") }
    var venue by remember(editing) { mutableStateOf(editing?.venue ?: "") }
    var organizerOrContact by remember(editing) { mutableStateOf(editing?.organizerOrContact ?: "") }
    var pinned by remember(editing) { mutableStateOf(editing?.pinned ?: false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editing == null) {
                    if (lang == AppLang.BN) "নোটিশ / ইভেন্ট প্রকাশ করুন" else "Publish Notice or Event"
                } else {
                    if (lang == AppLang.BN) "নোটিশ / ইভেন্ট আপডেট করুন" else "Update Notice or Event"
                }
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (lang == AppLang.BN) "নোটিশ / ইভেন্টের ধরন" else "Notice / Event Type",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.primary
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { dropdownExpanded = true },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("notice_type_dropdown_btn")
                    ) {
                        Icon(selectedType.icon, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = selectedType.label(lang),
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
                        NoticeCategorySpec.entries.forEach { cat ->
                            DropdownMenuItem(
                                leadingIcon = { Icon(cat.icon, contentDescription = null, modifier = Modifier.size(18.dp)) },
                                text = { Text(cat.label(lang)) },
                                onClick = {
                                    selectedType = cat
                                    dropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(if (lang == AppLang.BN) "শিরোনাম" else "Headline / Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it },
                    label = { Text(if (lang == AppLang.BN) "বিস্তারিত বিবরণ" else "Announcement / Event Details") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = eventDate,
                    onValueChange = { eventDate = it },
                    label = { Text(if (lang == AppLang.BN) "তারিখ ও সময় (ঐচ্ছিক)" else "Event Date & Time (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = venue,
                    onValueChange = { venue = it },
                    label = { Text(if (lang == AppLang.BN) "স্থান / ভেন্যু (ঐচ্ছিক)" else "Venue / Location (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = organizerOrContact,
                    onValueChange = { organizerOrContact = it },
                    label = { Text(if (lang == AppLang.BN) "আয়োজক / যোগাযোগ নম্বর (ঐচ্ছিক)" else "Organizer / Contact Phone (Optional)") },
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (lang == AppLang.BN) "হোম পেজে পিন করুন" else "Pin to Home Spotlight")
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        selectedType.code,
                        title,
                        body,
                        ward,
                        eventDate,
                        pinned,
                        venue,
                        organizerOrContact
                    )
                },
                enabled = title.isNotBlank() && body.isNotBlank(),
                modifier = Modifier.testTag("notice_save_btn")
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
