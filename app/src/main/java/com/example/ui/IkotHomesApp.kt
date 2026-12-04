package com.example.ui

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddHomeWork
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.data.IkotHomesRepository
import com.example.data.LocalDisplayPrefs
import com.example.data.PreferencesRepository
import com.example.data.SeedCatalog
import com.example.model.UiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ListingWizardScreen
import com.example.ui.screens.MessagesScreen
import com.example.ui.screens.ProfileAndDashboardsScreen
import com.example.ui.screens.PropertyDetailScreen
import com.example.ui.screens.SavedAndCompareScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.theme.IkotHomesTheme
import com.example.ui.theme.LiquidGlassBox
import com.example.ui.theme.LiquidGlassCard
import com.example.ui.theme.MonochromeBadge
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.AuthSessionState
import com.example.viewmodel.AuthViewModel
import com.example.viewmodel.IkotHomesViewModel
import com.google.firebase.auth.FirebaseUser

private const val ROUTE_HOME = "home"
private const val ROUTE_SEARCH_PATTERN = "search?map={map}"
private const val ROUTE_SAVED = "saved"
private const val ROUTE_MESSAGES = "messages"
private const val ROUTE_PROFILE = "profile"
private const val ROUTE_DETAIL_PATTERN = "detail/{listingId}"
private const val ROUTE_LISTING_WIZARD = "listing_wizard"

private fun searchRoute(map: Boolean = false): String = "search?map=$map"
private fun detailRoute(listingId: String): String = "detail/${Uri.encode(listingId)}"

