package com.example.ui.auth

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apartment
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.LocationCity
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.model.AuthInputValidator
import com.example.data.model.AuthPortalType
import com.example.data.model.AuthStep
import com.example.data.model.AuthTab
import com.example.data.model.PgCatalog
import com.example.data.model.SignUpDraft
import com.example.data.model.UserRole
import com.example.ui.shared.PgCard
import com.example.ui.shared.PgErrorBanner
import com.example.ui.shared.StatusPill
import com.example.ui.theme.AppThemeMode
import com.google.firebase.auth.PhoneAuthProvider

@Composable
fun AuthScreen(
    themeMode: AppThemeMode = AppThemeMode.DEFAULT,
    isDarkActive: Boolean = false,
    onSelectThemeMode: (AppThemeMode) -> Unit = {},
    onPrepareAuth: (AuthPortalType, SignUpDraft?) -> Unit,
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    var portal by rememberSaveable { mutableStateOf(AuthPortalType.USER) }
    var authTab by rememberSaveable { mutableStateOf(AuthTab.LOGIN) }
    var authStep by rememberSaveable { mutableStateOf(AuthStep.IDENTIFY) }

    var loginEmail by rememberSaveable { mutableStateOf("") }
    var loginPhone by rememberSaveable { mutableStateOf("") }
    var adminEmail by rememberSaveable { mutableStateOf("") }

    var fullName by rememberSaveable { mutableStateOf("") }
    var signUpEmail by rememberSaveable { mutableStateOf("") }
    var selectedRole by rememberSaveable { mutableStateOf(UserRole.TENANT) }
    var signUpPhone by rememberSaveable { mutableStateOf("") }
    var city by rememberSaveable { mutableStateOf("") }
    var businessName by rememberSaveable { mutableStateOf("") }
    var upiId by rememberSaveable { mutableStateOf("") }

    var errorMessage by remember { mutableStateOf<String?>(null) }

    if (authStep == AuthStep.VERIFY) {
        BackHandler {
            authStep = AuthStep.IDENTIFY
            errorMessage = null
        }
    }

    val activeEmail = when {
        portal == AuthPortalType.ADMIN -> adminEmail.trim()
        authTab == AuthTab.SIGN_UP -> signUpEmail.trim()
        else -> loginEmail.trim()
    }

    val activePhoneDisplay = when {
        portal == AuthPortalType.ADMIN -> null
        authTab == AuthTab.SIGN_UP -> signUpPhone.trim().takeIf { it.isNotEmpty() }
        else -> loginPhone.trim().takeIf { it.isNotEmpty() }
    }?.let { raw -> AuthInputValidator.normalizeE164Phone(raw) ?: raw }

    val activeDraft: SignUpDraft? = when {
        portal == AuthPortalType.ADMIN -> SignUpDraft(
            displayName = "",
            email = adminEmail.trim().takeIf { it.isNotEmpty() },
            isSignUp = false
        )
        authTab == AuthTab.SIGN_UP -> SignUpDraft(
            displayName = fullName,
            email = signUpEmail,
            role = selectedRole,
            phone = activePhoneDisplay,
            city = city,
            businessName = if (selectedRole == UserRole.OWNER) businessName else null,
            upiId = if (selectedRole == UserRole.OWNER) upiId else null,
            isSignUp = true
        )
        else -> SignUpDraft(
            displayName = "",
            email = loginEmail.trim().takeIf { it.isNotEmpty() },
            phone = activePhoneDisplay,
            isSignUp = false
        )
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 560.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    shadowElevation = 2.dp,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(144.dp)
                ) {
                    val placeholderPainter = ColorPainter(MaterialTheme.colorScheme.surfaceVariant)
                    AsyncImage(
                        model = R.drawable.img_hero_banner,
                        contentDescription = "Birds sunlit coliving lounge",
                        contentScale = ContentScale.Crop,
                        placeholder = placeholderPainter,
                        error = placeholderPainter,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                var showThemeMenu by remember { mutableStateOf(false) }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        shadowElevation = 1.dp,
                        modifier = Modifier.size(48.dp)
                    ) {
                        androidx.compose.foundation.Image(
                            painter = androidx.compose.ui.res.painterResource(id = R.drawable.img_app_icon_fg),
                            contentDescription = "Birds brand logo",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "BIRDS",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Paying Guest Marketplace",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Box {
                        val themeIcon = when (themeMode) {
                            AppThemeMode.DEFAULT -> Icons.Filled.Schedule
                            AppThemeMode.NORMAL -> Icons.Filled.LightMode
                            AppThemeMode.DARK -> Icons.Filled.DarkMode
                        }
                        Surface(
                            onClick = { showThemeMenu = true },
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("auth_theme_selector_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = themeIcon,
                                    contentDescription = "Theme mode",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = themeMode.shortLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showThemeMenu,
                            onDismissRequest = { showThemeMenu = false },
                            containerColor = MaterialTheme.colorScheme.surface
                        ) {
                            AppThemeMode.entries.forEach { mode ->
                                val icon = when (mode) {
                                    AppThemeMode.DEFAULT -> Icons.Filled.Schedule
                                    AppThemeMode.NORMAL -> Icons.Filled.LightMode
                                    AppThemeMode.DARK -> Icons.Filled.DarkMode
                                }
                                val subtitle = when (mode) {
                                    AppThemeMode.DEFAULT -> if (isDarkActive) "Auto by time (Dark now)" else "Auto by time (Normal now)"
                                    AppThemeMode.NORMAL -> "Always Light theme"
                                    AppThemeMode.DARK -> "Always Dark theme"
                                }
                                DropdownMenuItem(
                                    text = {
                                        Column {
                                            Text(mode.label, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (themeMode == mode) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    },
                                    trailingIcon = if (themeMode == mode) {
                                        { Icon(Icons.Filled.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                                    } else null,
                                    onClick = {
                                        onSelectThemeMode(mode)
                                        showThemeMenu = false
                                    },
                                    modifier = Modifier.testTag("auth_theme_option_${mode.name}")
                                )
                            }
                        }
                    }
                }

                SegmentedToggle(
                    items = AuthPortalType.entries,
                    selected = portal,
                    onSelect = {
                        portal = it
                        authStep = AuthStep.IDENTIFY
                        errorMessage = null
                    },
                    labelFor = { it.label },
                    iconFor = {
                        if (it == AuthPortalType.USER) Icons.Filled.Person else Icons.Filled.AdminPanelSettings
                    },
                    tagFor = {
                        if (it == AuthPortalType.USER) "portal_user_tab" else "portal_admin_tab"
                    }
                )

                errorMessage?.let { msg ->
                    PgErrorBanner(message = msg)
                }

                if (authStep == AuthStep.IDENTIFY) {
                    if (portal == AuthPortalType.USER) {
                        SegmentedToggle(
                            items = AuthTab.entries,
                            selected = authTab,
                            onSelect = {
                                authTab = it
                                errorMessage = null
                            },
                            labelFor = { it.label },
                            iconFor = { null },
                            tagFor = {
                                if (it == AuthTab.LOGIN) "auth_login_tab" else "auth_signup_tab"
                            }
                        )

                        if (authTab == AuthTab.LOGIN) {
                            UserIdentifyLoginCard(
                                email = loginEmail,
                                onEmailChange = {
                                    loginEmail = it.take(160)
                                    errorMessage = null
                                },
                                phone = loginPhone,
                                onPhoneChange = {
                                    loginPhone = it.take(20)
                                    errorMessage = null
                                },
                                onContinueWithEmail = {
                                    val draft = SignUpDraft(
                                        email = loginEmail,
                                        phone = loginPhone,
                                        isSignUp = false
                                    )
                                    val err = draft.validationError()
                                    if (err != null) {
                                        errorMessage = err
                                    } else {
                                        errorMessage = null
                                        authStep = AuthStep.VERIFY
                                    }
                                },
                                onSwitchToSignUp = {
                                    authTab = AuthTab.SIGN_UP
                                    if (loginEmail.isNotBlank() && signUpEmail.isBlank()) {
                                        signUpEmail = loginEmail
                                    }
                                    if (loginPhone.isNotBlank() && signUpPhone.isBlank()) {
                                        signUpPhone = loginPhone
                                    }
                                    errorMessage = null
                                },
                                onBeforeGoogleAuth = {
                                    val draft = activeDraft?.takeIf { AuthInputValidator.isValidEmail(it.trimmedEmail.orEmpty()) }
                                    onPrepareAuth(AuthPortalType.USER, draft)
                                },
                                onAuthSuccess = {
                                    errorMessage = null
                                    onAuthSuccess()
                                },
                                onAuthError = { errorMessage = it }
                            )
                        } else {
                            UserIdentifySignUpCard(
                                selectedRole = selectedRole,
                                onRoleChange = {
                                    selectedRole = it
                                    errorMessage = null
                                },
                                fullName = fullName,
                                onFullNameChange = {
                                    fullName = it.take(80)
                                    errorMessage = null
                                },
                                email = signUpEmail,
                                onEmailChange = {
                                    signUpEmail = it.take(160)
                                    errorMessage = null
                                },
                                phone = signUpPhone,
                                onPhoneChange = {
                                    signUpPhone = it.take(20)
                                    errorMessage = null
                                },
                                city = city,
                                onCityChange = {
                                    city = it.take(60)
                                    errorMessage = null
                                },
                                businessName = businessName,
                                onBusinessNameChange = {
                                    businessName = it.take(100)
                                    errorMessage = null
                                },
                                upiId = upiId,
                                onUpiIdChange = {
                                    upiId = it.take(80)
                                    errorMessage = null
                                },
                                onContinueToVerify = { draft ->
                                    val err = draft.validationError()
                                    if (err != null) {
                                        errorMessage = err
                                    } else {
                                        errorMessage = null
                                        authStep = AuthStep.VERIFY
                                    }
                                },
                                onValidationError = { errorMessage = it },
                                onBeforeGoogleAuth = { draft -> onPrepareAuth(AuthPortalType.USER, draft) },
                                onAuthSuccess = {
                                    errorMessage = null
                                    onAuthSuccess()
                                },
                                onAuthError = { errorMessage = it }
                            )
                        }
                    } else {
                        AdminIdentifyCard(
                            email = adminEmail,
                            onEmailChange = {
                                adminEmail = it.take(160)
                                errorMessage = null
                            },
                            onContinueWithEmail = {
                                if (!AuthInputValidator.isValidEmail(adminEmail)) {
                                    errorMessage = "Please enter a valid admin email address."
                                } else {
                                    errorMessage = null
                                    authStep = AuthStep.VERIFY
                                }
                            },
                            onBeforeGoogleAuth = {
                                onPrepareAuth(
                                    AuthPortalType.ADMIN,
                                    adminEmail.trim().takeIf { AuthInputValidator.isValidEmail(it) }?.let {
                                        SignUpDraft(email = it, isSignUp = false)
                                    }
                                )
                            },
                            onAuthSuccess = {
                                errorMessage = null
                                onAuthSuccess()
                            },
                            onAuthError = { errorMessage = it }
                        )
                    }
                } else {
                    VerificationStepCard(
                        portal = portal,
                        isSignUp = portal == AuthPortalType.USER && authTab == AuthTab.SIGN_UP,
                        email = activeEmail,
                        phoneDisplay = activePhoneDisplay,
                        roleLabel = when {
                            portal == AuthPortalType.ADMIN -> "Admin"
                            authTab == AuthTab.SIGN_UP -> selectedRole.label
                            else -> "User"
                        },
                        onEditDetails = {
                            authStep = AuthStep.IDENTIFY
                            errorMessage = null
                        },
                        onBeforeGoogleAuth = { onPrepareAuth(portal, activeDraft) },
                        onGoogleSuccess = {
                            errorMessage = null
                            onAuthSuccess()
                        },
                        onGoogleError = { errorMessage = it }
                    )
                }

                Text(
                    text = "Protected by Firebase Authentication & Cloud Firestore security rules.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
        }
    }
}

@Composable
private fun UserIdentifyLoginCard(
    email: String,
    onEmailChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    onContinueWithEmail: () -> Unit,
    onSwitchToSignUp: () -> Unit,
    onBeforeGoogleAuth: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    PgCard {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Log In",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(
                    text = "Step 1 of 2",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Text(
                text = "Enter your email and optional mobile number first, then authenticate securely on the next step.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                label = { Text("Email Address *") },
                placeholder = { Text("name@example.com") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_email_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = onPhoneChange,
                label = { Text("Mobile Number (Optional)") },
                placeholder = { Text("e.g., +91 9876543210") },
                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("login_phone_input")
            )

            Button(
                onClick = onContinueWithEmail,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("email_continue_button")
            ) {
                Text("Continue with Email", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }

            OrDivider()

            GoogleSignInButton(
                buttonText = "Continue with Google",
                testTagName = "google_login_button",
                onBeforeClick = {
                    onBeforeGoogleAuth()
                    true
                },
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError
            )

            Surface(
                onClick = onSwitchToSignUp,
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("switch_to_signup_link")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                ) {
                    Text(
                        text = "New to Birds? Tap Sign Up to create your account",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
private fun UserIdentifySignUpCard(
    selectedRole: UserRole,
    onRoleChange: (UserRole) -> Unit,
    fullName: String,
    onFullNameChange: (String) -> Unit,
    email: String,
    onEmailChange: (String) -> Unit,
    phone: String,
    onPhoneChange: (String) -> Unit,
    city: String,
    onCityChange: (String) -> Unit,
    businessName: String,
    onBusinessNameChange: (String) -> Unit,
    upiId: String,
    onUpiIdChange: (String) -> Unit,
    onContinueToVerify: (SignUpDraft) -> Unit,
    onValidationError: (String) -> Unit,
    onBeforeGoogleAuth: (SignUpDraft) -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    val draft = remember(fullName, email, selectedRole, phone, city, businessName, upiId) {
        SignUpDraft(
            displayName = fullName,
            email = email,
            role = selectedRole,
            phone = phone,
            city = city,
            businessName = if (selectedRole == UserRole.OWNER) businessName else null,
            upiId = if (selectedRole == UserRole.OWNER) upiId else null,
            isSignUp = true
        )
    }

    PgCard {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Create Account",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(
                    text = "Step 1 of 2",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Text(
                text = "Enter your email, mobile number, and profile details first, then complete verification.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Text(
                text = "I AM JOINING AS",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            SegmentedToggle(
                items = UserRole.entries,
                selected = selectedRole,
                onSelect = onRoleChange,
                labelFor = { if (it == UserRole.TENANT) "Tenant (Find PG)" else "PG Owner" },
                iconFor = { if (it == UserRole.TENANT) Icons.Filled.Person else Icons.Filled.Apartment },
                tagFor = { "signup_role_${it.name}" }
            )

            OutlinedTextField(
                value = fullName,
                onValueChange = onFullNameChange,
                label = { Text("Full Name *") },
                placeholder = { Text("e.g., Aarav Sharma") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_name_input")
            )

            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                label = { Text("Email Address *") },
                placeholder = { Text("name@example.com") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_email_input")
            )

            OutlinedTextField(
                value = phone,
                onValueChange = onPhoneChange,
                label = { Text(if (selectedRole == UserRole.OWNER) "Mobile Number (Required for KYC)" else "Mobile Number (Optional)") },
                placeholder = { Text("e.g., +91 9876543210") },
                leadingIcon = { Icon(Icons.Filled.Phone, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_phone_input")
            )

            OutlinedTextField(
                value = city,
                onValueChange = onCityChange,
                label = { Text(if (selectedRole == UserRole.OWNER) "Primary PG City" else "Preferred City (Optional)") },
                placeholder = { Text("e.g., Bengaluru") },
                leadingIcon = { Icon(Icons.Filled.LocationCity, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("signup_city_input")
            )

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 2.dp)
            ) {
                items(PgCatalog.cities.drop(1)) { cityOption ->
                    FilterChip(
                        selected = city.equals(cityOption, ignoreCase = true),
                        onClick = { onCityChange(cityOption) },
                        label = { Text(cityOption) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    )
                }
            }

            AnimatedVisibility(visible = selectedRole == UserRole.OWNER) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                    Text(
                        text = "OWNER KYC & PAYOUT DETAILS (OPTIONAL NOW)",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    OutlinedTextField(
                        value = businessName,
                        onValueChange = onBusinessNameChange,
                        label = { Text("PG / Business Name") },
                        placeholder = { Text("e.g., Courtyard Living PGs") },
                        leadingIcon = { Icon(Icons.Filled.Storefront, contentDescription = null) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words),
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_business_input")
                    )
                    OutlinedTextField(
                        value = upiId,
                        onValueChange = onUpiIdChange,
                        label = { Text("Settlement UPI ID") },
                        placeholder = { Text("e.g., courtyard@okicici") },
                        singleLine = true,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("signup_upi_input")
                    )
                }
            }

            Button(
                onClick = { onContinueToVerify(draft) },
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("signup_continue_button")
            ) {
                Text("Verify Email & Continue", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }

            OrDivider()

            GoogleSignInButton(
                buttonText = if (selectedRole == UserRole.OWNER) {
                    "Sign up as Owner with Google"
                } else {
                    "Sign up as Tenant with Google"
                },
                testTagName = "google_signup_button",
                onBeforeClick = {
                    val err = draft.validationError()
                    if (err != null) {
                        onValidationError(err)
                        false
                    } else {
                        onBeforeGoogleAuth(draft)
                        true
                    }
                },
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError
            )
        }
    }
}

@Composable
private fun AdminIdentifyCard(
    email: String,
    onEmailChange: (String) -> Unit,
    onContinueWithEmail: () -> Unit,
    onBeforeGoogleAuth: () -> Unit,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit
) {
    PgCard {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Admin Console Login",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(
                    text = "Restricted",
                    containerColor = MaterialTheme.colorScheme.tertiary,
                    contentColor = MaterialTheme.colorScheme.onTertiary
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = onEmailChange,
                label = { Text("Admin Email Address *") },
                placeholder = { Text("sr8705589@gmail.com") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("admin_email_input")
            )

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Invite-only: Admin accounts cannot be self-created via Sign Up. Server-side permissions check verified email sr8705589@gmail.com or /admins/{uid}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Button(
                onClick = onContinueWithEmail,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_email_continue_button")
            ) {
                Text("Continue to Verify Admin", style = MaterialTheme.typography.labelLarge)
                Spacer(Modifier.width(8.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
            }

            OrDivider()

            GoogleSignInButton(
                buttonText = "Sign in as Admin with Google",
                testTagName = "admin_sign_in_button",
                onBeforeClick = {
                    onBeforeGoogleAuth()
                    true
                },
                onAuthSuccess = onAuthSuccess,
                onAuthError = onAuthError
            )
        }
    }
}

@Composable
private fun VerificationStepCard(
    portal: AuthPortalType,
    isSignUp: Boolean,
    email: String,
    phoneDisplay: String?,
    roleLabel: String,
    onEditDetails: () -> Unit,
    onBeforeGoogleAuth: () -> Unit,
    onGoogleSuccess: () -> Unit,
    onGoogleError: (String) -> Unit
) {
    PgCard {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isSignUp) "Verify & Complete Sign Up" else "Authenticate Account",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                StatusPill(
                    text = "Step 2 of 2",
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = MaterialTheme.shapes.medium,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Email,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = email,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (phoneDisplay != null) {
                            Text(
                                text = "Mobile: $phoneDisplay",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "${portal.label} • $roleLabel",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(
                        onClick = onEditDetails,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("change_email_button")
                    ) {
                        Text("Change")
                    }
                }
            }

            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val normalizedPhoneE164 = remember(phoneDisplay) {
                phoneDisplay?.let { AuthInputValidator.normalizeE164Phone(it) }
            }
            var otpVerificationId by remember { mutableStateOf<String?>(null) }
            var otpResendToken by remember { mutableStateOf<PhoneAuthProvider.ForceResendingToken?>(null) }
            var otpCode by remember { mutableStateOf("") }
            var otpBusy by remember { mutableStateOf(false) }

            if (portal == AuthPortalType.USER && normalizedPhoneE164 != null) {
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Filled.Sms,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Phone SMS OTP Verification",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        if (otpVerificationId == null) {
                            Text(
                                text = "Verify $normalizedPhoneE164 via 6-digit SMS code, or sign in with Google below.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    otpBusy = true
                                    onBeforeGoogleAuth()
                                    startPhoneOtpVerification(
                                        context = context,
                                        phoneNumberE164 = normalizedPhoneE164,
                                        scope = scope,
                                        resendToken = otpResendToken,
                                        onCodeSent = { vid, tok ->
                                            otpBusy = false
                                            otpVerificationId = vid
                                            otpResendToken = tok
                                        },
                                        onAutoVerified = {
                                            otpBusy = false
                                            onGoogleSuccess()
                                        },
                                        onError = { msg ->
                                            otpBusy = false
                                            onGoogleError(msg)
                                        }
                                    )
                                },
                                enabled = !otpBusy,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("send_otp_button")
                            ) {
                                if (otpBusy) {
                                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Text("Send SMS OTP to $normalizedPhoneE164")
                                }
                            }
                        } else {
                            OutlinedTextField(
                                value = otpCode,
                                onValueChange = { otpCode = it.filter(Char::isDigit).take(6) },
                                label = { Text("6-Digit SMS OTP") },
                                placeholder = { Text("123456") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("otp_code_input")
                            )
                            Button(
                                onClick = {
                                    otpBusy = true
                                    onBeforeGoogleAuth()
                                    verifyPhoneOtpCode(
                                        verificationId = otpVerificationId.orEmpty(),
                                        smsCode = otpCode,
                                        scope = scope,
                                        onSuccess = {
                                            otpBusy = false
                                            onGoogleSuccess()
                                        },
                                        onError = { msg ->
                                            otpBusy = false
                                            onGoogleError(msg)
                                        }
                                    )
                                },
                                enabled = !otpBusy && otpCode.length == 6,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("verify_otp_button")
                            ) {
                                if (otpBusy) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                } else {
                                    Text("Verify OTP & Sign In")
                                }
                            }
                        }
                    }
                }
                OrDivider()
            } else {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                    shape = MaterialTheme.shapes.medium,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Complete verification with Google Sign-In below (or enter a valid mobile number on Step 1 to verify via SMS OTP).",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }

            GoogleSignInButton(
                buttonText = when {
                    portal == AuthPortalType.ADMIN -> "Verify & Sign in as Admin"
                    isSignUp -> "Verify & Complete Sign Up with Google"
                    else -> "Verify & Log in with Google"
                },
                testTagName = "step2_google_button",
                onBeforeClick = {
                    onBeforeGoogleAuth()
                    true
                },
                onAuthSuccess = onGoogleSuccess,
                onAuthError = onGoogleError
            )

            OutlinedButton(
                onClick = onEditDetails,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("edit_details_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Edit Email or Details", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
private fun OrDivider() {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(
            text = "OR",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 12.dp)
        )
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
private fun <T> SegmentedToggle(
    items: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    labelFor: (T) -> String,
    iconFor: (T) -> ImageVector?,
    tagFor: (T) -> String
) {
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
            items.forEach { item ->
                val isSelected = item == selected
                val icon = iconFor(item)
                Surface(
                    onClick = { onSelect(item) },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag(tagFor(item)),
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) MaterialTheme.colorScheme.surface else Color.Transparent,
                    shadowElevation = if (isSelected) 2.dp else 0.dp
                ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (icon != null) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                    }
                    Text(
                        text = labelFor(item),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        }
    }
}
