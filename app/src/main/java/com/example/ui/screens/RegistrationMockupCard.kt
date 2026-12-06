package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.auth.OtpDeliveryChannel
import com.example.auth.PinSecurityHasher
import com.example.auth.PinValidationError
import com.example.data.local.UserEntity
import com.example.localization.RegistrationUiStrings
import com.example.localization.TuboxUiStrings
import com.example.model.AppLanguage
import com.example.ui.components.ChannelAvatar
import com.example.ui.components.GoogleLogoBadge
import com.example.ui.viewmodel.MobileOtpUiState
import com.example.util.AccountIdentityValidator
import com.example.util.CountryDialCodeCatalog
import com.example.util.CountryDialCodeEntry

@Composable
fun YouDvdRegistrationMockupCard(
    language: AppLanguage,
    strings: TuboxUiStrings,
    otpUiState: MobileOtpUiState,
    isSigningInWithGoogle: Boolean,
    googleSignInAvailable: Boolean,
    savedGoogleAccounts: List<UserEntity>,
    googleFeedbackMessage: String? = null,
    onOpenHome: () -> Unit,
    onRequestOtp: (countryDialCode: String, mobileNumber: String) -> Unit,
    onSubmitMobileOtpRegistration: (
        fullName: String,
        countryDialCode: String,
        mobileNumber: String,
        pinCode: String,
        confirmPinCode: String,
        otpCode: String
    ) -> Unit,
    onGoogleCredentialRegister: () -> Unit,
    onOpenAddOrCreateGoogleAccount: () -> Unit = {},
    onSelectOtpChannel: (OtpDeliveryChannel) -> Unit = {},
    onCountryChanged: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val reg = strings.registration
    val detectedCountry = remember(context) {
        CountryDialCodeCatalog.detectDefaultEntry(context)
    }

    var selectedTopTab by remember { mutableStateOf("GENERAL_USER") }
    var regFullName by remember { mutableStateOf("") }
    var countryDialCode by remember(detectedCountry) { mutableStateOf(detectedCountry.dialCode) }
    var selectedCountryIso by remember(detectedCountry) { mutableStateOf(detectedCountry.isoCode) }
    var showCountryPickerDialog by remember { mutableStateOf(false) }
    var regMobilePhone by remember { mutableStateOf("") }

    var regPin by remember { mutableStateOf("") }
    var regConfirmPin by remember { mutableStateOf("") }
    var showRegPin by remember { mutableStateOf(false) }
    var showRegConfirmPin by remember { mutableStateOf(false) }
    var otpCode by remember { mutableStateOf("") }
    var localValidationError by remember { mutableStateOf<String?>(null) }
    var showChannelRelationInfo by remember { mutableStateOf(false) }

    val verifiedGoogleAccounts = remember(savedGoogleAccounts) {
        savedGoogleAccounts.filter { AccountIdentityValidator.isVerifiedGoogleUser(it) }
    }
    var selectedVerifiedGoogleId by remember(verifiedGoogleAccounts) {
        mutableStateOf(verifiedGoogleAccounts.firstOrNull()?.id.orEmpty())
    }

    LaunchedEffect(otpUiState.autoDetectedCode) {
        if (otpUiState.autoDetectedCode.length == 5) {
            otpCode = otpUiState.autoDetectedCode
            localValidationError = null
        }
    }

    val matchedCountry by remember(countryDialCode, selectedCountryIso) {
        derivedStateOf {
            val byIso = CountryDialCodeCatalog.findByIso(selectedCountryIso)
            if (byIso != null && byIso.dialCode == CountryDialCodeCatalog.normalizeDialCodeOrNull(countryDialCode)) {
                byIso
            } else {
                CountryDialCodeCatalog.findByDialCode(countryDialCode)
            }
        }
    }

    LaunchedEffect(matchedCountry?.isoCode, selectedCountryIso) {
        val resolvedIso = matchedCountry?.isoCode?.takeIf { it.isNotBlank() }
            ?: selectedCountryIso.takeIf { it.isNotBlank() }
            ?: "BD"
        onCountryChanged(resolvedIso)
    }

    val cosmicBackground = Brush.verticalGradient(
        colors = listOf(
            Color(0xFF040A24),
            Color(0xFF091952),
            Color(0xFF281066),
            Color(0xFF0A1D5E)
        )
    )

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("registration_form_card"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 880.dp),
            shape = RoundedCornerShape(26.dp),
            color = Color.Transparent,
            shadowElevation = 12.dp,
            border = BorderStroke(1.2.dp, Color(0xFF38BDF8).copy(alpha = 0.40f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cosmicBackground)
            ) {
                // Cosmic ambient glow + decorative cinema stars
                Canvas(modifier = Modifier.matchParentSize()) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFF0EA5E9).copy(alpha = 0.28f), Color.Transparent),
                            center = Offset(size.width * 0.22f, size.height * 0.14f),
                            radius = size.minDimension * 0.55f
                        ),
                        radius = size.minDimension * 0.55f,
                        center = Offset(size.width * 0.22f, size.height * 0.14f)
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(Color(0xFFA855F7).copy(alpha = 0.24f), Color.Transparent),
                            center = Offset(size.width * 0.85f, size.height * 0.28f),
                            radius = size.minDimension * 0.50f
                        ),
                        radius = size.minDimension * 0.50f,
                        center = Offset(size.width * 0.85f, size.height * 0.28f)
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Top Cosmic Header: App Logo, "YOU DVD" + Tagline, Cinema Reel Art, Home Button
                    RegistrationCosmicHeader(
                        tagline = reg.brandTagline,
                        homeContentDescription = strings.home,
                        onOpenHome = onOpenHome
                    )

                    RegistrationHeroHeadlineBanner(headline = reg.heroHeadline)

                    RegistrationSixStepJourneyBar(reg = reg)

                    // Top Capsule Role Switcher: General User | Channel Owner
                    RegistrationRoleCapsuleSwitcher(
                        selectedTab = selectedTopTab,
                        generalLabel = reg.generalUserTab,
                        channelOwnerLabel = reg.channelOwnerTab,
                        onSelectTab = { selectedTopTab = it }
                    )

                    AnimatedVisibility(visible = selectedTopTab == "MY_CHANNEL") {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF172554).copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .testTag("reg_channel_owner_notice")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Info,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(20.dp)
                                )
                                Text(
                                    text = reg.channelOwnerSeparateNotice,
                                    color = Color(0xFFE0F2FE),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }

                    // Responsive Split Layout: Dual Columns on Wide/Tablet, Vertical Stack on Compact
                    BoxWithConstraints(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp)
                    ) {
                        val isWideLayout = maxWidth >= 620.dp
                        if (isWideLayout) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(modifier = Modifier.weight(1.12f)) {
                                    MobileRegistrationFormPanel(
                                        language = language,
                                        reg = reg,
                                        otpUiState = otpUiState,
                                        regFullName = regFullName,
                                        onFullNameChange = {
                                            regFullName = it
                                            localValidationError = null
                                        },
                                        matchedCountry = matchedCountry,
                                        countryDialCode = countryDialCode,
                                        onCountryDialCodeChange = { updated ->
                                            val sanitized = CountryDialCodeCatalog.sanitizeDialCodeInput(updated)
                                            countryDialCode = sanitized
                                            selectedCountryIso = CountryDialCodeCatalog.findByDialCode(sanitized)?.isoCode.orEmpty()
                                        },
                                        onOpenCountryPicker = { showCountryPickerDialog = true },
                                        regMobilePhone = regMobilePhone,
                                        onMobilePhoneChange = {
                                            regMobilePhone = it
                                            localValidationError = null
                                        },
                                        regPin = regPin,
                                        onPinChange = { updated ->
                                            regPin = updated.filter { it.isDigit() }.take(6)
                                            localValidationError = null
                                        },
                                        showRegPin = showRegPin,
                                        onToggleShowPin = { showRegPin = !showRegPin },
                                        regConfirmPin = regConfirmPin,
                                        onConfirmPinChange = { updated ->
                                            regConfirmPin = updated.filter { it.isDigit() }.take(6)
                                            localValidationError = null
                                        },
                                        showRegConfirmPin = showRegConfirmPin,
                                        onToggleShowConfirmPin = { showRegConfirmPin = !showRegConfirmPin },
                                        otpCode = otpCode,
                                        onOtpCodeChange = { updated ->
                                            otpCode = updated.filter { it.isDigit() }.take(5)
                                            localValidationError = null
                                        },
                                        localValidationError = localValidationError,
                                        isSigningInWithGoogle = isSigningInWithGoogle,
                                        googleSignInAvailable = googleSignInAvailable,
                                        googleFeedbackMessage = googleFeedbackMessage,
                                        showChannelRelationInfo = showChannelRelationInfo,
                                        onToggleChannelRelationInfo = { showChannelRelationInfo = !showChannelRelationInfo },
                                        onRequestOtp = {
                                            val dialCheck = countryDialCode.trim()
                                            val phoneDigits = regMobilePhone.filter { it.isDigit() }
                                            if (dialCheck.isBlank() || phoneDigits.length < 6) {
                                                localValidationError = reg.invalidPhoneError
                                            } else {
                                                localValidationError = null
                                                onRequestOtp(countryDialCode, regMobilePhone)
                                            }
                                        },
                                        onSubmit = {
                                            val err = validateLocalMobileRegistrationInputs(
                                                fullName = regFullName,
                                                dialCode = countryDialCode,
                                                mobileNumber = regMobilePhone,
                                                pin = regPin,
                                                confirmPin = regConfirmPin,
                                                otp = otpCode,
                                                reg = reg
                                            )
                                            if (err != null) {
                                                localValidationError = err
                                            } else {
                                                localValidationError = null
                                                onSubmitMobileOtpRegistration(
                                                    regFullName,
                                                    countryDialCode,
                                                    regMobilePhone,
                                                    regPin,
                                                    regConfirmPin,
                                                    otpCode
                                                )
                                            }
                                        },
                                        onGoogleCredentialRegister = onGoogleCredentialRegister,
                                        onSelectOtpChannel = onSelectOtpChannel
                                    )
                                }
                                Column(
                                    modifier = Modifier.weight(0.92f),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    OfficialGoogleAccountSelectionCard(
                                        reg = reg,
                                        verifiedGoogleAccounts = verifiedGoogleAccounts,
                                        selectedAccountId = selectedVerifiedGoogleId,
                                        onSelectAccountId = { selectedVerifiedGoogleId = it },
                                        isSigningInWithGoogle = isSigningInWithGoogle,
                                        googleSignInAvailable = googleSignInAvailable,
                                        onOpenAddOrCreateGoogleAccount = onOpenAddOrCreateGoogleAccount,
                                        onConfirmGoogleSignIn = onGoogleCredentialRegister
                                    )
                                    SmartSecureGuaranteeCard(reg = reg)
                                    RegistrationSpecialBenefitsCard(reg = reg)
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                MobileRegistrationFormPanel(
                                    language = language,
                                    reg = reg,
                                    otpUiState = otpUiState,
                                    regFullName = regFullName,
                                    onFullNameChange = {
                                        regFullName = it
                                        localValidationError = null
                                    },
                                    matchedCountry = matchedCountry,
                                    countryDialCode = countryDialCode,
                                    onCountryDialCodeChange = { updated ->
                                        val sanitized = CountryDialCodeCatalog.sanitizeDialCodeInput(updated)
                                        countryDialCode = sanitized
                                        selectedCountryIso = CountryDialCodeCatalog.findByDialCode(sanitized)?.isoCode.orEmpty()
                                    },
                                    onOpenCountryPicker = { showCountryPickerDialog = true },
                                    regMobilePhone = regMobilePhone,
                                    onMobilePhoneChange = {
                                        regMobilePhone = it
                                        localValidationError = null
                                    },
                                    regPin = regPin,
                                    onPinChange = { updated ->
                                        regPin = updated.filter { it.isDigit() }.take(6)
                                        localValidationError = null
                                    },
                                    showRegPin = showRegPin,
                                    onToggleShowPin = { showRegPin = !showRegPin },
                                    regConfirmPin = regConfirmPin,
                                    onConfirmPinChange = { updated ->
                                        regConfirmPin = updated.filter { it.isDigit() }.take(6)
                                        localValidationError = null
                                    },
                                    showRegConfirmPin = showRegConfirmPin,
                                    onToggleShowConfirmPin = { showRegConfirmPin = !showRegConfirmPin },
                                    otpCode = otpCode,
                                    onOtpCodeChange = { updated ->
                                        otpCode = updated.filter { it.isDigit() }.take(5)
                                        localValidationError = null
                                    },
                                    localValidationError = localValidationError,
                                    isSigningInWithGoogle = isSigningInWithGoogle,
                                    googleSignInAvailable = googleSignInAvailable,
                                    googleFeedbackMessage = googleFeedbackMessage,
                                    showChannelRelationInfo = showChannelRelationInfo,
                                    onToggleChannelRelationInfo = { showChannelRelationInfo = !showChannelRelationInfo },
                                    onRequestOtp = {
                                        val dialCheck = countryDialCode.trim()
                                        val phoneDigits = regMobilePhone.filter { it.isDigit() }
                                        if (dialCheck.isBlank() || phoneDigits.length < 6) {
                                            localValidationError = reg.invalidPhoneError
                                        } else {
                                            localValidationError = null
                                            onRequestOtp(countryDialCode, regMobilePhone)
                                        }
                                    },
                                    onSubmit = {
                                        val err = validateLocalMobileRegistrationInputs(
                                            fullName = regFullName,
                                            dialCode = countryDialCode,
                                            mobileNumber = regMobilePhone,
                                            pin = regPin,
                                            confirmPin = regConfirmPin,
                                            otp = otpCode,
                                            reg = reg
                                        )
                                        if (err != null) {
                                            localValidationError = err
                                        } else {
                                            localValidationError = null
                                            onSubmitMobileOtpRegistration(
                                                regFullName,
                                                countryDialCode,
                                                regMobilePhone,
                                                regPin,
                                                regConfirmPin,
                                                otpCode
                                            )
                                        }
                                    },
                                    onGoogleCredentialRegister = onGoogleCredentialRegister,
                                    onSelectOtpChannel = onSelectOtpChannel
                                )

                                OfficialGoogleAccountSelectionCard(
                                    reg = reg,
                                    verifiedGoogleAccounts = verifiedGoogleAccounts,
                                    selectedAccountId = selectedVerifiedGoogleId,
                                    onSelectAccountId = { selectedVerifiedGoogleId = it },
                                    isSigningInWithGoogle = isSigningInWithGoogle,
                                    googleSignInAvailable = googleSignInAvailable,
                                    onOpenAddOrCreateGoogleAccount = onOpenAddOrCreateGoogleAccount,
                                    onConfirmGoogleSignIn = onGoogleCredentialRegister
                                )

                                SmartSecureGuaranteeCard(reg = reg)

                                RegistrationSpecialBenefitsCard(reg = reg)
                            }
                        }
                    }

                    // Bottom Global Platform Footer Bar
                    GlobalPlatformFooterBar(footerText = reg.globalPlatformFooter)
                }
            }
        }
    }

    if (showCountryPickerDialog) {
        CountryDialCodePickerDialog(
            language = language,
            reg = reg,
            selectedDialCode = countryDialCode,
            onDismiss = { showCountryPickerDialog = false },
            onSelectCountry = { entry ->
                countryDialCode = entry.dialCode
                selectedCountryIso = entry.isoCode
                showCountryPickerDialog = false
            }
        )
    }
}

