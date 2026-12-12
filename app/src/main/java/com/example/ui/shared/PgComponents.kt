package com.example.ui.shared

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.FlashOn
import androidx.compose.material.icons.outlined.HomeWork
import androidx.compose.material.icons.outlined.Iron
import androidx.compose.material.icons.outlined.LocalDining
import androidx.compose.material.icons.outlined.LocalLaundryService
import androidx.compose.material.icons.outlined.NetworkWifi
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.ColorPainter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.ApprovalStatus
import com.example.data.model.Booking
import com.example.data.model.BookingStatus
import com.example.data.model.NotificationItem
import com.example.data.model.NotificationType
import com.example.data.model.OwnerVerificationStatus
import com.example.data.model.PayoutStatus
import com.example.data.model.PgCatalog
import com.example.data.model.PgFormatters
import com.example.data.model.VisitStatus
import com.example.data.repository.CloudMediaCache
import com.example.data.repository.MediaRepository
import com.example.ui.theme.MutedGoldContainer
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.google.firebase.firestore.FirebaseFirestore

@Composable
fun PropertyCoverImage(
    imageKey: String,
    contentDescription: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val resId = PgCatalog.drawableForKey(imageKey)
    val mediaId = remember(imageKey) { MediaRepository.extractMediaId(imageKey) }
    val mediaBytes by produceState<ByteArray?>(
        initialValue = mediaId?.let { CloudMediaCache.get(it) },
        key1 = mediaId
    ) {
        if (mediaId != null && value == null) {
            val db = runCatching {
                FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            }.getOrNull()
            if (db != null) {
                value = MediaRepository.loadMediaBytes(db, mediaId)
            }
        }
    }
    val placeholderPainter = ColorPainter(MaterialTheme.colorScheme.surfaceVariant)
    val model: Any? = when {
        resId != null -> resId
        mediaId != null -> mediaBytes
        imageKey.startsWith("content://") || imageKey.startsWith("http") -> imageKey
        else -> R.drawable.img_room_single
    }
    AsyncImage(
        model = model,
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Crop,
        placeholder = placeholderPainter,
        fallback = placeholderPainter,
        error = placeholderPainter
    )
}

@Composable
fun StatusPill(
    text: String,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = containerColor,
        contentColor = contentColor,
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun AmenityTag(amenity: String, modifier: Modifier = Modifier) {
    val icon = when {
        amenity.contains("Wi-Fi", true) -> Icons.Outlined.NetworkWifi
        amenity.contains("AC", true) || amenity.contains("Air Con", true) -> Icons.Outlined.AcUnit
        amenity.contains("Meal", true) || amenity.contains("Food", true) -> Icons.Outlined.LocalDining
        amenity.contains("Laundry", true) -> Icons.Outlined.LocalLaundryService
        amenity.contains("Power", true) -> Icons.Outlined.FlashOn
        amenity.contains("CCTV", true) || amenity.contains("Security", true) -> Icons.Outlined.Security
        amenity.contains("Iron", true) -> Icons.Outlined.Iron
        else -> null
    }

    Surface(
        color = MaterialTheme.colorScheme.secondaryContainer,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    modifier = Modifier.size(14.dp),
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = amenity,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSecondaryContainer
            )
        }
    }
}

@Composable
fun BookingStatusPill(status: BookingStatus) {
    val (bg, fg) = when (status) {
        BookingStatus.CONFIRMED,
        BookingStatus.REFUNDED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        BookingStatus.APPROVED_AWAITING_PAYMENT,
        BookingStatus.AWAITING_PAYMENT,
        BookingStatus.PENDING_APPROVAL,
        BookingStatus.REFUND_REQUESTED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        BookingStatus.REJECTED,
        BookingStatus.CANCELLED,
        BookingStatus.EXPIRED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg)
}

@Composable
fun VisitStatusPill(status: VisitStatus) {
    val (bg, fg) = when (status) {
        VisitStatus.CONFIRMED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        VisitStatus.REQUESTED -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        VisitStatus.DECLINED, VisitStatus.CANCELLED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg)
}

@Composable
fun ApprovalStatusPill(status: ApprovalStatus) {
    val (bg, fg) = when (status) {
        ApprovalStatus.APPROVED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        ApprovalStatus.PENDING_REVIEW -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        ApprovalStatus.REJECTED, ApprovalStatus.SUSPENDED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg)
}

@Composable
fun OwnerVerificationPill(status: OwnerVerificationStatus) {
    val (bg, fg) = when (status) {
        OwnerVerificationStatus.VERIFIED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        OwnerVerificationStatus.PENDING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        OwnerVerificationStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg)
}

@Composable
fun PayoutStatusPill(status: PayoutStatus) {
    val (bg, fg) = when (status) {
        PayoutStatus.SETTLED -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        PayoutStatus.REQUESTED, PayoutStatus.PROCESSING -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        PayoutStatus.REJECTED -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }
    StatusPill(text = status.label, containerColor = bg, contentColor = fg)
}

