package com.example.ui.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.ApprovalStatus
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.OwnerProfile
import com.example.data.model.OwnerVerificationStatus
import com.example.data.model.Payment
import com.example.data.model.PayoutRecord
import com.example.data.model.PayoutStatus
import com.example.data.model.PgFormatters
import com.example.data.model.PlatformConfig
import com.example.data.model.Property
import com.example.data.model.Review
import com.example.data.model.VisitRequest
import com.example.data.model.VisitStatus
import com.example.ui.shared.ApprovalStatusPill
import com.example.ui.shared.BookingStatusPill
import com.example.ui.shared.OwnerVerificationPill
import com.example.ui.shared.PayoutStatusPill
import com.example.ui.shared.PgCard
import com.example.ui.shared.StatusPill
import com.example.ui.shared.VisitStatusPill
import com.example.ui.theme.MutedGold
import com.example.ui.viewmodel.UiState

@Composable
fun AdminConsoleScreen(
    ownersState: UiState<List<OwnerProfile>>,
    propertiesState: UiState<List<Property>>,
    bookingsState: UiState<List<Booking>>,
    paymentsState: UiState<List<Payment>>,
    payoutsState: UiState<List<PayoutRecord>>,
    visitsState: UiState<List<VisitRequest>>,
    selectedReviewPropertyId: String?,
    reviewsState: UiState<List<Review>>,
    configState: UiState<PlatformConfig>,
    actionBusy: Boolean,
    onBack: () -> Unit,
    onVerifyOwner: (String, OwnerVerificationStatus, String?) -> Unit,
    onUpdatePropertyApproval: (Property, ApprovalStatus, String?) -> Unit,
    onDeleteProperty: (Property) -> Unit,
    onSettlePayout: (PayoutRecord, String) -> Unit,
    onProcessRefund: (Booking) -> Unit,
    onSelectReviewProperty: (String?) -> Unit,
    onUpdateVisitStatus: (VisitRequest, VisitStatus) -> Unit,
    onDeleteReview: (String, String) -> Unit,
    onUpdateConfig: (Long, Long) -> Unit,
    onSeedDemoCatalog: () -> Unit
) {
    BackHandler(onBack = onBack)
    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf("Overview", "Approvals", "Payouts", "Activity")

    val owners = (ownersState as? UiState.Success)?.data.orEmpty()
    val properties = (propertiesState as? UiState.Success)?.data.orEmpty()
    val bookings = (bookingsState as? UiState.Success)?.data.orEmpty()
    val payments = (paymentsState as? UiState.Success)?.data.orEmpty()
    val payouts = (payoutsState as? UiState.Success)?.data.orEmpty()
    val visits = (visitsState as? UiState.Success)?.data.orEmpty()
    val reviews = (reviewsState as? UiState.Success)?.data.orEmpty()
    val config = (configState as? UiState.Success)?.data ?: PlatformConfig()

    LaunchedEffect(selectedTab, properties, selectedReviewPropertyId) {
        if (selectedTab == 3 && selectedReviewPropertyId == null && properties.isNotEmpty()) {
            onSelectReviewProperty(properties.first().id)
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(innerPadding),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(modifier = Modifier.widthIn(max = 900.dp).fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Text("Admin Operations Console", style = MaterialTheme.typography.titleLarge)
                }

                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    indicator = { tabPositions ->
                        TabRowDefaults.SecondaryIndicator(
                            modifier = Modifier.tabIndicatorOffset(tabPositions[selectedTab]),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                ) {
                    tabs.forEachIndexed { i, label ->
                        Tab(
                            selected = selectedTab == i,
                            onClick = { selectedTab = i },
                            selectedContentColor = MaterialTheme.colorScheme.primary,
                            unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            text = { Text(label) }
                        )
                    }
                }

                when (selectedTab) {
                    0 -> AdminOverviewTab(
                        owners = owners,
                        properties = properties,
                        bookings = bookings,
                        payments = payments,
                        config = config,
                        actionBusy = actionBusy,
                        onUpdateConfig = onUpdateConfig,
                        onSeedDemoCatalog = onSeedDemoCatalog
                    )
                    1 -> AdminApprovalsTab(
                        owners = owners,
                        properties = properties,
                        actionBusy = actionBusy,
                        onVerifyOwner = onVerifyOwner,
                        onUpdatePropertyApproval = onUpdatePropertyApproval,
                        onDeleteProperty = onDeleteProperty
                    )
                    2 -> AdminPayoutsAndMonitorTab(
                        payouts = payouts,
                        bookings = bookings,
                        payments = payments,
                        actionBusy = actionBusy,
                        onSettlePayout = onSettlePayout,
                        onProcessRefund = onProcessRefund
                    )
                    3 -> AdminActivityTab(
                        visits = visits,
                        properties = properties,
                        selectedPropertyId = selectedReviewPropertyId,
                        reviews = reviews,
                        actionBusy = actionBusy,
                        onSelectProperty = onSelectReviewProperty,
                        onUpdateVisitStatus = onUpdateVisitStatus,
                        onDeleteReview = onDeleteReview
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminOverviewTab(
    owners: List<OwnerProfile>,
    properties: List<Property>,
    bookings: List<Booking>,
    payments: List<Payment>,
    config: PlatformConfig,
    actionBusy: Boolean,
    onUpdateConfig: (Long, Long) -> Unit,
    onSeedDemoCatalog: () -> Unit
) {
    var commissionPct by remember(config.commissionPercent) { mutableStateOf(config.commissionPercent.toString()) }
    var reserveMins by remember(config.reservationMinutes) { mutableStateOf(config.reservationMinutes.toString()) }

    val verifiedGmv = payments.filter { it.verificationStatus == "VERIFIED" }.sumOf { it.amount }
    val refundedAmount = payments.filter { it.verificationStatus == "REFUNDED" }.sumOf { it.amount }
    val pendingProps = properties.count { it.approvalEnum == ApprovalStatus.PENDING_REVIEW }
    val pendingOwners = owners.count { it.statusEnum == OwnerVerificationStatus.PENDING }
    val pendingRefunds = bookings.count { it.statusEnum == BookingStatus.REFUND_REQUESTED }
    val totalBeds = properties.sumOf { it.totalBeds }
    val availableBeds = properties.sumOf { it.availableBeds }
    val occupiedBeds = (totalBeds - availableBeds).coerceAtLeast(0L)
    val occupancyPct = if (totalBeds > 0L) ((occupiedBeds * 100L) / totalBeds).toInt() else 0
    val cityCounts = properties.groupBy { it.city.ifBlank { "Other" } }.mapValues { it.value.size }.toList().sortedByDescending { it.second }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminStatCard("Net GMV", PgFormatters.formatInr(verifiedGmv), Modifier.weight(1f))
                AdminStatCard("Occupancy", "$occupancyPct% ($occupiedBeds/$totalBeds)", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                AdminStatCard("Pending Owners / PGs", "$pendingOwners / $pendingProps", Modifier.weight(1f))
                AdminStatCard("Refund Queue", "$pendingRefunds open", Modifier.weight(1f))
            }
        }

        item {
            PgCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Marketplace Analytics", style = MaterialTheme.typography.titleMedium)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Approved Listings", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${properties.count { it.approvalEnum == ApprovalStatus.APPROVED }} / ${properties.size}", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Verified Owners", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${owners.count { it.statusEnum == OwnerVerificationStatus.VERIFIED }} / ${owners.size}", style = MaterialTheme.typography.titleSmall)
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Refunded Volume", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(PgFormatters.formatInr(refundedAmount), style = MaterialTheme.typography.titleSmall)
                    }
                    if (cityCounts.isNotEmpty()) {
                        Text("City Coverage", style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 4.dp))
                        cityCounts.take(5).forEach { (city, count) ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(city, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("$count PGs", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        item {
            PgCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Commission & Reservation Config", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = commissionPct,
                            onValueChange = { commissionPct = it.filter(Char::isDigit) },
                            label = { Text("Commission (%)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = reserveMins,
                            onValueChange = { reserveMins = it.filter(Char::isDigit) },
                            label = { Text("Hold Window (min)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = {
                            onUpdateConfig(
                                (commissionPct.toLongOrNull() ?: 10L).coerceIn(0L, 50L),
                                (reserveMins.toLongOrNull() ?: 15L).coerceIn(1L, 120L)
                            )
                        },
                        enabled = !actionBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Platform Rules")
                    }
                }
            }
        }

        item {
            PgCard {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Marketplace Catalog Bootstrap", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Publish 3 verified starter PG listings across Bengaluru, Pune & Hyderabad with live Single & Twin rooms and beds.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedButton(
                        onClick = onSeedDemoCatalog,
                        enabled = !actionBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Publish 3 Starter PG Listings")
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminStatCard(label: String, value: String, modifier: Modifier = Modifier) {
    PgCard(modifier = modifier) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun AdminApprovalsTab(
    owners: List<OwnerProfile>,
    properties: List<Property>,
    actionBusy: Boolean,
    onVerifyOwner: (String, OwnerVerificationStatus, String?) -> Unit,
    onUpdatePropertyApproval: (Property, ApprovalStatus, String?) -> Unit,
    onDeleteProperty: (Property) -> Unit
) {
    var rejectOwnerTarget by remember { mutableStateOf<OwnerProfile?>(null) }
    var suspendPropTarget by remember { mutableStateOf<Property?>(null) }
    var deletePropTarget by remember { mutableStateOf<Property?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Owner KYC Verification (${owners.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(owners, key = { it.id }) { owner ->
            PgCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(owner.businessName, style = MaterialTheme.typography.titleSmall)
                        OwnerVerificationPill(owner.statusEnum)
                    }
                    Text("${owner.city} • ${owner.contactPhone} • UPI: ${owner.upiId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { rejectOwnerTarget = owner },
                            enabled = !actionBusy,
                            modifier = Modifier.weight(1f)
                        ) { Text("Reject") }
                        Button(
                            onClick = { onVerifyOwner(owner.ownerId, OwnerVerificationStatus.VERIFIED, null) },
                            enabled = !actionBusy,
                            modifier = Modifier.weight(1f)
                        ) { Text("Verify Owner") }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Property Listings (${properties.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(properties, key = { it.id }) { prop ->
            PgCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(prop.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        ApprovalStatusPill(prop.approvalEnum)
                        IconButton(
                            onClick = { deletePropTarget = prop },
                            enabled = !actionBusy,
                            modifier = Modifier.size(40.dp).testTag("admin_delete_prop_${prop.id}")
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete ${prop.name}", tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text("${prop.propertyTypeEnum.label} • ${prop.locality}, ${prop.city} • Owner: ${prop.ownerName} • ${prop.totalBeds} beds", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { suspendPropTarget = prop },
                            enabled = !actionBusy,
                            modifier = Modifier.weight(1f)
                        ) { Text("Suspend") }
                        Button(
                            onClick = { onUpdatePropertyApproval(prop, ApprovalStatus.APPROVED, null) },
                            enabled = !actionBusy,
                            modifier = Modifier.weight(1f)
                        ) { Text("Approve") }
                    }
                }
            }
        }
    }

    rejectOwnerTarget?.let { target ->
        var reason by remember(target.ownerId) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { rejectOwnerTarget = null },
            title = { Text("Reject ${target.businessName}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Optionally explain what needs correction; the owner will be notified.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(180) },
                        label = { Text("Rejection reason (optional)") },
                        placeholder = { Text("e.g. Invalid UPI ID or phone number") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVerifyOwner(target.ownerId, OwnerVerificationStatus.REJECTED, reason.trim().ifBlank { null })
                        rejectOwnerTarget = null
                    },
                    enabled = !actionBusy
                ) { Text("Reject & Notify") }
            },
            dismissButton = {
                TextButton(onClick = { rejectOwnerTarget = null }) { Text("Cancel") }
            }
        )
    }

    suspendPropTarget?.let { target ->
        var reason by remember(target.id) { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { suspendPropTarget = null },
            title = { Text("Suspend ${target.name}?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Suspended listings are hidden from tenant search until re-approved.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = reason,
                        onValueChange = { reason = it.take(180) },
                        label = { Text("Suspension note (optional)") },
                        placeholder = { Text("e.g. Photos or address need verification") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdatePropertyApproval(target, ApprovalStatus.SUSPENDED, reason.trim().ifBlank { null })
                        suspendPropTarget = null
                    },
                    enabled = !actionBusy
                ) { Text("Suspend & Notify") }
            },
            dismissButton = {
                TextButton(onClick = { suspendPropTarget = null }) { Text("Cancel") }
            }
        )
    }

    deletePropTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deletePropTarget = null },
            title = { Text("Delete ${target.name}?") },
            text = { Text("Permanently remove this listing, its rooms, beds, and reviews. Properties with active bookings cannot be deleted.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteProperty(target)
                        deletePropTarget = null
                    },
                    enabled = !actionBusy
                ) { Text("Delete Listing") }
            },
            dismissButton = {
                TextButton(onClick = { deletePropTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminPayoutsAndMonitorTab(
    payouts: List<PayoutRecord>,
    bookings: List<Booking>,
    payments: List<Payment>,
    actionBusy: Boolean,
    onSettlePayout: (PayoutRecord, String) -> Unit,
    onProcessRefund: (Booking) -> Unit
) {
    val refundRequests = bookings.filter { it.statusEnum == BookingStatus.REFUND_REQUESTED }
    var settlingPayout by remember { mutableStateOf<PayoutRecord?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Refund Requests Queue (${refundRequests.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (refundRequests.isEmpty()) {
            item {
                PgCard {
                    Text(
                        text = "No pending tenant refund requests.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(refundRequests, key = { "refund_${it.id}" }) { req ->
                PgCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text("${req.propertyName} • Bed ${req.bedCode}", style = MaterialTheme.typography.titleSmall)
                            BookingStatusPill(req.statusEnum)
                        }
                        Text(
                            text = "Tenant: ${req.tenantName} • Refund ${PgFormatters.formatInr(req.totalAmount)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        req.refundReason?.let { reason ->
                            Text("Reason: $reason", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(
                            onClick = { onProcessRefund(req) },
                            enabled = !actionBusy,
                            modifier = Modifier.fillMaxWidth().testTag("admin_refund_${req.id}")
                        ) {
                            Text("Approve Refund & Release Bed")
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Owner Payout Requests (${payouts.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(payouts, key = { it.id }) { payout ->
            PgCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("${payout.ownerName} • ${PgFormatters.formatInr(payout.amount)}", style = MaterialTheme.typography.titleSmall)
                        PayoutStatusPill(payout.statusEnum)
                    }
                    Text("UPI: ${payout.upiId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    payout.referenceNote?.let { ref ->
                        Text("Ref: $ref", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                    if (payout.statusEnum == PayoutStatus.REQUESTED || payout.statusEnum == PayoutStatus.PROCESSING) {
                        Button(
                            onClick = { settlingPayout = payout },
                            enabled = !actionBusy,
                            modifier = Modifier.fillMaxWidth().testTag("settle_payout_${payout.id}")
                        ) {
                            Text("Enter UTR & Mark Settled")
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Payment Ledger (${payments.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(payments.take(20), key = { "pay_${it.id}" }) { pay ->
            PgCard {
                Row(
                    modifier = Modifier.padding(14.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${PgFormatters.formatInr(pay.amount)} • ${pay.method}", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = pay.razorpayPaymentId,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    val refunded = pay.verificationStatus == "REFUNDED"
                    StatusPill(
                        text = pay.verificationStatus,
                        containerColor = if (refunded) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.primaryContainer,
                        contentColor = if (refunded) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("All Marketplace Bookings (${bookings.size})", style = MaterialTheme.typography.titleMedium)
        }
        items(bookings.take(30), key = { it.id }) { b ->
            PgCard {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${b.propertyName} (${b.bedCode})", style = MaterialTheme.typography.titleSmall)
                        BookingStatusPill(b.statusEnum)
                    }
                    Text("Tenant: ${b.tenantName} • ${PgFormatters.formatInr(b.totalAmount)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    settlingPayout?.let { target ->
        var utrInput by remember(target.id) { mutableStateOf("UTR-${target.id.take(6).uppercase()}") }
        AlertDialog(
            onDismissRequest = { settlingPayout = null },
            title = { Text("Settle Owner Payout") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Pay ${PgFormatters.formatInr(target.amount)} to ${target.ownerName} (${target.upiId}) and record the transfer reference.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedTextField(
                        value = utrInput,
                        onValueChange = { utrInput = it.take(120) },
                        label = { Text("UTR / Bank Reference") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("payout_utr_input")
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSettlePayout(target, utrInput.trim())
                        settlingPayout = null
                    },
                    enabled = !actionBusy && utrInput.trim().length >= 3,
                    modifier = Modifier.testTag("confirm_settle_payout_button")
                ) { Text("Mark Settled") }
            },
            dismissButton = {
                TextButton(onClick = { settlingPayout = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun AdminActivityTab(
    visits: List<VisitRequest>,
    properties: List<Property>,
    selectedPropertyId: String?,
    reviews: List<Review>,
    actionBusy: Boolean,
    onSelectProperty: (String?) -> Unit,
    onUpdateVisitStatus: (VisitRequest, VisitStatus) -> Unit,
    onDeleteReview: (String, String) -> Unit
) {
    var deleteReviewTarget by remember { mutableStateOf<Review?>(null) }

    LazyColumn(
        contentPadding = PaddingValues(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Scheduled Visits (${visits.size})", style = MaterialTheme.typography.titleMedium)
        }
        if (visits.isEmpty()) {
            item {
                PgCard {
                    Text(
                        text = "No visit requests yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(visits.take(25), key = { "visit_${it.id}" }) { visit ->
                PgCard {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(visit.propertyName, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            VisitStatusPill(visit.statusEnum)
                        }
                        Text(
                            text = "Tenant: ${visit.tenantName} • ${visit.visitDate} (${visit.timeSlot})",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        visit.note?.let { n ->
                            Text("Note: $n", style = MaterialTheme.typography.bodySmall)
                        }
                        if (visit.statusEnum == VisitStatus.REQUESTED) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onUpdateVisitStatus(visit, VisitStatus.DECLINED) },
                                    enabled = !actionBusy,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Decline") }
                                Button(
                                    onClick = { onUpdateVisitStatus(visit, VisitStatus.CONFIRMED) },
                                    enabled = !actionBusy,
                                    modifier = Modifier.weight(1f)
                                ) { Text("Confirm") }
                            }
                        } else if (visit.statusEnum == VisitStatus.CONFIRMED) {
                            OutlinedButton(
                                onClick = { onUpdateVisitStatus(visit, VisitStatus.CANCELLED) },
                                enabled = !actionBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) { Text("Cancel Visit") }
                        }
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Text("Review Moderation", style = MaterialTheme.typography.titleMedium)
            if (properties.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(properties, key = { "rev_sel_${it.id}" }) { prop ->
                        FilterChip(
                            selected = selectedPropertyId == prop.id,
                            onClick = { onSelectProperty(prop.id) },
                            label = { Text("${prop.name} (${prop.reviewCount})") }
                        )
                    }
                }
            }
        }

        if (selectedPropertyId == null || reviews.isEmpty()) {
            item {
                PgCard {
                    Text(
                        text = if (properties.isEmpty()) "No properties available." else "No reviews posted for this property yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        } else {
            items(reviews, key = { "admin_rev_${it.id}" }) { rev ->
                PgCard {
                    Row(
                        modifier = Modifier.padding(14.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(rev.userName, style = MaterialTheme.typography.titleSmall)
                                Icon(Icons.Filled.Star, contentDescription = null, tint = MutedGold, modifier = Modifier.size(14.dp))
                                Text("${rev.rating}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                            }
                            Text(rev.comment, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(
                            onClick = { deleteReviewTarget = rev },
                            enabled = !actionBusy,
                            modifier = Modifier.size(48.dp).testTag("admin_delete_review_${rev.id}")
                        ) {
                            Icon(Icons.Filled.DeleteOutline, contentDescription = "Remove review", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }

    deleteReviewTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteReviewTarget = null },
            title = { Text("Remove Review?") },
            text = { Text("Delete this review by ${target.userName} and recalculate the property's average rating?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteReview(target.propertyId, target.id)
                        deleteReviewTarget = null
                    },
                    enabled = !actionBusy
                ) { Text("Remove Review") }
            },
            dismissButton = {
                TextButton(onClick = { deleteReviewTarget = null }) { Text("Cancel") }
            }
        )
    }
}
