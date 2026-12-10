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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.CommissionRecord
import com.example.data.model.OwnerProfile
import com.example.data.model.PayoutRecord
import com.example.data.model.PgFormatters
import com.example.data.model.SettlementStatus
import com.example.ui.shared.BookingStatusPill
import com.example.ui.shared.PayoutStatusPill
import com.example.ui.shared.PgCard
import com.example.ui.shared.PgEmptyState
import com.example.ui.shared.PgErrorBanner
import com.example.ui.shared.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.viewmodel.UiState

@Composable
fun OwnerBookingsScreen(
    bookingsState: UiState<List<Booking>>,
    actionBusy: Boolean,
    onProcessBooking: (Booking, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableStateOf("Pending") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 840.dp).fillMaxSize()) {
            Text(
                text = "Tenants & Bookings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
            )
            Row(
                modifier = Modifier.padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf("Pending", "Confirmed", "Cancelled", "All").forEach { tab ->
                    FilterChip(
                        selected = selectedTab == tab,
                        onClick = { selectedTab = tab },
                        label = { Text(tab) },
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
            Spacer(Modifier.height(12.dp))

            when (bookingsState) {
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
                                BookingStatus.AWAITING_PAYMENT
                            )
                            "Confirmed" -> booking.statusEnum == BookingStatus.CONFIRMED
                            "Cancelled" -> booking.statusEnum in listOf(BookingStatus.CANCELLED, BookingStatus.REJECTED, BookingStatus.EXPIRED)
                            else -> true
                        }
                    }
                    if (filtered.isEmpty()) {
                        PgEmptyState(
                            icon = Icons.Filled.ReceiptLong,
                            title = "No $selectedTab bookings",
                            subtitle = "Tenant booking history and current active requests will appear here."
                        )
                    } else {
                        LazyColumn(
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            items(filtered, key = { it.id }) { booking ->
                                PgCard {
                                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BookingStatusPill(booking.statusEnum)
                                            Text(PgFormatters.formatShortDate(booking.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                                                Text("Rm ${booking.roomNumber} • Bed ${booking.bedCode}", style = MaterialTheme.typography.bodyMedium)
                                            }
                                            Column(horizontalAlignment = Alignment.End) {
                                                Text("Amount Paid", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(PgFormatters.formatInr(booking.totalAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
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
                                        } else if (booking.statusEnum == BookingStatus.AWAITING_PAYMENT) {
                                            Surface(
                                                color = AmberContainer.copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(8.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Warning, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text("Awaiting payment from tenant to confirm seat.", style = MaterialTheme.typography.bodySmall, color = AmberGold)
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
    val net = commissions.sumOf { it.ownerNetAmount }
    val unsettledNet = commissions.filter { it.statusEnum == SettlementStatus.UNSETTLED }.sumOf { it.ownerNetAmount }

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
            item {
                Text(
                    "Wallet & Payouts",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp)
                )
            }

            // Financial Summary Card
            item {
                Box(Modifier.padding(horizontal = 20.dp)) {
                    PgCard {
                        Column(modifier = Modifier.padding(20.dp)) {
                            Text("Balance Available", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(PgFormatters.formatInr(unsettledNet), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = MaterialTheme.colorScheme.primary)
                            
                            Spacer(Modifier.height(20.dp))
                            
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Column {
                                    Text("Gross Revenue", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(PgFormatters.formatInr(gross), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("Service Fees", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("- ${PgFormatters.formatInr(totalFee)}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Color(0xFFBA3B3B))
                                }
                            }
                            
                            Spacer(Modifier.height(24.dp))
                            
                            Button(
                                onClick = { onRequestPayout(ownerProfile, commissions) },
                                enabled = !actionBusy && unsettledNet > 0L && ownerProfile != null,
                                modifier = Modifier.fillMaxWidth().height(54.dp),
                                shape = MaterialTheme.shapes.medium
                            ) {
                                Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null)
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    if (ownerProfile == null) "Complete KYC to Withdraw"
                                    else if (unsettledNet > 0L) "Withdraw to UPI"
                                    else "No Balance"
                                )
                            }
                        }
                    }
                }
            }

            item {
                Text("Settlement History", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp))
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
                                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(PgFormatters.formatInr(payout.amount), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                                    Text("To ${payout.upiId}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(PgFormatters.formatShortDate(payout.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                }
                                PayoutStatusPill(payout.statusEnum)
                            }
                        }
                    }
                }
            }

            item {
                Text("Transaction Ledger", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 8.dp))
            }

            if (commissions.isEmpty()) {
                item {
                    Box(Modifier.padding(horizontal = 20.dp)) {
                        PgCard {
                            Text("No transactions found.", modifier = Modifier.padding(20.dp).fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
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
                                        containerColor = if (rec.statusEnum == SettlementStatus.SETTLED) SageGreenContainer else AmberContainer,
                                        contentColor = if (rec.statusEnum == SettlementStatus.SETTLED) SageGreen else AmberGold
                                    )
                                }
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Booking Payout", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(PgFormatters.formatInr(rec.ownerNetAmount), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = SageGreen)
                                }
                                Text(
                                    "Gross: ${PgFormatters.formatInr(rec.grossAmount)} | Fee: ${rec.commissionPercent}%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.outline
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
