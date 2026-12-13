package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.model.AuthPortalType
import com.example.data.model.Booking
import com.example.data.model.Property
import com.example.data.model.SignUpDraft
import com.example.data.model.UserRole
import com.example.data.repository.MediaRepository
import com.example.data.repository.OwnerAndAdminRepository
import com.example.data.repository.PaymentBackendClient
import com.example.data.repository.TenantRepository
import com.example.notifications.PgFirebaseMessagingService
import com.example.ui.admin.AdminConsoleScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.attemptAutoSignIn
import com.example.ui.auth.signOut
import com.example.ui.owner.OwnerBookingsScreen
import com.example.ui.owner.OwnerDashboardScreen
import com.example.ui.owner.OwnerEarningsScreen
import com.example.ui.owner.OwnerInventoryScreen
import com.example.ui.owner.OwnerPropertiesScreen
import com.example.ui.shared.NotificationsSheet
import com.example.ui.shared.ProfileScreen
import com.example.ui.tenant.CheckoutSheet
import com.example.ui.tenant.LiveCheckoutRequest
import com.example.ui.tenant.RazorpayWebCheckoutDialog
import com.example.ui.tenant.TenantBookingsScreen
import com.example.ui.tenant.TenantExploreScreen
import com.example.ui.tenant.TenantPropertyDetailScreen
import com.example.ui.tenant.TenantSavedScreen
import com.example.ui.theme.AppThemeMode
import com.example.ui.theme.PgBookingTheme
import com.example.ui.theme.ThemePreferencesRepository
import com.example.ui.theme.ThemeSchedule
import com.example.ui.viewmodel.MarketplaceViewModel
import com.example.ui.viewmodel.OwnerAdminViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val themeRepo = remember { ThemePreferencesRepository(applicationContext) }
            val themeMode by themeRepo.themeModeFlow.collectAsStateWithLifecycle(initialValue = AppThemeMode.DEFAULT)
            var currentHour by remember { mutableIntStateOf(ThemeSchedule.currentHourOfDay()) }
            val appScope = rememberCoroutineScope()

            LaunchedEffect(themeMode) {
                currentHour = ThemeSchedule.currentHourOfDay()
                if (themeMode == AppThemeMode.DEFAULT) {
                    while (true) {
                        delay(30_000L)
                        currentHour = ThemeSchedule.currentHourOfDay()
                    }
                }
            }

            val isDarkActive = ThemeSchedule.resolveDarkTheme(themeMode, currentHour)

            PgBookingTheme(
                themeMode = themeMode,
                currentHour = currentHour
            ) {
                AppContent(
                    themeMode = themeMode,
                    isDarkActive = isDarkActive,
                    onSelectThemeMode = { mode ->
                        appScope.launch { themeRepo.setThemeMode(mode) }
                    }
                )
            }
        }
    }
}

private enum class TenantTab(val label: String, val icon: ImageVector) {
    EXPLORE("Explore", Icons.Filled.Search),
    SAVED("Saved", Icons.Filled.Favorite),
    BOOKINGS("Bookings", Icons.AutoMirrored.Filled.ReceiptLong),
    PROFILE("Profile", Icons.Filled.Person)
}

private enum class OwnerTab(val label: String, val icon: ImageVector) {
    DASHBOARD("Dashboard", Icons.Filled.Dashboard),
    PROPERTIES("Properties", Icons.Filled.Apartment),
    BOOKINGS("Bookings", Icons.AutoMirrored.Filled.ReceiptLong),
    EARNINGS("Earnings", Icons.Filled.AccountBalanceWallet),
    PROFILE("Profile", Icons.Filled.Person)
}

@Composable
fun AppContent(
    themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    isDarkActive: Boolean = false,
    onSelectThemeMode: (AppThemeMode) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var pendingPortalType by remember { mutableStateOf(AuthPortalType.USER) }
    var pendingSignUpDraft by remember { mutableStateOf<SignUpDraft?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            delay(350L)
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            themeMode = themeMode,
            isDarkActive = isDarkActive,
            onSelectThemeMode = onSelectThemeMode,
            onPrepareAuth = { portal, draft ->
                pendingPortalType = portal
                pendingSignUpDraft = draft
            },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        val uid = user.uid
        val sessionPortal = remember(uid) { pendingPortalType }
        val sessionDraft = remember(uid) { pendingSignUpDraft }
        LaunchedEffect(uid) {
            pendingPortalType = AuthPortalType.USER
            pendingSignUpDraft = null
        }
        key(uid) {
            PgMarketplaceRoot(
                currentUserId = uid,
                initialPortalType = sessionPortal,
                initialSignUpDraft = sessionDraft,
                themeMode = themeMode,
                isDarkActive = isDarkActive,
                onSelectThemeMode = onSelectThemeMode,
                onSignOut = {
                    pendingPortalType = AuthPortalType.USER
                    pendingSignUpDraft = null
                    signOut(credentialManager, scope) {
                        currentUser = null
                    }
                }
            )
        }
    }
}

