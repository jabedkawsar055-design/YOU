package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.auth.OtpChannelPolicyResolver
import com.example.auth.OtpDeliveryChannel
import com.example.auth.OtpDeliveryStatus
import com.example.data.local.AuthGovernanceConfigEntity
import com.example.data.local.AuthOtpDeliveryLogEntity
import com.example.data.local.CountryAuthRuleEntity
import com.example.data.repository.AuthUsageCostReport
import com.example.localization.RegistrationUiStrings
import com.example.model.AppLanguage
import com.example.ui.theme.*
import com.example.ui.viewmodel.TuboxViewModel
import com.example.util.CountryDialCodeCatalog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class OwnerAuthSubTabItem(
    val index: Int,
    val title: String,
    val icon: ImageVector,
    val accent: Color
)

@Composable
fun OwnerRegistrationAuthScreen(
    vm: TuboxViewModel,
    reg: RegistrationUiStrings,
    language: AppLanguage
) {
    val isBn = language == AppLanguage.BENGALI
    val governance by vm.authGovernanceConfig.collectAsStateWithLifecycle()
    val countryRules by vm.countryAuthRules.collectAsStateWithLifecycle()
    val deliveryLogs by vm.authOtpDeliveryLogs.collectAsStateWithLifecycle()
    val usageReport by vm.authUsageCostReport.collectAsStateWithLifecycle()

    var selectedSubTab by remember { mutableIntStateOf(0) }
    var draft by remember(governance) { mutableStateOf(governance) }
    var saveFeedback by remember { mutableStateOf<String?>(null) }

    val subTabs = remember(reg) {
        listOf(
            OwnerAuthSubTabItem(0, reg.ownerTabAll, Icons.Filled.Tune, OwnerCyanNeon),
            OwnerAuthSubTabItem(1, reg.ownerTabSms, Icons.Filled.Sms, Color(0xFF38BDF8)),
            OwnerAuthSubTabItem(2, reg.ownerTabWhatsapp, Icons.Filled.Chat, OwnerGreenActive),
            OwnerAuthSubTabItem(3, reg.ownerTabCall, Icons.Filled.Call, Color(0xFFFB923C)),
            OwnerAuthSubTabItem(4, reg.ownerTabEmail, Icons.Filled.Email, Color(0xFFE879F9)),
            OwnerAuthSubTabItem(5, reg.ownerTabCountries, Icons.Filled.Public, Color(0xFFFACC15)),
            OwnerAuthSubTabItem(6, reg.ownerTabReports, Icons.Filled.Assessment, OwnerGreenActive)
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(OwnerNavyBg)
            .padding(12.dp)
            .testTag("owner_registration_auth_screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Cosmic Owner Control Panel Header
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Transparent,
            border = BorderStroke(1.2.dp, OwnerPurpleNeon.copy(alpha = 0.75f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.horizontalGradient(
                            listOf(Color(0xFF0F172A), Color(0xFF1E1B4B), Color(0xFF0F172A))
                        )
                    )
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.VerifiedUser,
                    contentDescription = null,
                    tint = OwnerCyanNeon,
                    modifier = Modifier.size(28.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = reg.ownerPanelHeaderTitle,
                        color = OwnerTextPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isBn) {
                            "SMS, WhatsApp, কল, ইমেইল, দেশভিত্তিক নিয়ম ও খরচ সম্পূর্ণ নিয়ন্ত্রণ করুন"
                        } else {
                            "Control SMS, WhatsApp, Voice Call, Email, Country Rules & Real Usage Cost"
                        },
                        color = OwnerTextMuted,
                        fontSize = 11.5.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        saveFeedback?.let { msg ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OwnerGreenActive.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, OwnerGreenActive),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = OwnerGreenActive, modifier = Modifier.size(18.dp))
                    Text(msg, color = OwnerTextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = { saveFeedback = null }) { Text(reg.closeButton) }
                }
            }
        }

        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
            val isWide = maxWidth >= 640.dp
            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = OwnerNavySidebar,
                        border = BorderStroke(1.dp, OwnerBorderBlue),
                        modifier = Modifier
                            .width(210.dp)
                            .fillMaxHeight()
                    ) {
                        LazyColumn(
                            contentPadding = PaddingValues(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            itemsIndexed(subTabs, key = { _, it -> it.index }) { _, tab ->
                                val selected = selectedSubTab == tab.index
                                Surface(
                                    onClick = { selectedSubTab = tab.index },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) tab.accent.copy(alpha = 0.22f) else Color.Transparent,
                                    border = if (selected) BorderStroke(1.dp, tab.accent) else null,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = 46.dp)
                                        .testTag("owner_auth_subtab_${tab.index}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(tab.icon, contentDescription = tab.title, tint = tab.accent, modifier = Modifier.size(18.dp))
                                        Text(
                                            text = tab.title,
                                            color = if (selected) Color.White else OwnerTextPrimary,
                                            fontSize = 12.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        OwnerAuthSubSectionBody(
                            selectedSubTab = selectedSubTab,
                            vm = vm,
                            reg = reg,
                            language = language,
                            isBn = isBn,
                            draft = draft,
                            onDraftChange = { draft = it },
                            countryRules = countryRules,
                            deliveryLogs = deliveryLogs,
                            usageReport = usageReport,
                            onSaveConfig = {
                                vm.ownerUpdateAuthGovernanceConfig(draft)
                                saveFeedback = reg.ownerSettingsSavedMsg
                            }
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        itemsIndexed(subTabs, key = { _, it -> it.index }) { _, tab ->
                            FilterChip(
                                selected = selectedSubTab == tab.index,
                                onClick = { selectedSubTab = tab.index },
                                leadingIcon = {
                                    Icon(tab.icon, contentDescription = null, tint = tab.accent, modifier = Modifier.size(16.dp))
                                },
                                label = { Text(tab.title, maxLines = 1) },
                                modifier = Modifier.testTag("owner_auth_subtab_${tab.index}")
                            )
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        OwnerAuthSubSectionBody(
                            selectedSubTab = selectedSubTab,
                            vm = vm,
                            reg = reg,
                            language = language,
                            isBn = isBn,
                            draft = draft,
                            onDraftChange = { draft = it },
                            countryRules = countryRules,
                            deliveryLogs = deliveryLogs,
                            usageReport = usageReport,
                            onSaveConfig = {
                                vm.ownerUpdateAuthGovernanceConfig(draft)
                                saveFeedback = reg.ownerSettingsSavedMsg
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OwnerAuthSubSectionBody(
    selectedSubTab: Int,
    vm: TuboxViewModel,
    reg: RegistrationUiStrings,
    language: AppLanguage,
    isBn: Boolean,
    draft: AuthGovernanceConfigEntity,
    onDraftChange: (AuthGovernanceConfigEntity) -> Unit,
    countryRules: List<CountryAuthRuleEntity>,
    deliveryLogs: List<AuthOtpDeliveryLogEntity>,
    usageReport: AuthUsageCostReport,
    onSaveConfig: () -> Unit
) {
    when (selectedSubTab) {
        0 -> OwnerAllAuthControlsTab(reg, isBn, draft, onDraftChange, onSaveConfig)
        1 -> OwnerSmsOtpSettingsTab(vm, reg, isBn, draft, onDraftChange, usageReport, onSaveConfig)
        2 -> OwnerWhatsappOtpSettingsTab(vm, reg, isBn, draft, onDraftChange, usageReport, onSaveConfig)
        3 -> OwnerCallOtpSettingsTab(vm, reg, isBn, draft, onDraftChange, usageReport, onSaveConfig)
        4 -> OwnerEmailOtpSettingsTab(vm, reg, isBn, draft, onDraftChange, usageReport, onSaveConfig)
        5 -> OwnerCountryRulesTab(vm, reg, language, isBn, draft, countryRules)
        else -> OwnerAuthUsageReportsTab(isBn, usageReport, deliveryLogs)
    }
}

@Composable
private fun OwnerAllAuthControlsTab(
    reg: RegistrationUiStrings,
    isBn: Boolean,
    draft: AuthGovernanceConfigEntity,
    onDraftChange: (AuthGovernanceConfigEntity) -> Unit,
    onSaveConfig: () -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        item {
            OwnerAuthSectionCard(title = reg.ownerTabAll, accent = OwnerCyanNeon) {
                OwnerAuthSwitchRow(
                    title = if (isBn) "SMS OTP চালু / বন্ধ" else "SMS OTP Enabled",
                    checked = draft.smsEnabled,
                    tag = "owner_toggle_sms",
                    onCheckedChange = { onDraftChange(draft.copy(smsEnabled = it)) }
                )
                OwnerAuthSwitchRow(
                    title = if (isBn) "WhatsApp OTP চালু / বন্ধ" else "WhatsApp OTP Enabled",
                    checked = draft.whatsappEnabled,
                    tag = "owner_toggle_whatsapp",
                    onCheckedChange = { onDraftChange(draft.copy(whatsappEnabled = it)) }
                )
                OwnerAuthSwitchRow(
                    title = if (isBn) "ফোন কল (Voice Call) OTP চালু / বন্ধ" else "Voice Call OTP Enabled",
                    checked = draft.voiceCallEnabled,
                    tag = "owner_toggle_call",
                    onCheckedChange = { onDraftChange(draft.copy(voiceCallEnabled = it)) }
                )
                OwnerAuthSwitchRow(
                    title = if (isBn) "ইমেইল যাচাই OTP (শুধুমাত্র যাচাইকৃত ইমেইলে)" else "Email OTP (Verified Email Only)",
                    checked = draft.emailOtpEnabled,
                    tag = "owner_toggle_email",
                    onCheckedChange = { onDraftChange(draft.copy(emailOtpEnabled = it)) }
                )
                HorizontalDivider(color = OwnerBorderBlue)
                OwnerAuthSwitchRow(
                    title = if (isBn) "নতুন ডিভাইস / সন্দেহজনক সাইন-ইনে বাধ্যতামূলক OTP" else "Require 5-Digit OTP on New Device Sign-In",
                    checked = draft.requireOtpOnNewDeviceSignIn,
                    tag = "owner_toggle_new_device_otp",
                    onCheckedChange = { onDraftChange(draft.copy(requireOtpOnNewDeviceSignIn = it)) }
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OwnerAuthIntField(
                        label = if (isBn) "OTP মেয়াদ (মিনিট)" else "Expiry (min)",
                        value = draft.otpExpiryMinutes,
                        modifier = Modifier.weight(1f),
                        tag = "owner_otp_expiry_input",
                        onValueChange = { v -> onDraftChange(draft.copy(otpExpiryMinutes = v.coerceIn(1, 30))) }
                    )
                    OwnerAuthIntField(
                        label = if (isBn) "রিসেন্ড বিরতি (সেকেন্ড)" else "Cooldown (sec)",
                        value = draft.resendCooldownSeconds,
                        modifier = Modifier.weight(1f),
                        tag = "owner_otp_cooldown_input",
                        onValueChange = { v -> onDraftChange(draft.copy(resendCooldownSeconds = v.coerceIn(15, 300))) }
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OwnerAuthIntField(
                        label = if (isBn) "দৈনিক সীমা (প্রতি নম্বর)" else "Daily Limit / Number",
                        value = draft.dailyOtpLimitPerNumber,
                        modifier = Modifier.weight(1f),
                        tag = "owner_otp_daily_limit_input",
                        onValueChange = { v -> onDraftChange(draft.copy(dailyOtpLimitPerNumber = v.coerceIn(1, 50))) }
                    )
                    OwnerAuthIntField(
                        label = if (isBn) "ভুল PIN সীমা (সতর্কতা)" else "Suspicious PIN Threshold",
                        value = draft.suspiciousAttemptThreshold,
                        modifier = Modifier.weight(1f),
                        tag = "owner_suspicious_threshold_input",
                        onValueChange = { v -> onDraftChange(draft.copy(suspiciousAttemptThreshold = v.coerceIn(1, 10))) }
                    )
                }
                OwnerSaveButton(label = reg.ownerSaveSettingsBtn, onClick = onSaveConfig)
            }
        }
        item {
            OwnerAuthSectionCard(
                title = if (isBn) "নিরাপত্তা ও সার্ভার গোপন চাবি নির্দেশনা" else "Server Secrets Policy",
                accent = OwnerGreenActive
            ) {
                Text(
                    text = if (isBn) {
                        "Twilio Auth Token, WhatsApp Cloud Token ও SMTP পাসওয়ার্ড শুধুমাত্র সার্ভার-সাইড Firebase Secrets / .env ফাইলে নিরাপদ থাকে — অ্যাপ UI বা ডেটাবেজে কখনো সংরক্ষণ হয় না।"
                    } else {
                        "Gateway tokens (Twilio, WhatsApp Cloud, SMTP passwords) remain strictly server-side in Cloud Functions Secrets / .env and are never stored in Firestore or client state."
                    },
                    color = OwnerTextMuted,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun OwnerSmsOtpSettingsTab(
    vm: TuboxViewModel,
    reg: RegistrationUiStrings,
    isBn: Boolean,
    draft: AuthGovernanceConfigEntity,
    onDraftChange: (AuthGovernanceConfigEntity) -> Unit,
    report: AuthUsageCostReport,
    onSaveConfig: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            OwnerAuthSectionCard(title = reg.ownerTabSms, accent = Color(0xFF38BDF8)) {
                OwnerAuthSwitchRow(
                    title = if (isBn) "SMS OTP চালু" else "Enable SMS OTP",
                    checked = draft.smsEnabled,
                    onCheckedChange = { onDraftChange(draft.copy(smsEnabled = it)) }
                )
                OutlinedTextField(
                    value = draft.smsProviderName,
                    onValueChange = { onDraftChange(draft.copy(smsProviderName = it)) },
                    label = { Text(if (isBn) "প্রোভাইডার (যেমন: TWILIO / FIREBASE_FUNCTIONS)" else "Provider Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.smsGatewayEndpoint,
                    onValueChange = { onDraftChange(draft.copy(smsGatewayEndpoint = it)) },
                    label = { Text(if (isBn) "সার্ভার HTTPS রিলে URL (টোকেন নয়)" else "HTTPS Relay Endpoint URL (no secret)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.smsSenderId,
                        onValueChange = { onDraftChange(draft.copy(smsSenderId = it)) },
                        label = { Text(if (isBn) "সেন্ডার আইডি" else "Sender ID") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerAuthDoubleField(
                        label = if (isBn) "প্রতি SMS খরচ ($)" else "Unit Cost ($)",
                        value = draft.smsUnitCostUsd,
                        modifier = Modifier.weight(1f),
                        onValueChange = { onDraftChange(draft.copy(smsUnitCostUsd = it)) }
                    )
                }
                Text(
                    text = if (isBn) {
                        "প্রেরিত: ${report.smsSent} • ব্যর্থ/কনফিগারহীন: ${report.smsFailed} • মোট আনুমানিক খরচ: $${formatUsd(report.smsCostUsd)}"
                    } else {
                        "Sent: ${report.smsSent} • Failed: ${report.smsFailed} • Total Cost: $${formatUsd(report.smsCostUsd)}"
                    },
                    color = OwnerCyanNeon,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                OwnerSaveButton(label = reg.ownerSaveSettingsBtn, onClick = onSaveConfig)
            }
        }
        item {
            OwnerTestOtpDispatchCard(
                vm = vm,
                reg = reg,
                isBn = isBn,
                channel = OtpDeliveryChannel.SMS,
                defaultPlaceholder = "01712345678",
                isEmail = false
            )
        }
    }
}

@Composable
private fun OwnerWhatsappOtpSettingsTab(
    vm: TuboxViewModel,
    reg: RegistrationUiStrings,
    isBn: Boolean,
    draft: AuthGovernanceConfigEntity,
    onDraftChange: (AuthGovernanceConfigEntity) -> Unit,
    report: AuthUsageCostReport,
    onSaveConfig: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            OwnerAuthSectionCard(title = reg.ownerTabWhatsapp, accent = OwnerGreenActive) {
                OwnerAuthSwitchRow(
                    title = if (isBn) "WhatsApp Business OTP চালু" else "Enable WhatsApp OTP",
                    checked = draft.whatsappEnabled,
                    onCheckedChange = { onDraftChange(draft.copy(whatsappEnabled = it)) }
                )
                OutlinedTextField(
                    value = draft.whatsappProviderName,
                    onValueChange = { onDraftChange(draft.copy(whatsappProviderName = it)) },
                    label = { Text(if (isBn) "প্রোভাইডার" else "WhatsApp Provider") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.whatsappBusinessEndpoint,
                    onValueChange = { onDraftChange(draft.copy(whatsappBusinessEndpoint = it)) },
                    label = { Text(if (isBn) "Business API রিলে URL" else "WhatsApp Business Endpoint URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.whatsappTemplateName,
                    onValueChange = { onDraftChange(draft.copy(whatsappTemplateName = it)) },
                    label = { Text(if (isBn) "অনুমোদিত টেমপ্লেট নাম" else "Approved Template Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.whatsappTemplateBody,
                    onValueChange = { onDraftChange(draft.copy(whatsappTemplateBody = it)) },
                    label = { Text(if (isBn) "বার্তা টেমপ্লেট ({{1}} = ৫ সংখ্যার কোড)" else "Message Template ({{1}} = 5-digit code)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.whatsappSupportedCountriesCsv,
                        onValueChange = { onDraftChange(draft.copy(whatsappSupportedCountriesCsv = it)) },
                        label = { Text(if (isBn) "সমর্থিত দেশ (ISO বা ALL)" else "Supported Countries CSV") },
                        singleLine = true,
                        modifier = Modifier.weight(1.4f)
                    )
                    OwnerAuthDoubleField(
                        label = if (isBn) "প্রতি মেসেজ ($)" else "Unit Cost ($)",
                        value = draft.whatsappUnitCostUsd,
                        modifier = Modifier.weight(1f),
                        onValueChange = { onDraftChange(draft.copy(whatsappUnitCostUsd = it)) }
                    )
                }
                Text(
                    text = if (isBn) {
                        "প্রেরিত: ${report.whatsappSent} • ব্যর্থ: ${report.whatsappFailed} • খরচ: $${formatUsd(report.whatsappCostUsd)}"
                    } else {
                        "Sent: ${report.whatsappSent} • Failed: ${report.whatsappFailed} • Cost: $${formatUsd(report.whatsappCostUsd)}"
                    },
                    color = OwnerGreenActive,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                OwnerSaveButton(label = reg.ownerSaveSettingsBtn, onClick = onSaveConfig)
            }
        }
        item {
            OwnerTestOtpDispatchCard(
                vm = vm,
                reg = reg,
                isBn = isBn,
                channel = OtpDeliveryChannel.WHATSAPP,
                defaultPlaceholder = "01712345678",
                isEmail = false
            )
        }
    }
}

@Composable
private fun OwnerCallOtpSettingsTab(
    vm: TuboxViewModel,
    reg: RegistrationUiStrings,
    isBn: Boolean,
    draft: AuthGovernanceConfigEntity,
    onDraftChange: (AuthGovernanceConfigEntity) -> Unit,
    report: AuthUsageCostReport,
    onSaveConfig: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            OwnerAuthSectionCard(title = reg.ownerTabCall, accent = Color(0xFFFB923C)) {
                OwnerAuthSwitchRow(
                    title = if (isBn) "অটোমেটেড ভয়েস কল OTP চালু" else "Enable Automated Voice Call OTP",
                    checked = draft.voiceCallEnabled,
                    onCheckedChange = { onDraftChange(draft.copy(voiceCallEnabled = it)) }
                )
                OutlinedTextField(
                    value = draft.callProviderName,
                    onValueChange = { onDraftChange(draft.copy(callProviderName = it)) },
                    label = { Text(if (isBn) "ভয়েস কল প্রোভাইডার" else "Voice Provider") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.callGatewayEndpoint,
                    onValueChange = { onDraftChange(draft.copy(callGatewayEndpoint = it)) },
                    label = { Text(if (isBn) "ভয়েস কল API রিলে URL" else "Voice Gateway Endpoint URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.voiceCodeScriptTemplate,
                    onValueChange = { onDraftChange(draft.copy(voiceCodeScriptTemplate = it)) },
                    label = { Text(if (isBn) "কলের ভয়েস স্ক্রিপ্ট ({{1}} = ৫ সংখ্যা)" else "Spoken Script ({{1}} = 5 digits)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = draft.callSupportedCountriesCsv,
                        onValueChange = { onDraftChange(draft.copy(callSupportedCountriesCsv = it)) },
                        label = { Text(if (isBn) "সমর্থিত দেশ CSV" else "Supported Countries") },
                        singleLine = true,
                        modifier = Modifier.weight(1.3f)
                    )
                    OwnerAuthIntField(
                        label = if (isBn) "বিরতি (সেকেন্ড)" else "Cooldown (sec)",
                        value = draft.callCooldownSeconds,
                        modifier = Modifier.weight(0.9f),
                        onValueChange = { v -> onDraftChange(draft.copy(callCooldownSeconds = v.coerceIn(30, 600))) }
                    )
                    OwnerAuthDoubleField(
                        label = if (isBn) "কল খরচ ($)" else "Cost ($)",
                        value = draft.callUnitCostUsd,
                        modifier = Modifier.weight(0.9f),
                        onValueChange = { onDraftChange(draft.copy(callUnitCostUsd = it)) }
                    )
                }
                Text(
                    text = if (isBn) {
                        "সম্পন্ন কল: ${report.callSent} • ব্যর্থ: ${report.callFailed} • খরচ: $${formatUsd(report.callCostUsd)}"
                    } else {
                        "Calls Sent: ${report.callSent} • Failed: ${report.callFailed} • Cost: $${formatUsd(report.callCostUsd)}"
                    },
                    color = Color(0xFFFB923C),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                OwnerSaveButton(label = reg.ownerSaveSettingsBtn, onClick = onSaveConfig)
            }
        }
        item {
            OwnerTestOtpDispatchCard(
                vm = vm,
                reg = reg,
                isBn = isBn,
                channel = OtpDeliveryChannel.CALL,
                defaultPlaceholder = "01712345678",
                isEmail = false
            )
        }
    }
}

@Composable
private fun OwnerEmailOtpSettingsTab(
    vm: TuboxViewModel,
    reg: RegistrationUiStrings,
    isBn: Boolean,
    draft: AuthGovernanceConfigEntity,
    onDraftChange: (AuthGovernanceConfigEntity) -> Unit,
    report: AuthUsageCostReport,
    onSaveConfig: () -> Unit
) {
    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            OwnerAuthSectionCard(title = reg.ownerTabEmail, accent = Color(0xFFE879F9)) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = OwnerPurpleNeon.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, OwnerPurpleNeon.copy(alpha = 0.65f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isBn) {
                            "নিরাপত্তা নীতি: মোবাইল নম্বর নিবন্ধনে ইমেইল কখনো বাধ্যতামূলক নয়। Email OTP শুধুমাত্র যাচাইকৃত ইমেইলযুক্ত অ্যাকাউন্টের জন্য কার্যকর।"
                        } else {
                            "Strict Rule: Mobile registration never asks for email. Email OTP is strictly enabled only for accounts with a verified email."
                        },
                        color = OwnerTextPrimary,
                        fontSize = 11.5.sp,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                OwnerAuthSwitchRow(
                    title = if (isBn) "ইমেইল OTP চালু" else "Enable Email OTP",
                    checked = draft.emailOtpEnabled,
                    onCheckedChange = { onDraftChange(draft.copy(emailOtpEnabled = it)) }
                )
                OutlinedTextField(
                    value = draft.emailProviderName,
                    onValueChange = { onDraftChange(draft.copy(emailProviderName = it)) },
                    label = { Text(if (isBn) "ইমেইল প্রোভাইডার" else "Email Provider") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.emailGatewayEndpoint,
                    onValueChange = { onDraftChange(draft.copy(emailGatewayEndpoint = it)) },
                    label = { Text(if (isBn) "SMTP / রিলে API URL" else "Email Relay Endpoint URL") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.emailSubjectTemplate,
                    onValueChange = { onDraftChange(draft.copy(emailSubjectTemplate = it)) },
                    label = { Text(if (isBn) "ইমেইলের বিষয় (Subject)" else "Email Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = draft.emailBodyTemplate,
                    onValueChange = { onDraftChange(draft.copy(emailBodyTemplate = it)) },
                    label = { Text(if (isBn) "ইমেইলের বডি টেমপ্লেট" else "Email Body Template") },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OwnerAuthIntField(
                        label = if (isBn) "মেয়াদ (মিনিট)" else "Expiry (min)",
                        value = draft.emailOtpExpiryMinutes,
                        modifier = Modifier.weight(1f),
                        onValueChange = { v -> onDraftChange(draft.copy(emailOtpExpiryMinutes = v.coerceIn(1, 30))) }
                    )
                    OwnerAuthDoubleField(
                        label = if (isBn) "প্রতি ইমেইল ($)" else "Unit Cost ($)",
                        value = draft.emailUnitCostUsd,
                        modifier = Modifier.weight(1f),
                        onValueChange = { onDraftChange(draft.copy(emailUnitCostUsd = it)) }
                    )
                }
                Text(
                    text = if (isBn) {
                        "প্রেরিত: ${report.emailSent} • ব্যর্থ: ${report.emailFailed} • খরচ: $${formatUsd(report.emailCostUsd)}"
                    } else {
                        "Sent: ${report.emailSent} • Failed: ${report.emailFailed} • Cost: $${formatUsd(report.emailCostUsd)}"
                    },
                    color = Color(0xFFE879F9),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
                OwnerSaveButton(label = reg.ownerSaveSettingsBtn, onClick = onSaveConfig)
            }
        }
        item {
            OwnerTestOtpDispatchCard(
                vm = vm,
                reg = reg,
                isBn = isBn,
                channel = OtpDeliveryChannel.EMAIL,
                defaultPlaceholder = "verified-user@gmail.com",
                isEmail = true
            )
        }
    }
}

@Composable
private fun OwnerCountryRulesTab(
    vm: TuboxViewModel,
    reg: RegistrationUiStrings,
    language: AppLanguage,
    isBn: Boolean,
    governance: AuthGovernanceConfigEntity,
    countryRules: List<CountryAuthRuleEntity>
) {
    val countries = remember { CountryDialCodeCatalog.entries }
    var selectedCountryIso by remember { mutableStateOf("BD") }
    var searchQuery by remember { mutableStateOf("") }

    val existingRule = remember(countryRules, selectedCountryIso) {
        countryRules.firstOrNull { it.countryIso.equals(selectedCountryIso, ignoreCase = true) }
    }
    var smsOn by remember(existingRule, selectedCountryIso) { mutableStateOf(existingRule?.smsEnabled ?: true) }
    var waOn by remember(existingRule, selectedCountryIso) { mutableStateOf(existingRule?.whatsappEnabled ?: false) }
    var callOn by remember(existingRule, selectedCountryIso) { mutableStateOf(existingRule?.callEnabled ?: false) }
    var emailOn by remember(existingRule, selectedCountryIso) { mutableStateOf(existingRule?.emailEnabled ?: false) }
    var primaryChannel by remember(existingRule, selectedCountryIso) {
        mutableStateOf(OtpDeliveryChannel.fromId(existingRule?.primaryChannel ?: "SMS"))
    }
    var fallbackOrderCsv by remember(existingRule, selectedCountryIso) {
        mutableStateOf(existingRule?.fallbackOrderCsv ?: "WHATSAPP,CALL,EMAIL")
    }

    val draftRule = CountryAuthRuleEntity(
        countryIso = selectedCountryIso,
        smsEnabled = smsOn,
        whatsappEnabled = waOn,
        callEnabled = callOn,
        emailEnabled = emailOn,
        primaryChannel = primaryChannel.id,
        fallbackOrderCsv = fallbackOrderCsv
    )
    val previewPolicy = remember(governance, draftRule, selectedCountryIso) {
        OtpChannelPolicyResolver.resolveAvailableChannels(
            governance = governance,
            countryRule = draftRule,
            countryIso = selectedCountryIso,
            hasVerifiedEmail = true
        )
    }

    val filteredCountries = remember(searchQuery, countries) {
        if (searchQuery.isBlank()) countries else CountryDialCodeCatalog.search(searchQuery)
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            OwnerAuthSectionCard(title = reg.ownerTabCountries, accent = Color(0xFFFACC15)) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text(reg.searchCountryHint) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(filteredCountries, key = { it.isoCode }) { entry ->
                        val isSelected = entry.isoCode.equals(selectedCountryIso, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCountryIso = entry.isoCode },
                            label = { Text("${entry.flagEmoji} ${entry.isoCode} (${entry.dialCode})") },
                            modifier = Modifier.testTag("owner_country_chip_${entry.isoCode}")
                        )
                    }
                }

                val selectedEntry = CountryDialCodeCatalog.findByIso(selectedCountryIso)
                Text(
                    text = "${selectedEntry?.flagEmoji ?: "\uD83C\uDF0D"} ${selectedEntry?.localizedName(language.code) ?: selectedCountryIso} ($selectedCountryIso)",
                    color = OwnerTextPrimary,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )

                OwnerAuthSwitchRow(
                    title = if (isBn) "এই দেশে SMS চালু" else "SMS Enabled in Country",
                    checked = smsOn,
                    onCheckedChange = { smsOn = it }
                )
                OwnerAuthSwitchRow(
                    title = if (isBn) "এই দেশে WhatsApp চালু" else "WhatsApp Enabled in Country",
                    checked = waOn,
                    onCheckedChange = { waOn = it }
                )
                OwnerAuthSwitchRow(
                    title = if (isBn) "এই দেশে Call চালু" else "Call Enabled in Country",
                    checked = callOn,
                    onCheckedChange = { callOn = it }
                )
                OwnerAuthSwitchRow(
                    title = if (isBn) "এই দেশে Email (যাচাইকৃত) চালু" else "Verified Email OTP Enabled in Country",
                    checked = emailOn,
                    onCheckedChange = { emailOn = it }
                )

                Text(
                    text = if (isBn) "প্রধান পদ্ধতি নির্বাচন করুন:" else "Primary Channel:",
                    color = OwnerTextMuted,
                    fontSize = 12.sp
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(OtpDeliveryChannel.entries, key = { it.id }) { ch ->
                        FilterChip(
                            selected = primaryChannel == ch,
                            onClick = { primaryChannel = ch },
                            label = { Text(ch.id) }
                        )
                    }
                }

                OutlinedTextField(
                    value = fallbackOrderCsv,
                    onValueChange = { fallbackOrderCsv = it },
                    label = { Text(if (isBn) "বিকল্প ক্রম (Fallback CSV)" else "Fallback Channel Order CSV") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = OwnerNavyBg,
                    border = BorderStroke(1.dp, OwnerBorderBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = if (isBn) "ব্যবহারকারীর পর্দায় দৃশ্যমান পদ্ধতি:" else "Live User-Side Channels:",
                            color = OwnerTextMuted,
                            fontSize = 11.sp
                        )
                        Text(
                            text = if (previewPolicy.availableChannels.isEmpty()) {
                                if (isBn) "কোনো পদ্ধতি সক্রিয় নেই (গ্লোবাল বা দেশীয়ভাবে বন্ধ)" else "None active (disabled globally or per country)"
                            } else {
                                previewPolicy.availableChannels.joinToString(" -> ") { ch ->
                                    if (ch == previewPolicy.primaryChannel) "${ch.id} (${reg.channelPrimaryBadge})" else ch.id
                                }
                            },
                            color = OwnerCyanNeon,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                Button(
                    onClick = { vm.ownerUpsertCountryAuthRule(draftRule) },
                    colors = ButtonDefaults.buttonColors(containerColor = OwnerGreenActive, contentColor = Color.White),
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 48.dp)
                        .testTag("owner_save_country_rule_btn")
                ) {
                    Text(reg.ownerSaveSettingsBtn, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun OwnerAuthUsageReportsTab(
    isBn: Boolean,
    report: AuthUsageCostReport,
    logs: List<AuthOtpDeliveryLogEntity>
) {
    val dateFormatter = remember { SimpleDateFormat("dd MMM HH:mm:ss", Locale.US) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 16.dp)) {
        item {
            OwnerAuthSectionCard(
                title = if (isBn) "নিবন্ধন ও যাচাইকরণ সারসংক্ষেপ (১০০% বাস্তব ডেটা)" else "Real Registration & Verification Metrics",
                accent = OwnerGreenActive
            ) {
                if (report.totalOtpAttempts == 0) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = OwnerCyanNeon.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, OwnerCyanNeon.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isBn) {
                                "কোনো বাস্তব OTP পাঠানো না হলে এখানে সব সংখ্যা ও খরচ শূন্য (0) দেখাবে — কোনো ভুয়া বা অনুমানভিত্তিক ডেটা দেখানো হয় না।"
                            } else {
                                "Real telemetry only: metrics stay 0 until genuine OTP dispatches occur."
                            },
                            color = OwnerTextPrimary,
                            fontSize = 11.5.sp,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OwnerAuthKpiTile(
                        label = if (isBn) "মোট নিবন্ধিত" else "Total Users",
                        value = "${report.totalRegisteredUsers}",
                        accent = OwnerCyanNeon,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerAuthKpiTile(
                        label = if (isBn) "মোবাইল" else "Mobile",
                        value = "${report.mobileRegisteredUsers}",
                        accent = OwnerGreenActive,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerAuthKpiTile(
                        label = "Google",
                        value = "${report.googleRegisteredUsers}",
                        accent = Color(0xFF60A5FA),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OwnerAuthKpiTile(
                        label = if (isBn) "সফল OTP" else "OTP Sent",
                        value = "${report.totalOtpSent}",
                        accent = OwnerGreenActive,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerAuthKpiTile(
                        label = if (isBn) "ব্যর্থ / বন্ধ" else "Failed",
                        value = "${report.totalOtpFailed + report.totalOtpUnconfigured}",
                        accent = OwnerRedOff,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerAuthKpiTile(
                        label = if (isBn) "মোট খরচ ($)" else "Total Cost ($)",
                        value = "$${formatUsd(report.totalCostUsd)}",
                        accent = Color(0xFFFACC15),
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OwnerAuthKpiTile(
                        label = if (isBn) "আজকের খরচ" else "Daily Cost",
                        value = "$${formatUsd(report.dailyCostUsd)}",
                        accent = OwnerCyanNeon,
                        modifier = Modifier.weight(1f)
                    )
                    OwnerAuthKpiTile(
                        label = if (isBn) "৩০ দিনের খরচ" else "30d Cost",
                        value = "$${formatUsd(report.monthlyCostUsd)}",
                        accent = OwnerPurpleNeon,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            OwnerAuthSectionCard(
                title = if (isBn) "পদ্ধতি অনুযায়ী ব্যবহার ও খরচ" else "Channel Breakdown",
                accent = OwnerCyanNeon
            ) {
                ChannelMetricRow("SMS", report.smsSent, report.smsFailed, report.smsCostUsd, Color(0xFF38BDF8))
                ChannelMetricRow("WhatsApp", report.whatsappSent, report.whatsappFailed, report.whatsappCostUsd, OwnerGreenActive)
                ChannelMetricRow("Call", report.callSent, report.callFailed, report.callCostUsd, Color(0xFFFB923C))
                ChannelMetricRow("Email", report.emailSent, report.emailFailed, report.emailCostUsd, Color(0xFFE879F9))
            }
        }

        if (report.countryBreakdown.isNotEmpty()) {
            item {
                OwnerAuthSectionCard(
                    title = if (isBn) "দেশভিত্তিক প্রতিবেদন" else "Per-Country Usage & Cost",
                    accent = Color(0xFFFACC15)
                ) {
                    report.countryBreakdown.forEach { c ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(c.countryIso, color = OwnerTextPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text(
                                text = "Sent: ${c.totalSent} • Fail: ${c.totalFailedOrUnconfigured} • $${formatUsd(c.totalCostUsd)}",
                                color = OwnerTextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        item {
            OwnerAuthSectionCard(
                title = if (isBn) "সাম্প্রতিক OTP লগ (${logs.size})" else "Recent OTP Logs (${logs.size})",
                accent = OwnerBorderBlue
            ) {
                if (logs.isEmpty()) {
                    Text(
                        text = if (isBn) "এখনো কোনো OTP লগ রেকর্ড হয়নি।" else "No OTP delivery logs recorded yet.",
                        color = OwnerTextMuted,
                        fontSize = 12.sp
                    )
                } else {
                    logs.take(25).forEach { log ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = OwnerNavyCardInner,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "${log.channel} • ${log.countryIso} • ${log.phoneOrTargetMasked}",
                                        color = OwnerTextPrimary,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    )
                                    Text(
                                        text = log.status,
                                        color = if (log.status == "SENT") OwnerGreenActive else OwnerRedOff,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp
                                    )
                                }
                                Text(
                                    text = "${log.purpose} • ${log.providerName} • $${formatUsd(log.unitCostUsd)} • ${dateFormatter.format(Date(log.createdAtMs))}",
                                    color = OwnerTextMuted,
                                    fontSize = 10.5.sp
                                )
                                if (log.errorDetail.isNotBlank()) {
                                    Text(log.errorDetail, color = Color(0xFFFCA5A5), fontSize = 10.5.sp)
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
private fun OwnerTestOtpDispatchCard(
    vm: TuboxViewModel,
    reg: RegistrationUiStrings,
    isBn: Boolean,
    channel: OtpDeliveryChannel,
    defaultPlaceholder: String,
    isEmail: Boolean
) {
    var dialCode by remember { mutableStateOf("+880") }
    var target by remember { mutableStateOf("") }
    var lastTestResult by remember { mutableStateOf<String?>(null) }

    OwnerAuthSectionCard(
        title = if (isBn) "টেস্ট OTP পাঠিয়ে যাচাই করুন (${channel.id})" else "Send Test OTP (${channel.id})",
        accent = OwnerCyanNeon
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!isEmail) {
                OutlinedTextField(
                    value = dialCode,
                    onValueChange = { dialCode = CountryDialCodeCatalog.sanitizeDialCodeInput(it) },
                    label = { Text(if (isBn) "কোড" else "Code") },
                    singleLine = true,
                    modifier = Modifier.width(96.dp)
                )
            }
            OutlinedTextField(
                value = target,
                onValueChange = { target = it },
                label = {
                    Text(if (isEmail) (if (isBn) "টেস্ট ইমেইল" else "Test Email") else reg.mobileNumberHint)
                },
                placeholder = { Text(defaultPlaceholder) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isEmail) KeyboardType.Email else KeyboardType.Phone
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("owner_test_otp_target_input")
            )
        }
        Button(
            onClick = {
                val iso = CountryDialCodeCatalog.findByDialCode(dialCode)?.isoCode ?: "BD"
                vm.ownerSendTestOtp(
                    channel = channel,
                    countryDialCode = dialCode,
                    countryIso = iso,
                    targetPhoneOrEmail = target
                ) { res ->
                    lastTestResult = when (res.status) {
                        OtpDeliveryStatus.SENT -> reg.otpSentSuccess
                        OtpDeliveryStatus.GATEWAY_NOT_CONFIGURED -> reg.otpGatewayNotConfiguredNotice
                        else -> res.detailMessage.ifBlank { res.status.name }
                    }
                }
            },
            enabled = target.isNotBlank(),
            colors = ButtonDefaults.buttonColors(containerColor = OwnerCyanNeon, contentColor = Color(0xFF001424)),
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp)
                .testTag("owner_test_otp_send_btn_${channel.id}")
        ) {
            Text(
                text = if (isBn) "টেস্ট OTP পাঠান (${channel.id})" else "Send Test ${channel.id} OTP",
                fontWeight = FontWeight.ExtraBold
            )
        }
        lastTestResult?.let { msg ->
            Text(msg, color = OwnerTextPrimary, fontSize = 11.5.sp)
        }
    }
}

@Composable
private fun OwnerAuthSectionCard(
    title: String,
    accent: Color,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = OwnerNavyCard,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(title, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp)
            content()
        }
    }
}

@Composable
private fun OwnerAuthSwitchRow(
    title: String,
    checked: Boolean,
    tag: String = "",
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 44.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = OwnerTextPrimary, fontSize = 12.5.sp, modifier = Modifier.weight(1f))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = if (tag.isNotBlank()) Modifier.testTag(tag) else Modifier
        )
    }
}

@Composable
private fun OwnerAuthIntField(
    label: String,
    value: Int,
    modifier: Modifier = Modifier,
    tag: String = "",
    onValueChange: (Int) -> Unit
) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val digits = raw.filter { it.isDigit() }
            text = digits
            digits.toIntOrNull()?.let(onValueChange)
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        modifier = modifier.let { if (tag.isNotBlank()) it.testTag(tag) else it }
    )
}

@Composable
private fun OwnerAuthDoubleField(
    label: String,
    value: Double,
    modifier: Modifier = Modifier,
    onValueChange: (Double) -> Unit
) {
    var text by remember(value) { mutableStateOf(value.toString()) }
    OutlinedTextField(
        value = text,
        onValueChange = { raw ->
            val clean = raw.filter { it.isDigit() || it == '.' }
            text = clean
            clean.toDoubleOrNull()?.let(onValueChange)
        },
        label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = modifier
    )
}

@Composable
private fun OwnerSaveButton(label: String, onClick: () -> Unit) {
    Button(
        onClick = onClick,
        colors = ButtonDefaults.buttonColors(containerColor = OwnerGreenActive, contentColor = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 48.dp)
            .testTag("owner_auth_save_btn")
    ) {
        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(label, fontWeight = FontWeight.ExtraBold)
    }
}

@Composable
private fun OwnerAuthKpiTile(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = OwnerNavyCardInner,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = OwnerTextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(value, color = accent, fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, maxLines = 1)
        }
    }
}

@Composable
private fun ChannelMetricRow(
    channelName: String,
    sent: Int,
    failed: Int,
    costUsd: Double,
    accent: Color
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(channelName, color = accent, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        Text(
            text = "Sent: $sent  •  Failed: $failed  •  $${formatUsd(costUsd)}",
            color = OwnerTextPrimary,
            fontSize = 12.sp
        )
    }
}

private fun formatUsd(amount: Double): String = String.format(Locale.US, "%.3f", amount)
