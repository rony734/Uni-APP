package com.example.data.model

import androidx.annotation.Keep
import com.example.i18n.AppLang
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val OWNER_EMAIL = "rony.shuvo006@gmail.com"
val OWNER_EMAILS = setOf("rony.shuvo006@gmail.com", "rony@ryans.com")
fun isOwnerEmail(email: String?): Boolean =
    email != null && OWNER_EMAILS.any { it.equals(email.trim(), ignoreCase = true) }

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class AdminRole(val titleBn: String, val titleEn: String, val defaultPermissions: List<String>) {
    GENERAL_ADMIN(
        "সাধারণ প্রশাসক",
        "General Administrator",
        listOf("MODERATE_CONTENT", "MANAGE_VERIFICATIONS", "MANAGE_MARRIAGE", "MANAGE_MARKETPLACE", "MANAGE_JOBS_EDU", "MANAGE_EMERGENCY", "MANAGE_INFO", "MANAGE_WARDS", "MANAGE_COMPLAINTS")
    ),
    CONTENT_MODERATOR(
        "মডারেটর (তথ্য, সেবা, বাজার ও পোস্ট)",
        "Moderator (Info, Services, Market & Posts)",
        listOf("MODERATE_CONTENT", "MANAGE_INFO", "MANAGE_EMERGENCY", "MANAGE_MARKETPLACE", "MANAGE_JOBS_EDU", "MANAGE_COMPLAINTS")
    ),
    VERIFICATION_MANAGER("বাসিন্দা যাচাই ব্যবস্থাপক", "Resident Verification Manager", listOf("MANAGE_VERIFICATIONS")),
    MARRIAGE_MANAGER("বিবাহ বিভাগ ব্যবস্থাপক", "Marriage Section Manager", listOf("MANAGE_MARRIAGE")),
    MARKETPLACE_MANAGER("হাট-বাজার ব্যবস্থাপক", "Marketplace Manager", listOf("MANAGE_MARKETPLACE")),
    JOB_EDUCATION_MANAGER("চাকরি ও শিক্ষা ব্যবস্থাপক", "Job & Education Manager", listOf("MANAGE_JOBS_EDU")),
    EMERGENCY_MANAGER("জরুরি সেবা ব্যবস্থাপক", "Emergency Service Manager", listOf("MANAGE_EMERGENCY")),
    INFO_MANAGER("তথ্য ব্যবস্থাপক", "Information Manager", listOf("MANAGE_INFO"));

    fun label(lang: AppLang) = if (lang == AppLang.BN) titleBn else titleEn
}

data class AdminPermissionSpec(val key: String, val bn: String, val en: String) {
    fun label(lang: AppLang) = if (lang == AppLang.BN) bn else en
}

val ADMIN_PERMISSION_CATALOG = listOf(
    AdminPermissionSpec("MODERATE_CONTENT", "অপেক্ষমান পোস্ট প্রকাশ, সম্পাদনা ও রিপোর্ট মডারেশন", "Publish pending posts, edit posts & review reports"),
    AdminPermissionSpec("MANAGE_INFO", "প্রতিষ্ঠান, ব্যবসা, কৃষি ও কমিউনিটি নোটিশ যোগ/আপডেট", "Manage & update organizations, businesses, agriculture & notices"),
    AdminPermissionSpec("MANAGE_EMERGENCY", "জরুরি সেবা ও হেল্পলাইন যোগ/আপডেট", "Manage & update emergency services & contacts"),
    AdminPermissionSpec("MANAGE_MARKETPLACE", "হাট-বাজার বিজ্ঞাপন অনুমোদন ও তথ্য আপডেট", "Approve, reject & update marketplace listings"),
    AdminPermissionSpec("MANAGE_JOBS_EDU", "চাকরি ও শিক্ষা সংক্রান্ত তথ্য যোগ/আপডেট", "Publish & update jobs & education notices"),
    AdminPermissionSpec("MANAGE_COMPLAINTS", "অভিযোগ ও দুর্নীতি প্রতিবেদন পর্যালোচনা", "Review & resolve confidential complaints"),
    AdminPermissionSpec("MANAGE_MARRIAGE", "বিবাহ প্রোফাইল অনুমোদন ও ব্যবস্থাপনা", "Approve & moderate matrimonial profiles"),
    AdminPermissionSpec("MANAGE_VERIFICATIONS", "বাসিন্দা যাচাইকরণ ব্যাজ অনুমোদন", "Review resident verification requests")
)