enum class IkotTab(
    val baseRoute: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME(ROUTE_HOME, "Home", Icons.Filled.Home, Icons.Outlined.Home),
    SEARCH("search", "Search", Icons.Filled.Search, Icons.Outlined.Search),
    SAVED(ROUTE_SAVED, "Saved", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    MESSAGES(ROUTE_MESSAGES, "Inbox", Icons.Filled.Mail, Icons.Outlined.MailOutline),
    PROFILE(ROUTE_PROFILE, "Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun IkotHomesApp() {
    val context = LocalContext.current
    val appContext = context.applicationContext
    val prefsRepository = remember(appContext) { PreferencesRepository(appContext) }
    val credentialManager = remember(appContext) { CredentialManager.create(appContext) }

    val authViewModel: AuthViewModel = viewModel(
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AuthViewModel(
                    prefsRepository = prefsRepository,
                    credentialManager = credentialManager
                ) as T
            }
        }
    )

    LaunchedEffect(Unit) {
        authViewModel.bootstrapSession(context)
    }

    val displayPrefs by prefsRepository.displayPrefs.collectAsStateWithLifecycle(
        initialValue = LocalDisplayPrefs()
    )
    val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()

    IkotHomesTheme(
        themeMode = displayPrefs.themeMode,
        reducedMotion = displayPrefs.reducedMotion,
        highContrast = displayPrefs.highContrast
    ) {
        when (val state = sessionState) {
            AuthSessionState.CheckingSession -> {
                SessionSplashGate()
            }

            is AuthSessionState.Unauthenticated -> {
                AuthScreen(
                    isSigningIn = state.isSigningIn,
                    errorMessage = state.errorMessage,
                    lastAccountHint = state.lastAccountHint,
                    onGoogleSignInClick = { authViewModel.signInWithGoogle(context) },
                    onDismissError = authViewModel::dismissError
                )
            }

            is AuthSessionState.Authenticated -> {
                val vmKey = "${state.user.uid}_${state.sessionEpoch}"
                key(vmKey) {
                    AuthenticatedIkotShell(
                        user = state.user,
                        vmKey = vmKey,
                        isOfflineSession = state.isOfflineSession,
                        prefsRepository = prefsRepository,
                        onSignOut = authViewModel::signOut
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionSplashGate() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        LiquidGlassCard(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth(),
            elevated = true
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MonochromeBadge(text = "IKOT ABASI LGA", inverted = true)
                Text(
                    text = "KNART HOMES",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold)
                )
                CircularProgressIndicator(
                    modifier = Modifier.size(28.dp),
                    strokeWidth = 2.5.dp
                )
                Text(
                    text = "Restoring your verified session...",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedIkotShell(
    user: FirebaseUser,
    vmKey: String,
    isOfflineSession: Boolean,
    prefsRepository: PreferencesRepository,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val appContext = context.applicationContext

    val vm: IkotHomesViewModel = viewModel(
        key = vmKey,
        factory = object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                val repo = IkotHomesRepository(appContext)
                return IkotHomesViewModel(repo, prefsRepository, user) as T
            }
        }
    )

    val displayPrefs by vm.displayPrefs.collectAsStateWithLifecycle()
    val savedDraft by vm.savedDraft.collectAsStateWithLifecycle()
    val userProfileState by vm.userProfileState.collectAsStateWithLifecycle()
    val catalog by vm.catalogListings.collectAsStateWithLifecycle()
    val homePage by vm.homePaginatedListings.collectAsStateWithLifecycle()
    val searchPage by vm.filteredSearchResult.collectAsStateWithLifecycle()
    val filterState by vm.filterState.collectAsStateWithLifecycle()
    val favourites by vm.favouritesMap.collectAsStateWithLifecycle()
    val compareIds by vm.compareIds.collectAsStateWithLifecycle()
    val enquiries by vm.enquiriesList.collectAsStateWithLifecycle()
    val notifications by vm.notificationsList.collectAsStateWithLifecycle()
    val ownerListingsState by vm.ownerListingsState.collectAsStateWithLifecycle()
    val adminListingsState by vm.adminAllListingsState.collectAsStateWithLifecycle()
    val reports by vm.reportsList.collectAsStateWithLifecycle()
    val activeBoundary by vm.activeBoundary.collectAsStateWithLifecycle()
    val feedback by vm.feedbackMessage.collectAsStateWithLifecycle()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showMainChrome = currentRoute != null &&
        !currentRoute.startsWith("detail/") &&
        currentRoute != ROUTE_LISTING_WIZARD

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearFeedback()
    }

    val unreadCount = notifications.count { !it.read } + enquiries.count { it.status == "open" }
    val userProfile = (userProfileState as? UiState.Success)?.data
    val ownerListings = (ownerListingsState as? UiState.Success)?.data ?: emptyList()
    val adminListings = (adminListingsState as? UiState.Success)?.data ?: emptyList()

    fun navigateToTab(tab: IkotTab, openMap: Boolean = false) {
        val targetRoute = if (tab == IkotTab.SEARCH) searchRoute(openMap) else tab.baseRoute
        navController.navigate(targetRoute) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = (tab != IkotTab.SEARCH || !openMap)
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                if (showMainChrome) {
                    LiquidGlassBox(
                        shape = RoundedCornerShape(0.dp),
                        elevated = true,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "KNART HOMES",
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                                )
                                MonochromeBadge(
                                    text = if (isOfflineSession) "IKOT ABASI • OFFLINE" else "IKOT ABASI"
                                )
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (compareIds.isNotEmpty()) {
                                    MonochromeBadge(
                                        text = "CMP ${compareIds.size}",
                                        inverted = true,
                                        modifier = Modifier.padding(end = 4.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        navController.navigate(ROUTE_LISTING_WIZARD) {
                                            launchSingleTop = true
                                        }
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_list_button")
                                ) {
                                    Icon(Icons.Filled.AddHomeWork, contentDescription = "List a property")
                                }
                                IconButton(
                                    onClick = {
                                        val nextMode = when (displayPrefs.themeMode) {
                                            ThemeMode.AUTO -> ThemeMode.DARK
                                            ThemeMode.DARK -> ThemeMode.LIGHT
                                            ThemeMode.LIGHT -> ThemeMode.AUTO
                                        }
                                        vm.setThemeMode(nextMode)
                                    },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("topbar_theme_toggle")
                                ) {
                                    Icon(
                                        imageVector = if (displayPrefs.themeMode == ThemeMode.DARK) {
                                            Icons.Filled.LightMode
                                        } else {
                                            Icons.Filled.DarkMode
                                        },
                                        contentDescription = "Cycle monochrome theme (${displayPrefs.themeMode.label})"
                                    )
                                }
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (showMainChrome && !useRail) {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        IkotTab.entries.forEach { tab ->
                            val selected = currentRoute?.startsWith(tab.baseRoute) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    val iconVec = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab == IkotTab.MESSAGES && unreadCount > 0) {
                                        BadgedBox(badge = { Badge { Text("$unreadCount") } }) {
                                            Icon(iconVec, contentDescription = tab.label)
                                        }
                                    } else {
                                        Icon(iconVec, contentDescription = tab.label)
                                    }
                                },
                                label = { Text(tab.label) },
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(if (showMainChrome) innerPadding else androidx.compose.foundation.layout.PaddingValues(0.dp))
            ) {
                if (showMainChrome && useRail) {
                    NavigationRail(
                        modifier = Modifier
                            .fillMaxHeight()
                            .navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        IkotTab.entries.forEach { tab ->
                            val selected = currentRoute?.startsWith(tab.baseRoute) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab) },
                                icon = {
                                    Icon(
                                        if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_HOME,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        composable(ROUTE_HOME) {
                            HomeScreen(
                                allListings = catalog,
                                paginatedResult = homePage,
                                favourites = favourites,
                                compareIds = compareIds,
                                currency = displayPrefs.currency,
                                compactDensity = displayPrefs.compactDensity,
                                onSearchSubmit = { q, purpose, type ->
                                    vm.updateFilter {
                                        it.copy(query = q, purpose = purpose, propertyType = type)
                                    }
                                    navigateToTab(IkotTab.SEARCH, openMap = false)
                                },
                                onOpenListing = { listing ->
                                    navController.navigate(detailRoute(listing.id)) {
                                        launchSingleTop = true
                                    }
                                },
                                onToggleFavourite = { vm.toggleFavourite(it) },
                                onToggleCompare = vm::toggleCompare,
                                onPrevPage = vm::prevHomePage,
                                onNextPage = vm::nextHomePage,
                                onOpenListProperty = {
                                    navController.navigate(ROUTE_LISTING_WIZARD) {
                                        launchSingleTop = true
                                    }
                                },
                                onOpenMapExplorer = {
                                    navigateToTab(IkotTab.SEARCH, openMap = true)
                                }
                            )
                        }

                        composable(
                            route = ROUTE_SEARCH_PATTERN,
                            arguments = listOf(
                                navArgument("map") {
                                    type = NavType.BoolType
                                    defaultValue = false
                                }
                            )
                        ) { entry ->
                            val startInMap = entry.arguments?.getBoolean("map") ?: false
                            SearchScreen(
                                filterState = filterState,
                                paginatedResult = searchPage,
                                allCatalog = catalog,
                                recentSearches = displayPrefs.recentSearches,
                                favourites = favourites,
                                compareIds = compareIds,
                                currency = displayPrefs.currency,
                                compactDensity = displayPrefs.compactDensity,
                                initialMapView = startInMap,
                                onQueryChange = vm::updateSearchQuery,
                                onUpdateFilter = vm::updateFilter,
                                onClearAllFilters = vm::clearAllFilters,
                                onPrevPage = vm::prevSearchPage,
                                onNextPage = vm::nextSearchPage,
                                onOpenListing = { listing ->
                                    navController.navigate(detailRoute(listing.id)) {
                                        launchSingleTop = true
                                    }
                                },
                                onToggleFavourite = { vm.toggleFavourite(it) },
                                onToggleCompare = vm::toggleCompare
                            )
                        }

                        composable(ROUTE_SAVED) {
                            SavedAndCompareScreen(
                                allListings = catalog,
                                favourites = favourites,
                                compareIds = compareIds,
                                currency = displayPrefs.currency,
                                compactDensity = displayPrefs.compactDensity,
                                onOpenListing = { listing ->
                                    navController.navigate(detailRoute(listing.id)) {
                                        launchSingleTop = true
                                    }
                                },
                                onToggleFavourite = { vm.toggleFavourite(it) },
                                onUpdateFavouriteDetails = vm::updateFavouriteDetails,
                                onToggleCompare = vm::toggleCompare,
                                onExploreClick = { navigateToTab(IkotTab.SEARCH) }
                            )
                        }

                        composable(ROUTE_MESSAGES) {
                            MessagesScreen(
                                currentUserId = user.uid,
                                enquiries = enquiries,
                                notifications = notifications,
                                onReplyToEnquiry = vm::replyToEnquiry,
                                onUpdateAppointmentStatus = vm::updateAppointmentStatus,
                                onMarkNotificationRead = vm::markNotificationRead
                            )
                        }

                        composable(ROUTE_PROFILE) {
                            ProfileAndDashboardsScreen(
                                userEmail = user.email ?: "",
                                userDisplayName = user.displayName ?: "Knart Member",
                                isAdmin = vm.isAdmin,
                                userProfile = userProfile,
                                displayPrefs = displayPrefs,
                                savedDraft = savedDraft,
                                ownerListings = ownerListings,
                                allCatalog = catalog,
                                adminAllListings = adminListings,
                                reports = reports,
                                activeBoundary = activeBoundary,
                                onSetThemeMode = vm::setThemeMode,
                                onSetReducedMotion = vm::setReducedMotion,
                                onSetHighContrast = vm::setHighContrast,
                                onSetCompactDensity = vm::setCompactDensity,
                                onSetCurrency = vm::setCurrency,
                                onUpdateRoleAndAgency = vm::updateRoleAndAgency,
                                onOpenListingWizard = {
                                    navController.navigate(ROUTE_LISTING_WIZARD) {
                                        launchSingleTop = true
                                    }
                                },
                                onUpdateListingAvailability = vm::updateListingAvailability,
                                onModerateListing = vm::moderateListing,
                                onResolveReport = vm::resolveReport,
                                onSeedOfficialCatalog = vm::seedOfficialCatalog,
                                onSignOut = onSignOut
                            )
                        }

                        composable(
                            route = ROUTE_DETAIL_PATTERN,
                            arguments = listOf(
                                navArgument("listingId") { type = NavType.StringType }
                            )
                        ) { entry ->
                            val encodedId = entry.arguments?.getString("listingId").orEmpty()
                            val listingId = Uri.decode(encodedId)
                            val activeDetail = remember(listingId, catalog, ownerListings, adminListings) {
                                catalog.firstOrNull { it.id == listingId }
                                    ?: ownerListings.firstOrNull { it.id == listingId }
                                    ?: adminListings.firstOrNull { it.id == listingId }
                                    ?: SeedCatalog.officialListings().firstOrNull { it.id == listingId }
                            }

                            if (activeDetail == null) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .statusBarsPadding()
                                        .navigationBarsPadding()
                                        .padding(24.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Text(
                                            text = "Listing unavailable",
                                            style = MaterialTheme.typography.titleLarge
                                        )
                                        Text(
                                            text = "This property could not be found in the active catalog.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Button(onClick = { navController.popBackStack() }) {
                                            Text("Go Back")
                                        }
                                    }
                                }
                            } else {
                                PropertyDetailScreen(
                                    listing = activeDetail,
                                    currency = displayPrefs.currency,
                                    isFavourite = favourites.containsKey(activeDetail.id),
                                    isCompared = activeDetail.id in compareIds,
                                    onBack = { navController.popBackStack() },
                                    onRecordView = { vm.recordListingView(activeDetail) },
                                    onToggleFavourite = { vm.toggleFavourite(activeDetail) },
                                    onToggleCompare = { vm.toggleCompare(activeDetail.id) },
                                    onSendEnquiry = { type, msg, date, window ->
                                        vm.sendEnquiry(activeDetail, type, msg, date, window)
                                    },
                                    onSubmitReport = { reason, details ->
                                        vm.submitReport(activeDetail, reason, details)
                                    }
                                )
                            }
                        }

                        composable(ROUTE_LISTING_WIZARD) {
                            ListingWizardScreen(
                                initialDraft = savedDraft,
                                currency = displayPrefs.currency,
                                onBack = { navController.popBackStack() },
                                onSaveDraft = vm::saveWizardDraft,
                                onValidateGeofence = vm::validateGeofence,
                                onSubmitListing = { draft, onDone ->
                                    vm.submitListingFromWizard(draft) {
                                        onDone()
                                        navController.popBackStack()
                                        navigateToTab(IkotTab.PROFILE)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
