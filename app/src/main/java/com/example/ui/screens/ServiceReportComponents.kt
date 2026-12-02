package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.BLOOD_GROUPS
import com.example.i18n.AppLang
import com.example.i18n.AppStrings

internal enum class ReportTimeFilter(val bn: String, val en: String, val days: Long?) {
    ALL_TIME("সব সময়", "All Time", null),
    LAST_7_DAYS("গত ৭ দিন", "Last 7 Days", 7L),
    LAST_30_DAYS("গত ৩০ দিন", "Last 30 Days", 30L)
}

internal enum class ReportSectionFilter(val bn: String, val en: String) {
    ALL("সকল সেবা", "All Services"),
    BLOOD("রক্ত", "Blood"),
    JOBS_EDU("শিক্ষা, টিউশন ও চাকরি", "Tutor & Jobs"),
    MARKETPLACE("হাট-বাজার", "Marketplace"),
    COMPLAINTS("অভিযোগ ও রিপোর্ট", "Complaints"),
    COMMUNITY("কমিউনিটি", "Community"),
    MATRIMONIAL("বিবাহ", "Matrimonial"),
    DIRECTORY("তথ্য ও নোটিশ", "Directory"),
    MEMBERS("যাচাই ও সদস্য", "Members")
}

internal enum class BloodStatusFilter(val bn: String, val en: String) {
    ALL("সকল", "All"),
    ACTIVE("চলমান", "Active"),
    DONE("সম্পন্ন (Done)", "Done"),
    CANCELLED("বাতিল", "Cancelled")
}

internal enum class StatTone {
    NEUTRAL,
    PRIMARY,
    SECONDARY,
    TERTIARY,
    ERROR
}

internal data class WardSummaryRow(
    val wardNumber: Int,
    val bloodActive: Int,
    val bloodDone: Int,
    val tutorPosts: Int,
    val tutorMatched: Int,
    val marketActive: Int,
    val marketSold: Int,
    val openComplaints: Int
) {
    val totalActivity: Int
        get() = bloodActive + bloodDone + tutorPosts + marketActive + marketSold + openComplaints
}

@Composable
internal fun SuperAdminReportHeroCard(
    lang: AppLang,
    wardNumber: Int,
    timeFilter: ReportTimeFilter,
    totalTrackedRecords: Int,
    completedActions: Int,
    activeItems: Int,
    pendingItems: Int,
    closedOrRejectedItems: Int
) {
    val totalSegments = (completedActions + activeItems + pendingItems + closedOrRejectedItems).coerceAtLeast(1)
    val completionDenom = (completedActions + activeItems + pendingItems).coerceAtLeast(1)
    val completionRatio = (completedActions.toFloat() / completionDenom.toFloat()).coerceIn(0f, 1f)
    val completionPct = (completionRatio * 100).toInt()
    val timeLabel = if (lang == AppLang.BN) timeFilter.bn else timeFilter.en

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.primary,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.82f)
                    )
                )
            )
            .padding(18.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Assessment,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier
                                .padding(10.dp)
                                .size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = if (lang == AppLang.BN) "সকল সেবার সমন্বিত প্রতিবেদন" else "Executive Service Analytics",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Text(
                            text = if (wardNumber == 0) {
                                if (lang == AppLang.BN) "সকল ওয়ার্ড • $timeLabel" else "All Wards (1–9) • $timeLabel"
                            } else {
                                "${AppStrings.wardLabel(wardNumber, lang)} • $timeLabel"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.86f)
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.tertiary
                ) {
                    Text(
                        text = if (lang == AppLang.BN) "শুধুমাত্র সুপার অ্যাডমিন" else "SUPER ADMIN ONLY",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiary
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                HeroStatBox(
                    value = totalTrackedRecords.toString(),
                    label = if (lang == AppLang.BN) "মোট রেকর্ড" else "Tracked",
                    modifier = Modifier.weight(1f)
                )
                HeroStatBox(
                    value = completedActions.toString(),
                    label = if (lang == AppLang.BN) "সম্পন্ন" else "Done",
                    modifier = Modifier.weight(1f)
                )
                HeroStatBox(
                    value = activeItems.toString(),
                    label = if (lang == AppLang.BN) "চলমান" else "Active",
                    modifier = Modifier.weight(1f)
                )
                HeroStatBox(
                    value = pendingItems.toString(),
                    label = if (lang == AppLang.BN) "অপেক্ষমান" else "Pending",
                    modifier = Modifier.weight(1f)
                )
            }

            // Multi-segment status distribution bar
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (lang == AppLang.BN) "অবস্থা বিভাজন ($completionPct% সম্পন্ন/নিষ্পত্তি)" else "Status Distribution ($completionPct% Done/Matched)",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.92f)
                    )
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f))
                ) {
                    val doneWeight = completedActions.toFloat() / totalSegments
                    val activeWeight = activeItems.toFloat() / totalSegments
                    val pendingWeight = pendingItems.toFloat() / totalSegments
                    val closedWeight = closedOrRejectedItems.toFloat() / totalSegments
                    if (doneWeight > 0f) {
                        Box(Modifier.weight(doneWeight).fillMaxHeight().background(MaterialTheme.colorScheme.tertiary))
                    }
                    if (activeWeight > 0f) {
                        Box(Modifier.weight(activeWeight).fillMaxHeight().background(MaterialTheme.colorScheme.onPrimary))
                    }
                    if (pendingWeight > 0f) {
                        Box(Modifier.weight(pendingWeight).fillMaxHeight().background(MaterialTheme.colorScheme.secondaryContainer))
                    }
                    if (closedWeight > 0f) {
                        Box(Modifier.weight(closedWeight).fillMaxHeight().background(MaterialTheme.colorScheme.errorContainer))
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DistributionLegendDot(
                        color = MaterialTheme.colorScheme.tertiary,
                        label = if (lang == AppLang.BN) "সম্পন্ন: $completedActions" else "Done: $completedActions"
                    )
                    DistributionLegendDot(
                        color = MaterialTheme.colorScheme.onPrimary,
                        label = if (lang == AppLang.BN) "চলমান: $activeItems" else "Active: $activeItems"
                    )
                    DistributionLegendDot(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        label = if (lang == AppLang.BN) "অপেক্ষমান: $pendingItems" else "Pending: $pendingItems"
                    )
                }
            }
        }
    }
}