private fun validateLocalMobileRegistrationInputs(
    fullName: String,
    dialCode: String,
    mobileNumber: String,
    pin: String,
    confirmPin: String,
    otp: String,
    reg: RegistrationUiStrings
): String? {
    if (fullName.trim().length < 2) return reg.invalidNameError
    val digits = mobileNumber.filter { it.isDigit() }
    if (dialCode.trim().isBlank() || digits.length < 6) return reg.invalidPhoneError
    val pinCheck = PinSecurityHasher.validateNewNumericPin(pin, confirmPin)
    if (pinCheck != PinValidationError.NONE) {
        return if (pinCheck == PinValidationError.MISMATCH) reg.pinMismatchError else reg.pinLengthRuleError
    }
    if (otp.filter { it.isDigit() }.length != 5) return reg.otpMissingCodeError
    return null
}

@Composable
private fun RegistrationCosmicHeader(
    tagline: String,
    homeContentDescription: String,
    onOpenHome: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF0A1230),
            border = BorderStroke(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.75f)),
            shadowElevation = 6.dp
        ) {
            Image(
                painter = painterResource(id = R.drawable.youdvd_logo),
                contentDescription = stringResource(id = R.string.cd_tubox_logo),
                modifier = Modifier
                    .size(56.dp)
                    .padding(4.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Fit
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "YOU DVD",
                style = TextStyle(
                    brush = Brush.horizontalGradient(
                        listOf(Color(0xFFFFFFFF), Color(0xFFFFE066), Color(0xFFFACC15))
                    ),
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black,
                    fontStyle = FontStyle.Italic,
                    letterSpacing = 0.8.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(
                modifier = Modifier
                    .widthIn(max = 175.dp)
                    .fillMaxWidth(0.75f)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF38BDF8), Color(0xFF818CF8), Color.Transparent)
                        )
                    )
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = tagline,
                color = Color(0xFFE0F2FE),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Decorative glowing cinema film reel badge (Canvas art matching the mockup)
        Canvas(
            modifier = Modifier
                .size(46.dp)
                .padding(end = 6.dp)
        ) {
            val center = Offset(size.width * 0.48f, size.height * 0.48f)
            val radius = size.minDimension * 0.38f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.42f), Color.Transparent),
                    center = center,
                    radius = radius * 1.5f
                ),
                radius = radius * 1.5f,
                center = center
            )
            drawCircle(
                color = Color(0xFF7DD3FC).copy(alpha = 0.78f),
                radius = radius,
                center = center,
                style = Stroke(width = 3.dp.toPx())
            )
            drawCircle(
                color = Color(0xFFC084FC),
                radius = radius * 0.24f,
                center = center
            )
            for (i in 0 until 5) {
                val angleRad = Math.toRadians((i * 72).toDouble())
                val holeCenter = Offset(
                    center.x + (radius * 0.58f * kotlin.math.cos(angleRad)).toFloat(),
                    center.y + (radius * 0.58f * kotlin.math.sin(angleRad)).toFloat()
                )
                drawCircle(
                    color = Color(0xFFE0F2FE).copy(alpha = 0.85f),
                    radius = radius * 0.14f,
                    center = holeCenter
                )
            }
        }

        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF9333EA), Color(0xFF6366F1))
                    )
                )
                .border(1.5.dp, Color(0xFF38BDF8).copy(alpha = 0.85f), CircleShape)
                .clickable { onOpenHome() }
                .testTag("reg_home_btn"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Home,
                contentDescription = homeContentDescription,
                tint = Color.White,
                modifier = Modifier.size(25.dp)
            )
        }
    }
}

