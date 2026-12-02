package com.example.ui.screens.admin

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AdminRole
import com.example.data.model.AdminSession
import com.example.data.model.OWNER_EMAIL
import com.example.i18n.AppLang

internal enum class AdminTab(val bn: String, val en: String) {
    DASHBOARD("ড্যাশবোর্ড", "Dashboard"),
    SERVICE_REPORTS("সেবা প্রতিবেদন", "Service Reports"),
    VERIFICATIONS("যাচাইকরণ", "Verifications"),
    COMPLAINTS("অভিযোগ", "Complaints"),
    MODERATION("মডারেশন", "Moderation"),
    USERS_VILLAGES("সদস্য ও গ্রাম", "Users & Villages"),
    GOVERNANCE("প্রশাসন ও লগ", "Owner & Logs")
}

@Composable
internal fun AdminRoleHeroCard(
    lang: AppLang,
    session: AdminSession
) {
    val roleTitle = if (session.isOwner) {
        if (lang == AppLang.BN) "স্বত্বাধিকারী ও সুপার অ্যাডমিন" else "Sole Owner & Super Admin"
    } else {
        val matched = AdminRole.entries.firstOrNull { it.name == session.adminAccount?.role }
        matched?.label(lang) ?: (session.adminAccount?.role ?: "Moderator")
    }
    val subtitle = if (session.isOwner) {
        OWNER_EMAIL
    } else {
        val count = session.adminAccount?.permissions?.size ?: 0
        if (lang == AppLang.BN) "সক্রিয় অনুমতি: $count টি" else "$count active permissions assigned"
    }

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
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Security,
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
                            text = roleTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.tertiary
                ) {
                    Text(
                        text = if (session.isOwner) "OWNER" else "STAFF",
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onTertiary
                    )
                }
            }

            Text(
                text = if (lang == AppLang.BN) {
                    "স্বচ্ছ প্রশাসন: প্রতিটি মডারেশন ও যাচাইকরণ কার্যক্রম অডিট লগে সংরক্ষিত হয়।"
                } else {
                    "Transparent Governance: Every moderation, verification, and update action is recorded in the audit log."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.88f)
            )
        }
    }
}