@Composable
private fun DistributionLegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Spacer(Modifier.width(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
        )
    }
}

@Composable
private fun HeroStatBox(
    value: String,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
internal fun AttentionAlertStrip(
    lang: AppLang,
    pendingVerifications: Int,
    openComplaints: Int,
    pendingModeration: Int,
    activeBloodRequests: Int,
    onJumpVerifications: () -> Unit,
    onJumpComplaints: () -> Unit,
    onJumpModeration: () -> Unit,
    onFocusBlood: () -> Unit
) {
    val alerts = buildList {
        if (pendingVerifications > 0) {
            add(
                Triple(
                    if (lang == AppLang.BN) "যাচাই অপেক্ষমান: $pendingVerifications" else "Verifications: $pendingVerifications",
                    StatTone.TERTIARY,
                    onJumpVerifications
                )
            )
        }
        if (openComplaints > 0) {
            add(
                Triple(
                    if (lang == AppLang.BN) "খোলা অভিযোগ: $openComplaints" else "Complaints: $openComplaints",
                    StatTone.ERROR,
                    onJumpComplaints
                )
            )
        }
        if (pendingModeration > 0) {
            add(
                Triple(
                    if (lang == AppLang.BN) "মডারেশন/রিপোর্ট: $pendingModeration" else "Moderation: $pendingModeration",
                    StatTone.SECONDARY,
                    onJumpModeration
                )
            )
        }
        if (activeBloodRequests > 0) {
            add(
                Triple(
                    if (lang == AppLang.BN) "সক্রিয় রক্তের অনুরোধ: $activeBloodRequests" else "Active Blood: $activeBloodRequests",
                    StatTone.ERROR,
                    onFocusBlood
                )
            )
        }
    }
    if (alerts.isEmpty()) return

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (lang == AppLang.BN) "তাৎক্ষণিক পদক্ষেপের প্রয়োজন" else "Needs Attention (Tap to Jump)",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(alerts) { (label, tone, action) ->
                val (bg, tint) = tonePair(tone)
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .clickable(onClick = action),
                    shape = RoundedCornerShape(999.dp),
                    color = bg,
                    border = BorderStroke(1.dp, tint.copy(alpha = 0.25f))
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = tint
                    )
                }
            }
        }
    }
}

