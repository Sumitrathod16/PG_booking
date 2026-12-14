package com.example.ui.shared

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.model.AuthInputValidator
import com.example.data.model.UserProfile
import com.example.data.model.UserRole
import com.example.data.repository.PhoneEmailClient
import com.example.ui.auth.PhoneEmailVerificationDialog
import com.example.ui.theme.AppThemeMode
import com.example.ui.viewmodel.UiState

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    isAdmin: Boolean,
    unreadNotifications: Int,
    themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    isDarkActive: Boolean = false,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onSwitchRole: (UserRole) -> Unit,
    onUpdateProfile: (String, String?, String?) -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenAdminConsole: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val profile = (profileState as? UiState.Success)?.data
    val currentRole = profile?.roleEnum ?: UserRole.TENANT

    var showEditDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        LazyColumn(
            modifier = Modifier
                .widthIn(max = 700.dp)
                .fillMaxSize(),
            contentPadding = PaddingValues(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            // Header Section
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Surface(
                            modifier = Modifier.size(96.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Person,
                                    contentDescription = "Profile avatar",
                                    modifier = Modifier.size(48.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = { showEditDialog = true },
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("edit_profile_button")
                        ) {
                            Surface(
                                modifier = Modifier.size(34.dp),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                shadowElevation = 2.dp
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit profile",
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = profile?.displayName?.ifBlank { "PG Guest" } ?: "PG Guest",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = profile?.email.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val meta = listOfNotNull(
                        profile?.phone?.takeIf { it.isNotBlank() },
                        profile?.city?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    if (meta.isNotEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = meta,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Marketplace Role Toggle
            item {
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
                    Text(
                        text = "ACCOUNT MODE",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            UserRole.entries.forEach { role ->
                                val isSelected = currentRole == role
                                Surface(
                                    onClick = { onSwitchRole(role) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("role_toggle_${role.name}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    shadowElevation = if (isSelected) 2.dp else 0.dp
                                ) {
                                Row(
                                    modifier = Modifier.padding(vertical = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (role == UserRole.TENANT) Icons.Default.Person else Icons.Default.Apartment,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = role.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                        }
                    }
                }
            }

            // Appearance / Theme Mode Selector (Default by time, Normal, Dark)
            item {
                Column(modifier = Modifier.padding(horizontal = 24.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "APPEARANCE",
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StatusPill(
                            text = when (themeMode) {
                                AppThemeMode.DEFAULT -> if (isDarkActive) "Auto • Dark now" else "Auto • Normal now"
                                AppThemeMode.NORMAL -> "Normal"
                                AppThemeMode.DARK -> "Dark"
                            },
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val isSelected = themeMode == mode
                                val modeIcon = when (mode) {
                                    AppThemeMode.DEFAULT -> Icons.Default.Schedule
                                    AppThemeMode.NORMAL -> Icons.Default.LightMode
                                    AppThemeMode.DARK -> Icons.Default.DarkMode
                                }
                                Surface(
                                    onClick = { onSelectThemeMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("theme_mode_${mode.name}"),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                                    shadowElevation = if (isSelected) 2.dp else 0.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = modeIcon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Spacer(Modifier.width(5.dp))
                                        Text(
                                            text = mode.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = when (themeMode) {
                            AppThemeMode.DEFAULT -> "Automatically switches by time: Normal (6:00 AM – 7:00 PM) and Dark (7:00 PM – 6:00 AM)."
                            AppThemeMode.NORMAL -> "Always uses the Warm Off-White & Deep Teal day theme."
                            AppThemeMode.DARK -> "Always uses the Charcoal Navy & Deep Teal night theme."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            item { Spacer(Modifier.height(10.dp)) }

            // Settings List
            item {
                Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                    Text(
                        text = "SETTINGS & SUPPORT",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                }
            }

            item {
                ProfileOptionItem(
                    icon = Icons.Default.Notifications,
                    title = "Notifications",
                    subtitle = if (unreadNotifications > 0) "$unreadNotifications unread alerts" else "Alerts & updates",
                    onClick = onOpenNotifications,
                    badge = if (unreadNotifications > 0) unreadNotifications.toString() else null,
                    modifier = Modifier.testTag("profile_notifications_item")
                )
            }

            if (isAdmin) {
                item {
                    ProfileOptionItem(
                        icon = Icons.Default.AdminPanelSettings,
                        title = "Admin Console",
                        subtitle = "Approvals, refunds, payouts & marketplace analytics",
                        onClick = onOpenAdminConsole,
                        iconColor = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.testTag("profile_admin_console_item")
                    )
                }
            }

            item {
                ProfileOptionItem(
                    icon = Icons.Default.Security,
                    title = "Privacy & Safety",
                    subtitle = "Account security & data protection",
                    onClick = { showPrivacyDialog = true },
                    modifier = Modifier.testTag("profile_privacy_item")
                )
            }

            item {
                ProfileOptionItem(
                    icon = Icons.AutoMirrored.Filled.HelpOutline,
                    title = "Help & Support",
                    subtitle = "Booking rules, refunds & FAQs",
                    onClick = { showSupportDialog = true },
                    modifier = Modifier.testTag("profile_support_item")
                )
            }

            item {
                Spacer(Modifier.height(24.dp))
                Column(modifier = Modifier.padding(horizontal = 24.dp)) {
                    OutlinedButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("sign_out_button"),
                        shape = MaterialTheme.shapes.medium,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ExitToApp, contentDescription = null)
                        Spacer(Modifier.width(10.dp))
                        Text("Sign Out", fontWeight = FontWeight.Bold)
                    }
                    Spacer(Modifier.height(14.dp))
                    Text(
                        text = "Birds v1.0",
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        val context = LocalContext.current
        val phoneEmailClientId = remember(context) { PhoneEmailClient.getClientId(context) }
        val isPhoneEmailReady = remember(phoneEmailClientId) {
            PhoneEmailClient.isValidClientId(phoneEmailClientId)
        }
        var name by remember(profile?.displayName) { mutableStateOf(profile?.displayName ?: "") }
        var phone by remember(profile?.phone) { mutableStateOf(profile?.phone ?: "") }
        var city by remember(profile?.city) { mutableStateOf(profile?.city ?: "") }
        var phoneVerifiedNotice by remember { mutableStateOf<String?>(null) }
        var showPhoneEmailDialog by remember { mutableStateOf(false) }
        val phoneTrimmed = phone.trim()
        val normalizedPhone = if (phoneTrimmed.isEmpty()) null else AuthInputValidator.normalizeE164Phone(phoneTrimmed)
        val isPhoneValid = phoneTrimmed.isEmpty() || normalizedPhone != null

        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text("Update Profile") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Full Name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    )
                    OutlinedTextField(
                        value = phone,
                        onValueChange = {
                            phone = it.take(20)
                            phoneVerifiedNotice = null
                        },
                        label = { Text("Phone Number") },
                        placeholder = { Text("e.g., +91 9876543210") },
                        isError = !isPhoneValid,
                        supportingText = when {
                            !isPhoneValid -> ({ Text("Enter a valid 10-digit mobile number or E.164 format") })
                            phoneVerifiedNotice != null -> ({ Text(phoneVerifiedNotice!!) })
                            else -> null
                        },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone)
                    )
                    if (isPhoneEmailReady) {
                        OutlinedButton(
                            onClick = { showPhoneEmailDialog = true },
                            shape = MaterialTheme.shapes.medium,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("profile_verify_phone_email_button")
                        ) {
                            Icon(Icons.Filled.Sms, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Verify Mobile via SMS OTP")
                        }
                    }
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it.take(60) },
                        label = { Text("Preferred City") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        shape = MaterialTheme.shapes.medium
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateProfile(name.trim(), normalizedPhone, city.trim().ifBlank { null })
                        showEditDialog = false
                    },
                    enabled = name.trim().isNotEmpty() && isPhoneValid,
                    modifier = Modifier.testTag("save_profile_button")
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )

        if (showPhoneEmailDialog && isPhoneEmailReady) {
            PhoneEmailVerificationDialog(
                clientId = phoneEmailClientId,
                prefillPhone = normalizedPhone ?: phoneTrimmed.takeIf { it.isNotEmpty() },
                onVerified = { result ->
                    phone = result.e164Phone
                    phoneVerifiedNotice = "Verified via SMS OTP"
                    showPhoneEmailDialog = false
                },
                onError = { msg ->
                    phoneVerifiedNotice = msg
                    showPhoneEmailDialog = false
                },
                onDismiss = { showPhoneEmailDialog = false }
            )
        }
    }

    if (showSupportDialog) {
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Support & FAQs") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SupportItem("Booking Holds", "Beds are locked for 15 minutes during instant or approved checkout to prevent double booking.")
                    SupportItem("Refunds & Cancellations", "Confirmed bookings support cancellation refund requests from My Bookings, reviewed by Admin.")
                    SupportItem("Guided Visits", "Book an on-site PG tour before paying directly from any property listing page.")
                    SupportItem("Owner Payouts", "Verified owners can withdraw unsettled net earnings directly to their registered UPI ID.")
                }
            },
            confirmButton = {
                Button(onClick = { showSupportDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy & Safety") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SupportItem("Google Authentication", "Your account is protected by Google Sign-In and Firebase security rules.")
                    SupportItem("Private Booking Records", "Only you, the respective PG owner, and verified platform administrators can view your bookings and visit requests.")
                    SupportItem("Editable Profile", "Use the edit icon on your profile avatar anytime to update your display name, phone, or city.")
                }
            },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) { Text("Got It") }
            }
        )
    }
}

@Composable
private fun ProfileOptionItem(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconColor: Color = MaterialTheme.colorScheme.onSurface,
    badge: String? = null
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 5.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconColor, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (badge != null) {
                Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape) {
                    Text(
                        text = badge,
                        color = MaterialTheme.colorScheme.onPrimary,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else {
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun SupportItem(title: String, desc: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
        Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