@Composable
internal fun AdminMetricTile(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    highlight: Boolean = false,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val container = if (highlight) {
        MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f)
    } else {
        MaterialTheme.colorScheme.surface
    }
    val accent = if (highlight) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary

    Card(
        modifier = modifier
            .heightIn(min = 108.dp)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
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
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = accent.copy(alpha = 0.14f)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier
                            .padding(7.dp)
                            .size(18.dp)
                    )
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
internal fun CommunityHealthCard(
    lang: AppLang,
    totalUsers: Int,
    verifiedUsers: Int,
    restrictedUsers: Int,
    corruptionComplaints: Int,
    activeVillages: Int,
    appointedAdmins: Int
) {
    val ratio = if (totalUsers > 0) (verifiedUsers.toFloat() / totalUsers.toFloat()).coerceIn(0f, 1f) else 0f
    val pct = (ratio * 100).toInt()

    Card(
        shape = RoundedCornerShape(16.dp),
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
                Text(
                    text = if (lang == AppLang.BN) "প্ল্যাটফর্ম ও বাসিন্দা সংক্ষিপ্তসার" else "Community & Safety Insights",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "$pct% ${if (lang == AppLang.BN) "যাচাইকৃত" else "Verified"}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            LinearProgressIndicator(
                progress = { ratio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(999.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                MiniInsightPill(
                    label = if (lang == AppLang.BN) "যাচাইকৃত" else "Verified",
                    value = "$verifiedUsers/$totalUsers",
                    modifier = Modifier.weight(1f)
                )
                MiniInsightPill(
                    label = if (lang == AppLang.BN) "সক্রিয় গ্রাম" else "Villages",
                    value = activeVillages.toString(),
                    modifier = Modifier.weight(1f)
                )
                MiniInsightPill(
                    label = if (lang == AppLang.BN) "দুর্নীতি অভিযোগ" else "Corruption",
                    value = corruptionComplaints.toString(),
                    alert = corruptionComplaints > 0,
                    modifier = Modifier.weight(1f)
                )
                MiniInsightPill(
                    label = if (lang == AppLang.BN) "স্থগিত/নিষিদ্ধ" else "Restricted",
                    value = restrictedUsers.toString(),
                    alert = restrictedUsers > 0,
                    modifier = Modifier.weight(1f)
                )
            }
            if (appointedAdmins > 0) {
                Text(
                    text = if (lang == AppLang.BN) {
                        "মোট নিয়োগকৃত মডারেটর ও অ্যাডমিন: $appointedAdmins জন"
                    } else {
                        "Appointed Moderators & Staff: $appointedAdmins"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun MiniInsightPill(
    label: String,
    value: String,
    alert: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = if (alert) {
            MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f)
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        }
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = if (alert) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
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

private data class AdminServiceShortcut(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val route: String
)

@Composable
internal fun QuickDataManagementCard(
    lang: AppLang,
    session: AdminSession,
    onNavigateToRoute: (String) -> Unit,
    onOpenServiceReports: (() -> Unit)? = null
) {
    val canEmergency = session.hasPermission("MANAGE_EMERGENCY", AdminRole.EMERGENCY_MANAGER)
    val canInfo = session.hasPermission("MANAGE_INFO", AdminRole.INFO_MANAGER)
    val canJobs = session.hasPermission("MANAGE_JOBS_EDU", AdminRole.JOB_EDUCATION_MANAGER)
    val canMarket = session.hasPermission("MANAGE_MARKETPLACE", AdminRole.MARKETPLACE_MANAGER)

    val shortcuts = buildList {
        if (session.isOwner && onOpenServiceReports != null) {
            add(
                AdminServiceShortcut(
                    icon = Icons.Filled.Assessment,
                    title = if (lang == AppLang.BN) "সুপার অ্যাডমিন সেবা প্রতিবেদন" else "Super Admin Service Reports",
                    subtitle = if (lang == AppLang.BN) "রক্তদান, টিউশন, বাজার ও সকল সেবার বিস্তারিত বিশ্লেষণ" else "Full status analytics, blood, tutor/tuition & market",
                    route = "__ADMIN_SERVICE_REPORTS__"
                )
            )
        }
        if (canEmergency) {
            add(
                AdminServiceShortcut(
                    icon = Icons.Filled.LocalHospital,
                    title = if (lang == AppLang.BN) "জরুরি সেবা" else "Emergency Contacts",
                    subtitle = if (lang == AppLang.BN) "অ্যাম্বুলেন্স ও হাসপাতাল" else "Helplines & hospitals",
                    route = "services/directory/emergency"
                )
            )
        }
        if (canInfo) {
            add(
                AdminServiceShortcut(
                    icon = Icons.Filled.School,
                    title = if (lang == AppLang.BN) "স্থানীয় প্রতিষ্ঠান" else "Local Institutions",
                    subtitle = if (lang == AppLang.BN) "স্কুল, কলেজ ও মসজিদ" else "Schools & mosques",
                    route = "services/directory/institutions"
                )
            )
            add(
                AdminServiceShortcut(
                    icon = Icons.Filled.Business,
                    title = if (lang == AppLang.BN) "স্থানীয় ব্যবসা" else "Local Businesses",
                    subtitle = if (lang == AppLang.BN) "দোকান ও ব্যবসা তালিকা" else "Shops & trades",
                    route = "services/directory/businesses"
                )
            )
            add(
                AdminServiceShortcut(
                    icon = Icons.Filled.Agriculture,
                    title = if (lang == AppLang.BN) "কৃষি তথ্য" else "Agriculture",
                    subtitle = if (lang == AppLang.BN) "চাষাবাদ ও কৃষি পরামর্শ" else "Crop & farm guidance",
                    route = "services/directory/agriculture"
                )
            )
            add(
                AdminServiceShortcut(
                    icon = Icons.Filled.Campaign,
                    title = if (lang == AppLang.BN) "নোটিশ ও ইভেন্ট" else "Notices & Events",
                    subtitle = if (lang == AppLang.BN) "কমিউনিটি ঘোষণা" else "Union announcements",
                    route = "services/directory/notices"
                )
            )
        }
        if (canJobs) {
            add(
                AdminServiceShortcut(
                    icon = Icons.Filled.Work,
                    title = if (lang == AppLang.BN) "চাকরি ও বিজ্ঞপ্তি" else "Jobs & Circulars",
                    subtitle = if (lang == AppLang.BN) "চাকরির তথ্য প্রকাশ" else "Manage job posts",
                    route = "services/jobs/jobs"
                )
            )
            add(
                AdminServiceShortcut(
                    icon = Icons.Filled.MenuBook,
                    title = if (lang == AppLang.BN) "শিক্ষা ও টিউশন" else "Education & Tuition",
                    subtitle = if (lang == AppLang.BN) "টিউশন ও বৃত্তি তথ্য" else "Scholarships & tuition",
                    route = "services/jobs/education"
                )
            )
        }
        if (canMarket) {
            add(
                AdminServiceShortcut(
                    icon = Icons.Filled.Storefront,
                    title = if (lang == AppLang.BN) "হাট-বাজার" else "Marketplace",
                    subtitle = if (lang == AppLang.BN) "পণ্য ও বিজ্ঞাপন আপডেট" else "Moderate & update listings",
                    route = "services/marketplace"
                )
            )
        }
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = if (lang == AppLang.BN) "তথ্য, সেবা ও বাজার ব্যবস্থাপনা" else "Manage Info, Services & Marketplaces",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            shortcuts.forEach { shortcut ->
                ManagementShortcutRow(
                    icon = shortcut.icon,
                    title = shortcut.title,
                    subtitle = shortcut.subtitle,
                    onClick = {
                        if (shortcut.route == "__ADMIN_SERVICE_REPORTS__") {
                            onOpenServiceReports?.invoke()
                        } else {
                            onNavigateToRoute(shortcut.route)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun ManagementShortcutRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primaryContainer
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .padding(8.dp)
                        .size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
internal fun MetadataBox(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(12.dp)
            ),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            content()
        }
    }
}

@Composable
internal fun InfoRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(108.dp)
        )
        Text(
            text = value.ifBlank { "—" },
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
internal fun AvatarMonogram(
    name: String,
    verified: Boolean = false
) {
    val initial = name.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(
                if (verified) MaterialTheme.colorScheme.primaryContainer
                else MaterialTheme.colorScheme.secondaryContainer
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = if (verified) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
        )
    }
}

@Composable
internal fun StatusPill(status: String) {
    val (container, content) = when (status) {
        "APPROVED", "ACTIVE", "RESOLVED", "PUBLISHED" ->
            MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        "REJECTED", "BANNED", "SUSPENDED", "DISMISSED" ->
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        "UNDER_REVIEW", "RESUBMISSION_REQUIRED" ->
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        else ->
            MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(shape = RoundedCornerShape(999.dp), color = container) {
        Text(
            text = status.replace("_", " "),
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = content,
            maxLines = 1
        )
    }
}

internal val CompactActionPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
