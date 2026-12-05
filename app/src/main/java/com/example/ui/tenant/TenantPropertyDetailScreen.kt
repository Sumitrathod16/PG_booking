package com.example.ui.tenant

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Bed
import com.example.data.model.BedStatus
import com.example.data.model.PgFormatters
import com.example.data.model.Property
import com.example.data.model.Review
import com.example.data.model.Room
import com.example.ui.shared.AmenityTag
import com.example.ui.shared.PgCard
import com.example.ui.shared.PgEmptyState
import com.example.ui.shared.PgErrorBanner
import com.example.ui.shared.PropertyCoverImage
import com.example.ui.shared.StatusPill
import com.example.ui.theme.AmberContainer
import com.example.ui.theme.AmberGold
import com.example.ui.theme.RoseAlert
import com.example.ui.theme.RoseContainer
import com.example.ui.theme.SageGreen
import com.example.ui.theme.SageGreenContainer
import com.example.ui.viewmodel.UiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TenantPropertyDetailScreen(
    propertyState: UiState<Property?>,
    roomsState: UiState<List<Room>>,
    bedsState: UiState<List<Bed>>,
    reviewsState: UiState<List<Review>>,
    isSaved: Boolean,
    actionBusy: Boolean,
    tenantName: String,
    onBack: () -> Unit,
    onToggleFavorite: (Property, Boolean) -> Unit,
    onSubmitBooking: (Property, Bed, String, Boolean) -> Unit,
    onSubmitReview: (Property, Int, String) -> Unit
) {
    BackHandler(onBack = onBack)

    var selectedBed by remember { mutableStateOf<Bed?>(null) }
    val moveInOptions = remember { listOf("Immediate", "In 7 Days", "Next Month 1st") }
    var moveInDate by remember { mutableStateOf(moveInOptions.first()) }
    var showReviewDialog by remember { mutableStateOf(false) }

    val property = (propertyState as? UiState.Success)?.data
    val rooms = (roomsState as? UiState.Success)?.data.orEmpty()
    val beds = (bedsState as? UiState.Success)?.data.orEmpty()
    val reviews = (reviewsState as? UiState.Success)?.data.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            if (property != null) {
                Surface(
                    tonalElevation = 4.dp,
                    shadowElevation = 12.dp,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 16.dp)
                    ) {
                        val bed = selectedBed
                        if (bed == null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Select a bed to book",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Room ${bed.roomNumber} • Bed ${bed.bedCode}",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Total due: ${PgFormatters.formatInr(bed.monthlyRent + bed.securityDeposit)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                StatusPill(
                                    text = bed.sharingEnum.label,
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (property.instantBookingEnabled) {
                                    OutlinedButton(
                                        onClick = { onSubmitBooking(property, bed, moveInDate, false) },
                                        enabled = !actionBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text("Request Approval")
                                    }
                                    Button(
                                        onClick = { onSubmitBooking(property, bed, moveInDate, true) },
                                        enabled = !actionBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Icon(Icons.Filled.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Instant Book")
                                    }
                                } else {
                                    Button(
                                        onClick = { onSubmitBooking(property, bed, moveInDate, false) },
                                        enabled = !actionBusy,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text("Request Owner Approval")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        when (propertyState) {
            is UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            is UiState.Error -> {
                Column(modifier = Modifier.fillMaxSize().padding(innerPadding).statusBarsPadding()) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    PgErrorBanner(message = propertyState.message)
                }
            }
            is UiState.Success -> {
                if (property == null) {
                    Column(modifier = Modifier.fillMaxSize().padding(innerPadding).statusBarsPadding()) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        PgErrorBanner(message = "Property not found.")
                    }
                } else {
                    val gallery = property.imageKeys.ifEmpty { listOf("img_room_single") }
                    val pagerState = rememberPagerState(pageCount = { gallery.size })

                    LazyColumn(
                        contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 20.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Gallery Header
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(320.dp)
                            ) {
                                HorizontalPager(
                                    state = pagerState,
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    PropertyCoverImage(
                                        imageKey = gallery[page],
                                        contentDescription = "${property.name} photo ${page + 1}",
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }

                                // Gradient overlay for readability
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                                listOf(Color.Black.copy(alpha = 0.4f), Color.Transparent, Color.Transparent)
                                            )
                                        )
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 16.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Surface(
                                        onClick = onBack,
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.9f),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.Black)
                                        }
                                    }

                                    Surface(
                                        onClick = { onToggleFavorite(property, isSaved) },
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.9f),
                                        shadowElevation = 2.dp,
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                                contentDescription = "Save",
                                                tint = if (isSaved) MaterialTheme.colorScheme.primary else Color.Black
                                            )
                                        }
                                    }
                                }

                                if (gallery.size > 1) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(16.dp),
                                        color = Color.Black.copy(alpha = 0.6f),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = "${pagerState.currentPage + 1} / ${gallery.size}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Basic Info Section
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.Top
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = property.name,
                                            style = MaterialTheme.typography.headlineMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Filled.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = "${property.locality}, ${property.city}",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        color = AmberContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Star, contentDescription = null, tint = AmberGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (property.reviewCount > 0) "${property.rating}" else "New",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = AmberGold
                                            )
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    StatusPill(property.genderEnum.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                    if (property.instantBookingEnabled) {
                                        StatusPill("Instant Confirmation", SageGreenContainer, SageGreen)
                                    }
                                }

                                Text(
                                    text = property.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 20.sp
                                )

                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

                                // Highlights Row
                                if (property.nearbyHighlights.isNotEmpty()) {
                                    Text("Nearby Highlights", style = MaterialTheme.typography.titleMedium)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        property.nearbyHighlights.forEach { (place, dist) ->
                                            Column {
                                                Text(place, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(dist, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                }

                                Button(
                                    onClick = { /* Open map */ },
                                    modifier = Modifier.fillMaxWidth(),
                                    variant = ButtonVariant.Tonal,
                                    shape = MaterialTheme.shapes.medium
                                ) {
                                    Icon(Icons.Default.Map, contentDescription = null)
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("View on Map")
                                }
                            }
                        }

                        // Amenities Grid
                        item {
                            Column(
                                modifier = Modifier.padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Amenities", style = MaterialTheme.typography.titleMedium)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    property.amenities.forEach { AmenityTag(it) }
                                }
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                        }

                        // Availability & Matrix
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text("Check Availability", style = MaterialTheme.typography.titleMedium)
                                
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Text("Target Move-in Date", style = MaterialTheme.typography.labelMedium)
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        moveInOptions.forEach { opt ->
                                            FilterChip(
                                                selected = moveInDate == opt,
                                                onClick = { moveInDate = opt },
                                                label = { Text(opt) }
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))
                                Text("Live Bed Inventory", style = MaterialTheme.typography.titleSmall)
                            }
                        }

                        if (rooms.isEmpty()) {
                            item {
                                PgEmptyState(
                                    title = "No rooms listed",
                                    subtitle = "Check back later or contact owner."
                                )
                            }
                        } else {
                            items(rooms, key = { it.id }) { room ->
                                val roomBeds = beds.filter { it.roomId == room.id }
                                PgCard(
                                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = "Room ${room.roomNumber} (${room.sharingEnum.label})",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${room.floor} • Dep. ${PgFormatters.formatInr(room.securityDeposit)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Text(
                                                text = "${PgFormatters.formatInr(room.monthlyRent)}/mo",
                                                style = MaterialTheme.typography.titleMedium,
                                                color = MaterialTheme.colorScheme.primary,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                        Spacer(modifier = Modifier.height(16.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            roomBeds.forEach { bed ->
                                                val isAvail = bed.isEffectivelyAvailable()
                                                val isSelected = selectedBed?.id == bed.id
                                                
                                                val color = when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isAvail -> SageGreen
                                                    bed.statusEnum == BedStatus.RESERVED -> AmberGold
                                                    else -> RoseAlert
                                                }

                                                Surface(
                                                    onClick = { if (isAvail) selectedBed = bed },
                                                    enabled = isAvail,
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                                                    border = BorderStroke(1.5.dp, if (isSelected) MaterialTheme.colorScheme.primary else color.copy(alpha = 0.4f)),
                                                    modifier = Modifier.widthIn(min = 80.dp)
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        Icon(
                                                            Icons.Default.Bed,
                                                            contentDescription = null,
                                                            tint = color,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = bed.bedCode,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontWeight = FontWeight.Bold,
                                                            color = color
                                                        )
                                                        Text(
                                                            text = if (isAvail) "Free" else bed.statusEnum.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            fontSize = 9.sp,
                                                            color = color.copy(alpha = 0.8f)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Rules & Policies
                        item {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                HorizontalDivider()
                                Text("House Rules", style = MaterialTheme.typography.titleMedium)
                                property.houseRules.forEach { rule ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SageGreen, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(rule, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text("Notice Period", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                                            Text("${property.noticePeriodDays} days notice required before move-out.", style = MaterialTheme.typography.bodySmall)
                                        }
                                    }
                                }

                                HorizontalDivider()

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Reviews (${reviews.size})", style = MaterialTheme.typography.titleMedium)
                                    TextButton(onClick = { showReviewDialog = true }) {
                                        Text("Rate Property")
                                    }
                                }

                                if (reviews.isEmpty()) {
                                    Text("No reviews yet. Be the first to rate!", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        items(reviews) { rev ->
                            PgCard(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(rev.userName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Row {
                                            repeat(5) { i ->
                                                Icon(
                                                    Icons.Filled.Star,
                                                    contentDescription = null,
                                                    tint = if (i < rev.rating) AmberGold else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(rev.comment, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(PgFormatters.formatShortDate(rev.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                        
                        item { Spacer(modifier = Modifier.height(20.dp)) }
                    }
                }
            }
        }
    }

    if (showReviewDialog && property != null) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate your stay") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) AmberGold else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        placeholder = { Text("How was the food, hygiene and staff?") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReview(property, rating, comment)
                        showReviewDialog = false
                    },
                    enabled = comment.isNotBlank()
                ) {
                    Text("Post Review")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }
}

// Helper to keep code clean if Material3 doesn't have ButtonVariant or similar (using standard M3 buttons)
private enum class ButtonVariant { Tonal }

@Composable
private fun Button(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variant: ButtonVariant,
    shape: androidx.compose.ui.graphics.Shape,
    content: @Composable RowScope.() -> Unit
) {
    androidx.compose.material3.FilledTonalButton(onClick = onClick, modifier = modifier, shape = shape, content = content)
}