@Composable
private fun RegistrationRoleCapsuleSwitcher(
    selectedTab: String,
    generalLabel: String,
    channelOwnerLabel: String,
    onSelectTab: (String) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color(0xFF0A1438).copy(alpha = 0.90f),
        border = BorderStroke(1.2.dp, Color(0xFF38BDF8).copy(alpha = 0.55f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            RoleCapsuleTab(
                label = generalLabel,
                icon = Icons.Filled.Person,
                selected = selectedTab == "GENERAL_USER",
                modifier = Modifier
                    .weight(1f)
                    .testTag("reg_role_general_user"),
                onClick = { onSelectTab("GENERAL_USER") }
            )
            Spacer(Modifier.width(6.dp))
            RoleCapsuleTab(
                label = channelOwnerLabel,
                icon = Icons.Filled.Groups,
                selected = selectedTab == "MY_CHANNEL",
                modifier = Modifier
                    .weight(1f)
                    .testTag("reg_role_my_channel"),
                onClick = { onSelectTab("MY_CHANNEL") }
            )
        }
    }
}

@Composable
private fun RoleCapsuleTab(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val activeBrush = Brush.horizontalGradient(
        listOf(Color(0xFF1D4ED8), Color(0xFF0EA5E9))
    )
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = Color.Transparent,
        border = if (selected) BorderStroke(1.dp, Color(0xFFBAE6FD).copy(alpha = 0.85f)) else null,
        modifier = modifier.defaultMinSize(minHeight = 48.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (selected) Modifier.background(activeBrush) else Modifier.background(Color.Transparent)
                )
                .padding(horizontal = 10.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) Color.White else Color(0xFFCBD5E1),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                color = if (selected) Color.White else Color(0xFFCBD5E1),
                fontSize = 14.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MobileRegistrationFormPanel(
    language: AppLanguage,
    reg: RegistrationUiStrings,
    otpUiState: MobileOtpUiState,
    regFullName: String,
    onFullNameChange: (String) -> Unit,
    matchedCountry: CountryDialCodeEntry?,
    countryDialCode: String,
    onCountryDialCodeChange: (String) -> Unit,
    onOpenCountryPicker: () -> Unit,
    regMobilePhone: String,
    onMobilePhoneChange: (String) -> Unit,
    regPin: String,
    onPinChange: (String) -> Unit,
    showRegPin: Boolean,
    onToggleShowPin: () -> Unit,
    regConfirmPin: String,
    onConfirmPinChange: (String) -> Unit,
    showRegConfirmPin: Boolean,
    onToggleShowConfirmPin: () -> Unit,
    otpCode: String,
    onOtpCodeChange: (String) -> Unit,
    localValidationError: String?,
    isSigningInWithGoogle: Boolean,
    googleSignInAvailable: Boolean,
    googleFeedbackMessage: String?,
    showChannelRelationInfo: Boolean,
    onToggleChannelRelationInfo: () -> Unit,
    onRequestOtp: () -> Unit,
    onSubmit: () -> Unit,
    onGoogleCredentialRegister: () -> Unit,
    onSelectOtpChannel: (OtpDeliveryChannel) -> Unit = {}
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color(0xFF0A143A).copy(alpha = 0.72f),
        border = BorderStroke(1.3.dp, Color(0xFF38BDF8).copy(alpha = 0.52f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // 1. Full Name White Pill
            RegistrationPillTextField(
                value = regFullName,
                onValueChange = onFullNameChange,
                placeholder = reg.fullNameHint,
                leadingIcon = Icons.Filled.Person,
                leadingTint = Color(0xFF1D63FF),
                keyboardType = KeyboardType.Text,
                fieldModifier = Modifier.testTag("reg_name_input")
            )

            // 2. Country Flag + Dial Code + Mobile Number White Pill
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, Color(0xFFCBD5E1)),
                    shadowElevation = 3.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 52.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(Color(0xFFF1F5F9))
                                .clickable { onOpenCountryPicker() }
                                .defaultMinSize(minHeight = 44.dp)
                                .padding(horizontal = 6.dp)
                                .testTag("reg_country_picker_btn"),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = matchedCountry?.flagEmoji ?: "\uD83C\uDF0D",
                                fontSize = 18.sp
                            )
                            Icon(
                                imageVector = Icons.Filled.ArrowDropDown,
                                contentDescription = reg.selectCountryTitle,
                                tint = Color(0xFF1E293B),
                                modifier = Modifier.size(18.dp)
                            )
                        }

                        Spacer(Modifier.width(6.dp))

                        Box(
                            modifier = Modifier
                                .width(58.dp)
                                .defaultMinSize(minHeight = 40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFF8FAFC))
                                .padding(horizontal = 6.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (countryDialCode.isEmpty()) {
                                Text(
                                    text = "+...",
                                    color = Color(0xFF64748B),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            BasicTextField(
                                value = countryDialCode,
                                onValueChange = onCountryDialCodeChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color(0xFF0F172A),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                cursorBrush = SolidColor(Color(0xFF1D63FF)),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_country_code_input")
                            )
                        }

                        Spacer(Modifier.width(8.dp))
                        Box(
                            modifier = Modifier
                                .width(1.dp)
                                .height(26.dp)
                                .background(Color(0xFFCBD5E1))
                        )
                        Spacer(Modifier.width(10.dp))

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .defaultMinSize(minHeight = 44.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (regMobilePhone.isEmpty()) {
                                Text(
                                    text = reg.mobileNumberHint,
                                    color = Color(0xFF475569),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = regMobilePhone,
                                onValueChange = onMobilePhoneChange,
                                singleLine = true,
                                textStyle = TextStyle(
                                    color = Color(0xFF0F172A),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                cursorBrush = SolidColor(Color(0xFF1D63FF)),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("reg_phone_input")
                            )
                        }
                    }
                }
            }

            // 3. New PIN (4-6 numeric digits + eye toggle)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                RegistrationPillTextField(
                    value = regPin,
                    onValueChange = onPinChange,
                    placeholder = reg.newPinHint,
                    leadingIcon = Icons.Filled.Lock,
                    leadingTint = Color(0xFF1D63FF),
                    keyboardType = KeyboardType.NumberPassword,
                    visualTransformation = if (showRegPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingAction = {
                        IconButton(
                            onClick = onToggleShowPin,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reg_pin_eye_btn")
                        ) {
                            Icon(
                                imageVector = if (showRegPin) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = if (showRegPin) reg.hidePinCd else reg.showPinCd,
                                tint = Color(0xFF1E293B)
                            )
                        }
                    },
                    fieldModifier = Modifier.testTag("reg_pin_input")
                )
                if (regPin.isNotEmpty() && regPin.length !in 4..6) {
                    Text(
                        text = reg.pinLengthRuleError,
                        color = Color(0xFFFCA5A5),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }

            // 4. Confirm PIN (4-6 numeric digits + eye toggle)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                RegistrationPillTextField(
                    value = regConfirmPin,
                    onValueChange = onConfirmPinChange,
                    placeholder = reg.confirmPinHint,
                    leadingIcon = Icons.Filled.Lock,
                    leadingTint = Color(0xFF1D63FF),
                    keyboardType = KeyboardType.NumberPassword,
                    visualTransformation = if (showRegConfirmPin) VisualTransformation.None else PasswordVisualTransformation(),
                    trailingAction = {
                        IconButton(
                            onClick = onToggleShowConfirmPin,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("reg_confirm_pin_eye_btn")
                        ) {
                            Icon(
                                imageVector = if (showRegConfirmPin) Icons.Filled.Visibility else Icons.Filled.VisibilityOff,
                                contentDescription = if (showRegConfirmPin) reg.hidePinCd else reg.showPinCd,
                                tint = Color(0xFF1E293B)
                            )
                        }
                    },
                    fieldModifier = Modifier.testTag("reg_confirm_pin_input")
                )
                if (regConfirmPin.isNotEmpty() && regPin != regConfirmPin) {
                    Text(
                        text = reg.pinMismatchError,
                        color = Color(0xFFFCA5A5),
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }

            // 4b. Multi-Channel OTP Delivery Selector (country & owner rules enforced)
            OtpDeliveryChannelSelectorCard(
                reg = reg,
                otpUiState = otpUiState,
                onSelectChannel = onSelectOtpChannel
            )

            // 5. Glowing Royal-Blue 5-Digit Verification Code Box
            FiveDigitOtpVerificationBox(
                reg = reg,
                otpUiState = otpUiState,
                otpCode = otpCode,
                onOtpCodeChange = onOtpCodeChange,
                onRequestOtp = onRequestOtp
            )

            // Honest inline status or validation alert banner
            val activeAlert = localValidationError ?: otpUiState.statusMessage
            val isAlertError = localValidationError != null || otpUiState.isError
            if (!activeAlert.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isAlertError) Color(0xFF7F1D1D).copy(alpha = 0.85f) else Color(0xFF064E3B).copy(alpha = 0.85f),
                    border = BorderStroke(
                        1.dp,
                        if (isAlertError) Color(0xFFF87171) else Color(0xFF34D399)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_otp_status_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = if (isAlertError) Icons.Filled.Warning else Icons.Filled.CheckCircle,
                            contentDescription = null,
                            tint = if (isAlertError) Color(0xFFFECACA) else Color(0xFF6EE7B7),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = activeAlert,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Bright Emerald Green Primary Registration Submit Button
            val greenSubmitBrush = Brush.horizontalGradient(
                listOf(Color(0xFF15803D), Color(0xFF22C55E), Color(0xFF4ADE80))
            )
            Surface(
                onClick = onSubmit,
                enabled = !otpUiState.isSubmitting,
                shape = RoundedCornerShape(50),
                color = Color.Transparent,
                border = BorderStroke(1.dp, Color(0xFFBBF7D0).copy(alpha = 0.85f)),
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 52.dp)
                    .testTag("reg_submit_btn")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(greenSubmitBrush)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    if (otpUiState.isSubmitting) {
                        CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                    }
                    Text(
                        text = reg.completeRegistrationBtn,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .border(1.5.dp, Color.White, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            // "OR" Divider
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color(0xFF38BDF8).copy(alpha = 0.35f)
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0xFF0A143A),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    Text(
                        text = reg.orDivider,
                        color = Color.White,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                    )
                }
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = Color(0xFF38BDF8).copy(alpha = 0.35f)
                )
            }

            // White Official Google Sign-In Button
            Button(
                onClick = onGoogleCredentialRegister,
                enabled = !isSigningInWithGoogle && googleSignInAvailable,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.2.dp, Color(0xFF7DD3FC)),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color.White,
                    contentColor = Color(0xFF0F172A),
                    disabledContainerColor = Color.White.copy(alpha = 0.85f),
                    disabledContentColor = Color(0xFF475569)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 50.dp)
                    .testTag("firebase_google_signin_btn")
            ) {
                if (isSigningInWithGoogle) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(reg.verifyingGoogleLabel)
                } else {
                    GoogleLogoBadge(size = 24.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = reg.registerWithGoogleBtn,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (!googleFeedbackMessage.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF1E293B).copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, Color(0xFF60A5FA).copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("reg_google_feedback_banner")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Filled.Info,
                            contentDescription = null,
                            tint = Color(0xFF93C5FD),
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = googleFeedbackMessage,
                            color = Color.White,
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            // Channel Relation Expandable Accordion Pill
            Surface(
                onClick = onToggleChannelRelationInfo,
                shape = RoundedCornerShape(18.dp),
                color = Color(0xFF0E1B4D).copy(alpha = 0.92f),
                border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("reg_channel_relation_toggle")
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0xFF1D4ED8).copy(alpha = 0.65f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = null,
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = reg.channelRelationTitle,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Icon(
                            imageVector = if (showChannelRelationInfo) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore,
                            contentDescription = null,
                            tint = Color.White
                        )
                    }
                    AnimatedVisibility(visible = showChannelRelationInfo) {
                        Text(
                            text = reg.channelRelationBody,
                            color = Color(0xFFBAE6FD),
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(top = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FiveDigitOtpVerificationBox(
    reg: RegistrationUiStrings,
    otpUiState: MobileOtpUiState,
    otpCode: String,
    onOtpCodeChange: (String) -> Unit,
    onRequestOtp: () -> Unit
) {
    val otpCardBrush = Brush.verticalGradient(
        listOf(Color(0xFF2563EB), Color(0xFF1E40AF))
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.3.dp, Color(0xFF7DD3FC).copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reg_otp_section")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(otpCardBrush)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(22.dp)
                )
                Text(
                    text = reg.otpSectionTitle,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                val cooldown = otpUiState.resendCooldownSeconds
                val canSend = !otpUiState.isSendingOtp && cooldown <= 0
                Surface(
                    onClick = onRequestOtp,
                    enabled = canSend,
                    shape = RoundedCornerShape(50),
                    color = if (canSend) Color.White else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier
                        .defaultMinSize(minHeight = 36.dp)
                        .testTag("reg_send_otp_btn")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (otpUiState.isSendingOtp) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                color = Color(0xFF1D4ED8),
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = when {
                                cooldown > 0 -> String.format(reg.resendCooldownFormat, cooldown)
                                otpUiState.otpSent -> reg.resendOtpButton
                                else -> reg.sendOtpButton
                            },
                            color = Color(0xFF1E3A8A),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            // 5 White Square Digit Boxes layered seamlessly under an accessible 5-digit BasicTextField
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 50.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (index in 0 until 5) {
                            val digitChar = otpCode.getOrNull(index)?.toString().orEmpty()
                            val isActiveSlot = otpCode.length == index || (otpCode.length == 5 && index == 4)
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(
                                    width = if (isActiveSlot) 2.dp else 1.dp,
                                    color = if (isActiveSlot) Color(0xFF38BDF8) else Color(0xFFE2E8F0)
                                ),
                                shadowElevation = 2.dp,
                                modifier = Modifier
                                    .size(width = 44.dp, height = 46.dp)
                                    .testTag("reg_otp_box_$index")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = digitChar,
                                        color = Color(0xFF0F172A),
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    BasicTextField(
                        value = otpCode,
                        onValueChange = onOtpCodeChange,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        textStyle = TextStyle(color = Color.Transparent, fontSize = 1.sp),
                        cursorBrush = SolidColor(Color.Transparent),
                        modifier = Modifier
                            .matchParentSize()
                            .alpha(0.02f)
                            .testTag("reg_otp_input")
                    )
                }
            }

            Text(
                text = reg.otpAutoReadSubtitle,
                color = Color(0xFFDBEAFE),
                fontSize = 11.5.sp,
                lineHeight = 15.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun OfficialGoogleAccountSelectionCard(
    reg: RegistrationUiStrings,
    verifiedGoogleAccounts: List<UserEntity>,
    selectedAccountId: String,
    onSelectAccountId: (String) -> Unit,
    isSigningInWithGoogle: Boolean,
    googleSignInAvailable: Boolean,
    onOpenAddOrCreateGoogleAccount: () -> Unit,
    onConfirmGoogleSignIn: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, Color(0xFF7DD3FC)),
        shadowElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("google_picker_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GoogleLogoBadge(size = 38.dp)

            Text(
                text = reg.googleCardTitle,
                color = Color(0xFF0F172A),
                fontSize = 17.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center
            )
            Text(
                text = reg.googleCardSubtitle,
                color = Color(0xFF475569),
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center
            )

            HorizontalDivider(color = Color(0xFFE2E8F0))

            if (verifiedGoogleAccounts.isNotEmpty()) {
                Text(
                    text = reg.verifiedGoogleChipHint,
                    color = Color(0xFF334155),
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.fillMaxWidth()
                )
                verifiedGoogleAccounts.forEach { acc ->
                    val isSelected = acc.id == selectedAccountId || (selectedAccountId.isBlank() && acc == verifiedGoogleAccounts.first())
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                onSelectAccountId(acc.id)
                                onConfirmGoogleSignIn()
                            }
                            .defaultMinSize(minHeight = 48.dp)
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ChannelAvatar(
                            name = acc.displayName.ifBlank { acc.email },
                            avatarUri = acc.avatarUri,
                            size = 34.dp
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = acc.displayName,
                                    color = Color(0xFF0F172A),
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified",
                                    tint = Color(0xFF16A34A),
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = acc.email,
                                color = Color(0xFF475569),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        RadioButton(
                            selected = isSelected,
                            onClick = {
                                onSelectAccountId(acc.id)
                                onConfirmGoogleSignIn()
                            }
                        )
                    }
                    HorizontalDivider(color = Color(0xFFF1F5F9))
                }
            }

            // "Use Another / Add or Create Official Google Account" row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(enabled = !isSigningInWithGoogle && googleSignInAvailable) {
                        onOpenAddOrCreateGoogleAccount()
                    }
                    .defaultMinSize(minHeight = 48.dp)
                    .padding(horizontal = 6.dp, vertical = 6.dp)
                    .testTag("reg_add_create_google_btn"),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFE2E8F0)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Person,
                        contentDescription = null,
                        tint = Color(0xFF475569),
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = reg.useAnotherGoogleAccount,
                    color = Color(0xFF1E293B),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = Color(0xFF64748B)
                )
            }

            // Bright Blue Official Google Credential Selector Button
            Button(
                onClick = onConfirmGoogleSignIn,
                enabled = !isSigningInWithGoogle && googleSignInAvailable,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1D63FF),
                    contentColor = Color.White
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp)
                    .testTag("reg_google_card_select_btn")
            ) {
                if (isSigningInWithGoogle) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(reg.verifyingGoogleLabel, fontWeight = FontWeight.Bold)
                } else {
                    Text(
                        text = reg.googleSelectActionBtn,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
            }
        }
    }
}