enum class PostCategory(val bn: String, val en: String, val defaultDirect: Boolean) {
    GENERAL("সাধারণ পোস্ট", "General", true),
    GREETINGS("শুভেচ্ছা", "Greetings", true),
    DISCUSSION("আলোচনা", "Discussion", true),
    LOST_FOUND("হারানো ও প্রাপ্তি", "Lost & Found", true),
    BLOOD_EMERGENCY("জরুরি রক্ত", "Blood Emergency", true),
    EVENT("স্থানীয় অনুষ্ঠান", "Local Event", true),
    JOB_AD("চাকরির বিজ্ঞাপন", "Job Ad", false),
    BUSINESS_AD("ব্যবসায়িক বিজ্ঞাপন", "Business Ad", false),
    DONATION_REQUEST("সহায়তা ও অনুদান", "Donation & Help", false),
    PROPERTY_NOTICE("জমি ও সম্পত্তি", "Property Notice", false);

    fun label(lang: AppLang) = if (lang == AppLang.BN) bn else en
}

enum class MarketplaceCategory(val bn: String, val en: String, val requiresApproval: Boolean) {
    ELECTRONICS("ইলেকট্রনিক্স", "Electronics", false),
    MOBILE_PHONES("মোবাইল ফোন", "Mobile Phones", false),
    COMPUTERS("কম্পিউটার", "Computers", false),
    FURNITURE("আসবাবপত্র", "Furniture", false),
    CLOTHING("পোশাক", "Clothing", false),
    HOUSEHOLD("গৃহস্থালি পণ্য", "Household", false),
    AGRICULTURE("কৃষিপণ্য", "Agricultural", false),
    MOTORCYCLES("মোটরসাইকেল", "Motorcycles", true),
    BICYCLES("বাইসাইকেল", "Bicycles", false),
    CARS("গাড়ি", "Cars", true),
    LAND("জমি", "Land", true),
    HOUSES("বাড়ি", "Houses", true),
    SHOPS("দোকান", "Shops", true),
    RENTALS("ভাড়া", "Rentals", true),
    OTHER("অন্যান্য", "Other", false);

    fun label(lang: AppLang) = if (lang == AppLang.BN) bn else en
}