@Composable
fun PgCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val cardModifier = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Card(
        modifier = cardModifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f), MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = if (onClick != null) 2.dp else 1.dp),
        content = content
    )
}

@Composable
fun PgEmptyState(
    icon: ImageVector = Icons.Outlined.HomeWork,
    title: String,
    subtitle: String,
    primaryActionLabel: String? = null,
    onPrimaryAction: (() -> Unit)? = null,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 40.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(68.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp)
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (primaryActionLabel != null && onPrimaryAction != null) {
            Spacer(modifier = Modifier.height(20.dp))
            Button(
                onClick = onPrimaryAction,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.testTag("empty_primary_action")
            ) {
                Text(primaryActionLabel)
            }
        }
        if (secondaryActionLabel != null && onSecondaryAction != null) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(
                onClick = onSecondaryAction,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier.testTag("empty_secondary_action")
            ) {
                Text(secondaryActionLabel)
            }
        }
    }
}

@Composable
fun PgErrorBanner(message: String, modifier: Modifier = Modifier) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier
            .fillMaxWidth()
            .padding(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(Icons.Outlined.ErrorOutline, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(text = message, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun BookingReceiptDialog(
    booking: Booking,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Filled.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(36.dp)
            )
        },
        title = {
            Text(
                text = "Booking Receipt",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ReceiptLine("Property", booking.propertyName)
                ReceiptLine("Location", "${booking.locality}, ${booking.city}")
                ReceiptLine("Allocation", "Room ${booking.roomNumber} • Bed ${booking.bedCode}")
                ReceiptLine("Move-in Date", booking.moveInDate)
                ReceiptLine("Booking Mode", booking.typeEnum.label)
                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                ReceiptLine("Monthly Rent", PgFormatters.formatInr(booking.monthlyRent))
                ReceiptLine("Security Deposit", PgFormatters.formatInr(booking.securityDeposit))
                ReceiptLine("Total Paid", PgFormatters.formatInr(booking.totalAmount), bold = true)
                booking.paymentId?.let {
                    ReceiptLine("Payment Ref", it)
                }
                ReceiptLine("Issued", PgFormatters.formatTimestamp(booking.updatedAt ?: booking.createdAt))
            }
        },
        confirmButton = {
            Button(onClick = onDismiss, modifier = Modifier.testTag("receipt_close_button")) {
                Text("Done")
            }
        }
    )
}

@Composable
private fun ReceiptLine(label: String, value: String, bold: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium,
            textAlign = TextAlign.End
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NotificationsSheet(
    notifications: List<NotificationItem>,
    onMarkRead: (String) -> Unit,
    onDismiss: () -> Unit,
    onMarkAllRead: (() -> Unit)? = null,
    onClearRead: (() -> Unit)? = null
) {
    val hasUnread = notifications.any { !it.read }
    val hasRead = notifications.any { it.read }
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Notifications", style = MaterialTheme.typography.headlineSmall)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (hasUnread && onMarkAllRead != null) {
                        TextButton(
                            onClick = onMarkAllRead,
                            modifier = Modifier.testTag("mark_all_read_button")
                        ) { Text("Mark all read") }
                    } else if (hasRead && onClearRead != null) {
                        TextButton(
                            onClick = onClearRead,
                            modifier = Modifier.testTag("clear_read_notifications_button")
                        ) { Text("Clear read") }
                    }
                    TextButton(onClick = onDismiss) { Text("Close") }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (notifications.isEmpty()) {
                PgEmptyState(
                    icon = Icons.Filled.Notifications,
                    title = "No notifications yet",
                    subtitle = "Booking approvals, payment confirmations, and settlement alerts will appear here."
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.height(380.dp)
                ) {
                    items(notifications, key = { it.id }) { item ->
                        val notifIcon = when (item.typeEnum) {
                            NotificationType.BOOKING -> Icons.AutoMirrored.Filled.ReceiptLong
                            NotificationType.PAYMENT -> Icons.Filled.AccountBalanceWallet
                            NotificationType.APPROVAL -> Icons.Filled.VerifiedUser
                            NotificationType.SYSTEM -> Icons.Filled.Info
                        }
                        PgCard(
                            onClick = { if (!item.read) onMarkRead(item.id) }
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = notifIcon,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                if (!item.read) {
                                    Box(
                                        modifier = Modifier
                                            .padding(top = 6.dp, end = 10.dp)
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary)
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = item.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Text(
                                            text = PgFormatters.formatShortDate(item.createdAt),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = item.message,
                                        style = MaterialTheme.typography.bodySmall,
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
}

@Composable
fun PgShimmerCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .height(240.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f), MaterialTheme.shapes.large),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.Bottom
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.6f)
                    .height(20.dp)
                    .background(
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f),
                        RoundedCornerShape(4.dp)
                    )
            )
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.4f)
                    .height(14.dp)
                    .background(
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f),
                        RoundedCornerShape(4.dp)
                    )
            )
        }
    }
}

