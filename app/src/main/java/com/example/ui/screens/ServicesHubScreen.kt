package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Agriculture
import androidx.compose.material.icons.filled.Bloodtype
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LocalHospital
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.ui.components.NonGovtDisclaimerBanner

private enum class ServiceTone {
    PRIMARY,
    SECONDARY,
    TERTIARY,
    ERROR
}

private data class ServiceBoxModel(
    val id: String,
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val route: String,
    val tone: ServiceTone
)

@Composable
private fun toneColors(tone: ServiceTone): Pair<Color, Color> = when (tone) {
    ServiceTone.PRIMARY -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.primary
    ServiceTone.SECONDARY -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.secondary
    ServiceTone.TERTIARY -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.tertiary
    ServiceTone.ERROR -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.error
}

@Composable
fun ServicesHubScreen(
    lang: AppLang,
    onNavigate: (String) -> Unit
) {
    val gridServices = listOf(
        ServiceBoxModel(
            id = "blood",
            title = AppStrings.svcBlood.get(lang),
            subtitle = if (lang == AppLang.BN) "রক্তদাতা খুঁজুন ও জরুরি অনুরোধ করুন" else "Find donors & urgent requests",
            icon = Icons.Filled.Bloodtype,
            route = "services/blood",
            tone = ServiceTone.ERROR
        ),
        ServiceBoxModel(
            id = "marketplace",
            title = AppStrings.svcMarketplace.get(lang),
            subtitle = if (lang == AppLang.BN) "স্থানীয় পণ্য, জমি ও ভাড়া বিজ্ঞাপন" else "Local goods, land & rentals",
            icon = Icons.Filled.Storefront,
            route = "services/marketplace",
            tone = ServiceTone.TERTIARY
        ),
        ServiceBoxModel(
            id = "matrimonial",
            title = AppStrings.svcMatrimonial.get(lang),
            subtitle = if (lang == AppLang.BN) "সুরক্ষিত পাত্র-পাত্রী প্রোফাইল" else "Consent-based profiles",
            icon = Icons.Filled.Favorite,
            route = "services/matrimonial",
            tone = ServiceTone.PRIMARY
        ),
        ServiceBoxModel(
            id = "jobs",
            title = AppStrings.svcJobs.get(lang),
            subtitle = if (lang == AppLang.BN) "স্থানীয়, বেসরকারি ও সরকারি চাকরি" else "Local, private & govt circulars",
            icon = Icons.Filled.Work,
            route = "services/jobs/jobs",
            tone = ServiceTone.SECONDARY
        ),
        ServiceBoxModel(
            id = "education",
            title = AppStrings.svcEducation.get(lang),
            subtitle = if (lang == AppLang.BN) "টিউশন, বৃত্তি ও ভর্তি তথ্য" else "Tuition, scholarships & notices",
            icon = Icons.Filled.MenuBook,
            route = "services/jobs/education",
            tone = ServiceTone.PRIMARY
        ),
        ServiceBoxModel(
            id = "emergency",
            title = AppStrings.svcEmergency.get(lang),
            subtitle = if (lang == AppLang.BN) "অ্যাম্বুলেন্স, ডাক্তার, গুরুত্বপূর্ণ ব্যক্তি ও প্রতিষ্ঠান" else "Ambulance, doctors, key persons & institutes",
            icon = Icons.Filled.LocalHospital,
            route = "services/directory/emergency",
            tone = ServiceTone.ERROR
        ),
        ServiceBoxModel(
            id = "institutions",
            title = AppStrings.svcInstitutions.get(lang),
            subtitle = if (lang == AppLang.BN) "স্কুল, মাদ্রাসা, মসজিদ ও ইউনিয়ন অফিস" else "Schools, mosques, clinics & offices",
            icon = Icons.Filled.School,
            route = "services/directory/institutions",
            tone = ServiceTone.PRIMARY
        ),
        ServiceBoxModel(
            id = "businesses",
            title = AppStrings.svcBusinesses.get(lang),
            subtitle = if (lang == AppLang.BN) "বাজার, ফার্মেসি, বিকাশ ও দোকান" else "Bazar shops, pharmacies & services",
            icon = Icons.Filled.Business,
            route = "services/directory/businesses",
            tone = ServiceTone.TERTIARY
        ),
        ServiceBoxModel(
            id = "agriculture",
            title = AppStrings.svcAgriculture.get(lang),
            subtitle = if (lang == AppLang.BN) "ফসল, সার-বীজ, সেচ ও প্রাণিসম্পদ" else "Crops, seeds, irrigation & livestock",
            icon = Icons.Filled.Agriculture,
            route = "services/directory/agriculture",
            tone = ServiceTone.SECONDARY
        ),
        ServiceBoxModel(
            id = "notices",
            title = AppStrings.svcNotices.get(lang),
            subtitle = if (lang == AppLang.BN) "জরুরি ঘোষণা, ক্যাম্প ও ইভেন্ট" else "Union alerts, health camps & events",
            icon = Icons.Filled.Campaign,
            route = "services/directory/notices",
            tone = ServiceTone.ERROR
        )
    )

    val complaintService = ServiceBoxModel(
        id = "complaint",
        title = AppStrings.svcComplaint.get(lang),
        subtitle = if (lang == AppLang.BN) {
            "দোকান, সরকারি প্রতিষ্ঠান বা কর্মচারীর বিরুদ্ধে অনিয়ম ও দুর্নীতির অভিযোগ (ছবি/নথি সহ)"
        } else {
            "Report misconduct or corruption against any shop, govt organization, or employee with evidence"
        },
        icon = Icons.Filled.ReportProblem,
        route = "services/complaint",
        tone = ServiceTone.ERROR
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = AppStrings.quickServices.get(lang),
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = AppStrings.freePolicyBadge.get(lang),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }

        items(gridServices.chunked(2)) { pair ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                pair.forEach { item ->
                    SingleServiceGridBox(
                        item = item,
                        onClick = { onNavigate(item.route) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f))
                }
            }
        }

        item {
            val (badgeBg, badgeTint) = toneColors(complaintService.tone)
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("service_box_${complaintService.id}")
                    .clickable { onNavigate(complaintService.route) },
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, badgeTint.copy(alpha = 0.25f)),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = badgeBg
                    ) {
                        Icon(
                            imageVector = complaintService.icon,
                            contentDescription = null,
                            modifier = Modifier
                                .padding(12.dp)
                                .size(26.dp),
                            tint = badgeTint
                        )
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = complaintService.title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = complaintService.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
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

        item {
            NonGovtDisclaimerBanner(lang = lang)
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun SingleServiceGridBox(
    item: ServiceBoxModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val (badgeBg, badgeTint) = toneColors(item.tone)
    Card(
        modifier = modifier
            .heightIn(min = 132.dp)
            .testTag("service_box_${item.id}")
            .clickable(onClick = onClick),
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
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = badgeBg
                ) {
                    Icon(
                        imageVector = item.icon,
                        contentDescription = null,
                        modifier = Modifier
                            .padding(10.dp)
                            .size(22.dp),
                        tint = badgeTint
                    )
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
