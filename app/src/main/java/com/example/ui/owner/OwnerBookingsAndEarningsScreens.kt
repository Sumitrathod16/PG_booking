package com.example.ui.owner

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CommissionRecord
import com.example.data.model.OwnerProfile
import com.example.data.model.PayoutRecord
import com.example.data.model.PgFormatters
import com.example.data.model.SettlementStatus
import com.example.data.model.VisitRequest
import com.example.data.model.VisitStatus
import com.example.ui.shared.BookingStatusPill
import com.example.ui.shared.PayoutStatusPill
import com.example.ui.shared.PgCard
import com.example.ui.shared.PgEmptyState
import com.example.ui.shared.PgErrorBanner
import com.example.ui.shared.StatusPill
import com.example.ui.shared.VisitStatusPill
import com.example.ui.theme.MutedGoldContainer
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.viewmodel.UiState

@Composable
fun OwnerBookingsScreen(
    bookingsState: UiState<List<Booking>>,
    visitsState: UiState<List<VisitRequest>>,
    actionBusy: Boolean,
    onProcessBooking: (Booking, Boolean) -> Unit,
    onProcessVisit: (VisitRequest, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf("Pending") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
        ) {
            Text(
                text = "Tenants & Bookings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(listOf("Pending", "Visits", "Confirmed", "Cancelled", "All")) { tab ->
                    val isSelected = selectedTab == tab
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedTab = tab },
                        label = { Text(tab) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.primary
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.7f),
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("owner_bookings_tab_$tab")
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            if (selectedTab == "Visits") {
                when (visitsState) {
                    is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    is UiState.Error -> PgErrorBanner(visitsState.message)
                    is UiState.Success -> {
                        val visits = visitsState.data
                        if (visits.isEmpty()) {
                            PgEmptyState(
                                icon = Icons.Filled.CalendarMonth,
                                title = "No tour requests yet",
                                subtitle = "Prospective tenants scheduling guided visits to your PGs will appear here."
                            )
                        } else {
                            LazyColumn(
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                items(visits, key = { it.id }) { visit ->
                                    PgCard {
                                        Column(
                                            modifier = Modifier.padding(16.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                VisitStatusPill(visit.statusEnum)
                                                Text(
                                                    text = "${visit.visitDate} • ${visit.timeSlot}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(visit.tenantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                            Text(
                                                text = "${visit.propertyName} • ${visit.locality}, ${visit.city}",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            visit.note?.let { note ->
                                                Text(
                                                    text = "Note: $note",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                            if (visit.statusEnum == VisitStatus.REQUESTED) {
                                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                    OutlinedButton(
                                                        onClick = { onProcessVisit(visit, false) },
                                                        enabled = !actionBusy,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("decline_visit_${visit.id}"),
                                                        shape = MaterialTheme.shapes.medium
                                                    ) {
                                                        Text("Decline")
                                                    }
                                                    Button(
                                                        onClick = { onProcessVisit(visit, true) },
                                                        enabled = !actionBusy,
                                                        modifier = Modifier
                                                            .weight(1f)
                                                            .testTag("confirm_visit_${visit.id}"),
                                                        shape = MaterialTheme.shapes.medium
                                                    ) {
                                                        Text("Confirm Visit")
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
            } else when (bookingsState) {
                is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
                is UiState.Error -> PgErrorBanner(bookingsState.message)
                is UiState.Success -> {
                    val bookings = bookingsState.data
                    val filtered = bookings.filter { booking ->
                        when (selectedTab) {
                            "Pending" -> booking.statusEnum in listOf(
                                BookingStatus.PENDING_APPROVAL,
                                BookingStatus.APPROVED_AWAITING_PAYMENT,
                                BookingStatus.AWAITING_PAYMENT,
                                BookingStatus.REFUND_REQUESTED
                            )
                            "Confirmed" -> booking.statusEnum == BookingStatus.CONFIRMED
                            "Cancelled" -> booking.statusEnum in listOf(
                                BookingStatus.CANCELLED,
                                BookingStatus.REJECTED,
                                BookingStatus.EXPIRED,
                                BookingStatus.REFUNDED
                            )
                            else -> true
                        }
                    }
                    if (filtered.isEmpty()) {
                        PgEmptyState(
                            icon = Icons.AutoMirrored.Filled.ReceiptLong,
                            title = "No $selectedTab bookings",
                            subtitle = "Tenant booking requests and confirmed stays will appear here."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            items(filtered, key = { it.id }) { booking ->
                                PgCard {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BookingStatusPill(booking.statusEnum)
                                            Text(
                                                text = PgFormatters.formatShortDate(booking.createdAt),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                modifier = Modifier.size(44.dp),
                                                color = MaterialTheme.colorScheme.secondaryContainer,
                                                shape = CircleShape
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Text(booking.tenantName.take(1).uppercase(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column {
                                                Text(booking.tenantName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(booking.propertyName, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }

                                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                            Column {
                                                Text("Accommodation", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text("Room ${booking.roomNumber} • Bed ${booking.bedCode}", style = MaterialTheme.typography.bodyMedium)
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("Booking Total", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    text = PgFormatters.formatInr(booking.totalAmount),
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        if (booking.statusEnum == BookingStatus.PENDING_APPROVAL) {
                                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                OutlinedButton(
                                                    onClick = { onProcessBooking(booking, false) },
                                                    enabled = !actionBusy,
                                                    modifier = Modifier.weight(1f),
                                                    shape = MaterialTheme.shapes.medium
                                                ) {
                                                    Text("Decline")
                                                }
                                                Button(
                                                    onClick = { onProcessBooking(booking, true) },
                                                    enabled = !actionBusy,
                                                    modifier = Modifier.weight(1f),
                                                    shape = MaterialTheme.shapes.medium
                                                ) {
                                                    Text("Approve")
                                                }
                                            }
                                        } else if (booking.statusEnum == BookingStatus.AWAITING_PAYMENT || booking.statusEnum == BookingStatus.APPROVED_AWAITING_PAYMENT) {
                                            Surface(
                                                color = MaterialTheme.colorScheme.tertiaryContainer,
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Warning, contentDescription = null, tint = MaterialTheme.colorScheme.onTertiaryContainer, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("Awaiting payment from tenant to confirm bed.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                                }
                                            }
                                        } else if (booking.statusEnum == BookingStatus.REFUND_REQUESTED || booking.statusEnum == BookingStatus.REFUNDED) {
                                            booking.refundReason?.let { reason ->
                                                Surface(
                                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                                    shape = RoundedCornerShape(8.dp),
                                                    modifier = Modifier.fillMaxWidth()
                                                ) {
                                                    Text(
                                                        text = "Refund note: $reason",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        modifier = Modifier.padding(10.dp)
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
    }
}

@Composable
fun OwnerEarningsScreen(
    ownerProfileState: UiState<OwnerProfile?>,
    commissionsState: UiState<List<CommissionRecord>>,
    payoutsState: UiState<List<PayoutRecord>>,
    actionBusy: Boolean,
    onRequestPayout: (OwnerProfile?, List<CommissionRecord>) -> Unit,
    modifier: Modifier = Modifier
) {
    val ownerProfile = (ownerProfileState as? UiState.Success)?.data
    val commissions = (commissionsState as? UiState.Success)?.data.orEmpty()
    val payouts = (payoutsState as? UiState.Success)?.data.orEmpty()

    val gross = commissions.sumOf { it.grossAmount }
    val totalFee = commissions.sumOf { it.commissionAmount }
    val unsettledNet = commissions.filter { it.statusEnum == SettlementStatus.UNSETTLED }.sumOf { it.ownerNetAmount }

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
            item {
                Text(
                    text = "Wallet & Payouts",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp)
                )
            }

            // Financial Summary Card
            item {
                Box(Modifier.padding(horizontal = 20.dp)) {
                    PgCard {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("Balance Available", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = PgFormatters.formatInr(unsettledNet),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )

                            Spacer(Modifier.height(18.dp))

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Gross Revenue", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(PgFormatters.formatInr(gross), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Platform Fees", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("- ${PgFormatters.formatInr(totalFee)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                                }
                            }

                            Spacer(Modifier.height(20.dp))

                            Button(
                                onClick = { onRequestPayout(ownerProfile, commissions) },
                                enabled = !actionBusy && unsettledNet > 0L && ownerProfile != null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("request_payout_button"),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    if (ownerProfile == null) "Complete KYC to Withdraw"
                                    else if (unsettledNet > 0L) "Withdraw to UPI"
                                    else "No Unsettled Balance"
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Settlement History",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp)
                )
            }

            if (payouts.isEmpty()) {
                item {
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        PgEmptyState(
                            title = "No payouts yet",
                            subtitle = "Your withdrawal requests and their status will appear here."
                        )
                    }
                }
            } else {
                items(payouts, key = { it.id }) { payout ->
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        PgCard {
                            Row(
                                modifier = Modifier
                                    .padding(16.dp)
                                    .fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(PgFormatters.formatInr(payout.amount), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                    Text("To ${payout.upiId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(
                                        text = PgFormatters.formatShortDate(payout.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                PayoutStatusPill(payout.statusEnum)
                            }
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Transaction Ledger",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 6.dp)
                )
            }

            if (commissions.isEmpty()) {
                item {
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        PgCard {
                            Text(
                                text = "No transactions found.",
                                modifier = Modifier
                                    .padding(20.dp)
                                    .fillMaxWidth(),
                                textAlign = TextAlign.Center,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                items(commissions, key = { it.id }) { rec ->
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        PgCard {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(rec.propertyName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    StatusPill(
                                        text = rec.statusEnum.label,
                                        containerColor = if (rec.statusEnum == SettlementStatus.SETTLED) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = if (rec.statusEnum == SettlementStatus.SETTLED) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onTertiaryContainer
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Owner Net", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(PgFormatters.formatInr(rec.ownerNetAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                                Text(
                                    text = "Gross: ${PgFormatters.formatInr(rec.grossAmount)} • Platform Fee: ${rec.commissionPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
