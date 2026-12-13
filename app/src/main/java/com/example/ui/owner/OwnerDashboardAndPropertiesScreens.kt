package com.example.ui.owner

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Bed
import com.example.data.model.BedStatus
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CommissionRecord
import com.example.data.model.GenderType
import com.example.data.model.OwnerProfile
import com.example.data.model.PgCatalog
import com.example.data.model.PgFormatters
import com.example.data.model.Property
import com.example.data.model.PropertyType
import com.example.data.model.Room
import com.example.data.model.SharingType
import com.example.ui.shared.ApprovalStatusPill
import com.example.ui.shared.OwnerVerificationPill
import com.example.ui.shared.PgCard
import com.example.ui.shared.PgEmptyState
import com.example.ui.shared.PgErrorBanner
import com.example.ui.shared.PropertyCoverImage
import com.example.ui.shared.StatusPill
import com.example.ui.theme.DeepTeal
import com.example.ui.theme.MutedGoldContainer
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.SageGreen
import com.example.ui.viewmodel.UiState

@Composable
fun OwnerDashboardScreen(
    ownerProfileState: UiState<OwnerProfile?>,
    propertiesState: UiState<List<Property>>,
    bookingsState: UiState<List<Booking>>,
    commissionsState: UiState<List<CommissionRecord>>,
    unreadNotifications: Int,
    actionBusy: Boolean,
    onSaveOwnerProfile: (String, String, String, String) -> Unit,
    onProcessBooking: (Booking, Boolean) -> Unit,
    onOpenNotifications: () -> Unit,
    onGoToProperties: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showKycDialog by remember { mutableStateOf(false) }

    val ownerProfile = (ownerProfileState as? UiState.Success)?.data
    val properties = (propertiesState as? UiState.Success)?.data.orEmpty()
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val commissions = (commissionsState as? UiState.Success)?.data.orEmpty()

    val pendingApprovals = bookings.filter { it.statusEnum == BookingStatus.PENDING_APPROVAL }
    val openBeds = properties.sumOf { it.availableBeds }
    val totalBeds = properties.sumOf { it.totalBeds }
    val netEarnings = commissions.sumOf { it.ownerNetAmount }
    val occupancyRate = if (totalBeds > 0) ((totalBeds - openBeds).toFloat() / totalBeds * 100).toInt() else 0

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primary)
                        .padding(horizontal = 20.dp)
                        .padding(top = 20.dp, bottom = 28.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Owner Console",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
                                )
                                Text(
                                    text = ownerProfile?.businessName ?: "Setup Your PG Business",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier
                                    .size(48.dp)
                                    .background(MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.2f), CircleShape)
                                    .testTag("owner_notifications_button")
                            ) {
                                BadgedBox(badge = { if (unreadNotifications > 0) Badge { Text("$unreadNotifications") } }) {
                                    Icon(
                                        imageVector = Icons.Filled.Notifications,
                                        contentDescription = "Notifications",
                                        tint = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Surface(
                            color = MaterialTheme.colorScheme.surface,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier
                                    .padding(18.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Net Earnings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = PgFormatters.formatInr(netEarnings),
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Occupancy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.AutoMirrored.Filled.TrendingUp, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("$occupancyRate%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // KYC Status Section
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text("Verification & Payouts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(10.dp))
                    PgCard {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Owner Profile Status", style = MaterialTheme.typography.titleSmall)
                                if (ownerProfile != null) {
                                    OwnerVerificationPill(ownerProfile.statusEnum)
                                } else {
                                    StatusPill("Action Required", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                                }
                            }
                            Text(
                                text = if (ownerProfile == null) "Setup your business name, phone, and UPI ID to start accepting payouts."
                                else "${ownerProfile.city} • ${ownerProfile.contactPhone} • UPI: ${ownerProfile.upiId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showKycDialog = true },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("owner_kyc_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text(if (ownerProfile == null) "Complete Business Setup" else "Update Payout Details")
                            }
                        }
                    }
                }
            }

            // Real-time Inventory Snapshot
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Inventory Snapshot", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onGoToProperties) { Text("View Properties") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KpiBox("Properties", "${properties.size}", Modifier.weight(1f))
                        KpiBox("Beds Available", "$openBeds / $totalBeds", Modifier.weight(1f), highlightColor = MaterialTheme.colorScheme.primary)
                    }
                }
            }

            // Pending Approvals
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text("Pending Booking Requests (${pendingApprovals.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }

            if (pendingApprovals.isEmpty()) {
                item {
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        PgCard {
                            Text(
                                text = "All clear! No pending approval requests.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .padding(20.dp)
                                    .fillMaxWidth(),
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                items(pendingApprovals, key = { it.id }) { req ->
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        PgCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(req.tenantName.take(1).uppercase(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(req.tenantName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(req.propertyName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Allocation", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Room ${req.roomNumber} • Bed ${req.bedCode}", style = MaterialTheme.typography.bodyMedium)
                                    }
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text("Move-in", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(req.moveInDate, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    OutlinedButton(
                                        onClick = { onProcessBooking(req, false) },
                                        enabled = !actionBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("owner_decline_booking_${req.id}"),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text("Decline")
                                    }
                                    Button(
                                        onClick = { onProcessBooking(req, true) },
                                        enabled = !actionBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .testTag("owner_approve_booking_${req.id}"),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text("Approve")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showKycDialog) {
        OwnerKycDialog(
            existing = ownerProfile,
            onSave = { biz, phone, city, upi ->
                onSaveOwnerProfile(biz, phone, city, upi)
                showKycDialog = false
            },
            onDismiss = { showKycDialog = false }
        )
    }
}

@Composable
private fun KpiBox(label: String, value: String, modifier: Modifier = Modifier, highlightColor: Color = MaterialTheme.colorScheme.primary) {
    PgCard(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineSmall, color = highlightColor, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
fun OwnerKycDialog(
    existing: OwnerProfile?,
    onSave: (String, String, String, String) -> Unit,
    onDismiss: () -> Unit
) {
    var bizName by remember(existing?.id) { mutableStateOf(existing?.businessName ?: "") }
    var phone by remember(existing?.id) { mutableStateOf(existing?.contactPhone ?: "") }
    var city by remember(existing?.id) { mutableStateOf(existing?.city ?: "Bengaluru") }
    var upi by remember(existing?.id) { mutableStateOf(existing?.upiId ?: "") }

    val canSave = bizName.trim().length >= 2 &&
        phone.trim().length >= 6 &&
        city.trim().length >= 2 &&
        upi.trim().length >= 3

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Business Profile Setup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Used for tenant receipts and automated UPI payouts.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedTextField(value = bizName, onValueChange = { bizName = it }, label = { Text("Business / PG Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Primary City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("UPI ID for Payouts") }, placeholder = { Text("e.g. name@okhdfcbank") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(bizName.trim(), phone.trim(), city.trim(), upi.trim()) },
                enabled = canSave,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.testTag("save_owner_kyc_button")
            ) {
                Text("Save Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun OwnerPropertiesScreen(
    propertiesState: UiState<List<Property>>,
    ownerName: String,
    actionBusy: Boolean,
    mediaUploading: Boolean = false,
    onUploadPhotos: (Context, List<Uri>, Int, (List<String>) -> Unit) -> Unit = { _, _, _, _ -> },
    onCreateProperty: (
        ownerName: String,
        name: String,
        city: String,
        locality: String,
        address: String,
        genderType: GenderType,
        propertyType: PropertyType,
        rent: Long,
        deposit: Long,
        instant: Boolean,
        description: String,
        amenities: List<String>,
        rules: List<String>,
        images: List<String>
    ) -> Unit,
    onManageInventory: (Property) -> Unit,
    modifier: Modifier = Modifier
) {
    var showCreateSheet by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showCreateSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.testTag("add_pg_fab")
            ) {
                Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, contentDescription = "Add PG property")
                    Spacer(Modifier.width(8.dp))
                    Text("Add PG")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 840.dp)
                    .fillMaxSize()
            ) {
                Text(
                    text = "My PG Portfolio",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                )

                when (propertiesState) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    is UiState.Error -> PgErrorBanner(propertiesState.message)
                    is UiState.Success -> {
                        val props = propertiesState.data
                        if (props.isEmpty()) {
                            PgEmptyState(
                                icon = Icons.Filled.Apartment,
                                title = "Your portfolio is empty",
                                subtitle = "List your PG properties here to manage rooms, beds, and bookings.",
                                primaryActionLabel = "Create Listing",
                                onPrimaryAction = { showCreateSheet = true }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 92.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(props, key = { it.id }) { prop ->
                                    PgCard(
                                        onClick = { onManageInventory(prop) },
                                        modifier = Modifier.testTag("owner_property_card_${prop.id}")
                                    ) {
                                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            PropertyCoverImage(
                                                imageKey = prop.imageKeys.firstOrNull() ?: "img_room_single",
                                                contentDescription = prop.name,
                                                modifier = Modifier
                                                    .size(88.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    ApprovalStatusPill(prop.approvalEnum)
                                                    Spacer(Modifier.width(8.dp))
                                                    if (prop.instantBookingEnabled) {
                                                        Icon(
                                                            imageVector = Icons.Default.Bolt,
                                                            contentDescription = "Instant booking enabled",
                                                            tint = MaterialTheme.colorScheme.primary,
                                                            modifier = Modifier.size(16.dp)
                                                        )
                                                    }
                                                }
                                                Text(prop.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    text = "${prop.locality}, ${prop.city} • ${prop.totalBeds - prop.availableBeds}/${prop.totalBeds} occupied",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    text = "Starts at ${PgFormatters.formatInr(prop.monthlyRentStart)}/mo",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.primary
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
        }
    }

    if (showCreateSheet) {
        PropertyEditorSheet(
            existing = null,
            actionBusy = actionBusy,
            mediaUploading = mediaUploading,
            onUploadPhotos = onUploadPhotos,
            onSave = { n, c, l, a, g, pt, r, d, inst, desc, am, rules, imgs ->
                onCreateProperty(ownerName, n, c, l, a, g, pt, r, d, inst, desc, am, rules, imgs)
                showCreateSheet = false
            },
            onDismiss = { showCreateSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun PropertyEditorSheet(
    existing: Property?,
    actionBusy: Boolean,
    mediaUploading: Boolean = false,
    onUploadPhotos: (Context, List<Uri>, Int, (List<String>) -> Unit) -> Unit,
    onSave: (String, String, String, String, GenderType, PropertyType, Long, Long, Boolean, String, List<String>, List<String>, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isEditing = existing != null
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var city by remember(existing?.id) { mutableStateOf(existing?.city ?: "Bengaluru") }
    var locality by remember(existing?.id) { mutableStateOf(existing?.locality ?: "") }
    var address by remember(existing?.id) { mutableStateOf(existing?.address ?: "") }
    var gender by remember(existing?.id) { mutableStateOf(existing?.genderEnum ?: GenderType.COLIVING) }
    var propertyType by remember(existing?.id) { mutableStateOf(existing?.propertyTypeEnum ?: PropertyType.PG) }
    var rent by remember(existing?.id) { mutableStateOf((existing?.monthlyRentStart ?: 12500L).toString()) }
    var deposit by remember(existing?.id) { mutableStateOf((existing?.securityDeposit ?: 15000L).toString()) }
    var instantBooking by remember(existing?.id) { mutableStateOf(existing?.instantBookingEnabled ?: true) }
    var description by remember(existing?.id) { mutableStateOf(existing?.description ?: "") }

    val selectedAmenities = remember(existing?.id) {
        mutableStateListOf<String>().apply {
            addAll(existing?.amenities?.ifEmpty { listOf("High-Speed Wi-Fi", "Home-style Meals", "Housekeeping") }
                ?: listOf("High-Speed Wi-Fi", "Home-style Meals", "Housekeeping"))
        }
    }
    val rulesList = remember(existing?.id) {
        mutableStateListOf<String>().apply {
            addAll(existing?.houseRules?.ifEmpty { PgCatalog.defaultHouseRules } ?: PgCatalog.defaultHouseRules)
        }
    }
    var customRule by remember { mutableStateOf("") }
    val selectedImages = remember(existing?.id) {
        mutableStateListOf<String>().apply {
            addAll(existing?.imageKeys?.ifEmpty { listOf("img_room_single", "img_common_lounge") }
                ?: listOf("img_room_single", "img_common_lounge"))
        }
    }

    var customImageUrl by remember { mutableStateOf("") }
    var imageUrlError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        val remaining = (8 - selectedImages.size).coerceAtLeast(0)
        if (uris.isNotEmpty() && remaining > 0) {
            onUploadPhotos(context, uris, remaining) { uploadedKeys ->
                uploadedKeys.asReversed().forEach { key ->
                    if (selectedImages.size < 8 && !selectedImages.contains(key)) {
                        selectedImages.add(0, key)
                    }
                }
            }
        }
    }

    val parsedRent = rent.toLongOrNull() ?: 0L
    val parsedDeposit = deposit.toLongOrNull() ?: -1L
    val isFormValid = name.trim().length >= 2 &&
        city.trim().length >= 2 &&
        locality.trim().length >= 2 &&
        address.trim().length >= 4 &&
        parsedRent in 1000L..250000L &&
        parsedDeposit in 0L..500000L &&
        description.trim().length >= 5

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) "Edit PG Listing" else "Create PG Listing",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onDismiss) { Text("Close") }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Basic Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("PG Name") },
                    placeholder = { Text("e.g. Skyline Elite Coliving") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text("City") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = locality,
                        onValueChange = { locality = it },
                        label = { Text("Locality") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it },
                    label = { Text("Full Street Address (min 4 chars)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pricing & Category", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    PropertyType.entries.forEach { pt ->
                        FilterChip(selected = propertyType == pt, onClick = { propertyType = pt }, label = { Text(pt.label) })
                    }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GenderType.entries.forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = rent,
                        onValueChange = { rent = it.filter(Char::isDigit) },
                        label = { Text("Starting Rent (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = deposit,
                        onValueChange = { deposit = it.filter(Char::isDigit) },
                        label = { Text("Deposit (₹)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(12.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Instant Booking", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = "Allow tenants to lock beds immediately",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = instantBooking, onCheckedChange = { instantBooking = it })
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Description", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Describe rooms, food & neighborhood (min 5 chars)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Amenities (${selectedAmenities.size}/15)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PgCatalog.allAmenities.forEach { amenity ->
                        val active = selectedAmenities.contains(amenity)
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active) selectedAmenities.remove(amenity)
                                else if (selectedAmenities.size < 15) selectedAmenities.add(amenity)
                            },
                            leadingIcon = if (active) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            } else null,
                            label = { Text(amenity) }
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("House Rules", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                rulesList.forEachIndexed { idx, rule ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("• $rule", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        if (rulesList.size > 1) {
                            IconButton(onClick = { rulesList.removeAt(idx) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Remove rule", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customRule,
                        onValueChange = { customRule = it },
                        label = { Text("Add custom house rule") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val clean = customRule.trim()
                            if (clean.isNotEmpty() && rulesList.size < 15) {
                                rulesList.add(clean)
                                customRule = ""
                            }
                        },
                        enabled = customRule.isNotBlank() && rulesList.size < 15
                    ) {
                        Text("Add")
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Photos (${selectedImages.size}/8)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !mediaUploading && selectedImages.size < 8,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(64.dp)
                            .testTag("pick_property_photos_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (mediaUploading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(22.dp),
                                    strokeWidth = 2.5.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Pick property photos", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedImages) { img ->
                            Box(contentAlignment = Alignment.TopEnd) {
                                PropertyCoverImage(
                                    imageKey = img,
                                    contentDescription = "Property preview",
                                    modifier = Modifier
                                        .size(64.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                                if (selectedImages.size > 1) {
                                    Surface(
                                        onClick = { selectedImages.remove(img) },
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Filled.Close, contentDescription = "Remove photo", modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                if (mediaUploading) {
                    Text(
                        text = "Compressing & uploading selected photos to cloud storage...",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Text(
                    text = "Preset Gallery",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val presetLabels = mapOf(
                        "img_room_single" to "Single Room",
                        "img_room_twin" to "Twin Room",
                        "img_common_lounge" to "Lounge",
                        "img_hero_banner" to "Courtyard"
                    )
                    items(PgCatalog.presetImageKeys) { presetKey ->
                        val active = selectedImages.contains(presetKey)
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active && selectedImages.size > 1) {
                                    selectedImages.remove(presetKey)
                                } else if (!active && selectedImages.size < 8) {
                                    selectedImages.add(presetKey)
                                }
                            },
                            label = { Text(presetLabels[presetKey] ?: presetKey) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    OutlinedTextField(
                        value = customImageUrl,
                        onValueChange = {
                            customImageUrl = it.take(300)
                            imageUrlError = null
                        },
                        label = { Text("Shareable photo URL (https://...)") },
                        placeholder = { Text("https://images.example.com/pg-room.jpg") },
                        isError = imageUrlError != null,
                        supportingText = imageUrlError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("property_image_url_input")
                    )
                    OutlinedButton(
                        onClick = {
                            val cleanUrl = customImageUrl.trim()
                            when {
                                !cleanUrl.startsWith("https://", ignoreCase = true) ->
                                    imageUrlError = "URL must start with https://"
                                cleanUrl.length > 300 ->
                                    imageUrlError = "URL must be 300 characters or fewer"
                                selectedImages.contains(cleanUrl) ->
                                    imageUrlError = "Photo already added"
                                selectedImages.size < 8 -> {
                                    selectedImages.add(0, cleanUrl)
                                    customImageUrl = ""
                                    imageUrlError = null
                                }
                            }
                        },
                        enabled = customImageUrl.isNotBlank() && selectedImages.size < 8,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Text("Add")
                    }
                }
            }

            if (!isFormValid) {
                Text(
                    text = "Fill PG name, city, locality, address (4+ chars), rent (₹1,000+), and description (5+ chars).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        city.trim(),
                        locality.trim(),
                        address.trim(),
                        gender,
                        propertyType,
                        parsedRent,
                        parsedDeposit,
                        instantBooking,
                        description.trim(),
                        selectedAmenities.toList(),
                        rulesList.toList(),
                        selectedImages.take(8).ifEmpty { listOf("img_room_single") }
                    )
                },
                enabled = !actionBusy && !mediaUploading && isFormValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_property_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(if (isEditing) "Save Listing Changes" else "Publish Property")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OwnerInventoryScreen(
    property: Property,
    roomsState: UiState<List<Room>>,
    bedsState: UiState<List<Bed>>,
    actionBusy: Boolean,
    mediaUploading: Boolean = false,
    onUploadPhotos: (Context, List<Uri>, Int, (List<String>) -> Unit) -> Unit = { _, _, _, _ -> },
    onBack: () -> Unit,
    onUpdateProperty: (
        name: String,
        city: String,
        locality: String,
        address: String,
        genderType: GenderType,
        propertyType: PropertyType,
        rent: Long,
        deposit: Long,
        instant: Boolean,
        description: String,
        amenities: List<String>,
        rules: List<String>,
        images: List<String>
    ) -> Unit,
    onAddRoom: (String, String, SharingType, Long, Long, List<String>) -> Unit,
    onUpdateRoom: (Room, String, String, Long, Long, List<String>) -> Unit,
    onDeleteRoom: (Room) -> Unit,
    onDeleteProperty: () -> Unit,
    onUpdateBedStatus: (Bed, BedStatus) -> Unit
) {
    BackHandler(onBack = onBack)
    var showAddRoomSheet by remember { mutableStateOf(false) }
    var editingRoom by remember { mutableStateOf<Room?>(null) }
    var deletingRoom by remember { mutableStateOf<Room?>(null) }
    var showEditPropertySheet by remember { mutableStateOf(false) }
    var showDeletePropertyDialog by remember { mutableStateOf(false) }

    val rooms = (roomsState as? UiState.Success)?.data.orEmpty()
    val beds = (bedsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(
                tonalElevation = 2.dp,
                shadowElevation = 2.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(property.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            text = "${property.locality}, ${property.city} • Tap bed to cycle status",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = { showEditPropertySheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("edit_property_button")
                    ) {
                        Icon(Icons.Filled.Edit, contentDescription = "Edit property details")
                    }
                    IconButton(
                        onClick = { showDeletePropertyDialog = true },
                        enabled = !actionBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("delete_property_button")
                    ) {
                        Icon(
                            Icons.Filled.DeleteOutline,
                            contentDescription = "Delete property listing",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                    ApprovalStatusPill(property.approvalEnum)
                    Spacer(Modifier.width(4.dp))
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddRoomSheet = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.testTag("add_room_fab")
            ) {
                Icon(Icons.Filled.Add, contentDescription = "Add room")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (rooms.isEmpty()) {
                PgEmptyState(
                    icon = Icons.Filled.MeetingRoom,
                    title = "No rooms added yet",
                    subtitle = "Define your rooms and sharing types to generate bookable bed units.",
                    primaryActionLabel = "Create First Room",
                    onPrimaryAction = { showAddRoomSheet = true }
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 92.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    items(rooms, key = { it.id }) { room ->
                        val roomBeds = beds.filter { it.roomId == room.id }
                        PgCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "Room ${room.roomNumber} (${room.sharingEnum.label})",
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${room.floor} • Deposit ${PgFormatters.formatInr(room.securityDeposit)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = "${PgFormatters.formatInr(room.monthlyRent)}/mo",
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold
                                        )
                                        IconButton(
                                            onClick = { editingRoom = room },
                                            enabled = !actionBusy,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("edit_room_${room.id}")
                                        ) {
                                            Icon(
                                                Icons.Filled.Edit,
                                                contentDescription = "Edit Room ${room.roomNumber}",
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        IconButton(
                                            onClick = { deletingRoom = room },
                                            enabled = !actionBusy,
                                            modifier = Modifier
                                                .size(48.dp)
                                                .testTag("delete_room_${room.id}")
                                        ) {
                                            Icon(
                                                Icons.Filled.DeleteOutline,
                                                contentDescription = "Delete Room ${room.roomNumber}",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                if (room.imageKeys.isNotEmpty()) {
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(room.imageKeys) { imgKey ->
                                            PropertyCoverImage(
                                                imageKey = imgKey,
                                                contentDescription = "Room ${room.roomNumber} photo",
                                                modifier = Modifier
                                                    .size(width = 84.dp, height = 60.dp)
                                                    .clip(RoundedCornerShape(10.dp))
                                            )
                                        }
                                    }
                                }
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    roomBeds.forEach { bed ->
                                        val (color, bgColor) = when (bed.statusEnum) {
                                            BedStatus.AVAILABLE -> MaterialTheme.colorScheme.onPrimaryContainer to MaterialTheme.colorScheme.primaryContainer
                                            BedStatus.RESERVED -> MaterialTheme.colorScheme.onTertiaryContainer to MaterialTheme.colorScheme.tertiaryContainer
                                            else -> MaterialTheme.colorScheme.onErrorContainer to MaterialTheme.colorScheme.errorContainer
                                        }
                                        Surface(
                                            onClick = {
                                                val next = when (bed.statusEnum) {
                                                    BedStatus.AVAILABLE -> BedStatus.MAINTENANCE
                                                    BedStatus.MAINTENANCE -> BedStatus.OCCUPIED
                                                    else -> BedStatus.AVAILABLE
                                                }
                                                onUpdateBedStatus(bed, next)
                                            },
                                            enabled = !actionBusy,
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, color.copy(alpha = 0.65f)),
                                            color = bgColor,
                                            modifier = Modifier.testTag("owner_bed_chip_${bed.id}")
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Bed, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "${bed.bedCode}: ${bed.statusEnum.label}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = color,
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
            }
        }
    }

    if (showEditPropertySheet) {
        PropertyEditorSheet(
            existing = property,
            actionBusy = actionBusy,
            mediaUploading = mediaUploading,
            onUploadPhotos = onUploadPhotos,
            onSave = { n, c, l, a, g, pt, r, d, inst, desc, am, rules, imgs ->
                onUpdateProperty(n, c, l, a, g, pt, r, d, inst, desc, am, rules, imgs)
                showEditPropertySheet = false
            },
            onDismiss = { showEditPropertySheet = false }
        )
    }

    if (showAddRoomSheet) {
        RoomEditorSheet(
            propertyDefaultDeposit = property.securityDeposit,
            propertyDefaultRent = property.monthlyRentStart.coerceAtLeast(1000L),
            existingRoom = null,
            actionBusy = actionBusy,
            mediaUploading = mediaUploading,
            onUploadPhotos = onUploadPhotos,
            onSave = { roomNum, floor, sharing, rent, deposit, imgs ->
                onAddRoom(roomNum, floor, sharing, rent, deposit, imgs)
                showAddRoomSheet = false
            },
            onDismiss = { showAddRoomSheet = false }
        )
    }

    editingRoom?.let { targetRoom ->
        RoomEditorSheet(
            propertyDefaultDeposit = property.securityDeposit,
            propertyDefaultRent = property.monthlyRentStart.coerceAtLeast(1000L),
            existingRoom = targetRoom,
            actionBusy = actionBusy,
            mediaUploading = mediaUploading,
            onUploadPhotos = onUploadPhotos,
            onSave = { roomNum, floor, _, rent, deposit, imgs ->
                onUpdateRoom(targetRoom, roomNum, floor, rent, deposit, imgs)
                editingRoom = null
            },
            onDismiss = { editingRoom = null }
        )
    }

    deletingRoom?.let { targetRoom ->
        AlertDialog(
            onDismissRequest = { deletingRoom = null },
            title = { Text("Delete Room ${targetRoom.roomNumber}?") },
            text = {
                Text(
                    "This removes Room ${targetRoom.roomNumber} and all of its bed units. Rooms with occupied, reserved, or active bookings cannot be deleted."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteRoom(targetRoom)
                        deletingRoom = null
                    },
                    enabled = !actionBusy,
                    modifier = Modifier.testTag("confirm_delete_room_button")
                ) {
                    Text("Delete Room")
                }
            },
            dismissButton = {
                TextButton(onClick = { deletingRoom = null }) { Text("Cancel") }
            }
        )
    }

    if (showDeletePropertyDialog) {
        AlertDialog(
            onDismissRequest = { showDeletePropertyDialog = false },
            title = { Text("Delete ${property.name}?") },
            text = {
                Text(
                    "This permanently deletes the listing, its rooms, and its beds. Listings with active or pending tenant bookings cannot be deleted."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showDeletePropertyDialog = false
                        onDeleteProperty()
                    },
                    enabled = !actionBusy,
                    modifier = Modifier.testTag("confirm_delete_property_button")
                ) {
                    Text("Delete Listing")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeletePropertyDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun RoomEditorSheet(
    propertyDefaultDeposit: Long,
    propertyDefaultRent: Long,
    existingRoom: Room?,
    actionBusy: Boolean,
    mediaUploading: Boolean,
    onUploadPhotos: (Context, List<Uri>, Int, (List<String>) -> Unit) -> Unit,
    onSave: (String, String, SharingType, Long, Long, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isEditing = existingRoom != null
    var roomNumber by remember(existingRoom?.id) { mutableStateOf(existingRoom?.roomNumber ?: "") }
    var floor by remember(existingRoom?.id) { mutableStateOf(existingRoom?.floor ?: "1st Floor") }
    var sharing by remember(existingRoom?.id) { mutableStateOf(existingRoom?.sharingEnum ?: SharingType.TWIN) }
    var rent by remember(existingRoom?.id) {
        mutableStateOf((existingRoom?.monthlyRent ?: propertyDefaultRent).toString())
    }
    var deposit by remember(existingRoom?.id) {
        mutableStateOf((existingRoom?.securityDeposit ?: propertyDefaultDeposit).toString())
    }
    val selectedImages = remember(existingRoom?.id) {
        mutableStateListOf<String>().apply {
            addAll(existingRoom?.imageKeys.orEmpty())
        }
    }
    var customImageUrl by remember { mutableStateOf("") }
    var imageUrlError by remember { mutableStateOf<String?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        val remaining = (6 - selectedImages.size).coerceAtLeast(0)
        if (uris.isNotEmpty() && remaining > 0) {
            onUploadPhotos(context, uris, remaining) { uploadedKeys ->
                uploadedKeys.asReversed().forEach { key ->
                    if (selectedImages.size < 6 && !selectedImages.contains(key)) {
                        selectedImages.add(0, key)
                    }
                }
            }
        }
    }

    val parsedRent = rent.toLongOrNull() ?: 0L
    val parsedDeposit = deposit.toLongOrNull() ?: -1L
    val isValid = roomNumber.trim().isNotEmpty() &&
        parsedRent in 1000L..250000L &&
        parsedDeposit in 0L..500000L

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 36.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isEditing) "Edit Room ${existingRoom?.roomNumber}" else "New Room Configuration",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = onDismiss) { Text("Close") }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = roomNumber,
                    onValueChange = { roomNumber = it },
                    label = { Text("Room Number") },
                    placeholder = { Text("e.g. 204") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = floor,
                    onValueChange = { floor = it },
                    label = { Text("Floor") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            if (isEditing) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = "Sharing Type: ${sharing.label} (${existingRoom?.totalBeds ?: sharing.defaultBeds} bed unit(s))",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            } else {
                Text("Sharing Type", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SharingType.entries.forEach { st ->
                        FilterChip(selected = sharing == st, onClick = { sharing = st }, label = { Text(st.label) })
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = rent,
                    onValueChange = { rent = it.filter(Char::isDigit) },
                    label = { Text("Rent / Bed (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = deposit,
                    onValueChange = { deposit = it.filter(Char::isDigit) },
                    label = { Text("Deposit (₹)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Room Photos (${selectedImages.size}/6)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        enabled = !mediaUploading && selectedImages.size < 6,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .size(60.dp)
                            .testTag("pick_room_photos_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            if (mediaUploading) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            } else {
                                Icon(Icons.Default.AddPhotoAlternate, contentDescription = "Pick room photos", tint = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedImages) { img ->
                            Box(contentAlignment = Alignment.TopEnd) {
                                PropertyCoverImage(
                                    imageKey = img,
                                    contentDescription = "Room photo preview",
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                                Surface(
                                    onClick = { selectedImages.remove(img) },
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.surface,
                                    modifier = Modifier.size(22.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Filled.Close, contentDescription = "Remove room photo", modifier = Modifier.size(13.dp))
                                    }
                                }
                            }
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    val presetLabels = mapOf(
                        "img_room_single" to "Single",
                        "img_room_twin" to "Twin",
                        "img_common_lounge" to "Lounge"
                    )
                    items(listOf("img_room_single", "img_room_twin", "img_common_lounge")) { presetKey ->
                        val active = selectedImages.contains(presetKey)
                        FilterChip(
                            selected = active,
                            onClick = {
                                if (active) selectedImages.remove(presetKey)
                                else if (selectedImages.size < 6) selectedImages.add(presetKey)
                            },
                            label = { Text(presetLabels[presetKey] ?: presetKey) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Top) {
                    OutlinedTextField(
                        value = customImageUrl,
                        onValueChange = {
                            customImageUrl = it.take(300)
                            imageUrlError = null
                        },
                        label = { Text("Room photo URL (https://...)") },
                        isError = imageUrlError != null,
                        supportingText = imageUrlError?.let { msg -> { Text(msg) } },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = {
                            val cleanUrl = customImageUrl.trim()
                            when {
                                !cleanUrl.startsWith("https://", ignoreCase = true) ->
                                    imageUrlError = "URL must start with https://"
                                cleanUrl.length > 300 ->
                                    imageUrlError = "Max 300 characters"
                                selectedImages.contains(cleanUrl) ->
                                    imageUrlError = "Already added"
                                selectedImages.size < 6 -> {
                                    selectedImages.add(0, cleanUrl)
                                    customImageUrl = ""
                                    imageUrlError = null
                                }
                            }
                        },
                        enabled = customImageUrl.isNotBlank() && selectedImages.size < 6,
                        modifier = Modifier.padding(top = 6.dp)
                    ) {
                        Text("Add")
                    }
                }
            }

            Button(
                onClick = {
                    onSave(
                        roomNumber.trim(),
                        floor.trim().ifBlank { "1st Floor" },
                        sharing,
                        parsedRent,
                        parsedDeposit,
                        selectedImages.take(6)
                    )
                },
                enabled = !actionBusy && !mediaUploading && isValid,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("confirm_save_room_button"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text(if (isEditing) "Save Room Changes" else "Create Room")
            }
        }
    }
}
