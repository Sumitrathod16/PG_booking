package com.example.ui.owner

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MeetingRoom
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.TrendingUp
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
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
import com.example.data.model.Room
import com.example.data.model.SharingType
import com.example.ui.shared.ApprovalStatusPill
import com.example.ui.shared.OwnerVerificationPill
import com.example.ui.shared.PgCard
import com.example.ui.shared.PgEmptyState
import com.example.ui.shared.PgErrorBanner
import com.example.ui.shared.PropertyCoverImage
import com.example.ui.shared.StatusPill
import com.example.ui.theme.AmberGold
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.theme.TerracottaPrimary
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
            modifier = Modifier.widthIn(max = 840.dp).fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Hero Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.primary.copy(alpha = 0.8f))
                            )
                        )
                        .padding(horizontal = 20.dp)
                        .padding(top = 24.dp, bottom = 32.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "Business Console",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White.copy(alpha = 0.8f)
                                )
                                Text(
                                    ownerProfile?.businessName ?: "Get Started",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            IconButton(
                                onClick = onOpenNotifications,
                                modifier = Modifier.background(Color.White.copy(alpha = 0.2f), CircleShape)
                            ) {
                                BadgedBox(badge = { if (unreadNotifications > 0) Badge { Text("$unreadNotifications") } }) {
                                    Icon(Icons.Filled.Notifications, contentDescription = "Notifications", tint = Color.White)
                                }
                            }
                        }
                        
                        Spacer(modifier = Modifier.height(24.dp))
                        
                        // Earnings Summary Card Inside Hero
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            shadowElevation = 4.dp
                        ) {
                            Row(
                                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Net Earnings", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(PgFormatters.formatInr(netEarnings), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Occupancy", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.TrendingUp, contentDescription = null, tint = SageGreen, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("$occupancyRate%", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = SageGreen)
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
                    Spacer(Modifier.height(12.dp))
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
                                    StatusPill("Action Required", RoseContainer, RoseAlert)
                                }
                            }
                            Text(
                                if (ownerProfile == null) "Setup your business name and UPI ID to start accepting bookings."
                                else "${ownerProfile.city} • UPI: ${ownerProfile.upiId}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { showKycDialog = true },
                                modifier = Modifier.fillMaxWidth(),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Text(if (ownerProfile == null) "Complete Setup" else "Update Payout Details")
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
                        TextButton(onClick = onGoToProperties) { Text("View All") }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        KpiBox("Properties", "${properties.size}", Modifier.weight(1f))
                        KpiBox("Beds Available", "$openBeds", Modifier.weight(1f), highlightColor = SageGreen)
                    }
                }
            }

            // Pending Approvals
            item {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    Text("Pending Approvals (${pendingApprovals.size})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(12.dp))
                }
            }

            if (pendingApprovals.isEmpty()) {
                item {
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        PgCard {
                            Text(
                                "All clear! No pending requests.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(20.dp).fillMaxWidth(),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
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
                                    Box(Modifier.size(40.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape), contentAlignment = Alignment.Center) {
                                        Text(req.tenantName.take(1).uppercase(), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column {
                                        Text(req.tenantName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text(req.propertyName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Allocation", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text("Rm ${req.roomNumber} • Bed ${req.bedCode}", style = MaterialTheme.typography.bodyMedium)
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
                                        modifier = Modifier.weight(1f),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text("Decline")
                                    }
                                    Button(
                                        onClick = { onProcessBooking(req, true) },
                                        enabled = !actionBusy,
                                        modifier = Modifier.weight(1f),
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
private fun KpiBox(label: String, value: String, modifier: Modifier = Modifier, highlightColor: Color = TerracottaPrimary) {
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
    var bizName by remember { mutableStateOf(existing?.businessName ?: "") }
    var phone by remember { mutableStateOf(existing?.contactPhone ?: "") }
    var city by remember { mutableStateOf(existing?.city ?: "Bengaluru") }
    var upi by remember { mutableStateOf(existing?.upiId ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Business Profile Setup") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("This information is used for tenant receipts and automated payouts.", style = MaterialTheme.typography.bodySmall)
                OutlinedTextField(value = bizName, onValueChange = { bizName = it }, label = { Text("Business / PG Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Contact Phone") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("Primary City") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = upi, onValueChange = { upi = it }, label = { Text("UPI ID for Payouts") }, placeholder = { Text("e.g. name@okhdfcbank") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(bizName, phone, city, upi) },
                enabled = bizName.isNotBlank() && phone.length >= 10 && upi.contains("@"),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Save Profile")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun OwnerPropertiesScreen(
    propertiesState: UiState<List<Property>>,
    ownerName: String,
    actionBusy: Boolean,
    onCreateProperty: (
        ownerName: String,
        name: String,
        city: String,
        locality: String,
        address: String,
        genderType: GenderType,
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
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(modifier = Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Add, contentDescription = null)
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
            Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
                Text(
                    text = "My PG Portfolio",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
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
                                subtitle = "List your PG properties here to start receiving bookings from verified tenants.",
                                primaryActionLabel = "Create Listing",
                                onPrimaryAction = { showCreateSheet = true }
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                items(props, key = { it.id }) { prop ->
                                    PgCard(onClick = { onManageInventory(prop) }) {
                                        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                                            PropertyCoverImage(
                                                imageKey = prop.imageKeys.firstOrNull() ?: "img_room_single",
                                                contentDescription = prop.name,
                                                modifier = Modifier
                                                    .size(90.dp)
                                                    .clip(RoundedCornerShape(12.dp))
                                            )
                                            Spacer(modifier = Modifier.width(16.dp))
                                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    ApprovalStatusPill(prop.approvalEnum)
                                                    Spacer(Modifier.width(8.dp))
                                                    if (prop.instantBookingEnabled) {
                                                        Icon(Icons.Default.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                                                    }
                                                }
                                                Text(prop.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    "${prop.locality} • ${prop.totalBeds - prop.availableBeds}/${prop.totalBeds} occupied",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                                Text(
                                                    "Rent: ${PgFormatters.formatInr(prop.monthlyRentStart)}/mo",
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
        CreatePropertySheet(
            ownerName = ownerName,
            actionBusy = actionBusy,
            onCreate = { n, c, l, a, g, r, d, inst, desc, am, imgs ->
                onCreateProperty(ownerName, n, c, l, a, g, r, d, inst, desc, am, PgCatalog.defaultHouseRules, imgs)
                showCreateSheet = false
            },
            onDismiss = { showCreateSheet = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun CreatePropertySheet(
    ownerName: String,
    actionBusy: Boolean,
    onCreate: (String, String, String, String, GenderType, Long, Long, Boolean, String, List<String>, List<String>) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Bengaluru") }
    var locality by remember { mutableStateOf("") }
    var address by remember { mutableStateOf("") }
    var gender by remember { mutableStateOf(GenderType.COLIVING) }
    var rent by remember { mutableStateOf("12500") }
    var deposit by remember { mutableStateOf("15000") }
    var instantBooking by remember { mutableStateOf(true) }
    var description by remember { mutableStateOf("") }
    val selectedAmenities = remember { mutableStateListOf("High-Speed Wi-Fi", "Home-style Meals", "Housekeeping") }
    val selectedImages = remember { mutableStateListOf("img_room_single", "img_common_lounge") }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 5)
    ) { uris ->
        uris.forEach { uri ->
            if (selectedImages.size < 10) selectedImages.add(0, uri.toString())
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Text("Create PG Listing", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Basic Information", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("PG Name") }, placeholder = { Text("e.g. Skyline Elite Coliving") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f))
                    OutlinedTextField(value = locality, onValueChange = { locality = it }, label = { Text("Locality") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Full Address") }, modifier = Modifier.fillMaxWidth())
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Room Configuration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text("Gender Restriction", style = MaterialTheme.typography.labelMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GenderType.entries.forEach { g ->
                        FilterChip(selected = gender == g, onClick = { gender = g }, label = { Text(g.label) })
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = rent, onValueChange = { rent = it }, label = { Text("Starting Rent (₹)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                    OutlinedTextField(value = deposit, onValueChange = { deposit = it }, label = { Text("Standard Deposit (₹)") }, modifier = Modifier.weight(1f), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(12.dp)).padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Instant Booking", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("No approval needed to lock beds", style = MaterialTheme.typography.bodySmall)
                }
                Switch(checked = instantBooking, onCheckedChange = { instantBooking = it })
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Media & Description", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Describe your PG") }, minLines = 3, modifier = Modifier.fillMaxWidth())
                
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Surface(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedImages) { img ->
                            PropertyCoverImage(img, "", modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)))
                        }
                    }
                }
            }

            Button(
                onClick = { onCreate(name, city, locality, address, gender, rent.toLongOrNull() ?: 0, deposit.toLongOrNull() ?: 0, instantBooking, description, selectedAmenities.toList(), selectedImages.toList()) },
                enabled = !actionBusy && name.isNotBlank() && description.length > 10,
                modifier = Modifier.fillMaxWidth().height(56.dp),
                shape = MaterialTheme.shapes.medium
            ) {
                Text("Publish Property")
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
    onBack: () -> Unit,
    onAddRoom: (String, String, SharingType, Long, Long) -> Unit,
    onUpdateBedStatus: (Bed, BedStatus) -> Unit
) {
    BackHandler(onBack = onBack)
    var showAddRoomDialog by remember { mutableStateOf(false) }

    val rooms = (roomsState as? UiState.Success)?.data.orEmpty()
    val beds = (bedsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Surface(tonalElevation = 2.dp, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(property.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("Live Bed Matrix", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    ApprovalStatusPill(property.approvalEnum)
                }
            }
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddRoomDialog = true }, containerColor = MaterialTheme.colorScheme.primary) {
                Icon(Icons.Filled.Add, contentDescription = "Add room")
            }
        }
    ) { innerPadding ->
        Column(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
            if (rooms.isEmpty()) {
                PgEmptyState(
                    icon = Icons.Filled.MeetingRoom,
                    title = "No rooms added",
                    subtitle = "Define your rooms and sharing types to generate bookable bed units.",
                    primaryActionLabel = "Create First Room",
                    onPrimaryAction = { showAddRoomDialog = true }
                )
            } else {
                LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    items(rooms, key = { it.id }) { room ->
                        val roomBeds = beds.filter { it.roomId == room.id }
                        PgCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Column {
                                        Text("Room ${room.roomNumber} (${room.sharingEnum.label})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Text("${room.floor}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    Text(PgFormatters.formatInr(room.monthlyRent), color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
                                }
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    roomBeds.forEach { bed ->
                                        val color = when (bed.statusEnum) {
                                            BedStatus.AVAILABLE -> SageGreen
                                            BedStatus.RESERVED -> AmberGold
                                            else -> RoseAlert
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
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, color.copy(alpha = 0.3f)),
                                            color = color.copy(alpha = 0.05f)
                                        ) {
                                            Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Bed, contentDescription = null, tint = color, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("${bed.bedCode}: ${bed.statusEnum.label}", style = MaterialTheme.typography.labelSmall, color = color, fontWeight = FontWeight.Bold)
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

    if (showAddRoomDialog) {
        var roomNumber by remember { mutableStateOf("") }
        var sharing by remember { mutableStateOf(SharingType.TWIN) }
        var rent by remember { mutableStateOf(property.monthlyRentStart.toString()) }

        AlertDialog(
            onDismissRequest = { showAddRoomDialog = false },
            title = { Text("New Room Configuration") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(value = roomNumber, onValueChange = { roomNumber = it }, label = { Text("Room Number") }, placeholder = { Text("e.g. 204") }, modifier = Modifier.fillMaxWidth())
                    Text("Sharing Type", style = MaterialTheme.typography.labelMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SharingType.entries.forEach { st ->
                            FilterChip(selected = sharing == st, onClick = { sharing = st }, label = { Text(st.label) })
                        }
                    }
                    OutlinedTextField(value = rent, onValueChange = { rent = it }, label = { Text("Rent per Bed (₹)") }, modifier = Modifier.fillMaxWidth(), keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                }
            },
            confirmButton = {
                Button(onClick = { onAddRoom(roomNumber, "1st Floor", sharing, rent.toLongOrNull() ?: 0, property.securityDeposit) }, enabled = roomNumber.isNotBlank()) {
                    Text("Create Room")
                }
            }
        )
    }
}
