package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.R
import com.example.data.model.BloodRequest
import com.example.data.model.CommunityNotice
import com.example.data.model.CommunityPost
import com.example.data.model.PostCategory
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.EmptyCommunityState
import com.example.ui.components.NonGovtDisclaimerBanner
import com.example.ui.components.VerifiedResidentBadge
import com.example.ui.components.formatTimestamp

@Composable
fun HomeScreen(
    lang: AppLang,
    profile: UserProfile?,
    noticesState: UiState<List<CommunityNotice>>,
    bloodRequestsState: UiState<List<BloodRequest>>,
    postsState: UiState<List<CommunityPost>>,
    onOpenSearch: () -> Unit,
    onOpenCommunity: () -> Unit,
    onOpenServiceRoute: (String) -> Unit
) {
    val notices = (noticesState as? UiState.Success)?.data ?: emptyList()
    val bloodRequests = (bloodRequestsState as? UiState.Success)?.data ?: emptyList()
    val posts = ((postsState as? UiState.Success)?.data ?: emptyList()).take(4)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(176.dp)
                    .clip(RoundedCornerShape(22.dp))
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current)
                        .data(R.drawable.img_hero_trilochonpur)
                        .crossfade(true)
                        .build(),
                    contentDescription = AppStrings.appTitle.get(lang),
                    modifier = Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentScale = ContentScale.Crop
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.15f), Color.Black.copy(alpha = 0.78f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.tertiary
                        ) {
                            Text(
                                text = AppStrings.freePolicyBadge.get(lang),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiary
                            )
                        }
                        if (profile?.verifiedResident == true) {
                            Spacer(Modifier.width(8.dp))
                            VerifiedResidentBadge(lang = lang, compact = true)
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = AppStrings.appTitle.get(lang),
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = if (profile != null && profile.wardNumber > 0) {
                            "${profile.fullName} • ${AppStrings.wardLabel(profile.wardNumber, lang)}"
                        } else {
                            AppStrings.appSubtitle.get(lang)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }
        }

        item {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpenSearch)
                    .testTag("home_search_bar"),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        text = AppStrings.searchPlaceholder.get(lang),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        if (bloodRequests.isNotEmpty()) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenServiceRoute("services/blood") },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Bloodtype, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(30.dp))
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (lang == AppLang.BN) "জরুরি রক্তের প্রয়োজন (${bloodRequests.size}টি)" else "Urgent Blood Requests (${bloodRequests.size})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            val first = bloodRequests.first()
                            Text(
                                text = "${first.bloodGroup} • ${first.hospitalOrLocation} • ${AppStrings.wardLabel(first.wardNumber, lang)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }

        if (notices.isNotEmpty()) {
            item {
                SectionHeader(title = AppStrings.importantNotices.get(lang)) {
                    onOpenServiceRoute("services/directory/notices")
                }
                Spacer(Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(notices.take(5), key = { it.id }) { notice ->
                        Card(
                            modifier = Modifier
                                .width(260.dp)
                                .clickable { onOpenServiceRoute("services/directory/notices") },
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f))
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Campaign, contentDescription = null, modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.secondary)
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = notice.noticeType,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = notice.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = notice.body,
                                    style = MaterialTheme.typography.bodySmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = AppStrings.quickServices.get(lang),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(10.dp))
            val quickItems = listOf(
                QuickServiceItem(
                    label = AppStrings.svcBlood.get(lang),
                    icon = Icons.Filled.Bloodtype,
                    route = "services/blood",
                    tone = QuickServiceTone.ERROR
                ),
                QuickServiceItem(
                    label = AppStrings.svcMarketplace.get(lang),
                    icon = Icons.Filled.Storefront,
                    route = "services/marketplace",
                    tone = QuickServiceTone.TERTIARY
                ),
                QuickServiceItem(
                    label = AppStrings.svcMatrimonial.get(lang),
                    icon = Icons.Filled.Favorite,
                    route = "services/matrimonial",
                    tone = QuickServiceTone.PRIMARY
                ),
                QuickServiceItem(
                    label = AppStrings.svcJobs.get(lang),
                    icon = Icons.Filled.Work,
                    route = "services/jobs/jobs",
                    tone = QuickServiceTone.SECONDARY
                ),
                QuickServiceItem(
                    label = AppStrings.svcEducation.get(lang),
                    icon = Icons.Filled.MenuBook,
                    route = "services/jobs/education",
                    tone = QuickServiceTone.PRIMARY
                ),
                QuickServiceItem(
                    label = AppStrings.svcEmergency.get(lang),
                    icon = Icons.Filled.LocalHospital,
                    route = "services/directory/emergency",
                    tone = QuickServiceTone.ERROR
                ),
                QuickServiceItem(
                    label = AppStrings.svcInstitutions.get(lang),
                    subtitle = if (lang == AppLang.BN) "স্কুল, মাদ্রাসা ও অফিস" else "Schools, Mosques & Offices",
                    icon = Icons.Filled.School,
                    route = "services/directory/institutions",
                    tone = QuickServiceTone.PRIMARY
                ),
                QuickServiceItem(
                    label = AppStrings.svcBusinesses.get(lang),
                    subtitle = if (lang == AppLang.BN) "বাজার, দোকান ও সেবা" else "Bazar Shops & Services",
                    icon = Icons.Filled.Business,
                    route = "services/directory/businesses",
                    tone = QuickServiceTone.TERTIARY
                ),
                QuickServiceItem(
                    label = AppStrings.svcAgriculture.get(lang),
                    subtitle = if (lang == AppLang.BN) "ফসল, বীজ ও প্রাণিসম্পদ" else "Crops, Seeds & Livestock",
                    icon = Icons.Filled.Agriculture,
                    route = "services/directory/agriculture",
                    tone = QuickServiceTone.SECONDARY
                ),
                QuickServiceItem(
                    label = AppStrings.svcNotices.get(lang),
                    subtitle = if (lang == AppLang.BN) "ঘোষণা, ক্যাম্প ও ইভেন্ট" else "Alerts, Camps & Events",
                    icon = Icons.Filled.Campaign,
                    route = "services/directory/notices",
                    tone = QuickServiceTone.ERROR
                )
            )
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                quickItems.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { item ->
                            val (badgeBg, badgeTint) = when (item.tone) {
                                QuickServiceTone.PRIMARY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
                                QuickServiceTone.SECONDARY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
                                QuickServiceTone.TERTIARY -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
                                QuickServiceTone.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
                            }
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 74.dp)
                                    .clickable { onOpenServiceRoute(item.route) },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (item.subtitle.isNotBlank()) badgeTint.copy(alpha = 0.28f)
                                    else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                ),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = badgeBg
                                    ) {
                                        Icon(
                                            imageVector = item.icon,
                                            contentDescription = null,
                                            modifier = Modifier.padding(8.dp).size(20.dp),
                                            tint = badgeTint
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.bodySmall,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (item.subtitle.isNotBlank()) {
                                            Text(
                                                text = item.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = badgeTint,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (pair.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenServiceRoute("services/complaint") },
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.errorContainer
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ReportProblem,
                                contentDescription = null,
                                modifier = Modifier.padding(8.dp).size(20.dp),
                                tint = MaterialTheme.colorScheme.error
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = AppStrings.svcComplaint.get(lang),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            SectionHeader(title = AppStrings.latestPosts.get(lang), actionLabel = AppStrings.seeAll.get(lang)) {
                onOpenCommunity()
            }
        }

        if (posts.isEmpty()) {
            item {
                EmptyCommunityState(
                    title = if (lang == AppLang.BN) "এখনও কোনো কমিউনিটি পোস্ট নেই" else "No community posts yet",
                    subtitle = if (lang == AppLang.BN) "কমিউনিটি ট্যাবে গিয়ে প্রথম পোস্ট তৈরি করুন।" else "Head to the Community tab to share the first local update."
                )
            }
        } else {
            items(posts, key = { it.id }) { post ->
                val catLabel = PostCategory.entries.firstOrNull { it.name == post.category }?.label(lang) ?: post.category
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOpenCommunity() },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(post.authorName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                if (post.authorVerified) {
                                    Spacer(Modifier.width(6.dp))
                                    VerifiedResidentBadge(lang = lang, compact = true)
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer
                            ) {
                                Text(
                                    text = catLabel,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        if (post.title.isNotBlank()) {
                            Text(post.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                        }
                        Text(post.content, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${AppStrings.wardLabel(post.wardNumber, lang)} • ${formatTimestamp(post.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item {
            NonGovtDisclaimerBanner(lang = lang)
            Spacer(Modifier.height(12.dp))
        }
    }
}

private enum class QuickServiceTone {
    PRIMARY,
    SECONDARY,
    TERTIARY,
    ERROR
}

private data class QuickServiceItem(
    val label: String,
    val icon: ImageVector,
    val route: String,
    val subtitle: String = "",
    val tone: QuickServiceTone = QuickServiceTone.PRIMARY
)

@Composable
private fun SectionHeader(title: String, actionLabel: String? = null, onAction: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        if (actionLabel != null) {
            TextButton(onClick = onAction) {
                Text(actionLabel)
            }
        }
    }
}
