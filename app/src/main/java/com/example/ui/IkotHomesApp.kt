package com.example.ui

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.width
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AuthManager
import com.example.data.IkotHomesRepository
import com.example.data.PreferencesRepository
import com.example.model.PropertyListing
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
import com.example.ui.theme.MonochromeBadge
import com.example.ui.theme.ThemeMode
import com.example.viewmodel.IkotHomesViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth

enum class IkotTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    SEARCH("Search", Icons.Filled.Search, Icons.Outlined.Search),
    SAVED("Saved", Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder),
    MESSAGES("Inbox", Icons.Filled.Mail, Icons.Outlined.MailOutline),
    PROFILE("Profile", Icons.Filled.Person, Icons.Outlined.Person)
}

@Composable
fun IkotHomesApp() {
    val context = LocalContext.current
    val prefsRepository = remember(context) { PreferencesRepository(context) }
    val displayPrefs by prefsRepository.displayPrefs.collectAsStateWithLifecycle(
        initialValue = com.example.data.LocalDisplayPrefs()
    )
    val currentUser by AuthManager.authStateFlow(Firebase.auth)
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val credentialManager = remember(context) { CredentialManager.create(context) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            AuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {},
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    IkotHomesTheme(
        themeMode = displayPrefs.themeMode,
        reducedMotion = displayPrefs.reducedMotion,
        highContrast = displayPrefs.highContrast
    ) {
        val user = currentUser
        if (user == null) {
            AuthScreen(onAuthSuccess = {})
        } else {
            androidx.compose.runtime.key(user.uid) {
                AuthenticatedIkotShell(
                    user = user,
                    prefsRepository = prefsRepository
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedIkotShell(
    user: FirebaseUser,
    prefsRepository: PreferencesRepository
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: IkotHomesViewModel = viewModel(
        key = user.uid,
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                val repo = IkotHomesRepository(context)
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

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        vm.clearFeedback()
    }

    var currentTab by remember { mutableStateOf(IkotTab.HOME) }
    var searchStartInMap by remember { mutableStateOf(false) }
    var selectedListing by remember { mutableStateOf<PropertyListing?>(null) }
    var showListingWizard by remember { mutableStateOf(false) }

    val unreadCount = notifications.count { !it.read } + enquiries.count { it.status == "open" }
    val userProfile = (userProfileState as? UiState.Success)?.data
    val ownerListings = (ownerListingsState as? UiState.Success)?.data ?: emptyList()
    val adminListings = (adminListingsState as? UiState.Success)?.data ?: emptyList()

    if (showListingWizard) {
        ListingWizardScreen(
            initialDraft = savedDraft,
            currency = displayPrefs.currency,
            onBack = { showListingWizard = false },
            onSaveDraft = vm::saveWizardDraft,
            onValidateGeofence = vm::validateGeofence,
            onSubmitListing = { draft, onDone ->
                vm.submitListingFromWizard(draft) {
                    onDone()
                    currentTab = IkotTab.PROFILE
                }
            }
        )
        return
    }

    val activeDetail = selectedListing
    if (activeDetail != null) {
        PropertyDetailScreen(
            listing = catalog.firstOrNull { it.id == activeDetail.id } ?: activeDetail,
            currency = displayPrefs.currency,
            isFavourite = favourites.containsKey(activeDetail.id),
            isCompared = activeDetail.id in compareIds,
            onBack = { selectedListing = null },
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
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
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
                            MonochromeBadge(text = "IKOT ABASI")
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
                                onClick = { showListingWizard = true },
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
                                    imageVector = if (displayPrefs.themeMode == ThemeMode.DARK) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = "Cycle monochrome theme (${displayPrefs.themeMode.label})"
                                )
                            }
                        }
                    }
                }
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        modifier = Modifier.navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        IkotTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    searchStartInMap = false
                                    currentTab = tab
                                },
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
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight().navigationBarsPadding(),
                        containerColor = MaterialTheme.colorScheme.surface
                    ) {
                        Spacer(modifier = Modifier.size(12.dp))
                        IkotTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    searchStartInMap = false
                                    currentTab = tab
                                },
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

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    when (currentTab) {
                        IkotTab.HOME -> HomeScreen(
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
                                searchStartInMap = false
                                currentTab = IkotTab.SEARCH
                            },
                            onOpenListing = { selectedListing = it },
                            onToggleFavourite = { vm.toggleFavourite(it) },
                            onToggleCompare = vm::toggleCompare,
                            onPrevPage = vm::prevHomePage,
                            onNextPage = vm::nextHomePage,
                            onOpenListProperty = { showListingWizard = true },
                            onOpenMapExplorer = {
                                searchStartInMap = true
                                currentTab = IkotTab.SEARCH
                            }
                        )

                        IkotTab.SEARCH -> SearchScreen(
                            filterState = filterState,
                            paginatedResult = searchPage,
                            allCatalog = catalog,
                            recentSearches = displayPrefs.recentSearches,
                            favourites = favourites,
                            compareIds = compareIds,
                            currency = displayPrefs.currency,
                            compactDensity = displayPrefs.compactDensity,
                            initialMapView = searchStartInMap,
                            onQueryChange = vm::updateSearchQuery,
                            onUpdateFilter = vm::updateFilter,
                            onClearAllFilters = vm::clearAllFilters,
                            onPrevPage = vm::prevSearchPage,
                            onNextPage = vm::nextSearchPage,
                            onOpenListing = { selectedListing = it },
                            onToggleFavourite = { vm.toggleFavourite(it) },
                            onToggleCompare = vm::toggleCompare
                        )

                        IkotTab.SAVED -> SavedAndCompareScreen(
                            allListings = catalog,
                            favourites = favourites,
                            compareIds = compareIds,
                            currency = displayPrefs.currency,
                            compactDensity = displayPrefs.compactDensity,
                            onOpenListing = { selectedListing = it },
                            onToggleFavourite = { vm.toggleFavourite(it) },
                            onUpdateFavouriteDetails = vm::updateFavouriteDetails,
                            onToggleCompare = vm::toggleCompare,
                            onExploreClick = { currentTab = IkotTab.SEARCH }
                        )

                        IkotTab.MESSAGES -> MessagesScreen(
                            currentUserId = user.uid,
                            enquiries = enquiries,
                            notifications = notifications,
                            onReplyToEnquiry = vm::replyToEnquiry,
                            onUpdateAppointmentStatus = vm::updateAppointmentStatus,
                            onMarkNotificationRead = vm::markNotificationRead
                        )

                        IkotTab.PROFILE -> ProfileAndDashboardsScreen(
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
                            onOpenListingWizard = { showListingWizard = true },
                            onUpdateListingAvailability = vm::updateListingAvailability,
                            onModerateListing = vm::moderateListing,
                            onResolveReport = vm::resolveReport,
                            onSeedOfficialCatalog = vm::seedOfficialCatalog,
                            onSignOut = { AuthManager.signOut(credentialManager, scope) }
                        )
                    }
                }
            }
        }
    }
}
