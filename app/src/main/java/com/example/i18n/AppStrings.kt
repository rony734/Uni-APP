package com.example.i18n

enum class AppLang(val label: String) {
    BN("বাংলা"),
    EN("English")
}

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

data class UiText(val bn: String, val en: String) {
    fun get(lang: AppLang): String = if (lang == AppLang.BN) bn else en
}

object AppStrings {
    val appTitle = UiText("৬ নং ত্রিলোচনপুর ইউনিয়ন", "6 No. Trilochonpur Union")
    val appSubtitle = UiText("বেসরকারি স্থানীয় কমিউনিটি প্ল্যাটফর্ম", "Independent Local Community Platform")
    val nonGovtBanner = UiText(
        "এটি একটি সম্পূর্ণ বিনামূল্যের বেসরকারি কমিউনিটি উদ্যোগ — কোনো সরকারি বা ইউনিয়ন পরিষদ অ্যাপ নয়।",
        "A 100% free private community initiative — not an official Union Parishad or government app."
    )
    val freePolicyBadge = UiText("সম্পূর্ণ বিনামূল্যে • বিজ্ঞাপনমুক্ত", "100% Free • No Ads or Fees")
    val signInTitle = UiText("ত্রিলোচনপুর কমিউনিটিতে স্বাগতম", "Welcome to Trilochonpur Community")
    val signInDesc = UiText(
        "স্থানীয় সংবাদ, রক্তদাতা, হাট-বাজার, চাকরি, বিবাহ, ও জরুরি সেবার সাথে যুক্ত হতে Google দিয়ে সাইন ইন করুন।",
        "Sign in with Google to access local news, blood donors, marketplace, jobs, matrimonial, and emergency services."
    )
    val signInWithGoogle = UiText("Google দিয়ে সাইন ইন করুন", "Sign in with Google")

    // Bottom Navigation
    val navHome = UiText("হোম", "Home")
    val navCommunity = UiText("কমিউনিটি", "Community")
    val navServices = UiText("সেবা", "Services")
    val navNotifications = UiText("বিজ্ঞপ্তি", "Alerts")
    val navProfile = UiText("প্রোফাইল", "Profile")

    // Home
    val searchPlaceholder = UiText("পোস্ট, রক্তদাতা, বাজার, চাকরি বা সেবা খুঁজুন...", "Search posts, donors, market, jobs, services...")
    val importantNotices = UiText("গুরুত্বপূর্ণ নোটিশ ও ঘোষণা", "Important Notices & Events")
    val emergencyQuick = UiText("জরুরি সহায়তা ও রক্ত", "Emergency & Blood Help")
    val quickServices = UiText("কমিউনিটি সেবাসমূহ", "Community Services")
    val latestPosts = UiText("সাম্প্রতিক কমিউনিটি পোস্ট", "Latest Community Posts")
    val seeAll = UiText("সব দেখুন", "See All")

    // Services
    val svcBlood = UiText("রক্তদাতা ও জরুরি রক্ত", "Blood Donors & Requests")
    val svcMarketplace = UiText("স্থানীয় হাট-বাজার", "Local Marketplace")
    val svcMatrimonial = UiText("বিবাহ ও পাত্র-পাত্রী", "Matrimonial")
    val svcJobsEdu = UiText("চাকরি ও শিক্ষা", "Jobs & Education")
    val svcJobs = UiText("চাকরি ও বিজ্ঞপ্তি", "Jobs & Circulars")
    val svcEducation = UiText("শিক্ষা ও টিউশন", "Education & Tuition")
    val svcEmergency = UiText("জরুরি নম্বর ও চিকিৎসা", "Emergency Contacts")
    val svcInstitutions = UiText("শিক্ষা ও ধর্মীয় প্রতিষ্ঠান", "Local Institutions")
    val svcBusinesses = UiText("স্থানীয় ব্যবসা ও বাজার", "Local Businesses")
    val svcAgriculture = UiText("কৃষি তথ্য ও পরামর্শ", "Agriculture & Farming")
    val svcNotices = UiText("নোটিশ ও ইভেন্ট", "Notices & Events")
    val svcComplaint = UiText("অভিযোগ ও দুর্নীতি প্রতিবেদন", "Complaint & Corruption Report")
    val svcReports = UiText("প্রতিবেদন ও পরিসংখ্যান", "Service Reports")

    // Verification & Badges
    val verifiedResident = UiText("যাচাইকৃত বাসিন্দা", "Verified Resident")
    val unverifiedResident = UiText("অযাচাইকৃত সদস্য", "Community Member")
    val verificationDisclaimer = UiText(
        "বাসিন্দা ব্যাজ শুধুমাত্র এই প্ল্যাটফর্মের অভ্যন্তরীণ যাচাই — এটি কোনো সরকারি পরিচয়পত্র নয়।",
        "The Resident Badge is an internal platform verification only, not a government ID."
    )

    // Common actions
    val save = UiText("সংরক্ষণ করুন", "Save")
    val submit = UiText("জমা দিন", "Submit")
    val cancel = UiText("বাতিল", "Cancel")
    val retry = UiText("পুনরায় চেষ্টা করুন", "Retry")
    val approve = UiText("অনুমোদন", "Approve")
    val reject = UiText("বাতিল করুন", "Reject")
    val delete = UiText("মুছুন", "Delete")
    val report = UiText("রিপোর্ট", "Report")
    val allWards = UiText("সকল ওয়ার্ড", "All Wards")
    fun wardLabel(ward: Int, lang: AppLang): String =
        if (ward <= 0) allWards.get(lang)
        else if (lang == AppLang.BN) "ওয়ার্ড নং $ward" else "Ward $ward"
}