@Composable
internal fun WardOverviewMatrixCard(
    lang: AppLang,
    rows: List<WardSummaryRow>,
    onSelectWard: (Int) -> Unit
) {
    val activeRows = rows.filter { it.totalActivity > 0 }
    if (activeRows.isEmpty()) return

    ReportServiceCard(
        title = if (lang == AppLang.BN) "ওয়ার্ড ভিত্তিক তুলনামূলক চিত্র" else "Ward-by-Ward Activity Matrix",
        subtitle = if (lang == AppLang.BN) "যেকোনো ওয়ার্ডে ট্যাপ করলে সম্পূর্ণ রিপোর্ট ফিল্টার হবে" else "Tap any ward to filter the full report to that ward",
        icon = Icons.Filled.LocationOn,
        tone = StatTone.PRIMARY
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            activeRows.forEach { w ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectWard(w.wardNumber) }
                        .testTag("ward_matrix_row_${w.wardNumber}"),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = AppStrings.wardLabel(w.wardNumber, lang),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.width(86.dp)
                        )
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "🩸${w.bloodActive}/${w.bloodDone}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            Text(
                                text = "🎓${w.tutorPosts} (${w.tutorMatched}✓)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "🛒${w.marketActive}/${w.marketSold}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                            if (w.openComplaints > 0) {
                                Text(
                                    text = "⚠${w.openComplaints}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun BloodGroupMatrixGrid(
    lang: AppLang,
    donorCountByGroup: Map<String, Int>,
    activeDemandByGroup: Map<String, Int>
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = if (lang == AppLang.BN) "রক্তের গ্রুপ অনুযায়ী দাতা বনাম সক্রিয় চাহিদা" else "Blood Group Supply (Donors) vs Active Demand",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold
        )
        BLOOD_GROUPS.chunked(4).forEach { rowGroups ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                rowGroups.forEach { group ->
                    val supply = donorCountByGroup[group] ?: 0
                    val demand = activeDemandByGroup[group] ?: 0
                    val shortage = demand > supply
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (shortage) {
                            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                        }
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = group,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (shortage) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = if (lang == AppLang.BN) "দ:$supply • চ:$demand" else "D:$supply • R:$demand",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ReportServiceCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    tone: StatTone = StatTone.PRIMARY,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val (bg, tint) = tonePair(tone)
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(shape = RoundedCornerShape(12.dp), color = bg) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = tint,
                            modifier = Modifier
                                .padding(9.dp)
                                .size(22.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction) {
                        Text(actionLabel)
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
            content()
        }
    }
}

@Composable
internal fun StatusMetricRow(
    items: List<Triple<String, Int, StatTone>>,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items.forEach { (label, count, tone) ->
            StatusStatTile(
                label = label,
                count = count,
                tone = tone,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
internal fun StatusStatTile(
    label: String,
    count: Int,
    tone: StatTone,
    modifier: Modifier = Modifier
) {
    val (bg, tint) = tonePair(tone)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = bg.copy(alpha = 0.6f)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun BreakdownBadgeWrap(
    entries: List<Pair<String, Int>>
) {
    if (entries.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        entries.forEach { (label, count) ->
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Text(
                    text = "$label: $count",
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
internal fun CompletionBarRow(
    label: String,
    doneCount: Int,
    totalCount: Int,
    tone: StatTone = StatTone.PRIMARY
) {
    val ratio = if (totalCount > 0) (doneCount.toFloat() / totalCount.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (ratio * 100).toInt()
    val (_, tint) = tonePair(tone)
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "$doneCount/$totalCount ($pct%)",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = tint
            )
        }
        LinearProgressIndicator(
            progress = { ratio },
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(999.dp)),
            color = tint,
            trackColor = MaterialTheme.colorScheme.surfaceVariant
        )
    }
}

@Composable
internal fun BloodRequestStatusBadge(
    status: String,
    lang: AppLang
) {
    val (bg, tint, label) = when (status) {
        "FULFILLED" -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            if (lang == AppLang.BN) "সম্পন্ন (Done)" else "Done"
        )
        "CANCELLED" -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            if (lang == AppLang.BN) "বাতিল" else "Cancelled"
        )
        else -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.error,
            if (lang == AppLang.BN) "চলমান" else "Active"
        )
    }
    Surface(shape = RoundedCornerShape(999.dp), color = bg) {
        Text(
            text = label,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = tint
        )
    }
}

@Composable
private fun tonePair(tone: StatTone): Pair<Color, Color> = when (tone) {
    StatTone.PRIMARY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    StatTone.SECONDARY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
    StatTone.TERTIARY -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
    StatTone.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
    StatTone.NEUTRAL -> MaterialTheme.colorScheme.surfaceVariant to MaterialTheme.colorScheme.onSurfaceVariant
}
