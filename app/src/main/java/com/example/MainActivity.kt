package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AdminRole
import com.example.data.firebase.authStateFlow
import com.example.data.firebase.signOutUser
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.repository.CommunityRepository
import com.example.data.repository.ServicesRepository
import com.example.data.repository.UserAndAdminRepository
import com.example.i18n.AppLang
import com.example.i18n.AppStrings
import com.example.i18n.PreferencesManager
import com.example.i18n.ThemeMode
import com.example.i18n.UserPrefs
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.BloodScreen
import com.example.ui.screens.CommunityScreen
import com.example.ui.screens.ComplaintScreen
import com.example.ui.screens.DirectoryScreen
import com.example.ui.screens.DirectorySection
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JobsEduSection
import com.example.ui.screens.JobsEducationScreen
import com.example.ui.screens.MarketplaceScreen
import com.example.ui.screens.MatrimonialScreen
import com.example.ui.screens.NotificationsScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ServiceReportsScreen
import com.example.ui.screens.ServicesHubScreen
import com.example.ui.theme.TrilochonpurTheme
import com.example.ui.viewmodel.AdminViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.ServicesViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private data class TopNavDest(
    val route: String,
    val labelBn: String,
    val labelEn: String,
    val icon: ImageVector,
    val tag: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val prefsManager = PreferencesManager(applicationContext)

        setContent {
            val prefs by prefsManager.prefsFlow.collectAsStateWithLifecycle(initialValue = UserPrefs())
            val darkTheme = when (prefs.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            var authReady by remember { mutableStateOf(false) }
            var currentUser by remember { mutableStateOf<FirebaseUser?>(null) }
            LaunchedEffect(Unit) {
                val initial = withContext(Dispatchers.IO) { Firebase.auth.currentUser }
                currentUser = initial
                authReady = true
                Firebase.auth.authStateFlow().collect { currentUser = it }
            }
            val appScope = rememberCoroutineScope()

            TrilochonpurTheme(darkTheme = darkTheme) {
                val user = currentUser
                if (!authReady) {
                    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
                } else if (user == null) {
                    AuthScreen(
                        lang = prefs.lang,
                        onLangChange = { newLang -> appScope.launch { prefsManager.setLanguage(newLang) } },
                        onAuthSuccess = { /* Reactive authStateFlow automatically transitions to authenticated shell */ }
                    )
                } else {
                    key(user.uid) {
                        AuthenticatedAppShell(
                            uid = user.uid,
                            prefsManager = prefsManager,
                            prefs = prefs
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedAppShell(
    uid: String,
    prefsManager: PreferencesManager,
    prefs: UserPrefs
) {
    val context = LocalContext.current
    val dbState by produceState<FirebaseFirestore?>(initialValue = null, context) {
        value = withContext(Dispatchers.IO) {
            FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
        }
    }
    val db = dbState
    if (db == null) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {}
        return
    }
    val userRepo = remember(db) { UserAndAdminRepository(db) }
    val communityRepo = remember(db) { CommunityRepository(db) }
    val servicesRepo = remember(db) { ServicesRepository(db) }

    val mainVm: MainViewModel = viewModel(
        key = "main_$uid",
        factory = viewModelFactory {
            initializer { MainViewModel(userRepo, communityRepo, prefsManager, uid) }
        }
    )
    val servicesVm: ServicesViewModel = viewModel(
        key = "services_$uid",
        factory = viewModelFactory {
            initializer { ServicesViewModel(servicesRepo, uid) }
        }
    )

    val lang = prefs.lang
    val profileState by mainVm.profileState.collectAsStateWithLifecycle()
    val profile = (profileState as? UiState.Success)?.data
    val adminSession by mainVm.adminSession.collectAsStateWithLifecycle()
    val publishedPostsState by mainVm.publishedPostsState.collectAsStateWithLifecycle()

    val bloodRequestsState by servicesVm.bloodRequestsState.collectAsStateWithLifecycle()
    val communityNoticesState by servicesVm.communityNoticesState.collectAsStateWithLifecycle()
    val notificationsState by servicesVm.notificationsState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(mainVm) {
        mainVm.toastEvents.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }
    LaunchedEffect(servicesVm) {
        servicesVm.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
    }

    if (profile?.accountStatus == "BANNED") {
        val scope = rememberCoroutineScope()
        val credentialManager = remember(context) { CredentialManager.create(context) }
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = if (lang == AppLang.BN) "অ্যাকাউন্ট স্থগিত করা হয়েছে" else "Account Restricted",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = if (lang == AppLang.BN) {
                        "কমিউনিটি নীতিমালা ভঙ্গের কারণে আপনার অ্যাকাউন্টটি নিষিদ্ধ করা হয়েছে।"
                    } else {
                        "This account has been banned by platform administration."
                    },
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { signOutUser(credentialManager, scope) }) {
                    Text(if (lang == AppLang.BN) "লগআউট" else "Sign Out")
                }
            }
        }
        return
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "home"

    val topDestinations = remember {
        listOf(
            TopNavDest("home", AppStrings.navHome.bn, AppStrings.navHome.en, Icons.Filled.Home, "nav_home"),
            TopNavDest("community", AppStrings.navCommunity.bn, AppStrings.navCommunity.en, Icons.Filled.Forum, "nav_community"),
            TopNavDest("services", AppStrings.navServices.bn, AppStrings.navServices.en, Icons.Filled.GridView, "nav_services"),
            TopNavDest("notifications", AppStrings.navNotifications.bn, AppStrings.navNotifications.en, Icons.Filled.Notifications, "nav_notifications"),
            TopNavDest("profile", AppStrings.navProfile.bn, AppStrings.navProfile.en, Icons.Filled.Person, "nav_profile")
        )
    }
    val topRoutes = remember { topDestinations.map { it.route }.toSet() }
    val showTopLevelNav = currentRoute in topRoutes

    val unreadCount = remember(notificationsState) {
        val list = (notificationsState as? UiState.Success)?.data ?: emptyList()
        list.count { !it.read && it.recipientId == uid }
    }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    fun navigateToRoute(route: String) {
        if (route in topRoutes) {
            navigateTop(route)
        } else {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar {
                        topDestinations.forEach { dest ->
                            val selected = currentRoute == dest.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    if (dest.route == "notifications" && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadCount.toString()) } }) {
                                            Icon(dest.icon, contentDescription = dest.labelEn)
                                        }
                                    } else {
                                        Icon(dest.icon, contentDescription = dest.labelEn)
                                    }
                                },
                                label = { Text(if (lang == AppLang.BN) dest.labelBn else dest.labelEn) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        topDestinations.forEach { dest ->
                            NavigationRailItem(
                                selected = currentRoute == dest.route,
                                onClick = { navigateTop(dest.route) },
                                icon = {
                                    if (dest.route == "notifications" && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text(unreadCount.toString()) } }) {
                                            Icon(dest.icon, contentDescription = dest.labelEn)
                                        }
                                    } else {
                                        Icon(dest.icon, contentDescription = dest.labelEn)
                                    }
                                },
                                label = { Text(if (lang == AppLang.BN) dest.labelBn else dest.labelEn) },
                                modifier = Modifier.testTag(dest.tag)
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier
                            .widthIn(max = 920.dp)
                            .fillMaxSize()
                    ) {
                        composable("home") {
                            HomeScreen(
                                lang = lang,
                                profile = profile,
                                noticesState = communityNoticesState,
                                bloodRequestsState = bloodRequestsState,
                                postsState = publishedPostsState,
                                onOpenSearch = { navigateToRoute("search") },
                                onOpenCommunity = { navigateTop("community") },
                                onOpenServiceRoute = { route -> navigateToRoute(route) }
                            )
                        }

                        composable("community") {
                            val villages by mainVm.villages.collectAsStateWithLifecycle()
                            val platformSettings by mainVm.platformSettings.collectAsStateWithLifecycle()
                            val ownPosts by mainVm.ownPosts.collectAsStateWithLifecycle()
                            val savedPosts by mainVm.savedPosts.collectAsStateWithLifecycle()
                            val blockedUsers by mainVm.blockedUsers.collectAsStateWithLifecycle()
                            val selectedPostForComments by mainVm.selectedPostForComments.collectAsStateWithLifecycle()
                            val commentsForSelectedPost by mainVm.commentsForSelectedPost.collectAsStateWithLifecycle()

                            CommunityScreen(
                                lang = lang,
                                currentUserId = uid,
                                profile = profile,
                                villages = villages,
                                settings = platformSettings,
                                postsState = publishedPostsState,
                                ownPosts = ownPosts,
                                savedPosts = savedPosts,
                                blockedUsers = blockedUsers,
                                selectedPostForComments = selectedPostForComments,
                                commentsState = commentsForSelectedPost,
                                onCreatePost = mainVm::createPost,
                                onToggleLike = mainVm::toggleLike,
                                onOpenComments = mainVm::openComments,
                                onAddComment = mainVm::addComment,
                                onToggleSave = mainVm::toggleSavePost,
                                onReport = mainVm::reportContent,
                                onBlockUser = mainVm::blockUser,
                                onDeletePost = mainVm::deleteOwnPost
                            )
                        }

                        composable("services") {
                            ServicesHubScreen(
                                lang = lang,
                                onNavigate = { route -> navigateToRoute(route) }
                            )
                        }

                        composable("notifications") {
                            NotificationsScreen(
                                lang = lang,
                                prefs = prefs,
                                notificationsState = notificationsState,
                                onMarkRead = servicesVm::markNotificationRead,
                                onUpdatePref = mainVm::setNotificationPref,
                                onNavigate = { route -> navigateToRoute(route) }
                            )
                        }

                        composable("profile") {
                            val verificationState by mainVm.verificationState.collectAsStateWithLifecycle()
                            val villages by mainVm.villages.collectAsStateWithLifecycle()
                            val blockedUsers by mainVm.blockedUsers.collectAsStateWithLifecycle()

                            ProfileScreen(
                                lang = lang,
                                prefs = prefs,
                                profileState = profileState,
                                verificationState = verificationState,
                                adminSession = adminSession,
                                villages = villages,
                                blockedUsers = blockedUsers,
                                onLangChange = mainVm::setLanguage,
                                onThemeChange = mainVm::setThemeMode,
                                onUpdateProfile = mainVm::updateProfile,
                                onSubmitVerification = mainVm::submitVerification,
                                onUnblockUser = mainVm::unblockUser,
                                onSubmitDeletionRequest = mainVm::submitAccountDeletion,
                                onOpenAdminPanel = {
                                    if (adminSession.isAnyAdmin) navigateToRoute("admin")
                                }
                            )
                        }

                        composable("services/blood") {
                            val villages by mainVm.villages.collectAsStateWithLifecycle()
                            val bloodDonorsState by servicesVm.bloodDonorsState.collectAsStateWithLifecycle()

                            BloodScreen(
                                lang = lang,
                                currentUserId = uid,
                                profile = profile,
                                villages = villages,
                                donorsState = bloodDonorsState,
                                requestsState = bloodRequestsState,
                                onBack = { navController.popBackStack() },
                                onSaveDonor = servicesVm::saveDonor,
                                onCreateRequest = servicesVm::createBloodRequest,
                                onMarkFulfilled = servicesVm::markBloodRequestFulfilled,
                                onReport = mainVm::reportContent
                            )
                        }

                        composable("services/marketplace") {
                            val villages by mainVm.villages.collectAsStateWithLifecycle()
                            val marketplaceState by servicesVm.marketplaceState.collectAsStateWithLifecycle()
                            val ownMarketplace by servicesVm.ownMarketplace.collectAsStateWithLifecycle()
                            val currentSeller = profile ?: UserProfile(userId = uid)
                            MarketplaceScreen(
                                lang = lang,
                                currentUserId = uid,
                                profile = profile,
                                adminSession = adminSession,
                                villages = villages,
                                listingsState = marketplaceState,
                                ownListings = ownMarketplace,
                                onBack = { navController.popBackStack() },
                                onCreateListing = { title, desc, cat, price, ward, village, contact ->
                                    servicesVm.createListing(currentSeller, title, desc, cat, price, ward, village, contact)
                                },
                                onUpdateListing = servicesVm::updateListing,
                                onMarkSold = servicesVm::markListingSold,
                                onDeleteListing = servicesVm::deleteListing,
                                onReport = mainVm::reportContent
                            )
                        }

                        composable("services/matrimonial") {
                            val villages by mainVm.villages.collectAsStateWithLifecycle()
                            val marriageProfilesState by servicesVm.marriageProfilesState.collectAsStateWithLifecycle()
                            val ownMarriageProfiles by servicesVm.ownMarriageProfiles.collectAsStateWithLifecycle()
                            val marriageRequests by servicesVm.marriageRequests.collectAsStateWithLifecycle()

                            MatrimonialScreen(
                                lang = lang,
                                currentUserId = uid,
                                profile = profile,
                                villages = villages,
                                approvedProfilesState = marriageProfilesState,
                                ownProfiles = ownMarriageProfiles,
                                requests = marriageRequests,
                                onBack = { navController.popBackStack() },
                                onCreateProfile = servicesVm::createMarriageProfile,
                                onSendRequest = servicesVm::sendMarriageRequest,
                                onRespondRequest = servicesVm::respondMarriageRequest,
                                onReport = mainVm::reportContent
                            )
                        }

                        composable("services/jobs/{section}") { backStackEntry ->
                            val section = JobsEduSection.fromRouteKey(backStackEntry.arguments?.getString("section"))
                            val jobsState by servicesVm.jobsState.collectAsStateWithLifecycle()
                            val educationState by servicesVm.educationState.collectAsStateWithLifecycle()

                            JobsEducationScreen(
                                lang = lang,
                                section = section,
                                adminSession = adminSession,
                                jobsState = jobsState,
                                educationState = educationState,
                                onBack = { navController.popBackStack() },
                                onCreateJob = servicesVm::createJobPost,
                                onUpdateJob = servicesVm::updateJobPost,
                                onDeleteJob = servicesVm::deleteJobPost,
                                onCreateEducation = servicesVm::createEducationNotice,
                                onUpdateEducation = servicesVm::updateEducationNotice,
                                onDeleteEducation = servicesVm::deleteEducationNotice
                            )
                        }

                        composable("services/jobs") {
                            val jobsState by servicesVm.jobsState.collectAsStateWithLifecycle()
                            val educationState by servicesVm.educationState.collectAsStateWithLifecycle()

                            JobsEducationScreen(
                                lang = lang,
                                section = JobsEduSection.JOBS,
                                adminSession = adminSession,
                                jobsState = jobsState,
                                educationState = educationState,
                                onBack = { navController.popBackStack() },
                                onCreateJob = servicesVm::createJobPost,
                                onUpdateJob = servicesVm::updateJobPost,
                                onDeleteJob = servicesVm::deleteJobPost,
                                onCreateEducation = servicesVm::createEducationNotice,
                                onUpdateEducation = servicesVm::updateEducationNotice,
                                onDeleteEducation = servicesVm::deleteEducationNotice
                            )
                        }

                        composable("services/directory/{section}") { backStackEntry ->
                            val section = DirectorySection.fromRouteKey(backStackEntry.arguments?.getString("section"))
                            val emergencyContactsState by servicesVm.emergencyContactsState.collectAsStateWithLifecycle()
                            val localDirectoryState by servicesVm.localDirectoryState.collectAsStateWithLifecycle()

                            DirectoryScreen(
                                lang = lang,
                                section = section,
                                adminSession = adminSession,
                                emergencyState = emergencyContactsState,
                                directoryState = localDirectoryState,
                                noticesState = communityNoticesState,
                                onBack = { navController.popBackStack() },
                                onCreateEmergency = servicesVm::createEmergencyContact,
                                onUpdateEmergency = servicesVm::updateEmergencyContact,
                                onDeleteEmergency = servicesVm::deleteEmergencyContact,
                                onCreateDirectory = servicesVm::createDirectoryEntry,
                                onUpdateDirectory = servicesVm::updateDirectoryEntry,
                                onDeleteDirectory = servicesVm::deleteDirectoryEntry,
                                onCreateNotice = servicesVm::createCommunityNotice,
                                onUpdateNotice = servicesVm::updateCommunityNotice,
                                onDeleteNotice = servicesVm::deleteCommunityNotice
                            )
                        }

                        composable("services/directory") {
                            val emergencyContactsState by servicesVm.emergencyContactsState.collectAsStateWithLifecycle()
                            val localDirectoryState by servicesVm.localDirectoryState.collectAsStateWithLifecycle()

                            DirectoryScreen(
                                lang = lang,
                                section = DirectorySection.EMERGENCY,
                                adminSession = adminSession,
                                emergencyState = emergencyContactsState,
                                directoryState = localDirectoryState,
                                noticesState = communityNoticesState,
                                onBack = { navController.popBackStack() },
                                onCreateEmergency = servicesVm::createEmergencyContact,
                                onUpdateEmergency = servicesVm::updateEmergencyContact,
                                onDeleteEmergency = servicesVm::deleteEmergencyContact,
                                onCreateDirectory = servicesVm::createDirectoryEntry,
                                onUpdateDirectory = servicesVm::updateDirectoryEntry,
                                onDeleteDirectory = servicesVm::deleteDirectoryEntry,
                                onCreateNotice = servicesVm::createCommunityNotice,
                                onUpdateNotice = servicesVm::updateCommunityNotice,
                                onDeleteNotice = servicesVm::deleteCommunityNotice
                            )
                        }

                        composable("services/complaint") {
                            val localDirectoryState by servicesVm.localDirectoryState.collectAsStateWithLifecycle()
                            val ownComplaintsState by servicesVm.ownComplaintsState.collectAsStateWithLifecycle()

                            ComplaintScreen(
                                lang = lang,
                                profile = profile,
                                directoryEntries = (localDirectoryState as? UiState.Success)?.data ?: emptyList(),
                                complaintsState = ownComplaintsState,
                                onBack = { navController.popBackStack() },
                                onSubmitComplaint = servicesVm::submitComplaint,
                                onDeleteComplaint = servicesVm::deleteComplaint
                            )
                        }

                        composable("services/reports") {
                            val isEmergencyMgr = adminSession.hasPermission("MANAGE_EMERGENCY", AdminRole.EMERGENCY_MANAGER)
                            val isMarketplaceMgr = adminSession.hasPermission("MANAGE_MARKETPLACE", AdminRole.MARKETPLACE_MANAGER)
                            val isContentMod = adminSession.hasPermission("MODERATE_CONTENT", AdminRole.CONTENT_MODERATOR)
                            val isMarriageMgr = adminSession.hasPermission("MANAGE_MARRIAGE", AdminRole.MARRIAGE_MANAGER)
                            val isComplaintMgr = adminSession.hasPermission("MANAGE_COMPLAINTS") || isContentMod
                            val isVerificationMgr = adminSession.hasPermission("MANAGE_VERIFICATIONS", AdminRole.VERIFICATION_MANAGER)

                            val bloodDonorsState by servicesVm.bloodDonorsState.collectAsStateWithLifecycle()
                            val ownMarketplace by servicesVm.ownMarketplace.collectAsStateWithLifecycle()
                            val ownPosts by mainVm.ownPosts.collectAsStateWithLifecycle()
                            val marriageProfilesState by servicesVm.marriageProfilesState.collectAsStateWithLifecycle()
                            val ownMarriageProfiles by servicesVm.ownMarriageProfiles.collectAsStateWithLifecycle()
                            val marriageRequests by servicesVm.marriageRequests.collectAsStateWithLifecycle()
                            val jobsState by servicesVm.jobsState.collectAsStateWithLifecycle()
                            val educationState by servicesVm.educationState.collectAsStateWithLifecycle()
                            val emergencyContactsState by servicesVm.emergencyContactsState.collectAsStateWithLifecycle()
                            val localDirectoryState by servicesVm.localDirectoryState.collectAsStateWithLifecycle()
                            val ownComplaintsState by servicesVm.ownComplaintsState.collectAsStateWithLifecycle()

                            val bloodReportFlow = remember(uid, isEmergencyMgr) {
                                servicesRepo.observeBloodRequestsReport(uid, isEmergencyMgr)
                                    .catch { if (it is CancellationException) throw it }
                            }
                            val bloodReport by bloodReportFlow.collectAsStateWithLifecycle(initialValue = emptyList())

                            val marketReportFlow = remember(uid, isMarketplaceMgr) {
                                servicesRepo.observeMarketplaceReport(isMarketplaceMgr)
                                    .catch { if (it is CancellationException) throw it }
                            }
                            val marketReportPublicOrAdmin by marketReportFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                            val mergedMarketplace = remember(isMarketplaceMgr, marketReportPublicOrAdmin, ownMarketplace) {
                                if (isMarketplaceMgr) marketReportPublicOrAdmin
                                else (marketReportPublicOrAdmin + ownMarketplace).distinctBy { it.id }
                            }

                            val adminPostsFlow = remember(uid, isContentMod) {
                                if (isContentMod) communityRepo.observeAllPostsAdmin()
                                    .catch { if (it is CancellationException) throw it }
                                else flowOf(emptyList())
                            }
                            val adminPosts by adminPostsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                            val mergedPosts = remember(isContentMod, adminPosts, publishedPostsState, ownPosts) {
                                if (isContentMod) adminPosts
                                else (((publishedPostsState as? UiState.Success)?.data ?: emptyList()) + ownPosts).distinctBy { it.id }
                            }

                            val adminMarriageFlow = remember(uid, isMarriageMgr) {
                                if (isMarriageMgr) servicesRepo.observeAllMarriageProfilesAdmin()
                                    .catch { if (it is CancellationException) throw it }
                                else flowOf(emptyList())
                            }
                            val adminMarriage by adminMarriageFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                            val mergedMarriage = remember(isMarriageMgr, adminMarriage, marriageProfilesState, ownMarriageProfiles) {
                                if (isMarriageMgr) adminMarriage
                                else (((marriageProfilesState as? UiState.Success)?.data ?: emptyList()) + ownMarriageProfiles).distinctBy { it.id }
                            }

                            val adminComplaintsFlow = remember(uid, isComplaintMgr) {
                                if (isComplaintMgr) servicesRepo.observeAllComplaintsAdmin()
                                    .catch { if (it is CancellationException) throw it }
                                else flowOf(emptyList())
                            }
                            val adminComplaints by adminComplaintsFlow.collectAsStateWithLifecycle(initialValue = emptyList())
                            val effectiveComplaints = remember(isComplaintMgr, adminComplaints, ownComplaintsState) {
                                if (isComplaintMgr) adminComplaints
                                else (ownComplaintsState as? UiState.Success)?.data ?: emptyList()
                            }

                            val verificationsFlow = remember(uid, isVerificationMgr) {
                                if (isVerificationMgr) userRepo.observePendingVerificationsAdmin()
                                    .catch { if (it is CancellationException) throw it }
                                else flowOf(emptyList())
                            }
                            val verificationsList by verificationsFlow.collectAsStateWithLifecycle(initialValue = emptyList())

                            val usersFlow = remember(uid, adminSession.isAnyAdmin) {
                                if (adminSession.isAnyAdmin) userRepo.observeAllUsersAdmin()
                                    .catch { if (it is CancellationException) throw it }
                                else flowOf(emptyList())
                            }
                            val usersList by usersFlow.collectAsStateWithLifecycle(initialValue = emptyList())

                            ServiceReportsScreen(
                                lang = lang,
                                currentUserId = uid,
                                adminSession = adminSession,
                                bloodRequests = bloodReport,
                                bloodDonors = (bloodDonorsState as? UiState.Success)?.data ?: emptyList(),
                                marketplaceListings = mergedMarketplace,
                                complaints = effectiveComplaints,
                                isComplaintFullScope = isComplaintMgr,
                                communityPosts = mergedPosts,
                                marriageProfiles = mergedMarriage,
                                marriageRequests = marriageRequests,
                                jobs = (jobsState as? UiState.Success)?.data ?: emptyList(),
                                educationNotices = (educationState as? UiState.Success)?.data ?: emptyList(),
                                emergencyContacts = (emergencyContactsState as? UiState.Success)?.data ?: emptyList(),
                                directoryEntries = (localDirectoryState as? UiState.Success)?.data ?: emptyList(),
                                communityNotices = (communityNoticesState as? UiState.Success)?.data ?: emptyList(),
                                verifications = verificationsList,
                                allUsers = usersList,
                                onBack = { navController.popBackStack() },
                                onNavigate = { route -> navigateToRoute(route) },
                                onMarkBloodFulfilled = servicesVm::markBloodRequestFulfilled
                            )
                        }

                        composable("search") {
                            val bloodDonorsState by servicesVm.bloodDonorsState.collectAsStateWithLifecycle()
                            val marketplaceState by servicesVm.marketplaceState.collectAsStateWithLifecycle()
                            val marriageProfilesState by servicesVm.marriageProfilesState.collectAsStateWithLifecycle()
                            val jobsState by servicesVm.jobsState.collectAsStateWithLifecycle()
                            val localDirectoryState by servicesVm.localDirectoryState.collectAsStateWithLifecycle()
                            val emergencyContactsState by servicesVm.emergencyContactsState.collectAsStateWithLifecycle()

                            GlobalSearchScreen(
                                lang = lang,
                                posts = (publishedPostsState as? UiState.Success)?.data ?: emptyList(),
                                donors = (bloodDonorsState as? UiState.Success)?.data ?: emptyList(),
                                marketplace = (marketplaceState as? UiState.Success)?.data ?: emptyList(),
                                marriage = (marriageProfilesState as? UiState.Success)?.data ?: emptyList(),
                                jobs = (jobsState as? UiState.Success)?.data ?: emptyList(),
                                directory = (localDirectoryState as? UiState.Success)?.data ?: emptyList(),
                                emergency = (emergencyContactsState as? UiState.Success)?.data ?: emptyList(),
                                notices = (communityNoticesState as? UiState.Success)?.data ?: emptyList(),
                                onBack = { navController.popBackStack() },
                                onNavigate = { route -> navigateToRoute(route) }
                            )
                        }

                        composable("admin") {
                            val platformSettings by mainVm.platformSettings.collectAsStateWithLifecycle()
                            if (!adminSession.isAnyAdmin) {
                                LaunchedEffect(Unit) { navController.popBackStack() }
                            } else {
                                key(
                                    uid,
                                    adminSession.isOwner,
                                    adminSession.adminAccount?.role,
                                    adminSession.adminAccount?.active,
                                    adminSession.adminAccount?.permissions?.hashCode()
                                ) {
                                    val adminVm: AdminViewModel = viewModel(
                                        key = "admin_${uid}_${adminSession.adminAccount?.role}_${adminSession.isOwner}_${adminSession.adminAccount?.permissions?.hashCode()}",
                                        factory = viewModelFactory {
                                            initializer { AdminViewModel(userRepo, communityRepo, servicesRepo, adminSession) }
                                        }
                                    )
                                    LaunchedEffect(adminVm) {
                                        adminVm.events.collect { msg -> snackbarHostState.showSnackbar(msg) }
                                    }
                                    val allUsers by adminVm.allUsers.collectAsStateWithLifecycle()
                                    val verifications by adminVm.verifications.collectAsStateWithLifecycle()
                                    val pendingPosts by adminVm.pendingPosts.collectAsStateWithLifecycle()
                                    val pendingMarriage by adminVm.pendingMarriage.collectAsStateWithLifecycle()
                                    val pendingMarketplace by adminVm.pendingMarketplace.collectAsStateWithLifecycle()
                                    val reports by adminVm.reports.collectAsStateWithLifecycle()
                                    val complaints by adminVm.complaints.collectAsStateWithLifecycle()
                                    val allVillages by adminVm.allVillages.collectAsStateWithLifecycle()
                                    val admins by adminVm.admins.collectAsStateWithLifecycle()
                                    val auditLogs by adminVm.auditLogs.collectAsStateWithLifecycle()

                                    AdminPanelScreen(
                                        lang = lang,
                                        session = adminSession,
                                        allUsers = allUsers,
                                        verifications = verifications,
                                        pendingPosts = pendingPosts,
                                        pendingMarriage = pendingMarriage,
                                        pendingMarketplace = pendingMarketplace,
                                        reports = reports,
                                        complaints = complaints,
                                        allVillages = allVillages,
                                        admins = admins,
                                        auditLogs = auditLogs,
                                        platformSettings = platformSettings,
                                        onBack = { navController.popBackStack() },
                                        onNavigateToRoute = { route -> navigateToRoute(route) },
                                        onReviewVerification = adminVm::reviewVerification,
                                        onModeratePost = adminVm::moderatePost,
                                        onModerateMarriage = adminVm::moderateMarriage,
                                        onModerateMarketplace = adminVm::moderateMarketplace,
                                        onResolveReport = adminVm::resolveReport,
                                        onReviewComplaint = adminVm::reviewComplaint,
                                        onSetUserAccountStatus = adminVm::setUserAccountStatus,
                                        onSaveVillage = adminVm::saveVillage,
                                        onAppointAdmin = adminVm::appointAdmin,
                                        onRemoveAdmin = adminVm::removeAdmin,
                                        onUpdateSettings = adminVm::updatePlatformSettings,
                                        onSendBroadcast = adminVm::sendBroadcastNotification
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