@Composable
fun PgMarketplaceRoot(
    currentUserId: String,
    initialPortalType: AuthPortalType = AuthPortalType.USER,
    initialSignUpDraft: SignUpDraft? = null,
    themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    isDarkActive: Boolean = false,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSignOut: () -> Unit
) {
    val marketplaceVm: MarketplaceViewModel = viewModel(
        key = "marketplace_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                MarketplaceViewModel(
                    tenantRepo = TenantRepository(db),
                    ownerAdminRepo = OwnerAndAdminRepository(db),
                    currentUserId = currentUserId,
                    initialSignUpDraft = initialSignUpDraft
                )
            }
        }
    )

    val ownerAdminVm: OwnerAdminViewModel = viewModel(
        key = "owner_admin_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val db = FirebaseFirestore.getInstance(app.getString(R.string.firestore_database_id))
                OwnerAdminViewModel(
                    repo = OwnerAndAdminRepository(db),
                    mediaRepo = MediaRepository(db),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val profileState by marketplaceVm.userProfileState.collectAsStateWithLifecycle()
    val isAdmin by marketplaceVm.isAdmin.collectAsStateWithLifecycle()
    val adminCheckResult by marketplaceVm.adminCheckResult.collectAsStateWithLifecycle()
    val filter by marketplaceVm.filter.collectAsStateWithLifecycle()
    val propertiesState by marketplaceVm.filteredPropertiesState.collectAsStateWithLifecycle()
    val compareIds by marketplaceVm.comparePropertyIds.collectAsStateWithLifecycle()
    val favoritesState by marketplaceVm.favoritesState.collectAsStateWithLifecycle()
    val tenantBookingsState by marketplaceVm.tenantBookingsState.collectAsStateWithLifecycle()
    val tenantVisitsState by marketplaceVm.tenantVisitsState.collectAsStateWithLifecycle()
    val notificationsState by marketplaceVm.notificationsState.collectAsStateWithLifecycle()
    val tenantBusy by marketplaceVm.actionBusy.collectAsStateWithLifecycle()

    val selectedPropertyState by marketplaceVm.selectedPropertyState.collectAsStateWithLifecycle()
    val selectedRoomsState by marketplaceVm.selectedPropertyRoomsState.collectAsStateWithLifecycle()
    val selectedBedsState by marketplaceVm.selectedPropertyBedsState.collectAsStateWithLifecycle()
    val selectedReviewsState by marketplaceVm.selectedPropertyReviewsState.collectAsStateWithLifecycle()

    val ownerProfileState by ownerAdminVm.ownerProfileState.collectAsStateWithLifecycle()
    val ownerPropertiesState by ownerAdminVm.ownerPropertiesState.collectAsStateWithLifecycle()
    val ownerRoomsState by ownerAdminVm.ownerRoomsState.collectAsStateWithLifecycle()
    val ownerBedsState by ownerAdminVm.ownerBedsState.collectAsStateWithLifecycle()
    val ownerBookingsState by ownerAdminVm.ownerBookingsState.collectAsStateWithLifecycle()
    val ownerVisitsState by ownerAdminVm.ownerVisitsState.collectAsStateWithLifecycle()
    val ownerCommissionsState by ownerAdminVm.ownerCommissionsState.collectAsStateWithLifecycle()
    val ownerPayoutsState by ownerAdminVm.ownerPayoutsState.collectAsStateWithLifecycle()
    val ownerAdminBusy by ownerAdminVm.actionBusy.collectAsStateWithLifecycle()
    val mediaUploading by ownerAdminVm.mediaUploading.collectAsStateWithLifecycle()

    val adminOwnersState by ownerAdminVm.adminOwnersState.collectAsStateWithLifecycle()
    val adminPropertiesState by ownerAdminVm.adminPropertiesState.collectAsStateWithLifecycle()
    val adminBookingsState by ownerAdminVm.adminBookingsState.collectAsStateWithLifecycle()
    val adminPaymentsState by ownerAdminVm.adminPaymentsState.collectAsStateWithLifecycle()
    val adminPayoutsState by ownerAdminVm.adminPayoutsState.collectAsStateWithLifecycle()
    val adminVisitsState by ownerAdminVm.adminVisitsState.collectAsStateWithLifecycle()
    val selectedAdminReviewPropertyId by ownerAdminVm.selectedAdminReviewPropertyId.collectAsStateWithLifecycle()
    val adminReviewsState by ownerAdminVm.adminReviewsState.collectAsStateWithLifecycle()
    val platformConfigState by ownerAdminVm.platformConfigState.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            marketplaceVm.syncNotificationsToken(context)
        }
    }

    LaunchedEffect(currentUserId) {
        PgFirebaseMessagingService.ensureNotificationChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                marketplaceVm.syncNotificationsToken(context)
            } else {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            marketplaceVm.syncNotificationsToken(context)
        }
    }

    LaunchedEffect(tenantBookingsState) {
        val list = (tenantBookingsState as? UiState.Success)?.data ?: return@LaunchedEffect
        marketplaceVm.reconcileExpiredHolds(list)
    }

    LaunchedEffect(Unit) {
        marketplaceVm.events.collect { msg ->
            scope.launch { snackbarHostState.showSnackbar(msg) }
        }
    }
    LaunchedEffect(Unit) {
        ownerAdminVm.events.collect { msg ->
            scope.launch { snackbarHostState.showSnackbar(msg) }
        }
    }

    val userProfile = (profileState as? UiState.Success)?.data
    val activeRole = userProfile?.roleEnum ?: initialSignUpDraft?.role ?: UserRole.TENANT
    val favoriteIds = ((favoritesState as? UiState.Success)?.data.orEmpty()).map { it.propertyId }.toSet()
    val notifications = (notificationsState as? UiState.Success)?.data.orEmpty()
    val unreadCount = notifications.count { !it.read }

    var tenantTab by remember { mutableStateOf(TenantTab.EXPLORE) }
    var ownerTab by remember { mutableStateOf(OwnerTab.DASHBOARD) }

    var detailPropertyId by remember { mutableStateOf<String?>(null) }
    var inventoryProperty by remember { mutableStateOf<Property?>(null) }
    var showAdminConsole by remember { mutableStateOf(false) }
    var handledInitialAdminRoute by remember(currentUserId) { mutableStateOf(false) }
    var showNotifications by remember { mutableStateOf(false) }
    var checkoutBooking by remember { mutableStateOf<Booking?>(null) }
    var liveCheckoutRequest by remember { mutableStateOf<LiveCheckoutRequest?>(null) }

    LaunchedEffect(adminCheckResult, initialPortalType) {
        val resolvedAdmin = adminCheckResult ?: return@LaunchedEffect
        if (!handledInitialAdminRoute && initialPortalType == AuthPortalType.ADMIN) {
            handledInitialAdminRoute = true
            if (resolvedAdmin) {
                showAdminConsole = true
            } else {
                snackbarHostState.showSnackbar(
                    "Signed in as User: this Google account is not an authorized Admin."
                )
            }
        }
    }

    // Keep live inventory property updated from ownerPropertiesState
    val liveInventoryProp = inventoryProperty?.let { target ->
        ((ownerPropertiesState as? UiState.Success)?.data.orEmpty()).firstOrNull { it.id == target.id } ?: target
    }

    // Full-screen secondary overlays
    if (showAdminConsole && isAdmin) {
        AdminConsoleScreen(
            ownersState = adminOwnersState,
            propertiesState = adminPropertiesState,
            bookingsState = adminBookingsState,
            paymentsState = adminPaymentsState,
            payoutsState = adminPayoutsState,
            visitsState = adminVisitsState,
            selectedReviewPropertyId = selectedAdminReviewPropertyId,
            reviewsState = adminReviewsState,
            configState = platformConfigState,
            actionBusy = ownerAdminBusy,
            onBack = { showAdminConsole = false },
            onVerifyOwner = { oid, st, reason -> ownerAdminVm.verifyOwner(oid, st, reason) },
            onUpdatePropertyApproval = { prop, st, reason -> ownerAdminVm.updatePropertyApproval(prop, st, reason) },
            onDeleteProperty = { prop -> ownerAdminVm.deleteProperty(prop, asAdmin = true) },
            onSettlePayout = { p, ref -> ownerAdminVm.settlePayout(p, ref, context) },
            onProcessRefund = { b -> ownerAdminVm.processAdminRefund(b, context) },
            onSelectReviewProperty = { propId -> ownerAdminVm.selectAdminReviewProperty(propId) },
            onUpdateVisitStatus = { visit, status -> ownerAdminVm.adminUpdateVisitStatus(visit, status) },
            onDeleteReview = { propId, revId -> ownerAdminVm.deleteReviewAsAdmin(propId, revId) },
            onUpdateConfig = { pct, mins -> ownerAdminVm.updatePlatformConfig(pct, mins) },
            onSeedDemoCatalog = { ownerAdminVm.seedStarterMarketplace() }
        )
        return
    }

    if (detailPropertyId != null) {
        TenantPropertyDetailScreen(
            propertyState = selectedPropertyState,
            roomsState = selectedRoomsState,
            bedsState = selectedBedsState,
            reviewsState = selectedReviewsState,
            isSaved = favoriteIds.contains(detailPropertyId),
            actionBusy = tenantBusy,
            tenantName = userProfile?.displayName ?: "Tenant",
            onBack = {
                detailPropertyId = null
                marketplaceVm.selectProperty(null)
            },
            onToggleFavorite = { prop, saved -> marketplaceVm.toggleFavorite(prop, saved) },
            onSubmitBooking = { prop, bed, moveIn, instant ->
                marketplaceVm.submitBooking(
                    property = prop,
                    bed = bed,
                    tenantName = userProfile?.displayName ?: "Tenant",
                    moveInDate = moveIn,
                    instantBook = instant
                ) { created ->
                    detailPropertyId = null
                    marketplaceVm.selectProperty(null)
                    tenantTab = TenantTab.BOOKINGS
                    if (instant) {
                        checkoutBooking = created
                    }
                }
            },
            onScheduleVisit = { prop, date, slot, note ->
                marketplaceVm.scheduleVisit(
                    property = prop,
                    tenantName = userProfile?.displayName ?: "Guest",
                    visitDate = date,
                    timeSlot = slot,
                    note = note
                )
            },
            onSubmitReview = { prop, rating, comment ->
                marketplaceVm.submitReview(prop, userProfile?.displayName ?: "Resident", rating, comment)
            }
        )
        return
    }

    if (liveInventoryProp != null) {
        OwnerInventoryScreen(
            property = liveInventoryProp,
            roomsState = ownerRoomsState,
            bedsState = ownerBedsState,
            actionBusy = ownerAdminBusy,
            mediaUploading = mediaUploading,
            onUploadPhotos = ownerAdminVm::uploadPickedPhotos,
            onBack = {
                inventoryProperty = null
                ownerAdminVm.selectOwnerProperty(null)
            },
            onUpdateProperty = { name, city, loc, addr, gender, propType, rent, dep, inst, desc, am, rules, imgs ->
                ownerAdminVm.updateProperty(
                    liveInventoryProp, name, city, loc, addr, gender, propType, rent, dep, inst, desc, am, rules, imgs
                )
            },
            onAddRoom = { num, floor, sharing, rent, dep, imgs ->
                ownerAdminVm.addRoomWithBeds(liveInventoryProp, num, floor, sharing, rent, dep, imgs)
            },
            onUpdateRoom = { room, num, floor, rent, dep, imgs ->
                ownerAdminVm.updateRoom(liveInventoryProp, room, num, floor, rent, dep, imgs)
            },
            onDeleteRoom = { room ->
                ownerAdminVm.deleteRoom(liveInventoryProp, room)
            },
            onDeleteProperty = {
                ownerAdminVm.deleteProperty(liveInventoryProp, asAdmin = false) {
                    inventoryProperty = null
                    ownerAdminVm.selectOwnerProperty(null)
                }
            },
            onUpdateBedStatus = { bed, status ->
                ownerAdminVm.updateBedStatus(liveInventoryProp, bed, status)
            }
        )
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    val navItemColors = NavigationBarItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                        NavigationBar(
                            windowInsets = WindowInsets.navigationBars,
                            containerColor = MaterialTheme.colorScheme.surface,
                            tonalElevation = 0.dp
                        ) {
                            if (activeRole == UserRole.TENANT) {
                                TenantTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = tenantTab == tab,
                                        onClick = { tenantTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        colors = navItemColors,
                                        modifier = Modifier.testTag("nav_tenant_${tab.name}")
                                    )
                                }
                            } else {
                                OwnerTab.entries.forEach { tab ->
                                    NavigationBarItem(
                                        selected = ownerTab == tab,
                                        onClick = { ownerTab = tab },
                                        icon = { Icon(tab.icon, contentDescription = tab.label) },
                                        label = { Text(tab.label) },
                                        colors = navItemColors,
                                        modifier = Modifier.testTag("nav_owner_${tab.name}")
                                    )
                                }
                            }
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
                    val railItemColors = NavigationRailItemDefaults.colors(
                        selectedIconColor = MaterialTheme.colorScheme.primary,
                        selectedTextColor = MaterialTheme.colorScheme.primary,
                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        if (activeRole == UserRole.TENANT) {
                            TenantTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = tenantTab == tab,
                                    onClick = { tenantTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = railItemColors
                                )
                            }
                        } else {
                            OwnerTab.entries.forEach { tab ->
                                NavigationRailItem(
                                    selected = ownerTab == tab,
                                    onClick = { ownerTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label) },
                                    colors = railItemColors
                                )
                            }
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    if (activeRole == UserRole.TENANT) {
                        when (tenantTab) {
                            TenantTab.EXPLORE -> TenantExploreScreen(
                                propertiesState = propertiesState,
                                favoriteIds = favoriteIds,
                                compareIds = compareIds,
                                filter = filter,
                                unreadNotificationCount = unreadCount,
                                isAdmin = isAdmin,
                                onUpdateFilter = marketplaceVm::updateFilter,
                                onOpenProperty = { propId ->
                                    detailPropertyId = propId
                                    marketplaceVm.selectProperty(propId)
                                },
                                onToggleFavorite = marketplaceVm::toggleFavorite,
                                onToggleCompare = marketplaceVm::toggleCompareProperty,
                                onClearCompare = marketplaceVm::clearCompare,
                                onOpenNotifications = { showNotifications = true },
                                onSwitchToOwner = { marketplaceVm.switchRole(UserRole.OWNER) },
                                onSeedDemoCatalog = { ownerAdminVm.seedStarterMarketplace() }
                            )
                            TenantTab.SAVED -> TenantSavedScreen(
                                favoritesState = favoritesState,
                                onOpenProperty = { propId ->
                                    detailPropertyId = propId
                                    marketplaceVm.selectProperty(propId)
                                },
                                onRemoveFavorite = { fav ->
                                    marketplaceVm.toggleFavorite(Property(id = fav.propertyId, name = fav.propertyName), true)
                                },
                                onExploreClick = { tenantTab = TenantTab.EXPLORE }
                            )
                            TenantTab.BOOKINGS -> TenantBookingsScreen(
                                bookingsState = tenantBookingsState,
                                visitsState = tenantVisitsState,
                                actionBusy = tenantBusy,
                                onPayNow = { booking -> checkoutBooking = booking },
                                onCancelBooking = { booking, expired -> marketplaceVm.cancelBooking(booking, expired) },
                                onRequestRefund = marketplaceVm::requestRefund,
                                onCancelVisit = marketplaceVm::cancelVisit,
                                onExploreClick = { tenantTab = TenantTab.EXPLORE }
                            )
                            TenantTab.PROFILE -> ProfileScreen(
                                profileState = profileState,
                                isAdmin = isAdmin,
                                unreadNotifications = unreadCount,
                                themeMode = themeMode,
                                isDarkActive = isDarkActive,
                                onSelectThemeMode = onSelectThemeMode,
                                onSwitchRole = marketplaceVm::switchRole,
                                onUpdateProfile = marketplaceVm::updateProfile,
                                onOpenNotifications = { showNotifications = true },
                                onOpenAdminConsole = { showAdminConsole = true },
                                onSignOut = onSignOut
                            )
                        }
                    } else {
                        when (ownerTab) {
                            OwnerTab.DASHBOARD -> OwnerDashboardScreen(
                                ownerProfileState = ownerProfileState,
                                propertiesState = ownerPropertiesState,
                                bookingsState = ownerBookingsState,
                                commissionsState = ownerCommissionsState,
                                unreadNotifications = unreadCount,
                                actionBusy = ownerAdminBusy,
                                onSaveOwnerProfile = ownerAdminVm::saveOwnerProfile,
                                onProcessBooking = ownerAdminVm::processBookingRequest,
                                onOpenNotifications = { showNotifications = true },
                                onGoToProperties = { ownerTab = OwnerTab.PROPERTIES }
                            )
                            OwnerTab.PROPERTIES -> OwnerPropertiesScreen(
                                propertiesState = ownerPropertiesState,
                                ownerName = userProfile?.displayName ?: "PG Owner",
                                actionBusy = ownerAdminBusy,
                                mediaUploading = mediaUploading,
                                onUploadPhotos = ownerAdminVm::uploadPickedPhotos,
                                onCreateProperty = { oName, name, city, loc, addr, gender, propType, rent, dep, inst, desc, am, rules, imgs ->
                                    ownerAdminVm.createProperty(
                                        oName, name, city, loc, addr, gender, propType, rent, dep, inst, desc, am, rules, imgs
                                    ) {}
                                },
                                onManageInventory = { prop ->
                                    inventoryProperty = prop
                                    ownerAdminVm.selectOwnerProperty(prop.id)
                                }
                            )
                            OwnerTab.BOOKINGS -> OwnerBookingsScreen(
                                bookingsState = ownerBookingsState,
                                visitsState = ownerVisitsState,
                                actionBusy = ownerAdminBusy,
                                onProcessBooking = ownerAdminVm::processBookingRequest,
                                onProcessVisit = ownerAdminVm::processVisitRequest
                            )
                            OwnerTab.EARNINGS -> OwnerEarningsScreen(
                                ownerProfileState = ownerProfileState,
                                commissionsState = ownerCommissionsState,
                                payoutsState = ownerPayoutsState,
                                actionBusy = ownerAdminBusy,
                                onRequestPayout = ownerAdminVm::requestPayout
                            )
                            OwnerTab.PROFILE -> ProfileScreen(
                                profileState = profileState,
                                isAdmin = isAdmin,
                                unreadNotifications = unreadCount,
                                themeMode = themeMode,
                                isDarkActive = isDarkActive,
                                onSelectThemeMode = onSelectThemeMode,
                                onSwitchRole = marketplaceVm::switchRole,
                                onUpdateProfile = marketplaceVm::updateProfile,
                                onOpenNotifications = { showNotifications = true },
                                onOpenAdminConsole = { showAdminConsole = true },
                                onSignOut = onSignOut
                            )
                        }
                    }
                }
            }
        }
    }

    if (showNotifications) {
        NotificationsSheet(
            notifications = notifications,
            onMarkRead = marketplaceVm::markNotificationRead,
            onMarkAllRead = marketplaceVm::markAllNotificationsRead,
            onClearRead = marketplaceVm::clearReadNotifications,
            onDismiss = { showNotifications = false }
        )
    }

    checkoutBooking?.let { booking ->
        CheckoutSheet(
            booking = booking,
            actionBusy = tenantBusy,
            onConfirmPay = { method ->
                if (PaymentBackendClient.isConfigured(context)) {
                    marketplaceVm.createLiveRazorpayOrder(context, booking.id) { order ->
                        checkoutBooking = null
                        liveCheckoutRequest = LiveCheckoutRequest(
                            bookingId = booking.id,
                            method = method,
                            order = order,
                            prefillName = userProfile?.displayName ?: booking.tenantName,
                            prefillEmail = userProfile?.email.orEmpty(),
                            prefillPhone = userProfile?.phone.orEmpty()
                        )
                    }
                } else {
                    marketplaceVm.completePayment(booking.id, method) {
                        checkoutBooking = null
                    }
                }
            },
            onExpiredRelease = {
                marketplaceVm.cancelBooking(booking, expired = true)
                checkoutBooking = null
            },
            onDismiss = { checkoutBooking = null }
        )
    }

    liveCheckoutRequest?.let { req ->
        RazorpayWebCheckoutDialog(
            request = req,
            onSuccess = { orderId, paymentId, signature ->
                liveCheckoutRequest = null
                marketplaceVm.verifyLiveRazorpayPayment(
                    context = context,
                    bookingId = req.bookingId,
                    orderId = orderId,
                    paymentId = paymentId,
                    signature = signature,
                    method = req.method
                ) {}
            },
            onError = { errMsg ->
                liveCheckoutRequest = null
                marketplaceVm.emitNotice(errMsg)
            },
            onDismiss = { liveCheckoutRequest = null }
        )
    }
}