val BLOOD_GROUPS = listOf("A+", "A-", "B+", "B-", "O+", "O-", "AB+", "AB-")

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val email: String = "",
    val phone: String = "",
    val gender: String = "UNSPECIFIED",
    val dob: String = "",
    val wardNumber: Int = 0,
    val villageName: String = "",
    val address: String = "",
    val bio: String = "",
    val photoUrl: String = "",
    val verificationStatus: String = "NOT_SUBMITTED",
    val verifiedResident: Boolean = false,
    val accountStatus: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserBadge(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val wardNumber: Int = 0,
    val villageName: String = "",
    val photoUrl: String = "",
    val verifiedResident: Boolean = false,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAccount(
    @DocumentId val id: String = "",
    val adminUid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "CONTENT_MODERATOR",
    val permissions: List<String> = emptyList(),
    val active: Boolean = true,
    val assignedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

data class AdminSession(
    val isOwner: Boolean = false,
    val adminAccount: AdminAccount? = null
) {
    val isAnyAdmin: Boolean get() = isOwner || (adminAccount?.active == true)
    val isGeneralAdmin: Boolean get() = isOwner || (adminAccount?.active == true && adminAccount.role == AdminRole.GENERAL_ADMIN.name)
    fun hasPermission(perm: String, role: AdminRole? = null): Boolean {
        if (isOwner || isGeneralAdmin) return true
        val acc = adminAccount ?: return false
        if (!acc.active) return false
        if (role != null && acc.role == role.name) return true
        return perm in acc.permissions
    }
}

@Keep
@IgnoreExtraProperties
data class ResidentVerification(
    @DocumentId val id: String = "",
    val userId: String = "",
    val fullName: String = "",
    val wardNumber: Int = 1,
    val villageName: String = "",
    val addressDetails: String = "",
    val identityReference: String = "",
    val note: String = "",
    val status: String = "PENDING",
    val reviewNote: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Ward(
    @DocumentId val id: String = "",
    val wardNumber: Int = 1,
    val nameBn: String = "",
    val nameEn: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Village(
    @DocumentId val id: String = "",
    val wardNumber: Int = 1,
    val nameBn: String = "",
    val nameEn: String = "",
    val description: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PlatformSettings(
    @DocumentId val id: String = "",
    val appTitleBn: String = "৬ নং ত্রিলোচনপুর ইউনিয়ন",
    val appTitleEn: String = "6 No. Trilochonpur Union",
    val aboutTextBn: String = "৬ নং ত্রিলোচনপুর ইউনিয়নের বাসিন্দাদের জন্য সম্পূর্ণ বিনামূল্যে পরিচালিত একটি বেসরকারি ডিজিটাল কমিউনিটি প্ল্যাটফর্ম।",
    val aboutTextEn: String = "A completely free, privately operated digital community platform for residents of 6 No. Trilochonpur Union.",
    val contactEmail: String = OWNER_EMAIL,
    val contactPhone: String = "",
    val directPublishCategories: List<String> = PostCategory.entries.filter { it.defaultDirect }.map { it.name },
    val approvalRequiredCategories: List<String> = PostCategory.entries.filter { !it.defaultDirect }.map { it.name },
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val authorWard: Int = 0,
    val category: String = PostCategory.GENERAL.name,
    val title: String = "",
    val content: String = "",
    val wardNumber: Int = 0,
    val villageName: String = "",
    val imageUrl: String = "",
    val status: String = "PUBLISHED",
    val likesCount: Long = 0L,
    val commentsCount: Long = 0L,
    val moderationNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PostComment(
    @DocumentId val id: String = "",
    val postId: String = "",
    val postStatus: String = "PUBLISHED",
    val authorId: String = "",
    val authorName: String = "",
    val authorVerified: Boolean = false,
    val parentCommentId: String = "",
    val content: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedPost(
    @DocumentId val id: String = "",
    val postId: String = "",
    val title: String = "",
    val authorName: String = "",
    val category: String = "",
    @ServerTimestamp val savedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BlockedUser(
    @DocumentId val id: String = "",
    val blockedUid: String = "",
    val blockedName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarriageProfile(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val profileType: String = "BRIDE",
    val displayName: String = "",
    val age: Int = 22,
    val height: String = "",
    val education: String = "",
    val occupation: String = "",
    val maritalStatus: String = "Never Married",
    val religion: String = "",
    val wardNumber: Int = 1,
    val villageName: String = "",
    val about: String = "",
    val partnerPreferences: String = "",
    val contactPreference: String = "Contact request only",
    val status: String = "PENDING",
    val moderationNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarriageRequest(
    @DocumentId val id: String = "",
    val profileId: String = "",
    val profileDisplayName: String = "",
    val profileOwnerId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val message: String = "",
    val senderContactInfo: String = "",
    val ownerContactReply: String = "",
    val status: String = "PENDING",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class MarketplaceListing(
    @DocumentId val id: String = "",
    val sellerId: String = "",
    val sellerName: String = "",
    val sellerVerified: Boolean = false,
    val title: String = "",
    val description: String = "",
    val category: String = MarketplaceCategory.OTHER.name,
    val priceBdt: Long = 0L,
    val wardNumber: Int = 1,
    val villageName: String = "",
    val contactNote: String = "",
    val imageUrl: String = "",
    val status: String = "PENDING",
    val moderationNote: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloodDonor(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val bloodGroup: String = "O+",
    val wardNumber: Int = 1,
    val villageName: String = "",
    val lastDonationDate: String = "",
    val available: Boolean = true,
    val listed: Boolean = true,
    val consentToShareContact: Boolean = false,
    val contactPhone: String = "",
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class BloodRequest(
    @DocumentId val id: String = "",
    val requesterId: String = "",
    val requesterName: String = "",
    val patientName: String = "",
    val bloodGroup: String = "O+",
    val unitsNeeded: Int = 1,
    val hospitalOrLocation: String = "",
    val wardNumber: Int = 1,
    val contactPhone: String = "",
    val urgency: String = "URGENT",
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class JobPost(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val title: String = "",
    val organization: String = "",
    val jobType: String = "LOCAL",
    val location: String = "",
    val salaryOrNote: String = "",
    val applicationInfo: String = "",
    val contactInfo: String = "",
    val expiryDate: String = "",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EducationNotice(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val category: String = "NOTICE",
    val title: String = "",
    val details: String = "",
    val subjectOrClass: String = "",
    val scheduleOrFee: String = "",
    val wardNumber: Int = 0,
    val contactInfo: String = "",
    val status: String = "OPEN",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class EmergencyContact(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val serviceType: String = "AMBULANCE",
    val name: String = "",
    val profession: String = "",
    val phone: String = "",
    val address: String = "",
    val wardNumber: Int = 0,
    val officialSourceNote: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LocalDirectoryEntry(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val domain: String = "BUSINESS",
    val subCategory: String = "",
    val name: String = "",
    val description: String = "",
    val headOrContactName: String = "",
    val hoursOrSeason: String = "",
    val extraNote: String = "",
    val wardNumber: Int = 0,
    val villageName: String = "",
    val contactPhone: String = "",
    val active: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CommunityNotice(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val noticeType: String = "ANNOUNCEMENT",
    val title: String = "",
    val body: String = "",
    val wardNumber: Int = 0,
    val eventDate: String = "",
    val venue: String = "",
    val organizerOrContact: String = "",
    val pinned: Boolean = false,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ContentReport(
    @DocumentId val id: String = "",
    val reporterId: String = "",
    val targetType: String = "POST",
    val targetId: String = "",
    val reason: String = "",
    val status: String = "OPEN",
    val resolvedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AppNotification(
    @DocumentId val id: String = "",
    val recipientId: String = "",
    val senderId: String = "",
    val type: String = "ANNOUNCEMENT",
    val title: String = "",
    val message: String = "",
    val read: Boolean = false,
    val targetRoute: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AdminAuditLog(
    @DocumentId val id: String = "",
    val actorUid: String = "",
    val actorEmail: String = "",
    val action: String = "",
    val targetCollection: String = "",
    val targetId: String = "",
    val details: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

enum class ComplaintTargetType(val bn: String, val en: String) {
    SHOP("দোকান / ব্যবসা", "Shop / Business"),
    GOVT_ORG("সরকারি প্রতিষ্ঠান", "Govt Organization"),
    GOVT_EMPLOYEE("সরকারি কর্মচারী / কর্মকর্তা", "Govt Employee");

    fun label(lang: AppLang) = if (lang == AppLang.BN) bn else en
}

@Keep
@IgnoreExtraProperties
data class Complaint(
    @DocumentId val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val targetType: String = ComplaintTargetType.SHOP.name,
    val targetName: String = "",
    val departmentOrCategory: String = "",
    val wardNumber: Int = 0,
    val locationDetails: String = "",
    val subject: String = "",
    val description: String = "",
    val corruptionRelated: Boolean = false,
    val attachmentName: String = "",
    val attachmentMimeType: String = "",
    val attachmentDataBase64: String = "",
    val status: String = "SUBMITTED",
    val adminResponse: String = "",
    val reviewedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