@Composable
private fun SmartSecureGuaranteeCard(reg: RegistrationUiStrings) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 18.dp)
            .testTag("reg_smart_secure_card"),
        contentAlignment = Alignment.TopCenter
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color.Transparent,
            border = BorderStroke(1.8.dp, Color(0xFF22C55E)),
            shadowElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFFF0FDF4), Color(0xFFDCFCE7))
                        )
                    )
                    .padding(top = 30.dp, bottom = 14.dp, start = 14.dp, end = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = reg.smartSecureTitle,
                    color = Color(0xFF15803D),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = reg.smartSecureBody,
                    color = Color(0xFF1E293B),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center
                )
            }
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(
                    Brush.linearGradient(
                        listOf(Color(0xFF22C55E), Color(0xFF15803D))
                    )
                )
                .border(2.5.dp, Color.White, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = reg.smartSecureTitle,
                tint = Color.White,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}

@Composable
private fun RegistrationHeroHeadlineBanner(headline: String) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color.Transparent,
        border = BorderStroke(1.2.dp, Color(0xFFC084FC).copy(alpha = 0.85f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("reg_hero_headline_banner")
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color(0xFF3B82F6), Color(0xFF7C3AED), Color(0xFF9333EA))
                    )
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = headline,
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.ExtraBold,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RegistrationSixStepJourneyBar(reg: RegistrationUiStrings) {
    val steps = remember(reg) {
        listOf(
            Triple("1", reg.step1Title, reg.step1Body),
            Triple("2", reg.step2Title, reg.step2Body),
            Triple("3", reg.step3Title, reg.step3Body),
            Triple("4", reg.step4Title, reg.step4Body),
            Triple("5", reg.step5Title, reg.step5Body),
            Triple("6", reg.step6Title, reg.step6Body)
        )
    }
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF0A143A).copy(alpha = 0.78f),
        border = BorderStroke(1.2.dp, Color(0xFF38BDF8).copy(alpha = 0.65f)),
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .testTag("reg_journey_steps_bar")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Groups,
                    contentDescription = null,
                    tint = Color(0xFF7DD3FC),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = reg.journeySectionTitle,
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(steps, key = { it.first }) { (num, title, body) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFF7DD3FC)),
                        modifier = Modifier
                            .width(128.dp)
                            .testTag("reg_journey_step_$num")
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF1D63FF)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = num,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Text(
                                text = title,
                                color = Color(0xFF0F172A),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = body,
                                color = Color(0xFF475569),
                                fontSize = 10.sp,
                                textAlign = TextAlign.Center,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OtpDeliveryChannelSelectorCard(
    reg: RegistrationUiStrings,
    otpUiState: MobileOtpUiState,
    onSelectChannel: (OtpDeliveryChannel) -> Unit
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFF062C2B).copy(alpha = 0.88f),
        border = BorderStroke(1.3.dp, Color(0xFF22C55E).copy(alpha = 0.78f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reg_otp_channel_selector")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = Color(0xFF4ADE80),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = reg.channelSelectorTitle,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (otpUiState.availableChannels.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF7F1D1D).copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = reg.channelDisabledError,
                        color = Color.White,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            } else {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(otpUiState.availableChannels, key = { it.id }) { channel ->
                        val selected = otpUiState.selectedChannel == channel
                        val isPrimary = otpUiState.primaryChannel == channel
                        val (headerColor, iconVector, titleText, descText) = when (channel) {
                            OtpDeliveryChannel.SMS -> OtpChannelQuadruple(
                                Color(0xFF1D4ED8),
                                Icons.Filled.Sms,
                                reg.channelSmsTitle,
                                reg.channelSmsDesc
                            )
                            OtpDeliveryChannel.WHATSAPP -> OtpChannelQuadruple(
                                Color(0xFF15803D),
                                Icons.Filled.Chat,
                                reg.channelWhatsappTitle,
                                reg.channelWhatsappDesc
                            )
                            OtpDeliveryChannel.CALL -> OtpChannelQuadruple(
                                Color(0xFFC2410C),
                                Icons.Filled.Call,
                                reg.channelCallTitle,
                                reg.channelCallDesc
                            )
                            OtpDeliveryChannel.EMAIL -> OtpChannelQuadruple(
                                Color(0xFF9333EA),
                                Icons.Filled.Email,
                                reg.channelEmailTitle,
                                reg.channelEmailDesc
                            )
                        }
                        Surface(
                            onClick = { onSelectChannel(channel) },
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) Color.White else Color(0xFFF1F5F9),
                            border = BorderStroke(
                                width = if (selected) 2.2.dp else 1.dp,
                                color = if (selected) Color(0xFFFACC15) else headerColor.copy(alpha = 0.45f)
                            ),
                            shadowElevation = if (selected) 6.dp else 1.dp,
                            modifier = Modifier
                                .width(136.dp)
                                .defaultMinSize(minHeight = 96.dp)
                                .testTag("reg_channel_card_${channel.id}")
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(headerColor)
                                        .padding(horizontal = 8.dp, vertical = 5.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = titleText,
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Column(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = iconVector,
                                        contentDescription = titleText,
                                        tint = headerColor,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Text(
                                        text = descText,
                                        color = Color(0xFF1E293B),
                                        fontSize = 10.sp,
                                        lineHeight = 13.sp,
                                        textAlign = TextAlign.Center,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isPrimary) {
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = headerColor
                                        ) {
                                            Text(
                                                text = reg.channelPrimaryBadge,
                                                color = Color.White,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = Color(0xFFFACC15),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF15803D),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = reg.channelSelectorFooterHint,
                        color = Color(0xFF0F172A),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

private data class OtpChannelQuadruple<A, B, C, D>(
    val first: A,
    val second: B,
    val third: C,
    val fourth: D
)

@Composable
private fun RegistrationSpecialBenefitsCard(reg: RegistrationUiStrings) {
    val benefits = remember(reg.benefitsListCsv) {
        reg.benefitsListCsv.split("|").map { it.trim() }.filter { it.isNotBlank() }
    }
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFF1E104E).copy(alpha = 0.92f),
        border = BorderStroke(1.3.dp, Color(0xFFC084FC).copy(alpha = 0.72f)),
        shadowElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reg_special_benefits_card")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = Color(0xFFFACC15),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = reg.benefitsTitle,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
            benefits.forEach { bullet ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = Color(0xFF4ADE80),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = bullet,
                        color = Color(0xFFE0E7FF),
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun GlobalPlatformFooterBar(footerText: String) {
    Surface(
        shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp),
        color = Color(0xFF040922).copy(alpha = 0.94f),
        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reg_global_footer")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Filled.Language,
                contentDescription = null,
                tint = Color(0xFF38BDF8),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                text = footerText,
                color = Color(0xFFE0E7FF),
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun RegistrationPillTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    leadingIcon: ImageVector,
    leadingTint: Color,
    keyboardType: KeyboardType,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    trailingAction: (@Composable () -> Unit)? = null,
    fieldModifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = Color.White,
        border = BorderStroke(1.5.dp, Color(0xFFCBD5E1)),
        shadowElevation = 3.dp,
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 52.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    start = 14.dp,
                    end = if (trailingAction != null) 4.dp else 14.dp,
                    top = 4.dp,
                    bottom = 4.dp
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = leadingTint,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .defaultMinSize(minHeight = 42.dp),
                contentAlignment = Alignment.CenterStart
            ) {
                if (value.isEmpty()) {
                    Text(
                        text = placeholder,
                        color = Color(0xFF475569),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = Color(0xFF0F172A),
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    visualTransformation = visualTransformation,
                    keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                    cursorBrush = SolidColor(Color(0xFF1D63FF)),
                    modifier = fieldModifier.fillMaxWidth()
                )
            }
            if (trailingAction != null) {
                trailingAction()
            }
        }
    }
}

@Composable
private fun CountryDialCodePickerDialog(
    language: AppLanguage,
    reg: RegistrationUiStrings,
    selectedDialCode: String,
    onDismiss: () -> Unit,
    onSelectCountry: (CountryDialCodeEntry) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val filteredCountries = remember(searchQuery) {
        CountryDialCodeCatalog.search(searchQuery)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = reg.selectCountryTitle,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(reg.searchCountryHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("country_picker_search_input")
                )
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(filteredCountries, key = { it.isoCode }) { entry ->
                        val isCurrent = CountryDialCodeCatalog.normalizeDialCodeOrNull(selectedDialCode) == entry.dialCode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectCountry(entry) }
                                .testTag("country_item_${entry.isoCode}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(entry.flagEmoji, fontSize = 20.sp)
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.localizedName(language.code),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (language == AppLanguage.ENGLISH) {
                                            entry.isoCode
                                        } else {
                                            "${entry.nameEn} (${entry.isoCode})"
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text(
                                    text = entry.dialCode,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(reg.closeButton)
            }
        }
    )
}
