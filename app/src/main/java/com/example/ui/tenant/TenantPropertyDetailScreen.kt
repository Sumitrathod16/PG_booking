package com.example.ui.tenant

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.window.Dialog
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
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
import androidx.compose.material3.FilledTonalButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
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
import com.example.ui.theme.CharcoalNavy
import com.example.ui.theme.MutedGold
import com.example.ui.theme.MutedGoldContainer
import com.example.ui.theme.MutedGoldText
import com.example.ui.theme.RoseAlert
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
    onScheduleVisit: (Property, String, String, String?) -> Unit,
    onSubmitReview: (Property, Int, String) -> Unit
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    var selectedBed by remember { mutableStateOf<Bed?>(null) }
    val moveInOptions = remember { listOf("Immediate", "In 7 Days", "Next Month 1st") }
    var moveInDate by remember { mutableStateOf(moveInOptions.first()) }
    var showReviewDialog by remember { mutableStateOf(false) }
    var showVisitDialog by remember { mutableStateOf(false) }
    var previewImageKey by remember { mutableStateOf<String?>(null) }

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
                    shadowElevation = 10.dp,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                    ) {
                        val bed = selectedBed
                        if (bed == null) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Info,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Select an available bed below to reserve or book",
                                    style = MaterialTheme.typography.titleSmall,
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
                                            .height(48.dp)
                                            .testTag("request_approval_button"),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        Text("Request Approval")
                                    }
                                    Button(
                                        onClick = { onSubmitBooking(property, bed, moveInDate, true) },
                                        enabled = !actionBusy,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("instant_book_button"),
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
                                            .height(48.dp)
                                            .testTag("request_approval_button"),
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
                    IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                    PgErrorBanner(message = propertyState.message)
                }
            }
            is UiState.Success -> {
                if (property == null) {
                    Column(modifier = Modifier.fillMaxSize().padding(innerPadding).statusBarsPadding()) {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                        PgErrorBanner(message = "Property not found.")
                    }
                } else {
                    val gallery = property.imageKeys.ifEmpty { listOf("img_room_single") }
                    val pagerState = rememberPagerState(pageCount = { gallery.size })

                    LazyColumn(
                        contentPadding = PaddingValues(bottom = innerPadding.calculateBottomPadding() + 24.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Gallery Header
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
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

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(CharcoalNavy.copy(alpha = 0.42f), Color.Transparent, Color.Transparent)
                                            )
                                        )
                                )

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .statusBarsPadding()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    IconButton(
                                        onClick = onBack,
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("detail_back_button")
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.95f),
                                            shadowElevation = 2.dp,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CharcoalNavy)
                                            }
                                        }
                                    }

                                    IconButton(
                                        onClick = { onToggleFavorite(property, isSaved) },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("detail_favorite_button")
                                    ) {
                                        Surface(
                                            shape = CircleShape,
                                            color = Color.White.copy(alpha = 0.95f),
                                            shadowElevation = 2.dp,
                                            modifier = Modifier.size(40.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = if (isSaved) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                                    contentDescription = if (isSaved) "Remove from saved" else "Save property",
                                                    tint = if (isSaved) MaterialTheme.colorScheme.primary else CharcoalNavy
                                                )
                                            }
                                        }
                                    }
                                }

                                if (gallery.size > 1) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(16.dp),
                                        color = CharcoalNavy.copy(alpha = 0.78f),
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

                        // Basic Info & Tour / Map Actions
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
                                            Icon(
                                                imageVector = Icons.Filled.LocationOn,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = property.address.ifBlank { "${property.locality}, ${property.city}" },
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Surface(
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, MutedGold.copy(alpha = 0.5f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Filled.Star, contentDescription = null, tint = MutedGold, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = if (property.reviewCount > 0) "${property.rating}" else "New",
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onTertiaryContainer
                                            )
                                        }
                                    }
                                }

                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    if (property.rating >= 4.5 && property.reviewCount > 0) {
                                        StatusPill("Top Rated", MutedGold, CharcoalNavy)
                                    }
                                    StatusPill(property.propertyTypeEnum.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                    StatusPill(property.genderEnum.label, MaterialTheme.colorScheme.secondaryContainer, MaterialTheme.colorScheme.onSecondaryContainer)
                                    if (property.instantBookingEnabled) {
                                        StatusPill("Instant Confirmation", MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.onPrimaryContainer)
                                    }
                                    StatusPill(
                                        text = "Starting ${PgFormatters.formatInr(property.monthlyRentStart)}/mo",
                                        containerColor = MaterialTheme.colorScheme.primaryContainer,
                                        contentColor = MaterialTheme.colorScheme.primary
                                    )
                                }

                                Text(
                                    text = property.description,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    lineHeight = 22.sp
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedButton(
                                        onClick = { showVisitDialog = true },
                                        enabled = !actionBusy,
                                        shape = MaterialTheme.shapes.medium,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .testTag("schedule_visit_button")
                                    ) {
                                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Schedule Visit")
                                    }

                                    val mapIntent = remember(property.address, property.locality, property.city) {
                                        val query = listOf(property.name, property.address, property.locality, property.city)
                                            .filter { it.isNotBlank() }
                                            .joinToString(", ")
                                        Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(query)}"))
                                    }
                                    val canOpenMap = remember(mapIntent) {
                                        mapIntent.resolveActivity(context.packageManager) != null
                                    }
                                    if (canOpenMap) {
                                        FilledTonalButton(
                                            onClick = { runCatching { context.startActivity(mapIntent) } },
                                            shape = MaterialTheme.shapes.medium,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(48.dp)
                                                .testTag("open_map_button")
                                        ) {
                                            Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("View on Map")
                                        }
                                    }
                                }

                                if (property.nearbyHighlights.isNotEmpty()) {
                                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                                    Text("Nearby Highlights", style = MaterialTheme.typography.titleMedium)
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        property.nearbyHighlights.forEach { (place, dist) ->
                                            Column {
                                                Text(place, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(dist, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Amenities Grid
                        if (property.amenities.isNotEmpty()) {
                            item {
                                Column(
                                    modifier = Modifier.padding(horizontal = 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                        }

                        // Availability & Move-in
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(MaterialTheme.colorScheme.surfaceVariant)
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Check Availability", style = MaterialTheme.typography.titleMedium)
                                Text("Target Move-in Date", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    moveInOptions.forEach { opt ->
                                        FilterChip(
                                            selected = moveInDate == opt,
                                            onClick = { moveInDate = opt },
                                            label = { Text(opt) }
                                        )
                                    }
                                }
                                Text("Live Room & Bed Matrix", style = MaterialTheme.typography.titleSmall)
                            }
                        }

                        if (rooms.isEmpty()) {
                            item {
                                PgEmptyState(
                                    title = "No rooms listed yet",
                                    subtitle = "The owner has not published room units yet. Check back soon or schedule a visit."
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
                                                    text = "${room.floor} • Deposit ${PgFormatters.formatInr(room.securityDeposit)}",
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
                                        if (room.imageKeys.isNotEmpty()) {
                                            Spacer(modifier = Modifier.height(10.dp))
                                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                items(room.imageKeys) { imgKey ->
                                                    PropertyCoverImage(
                                                        imageKey = imgKey,
                                                        contentDescription = "Room ${room.roomNumber} photo",
                                                        modifier = Modifier
                                                            .size(width = 96.dp, height = 68.dp)
                                                            .clip(RoundedCornerShape(10.dp))
                                                            .clickable { previewImageKey = imgKey }
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(14.dp))
                                        FlowRow(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            roomBeds.forEach { bed ->
                                                val isAvail = bed.isEffectivelyAvailable()
                                                val isSelected = selectedBed?.id == bed.id

                                                val color = when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isAvail -> MaterialTheme.colorScheme.onPrimaryContainer
                                                    bed.statusEnum == BedStatus.RESERVED -> MaterialTheme.colorScheme.onTertiaryContainer
                                                    else -> MaterialTheme.colorScheme.onErrorContainer
                                                }

                                                Surface(
                                                    onClick = { if (isAvail) selectedBed = bed },
                                                    enabled = isAvail,
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = when {
                                                        isSelected -> MaterialTheme.colorScheme.primaryContainer
                                                        isAvail -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                        bed.statusEnum == BedStatus.RESERVED -> MaterialTheme.colorScheme.tertiaryContainer
                                                        else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.75f)
                                                    },
                                                    border = BorderStroke(
                                                        1.5.dp,
                                                        if (isSelected) MaterialTheme.colorScheme.primary else color.copy(alpha = 0.65f)
                                                    ),
                                                    modifier = Modifier
                                                        .widthIn(min = 84.dp)
                                                        .testTag("bed_chip_${bed.id}")
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                        horizontalAlignment = Alignment.CenterHorizontally
                                                    ) {
                                                        Icon(
                                                            imageVector = Icons.Default.Bed,
                                                            contentDescription = null,
                                                            tint = color,
                                                            modifier = Modifier.size(20.dp)
                                                        )
                                                        Spacer(modifier = Modifier.height(4.dp))
                                                        Text(
                                                            text = bed.bedCode,
                                                            style = MaterialTheme.typography.labelMedium,
                                                            fontWeight = FontWeight.Bold,
                                                            color = color
                                                        )
                                                        Text(
                                                            text = if (isAvail) "Free" else bed.statusEnum.label,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = color
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Rules & Reviews Header
                        item {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                HorizontalDivider()
                                Text("House Rules", style = MaterialTheme.typography.titleMedium)
                                property.houseRules.forEach { rule ->
                                    Row(verticalAlignment = Alignment.Top) {
                                        Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Text(rule, style = MaterialTheme.typography.bodyMedium)
                                    }
                                }

                                Surface(
                                    color = MaterialTheme.colorScheme.primaryContainer,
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
                                    TextButton(
                                        onClick = { showReviewDialog = true },
                                        modifier = Modifier.testTag("open_review_dialog_button")
                                    ) {
                                        Text("Rate Property")
                                    }
                                }

                                if (reviews.isEmpty()) {
                                    Text(
                                        text = "No reviews yet. Be the first to rate this PG!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        items(reviews, key = { it.id }) { rev ->
                            PgCard(modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(rev.userName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                        Row {
                                            repeat(5) { i ->
                                                Icon(
                                                    imageVector = Icons.Filled.Star,
                                                    contentDescription = null,
                                                    tint = if (i < rev.rating) MutedGold else MaterialTheme.colorScheme.outline,
                                                    modifier = Modifier.size(14.dp)
                                                )
                                            }
                                        }
                                    }
                                    Text(rev.comment, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                                    Text(
                                        text = PgFormatters.formatShortDate(rev.createdAt),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        item { Spacer(modifier = Modifier.height(16.dp)) }
                    }
                }
            }
        }
    }

    if (showVisitDialog && property != null) {
        val visitDates = remember { listOf("Tomorrow", "This Weekend", "Next Week") }
        val timeSlots = remember { listOf("10:00 AM - 12:00 PM", "2:00 PM - 4:00 PM", "5:00 PM - 7:00 PM") }
        var visitDate by remember { mutableStateOf(visitDates.first()) }
        var timeSlot by remember { mutableStateOf(timeSlots.first()) }
        var note by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showVisitDialog = false },
            title = { Text("Schedule a Guided Visit") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "Tour ${property.name} with the owner before reserving a bed.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text("Preferred Day", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        visitDates.forEach { d ->
                            FilterChip(
                                selected = visitDate == d,
                                onClick = { visitDate = d },
                                label = { Text(d) }
                            )
                        }
                    }
                    Text("Time Slot", style = MaterialTheme.typography.labelMedium)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        timeSlots.forEach { s ->
                            FilterChip(
                                selected = timeSlot == s,
                                onClick = { timeSlot = s },
                                label = { Text(s) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Note for owner (optional)") },
                        placeholder = { Text("e.g. Looking for twin sharing from next month") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onScheduleVisit(property, visitDate, timeSlot, note.trim().ifBlank { null })
                        showVisitDialog = false
                    },
                    enabled = !actionBusy,
                    modifier = Modifier.testTag("confirm_visit_button")
                ) {
                    Text("Request Visit")
                }
            },
            dismissButton = {
                TextButton(onClick = { showVisitDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showReviewDialog && property != null) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate your stay") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }, modifier = Modifier.size(48.dp)) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) MutedGold else MaterialTheme.colorScheme.outline,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        placeholder = { Text("How was the food, hygiene and staff?") },
                        supportingText = { Text("Minimum 2 characters") },
                        minLines = 3,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSubmitReview(property, rating, comment.trim())
                        showReviewDialog = false
                    },
                    enabled = !actionBusy && comment.trim().length >= 2,
                    modifier = Modifier.testTag("submit_review_button")
                ) {
                    Text("Post Review")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }

    previewImageKey?.let { imgKey ->
        Dialog(onDismissRequest = { previewImageKey = null }) {
            PgCard {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    PropertyCoverImage(
                        imageKey = imgKey,
                        contentDescription = "Room photo preview",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                    TextButton(onClick = { previewImageKey = null }) {
                        Text("Close")
                    }
                }
            }
        }
    }
}
