package com.noticap_re.nipkilabs.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.CapPreset
import com.noticap_re.nipkilabs.data.HyperOsProfile
import com.noticap_re.nipkilabs.data.KeepAliveChecklist
import com.noticap_re.nipkilabs.data.SmartProtectionProfiles
import com.noticap_re.nipkilabs.ui.components.SmartRuleProfilesCard
import com.noticap_re.nipkilabs.ui.components.ThemeCanvasBackdrop
import com.noticap_re.nipkilabs.ui.components.ThemeEyebrowLabel
import com.noticap_re.nipkilabs.ui.components.ThemeLedDot
import com.noticap_re.nipkilabs.ui.theme.DesignTheme
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import com.noticap_re.nipkilabs.ui.theme.LocalThemeVisualSpec
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily
import com.noticap_re.nipkilabs.util.AppLanguage
import com.noticap_re.nipkilabs.util.LocalAppLanguage
import com.noticap_re.nipkilabs.util.LocalAppStrings
import com.noticap_re.nipkilabs.util.SupportedCountries
import com.noticap_re.nipkilabs.util.guideStringsFor

@Composable
fun OnboardingScreen(
    step: Int,
    selectedLanguage: AppLanguage,
    selectedCountryCode: String,
    selectedTheme: DesignTheme = DesignTheme.TACTILE_SYNTH,
    checklist: KeepAliveChecklist,
    hyperOsProfile: HyperOsProfile,
    activePreset: CapPreset?,
    smartProfiles: SmartProtectionProfiles = SmartProtectionProfiles(),
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectCountry: (String) -> Unit,
    onSelectDesignTheme: (DesignTheme) -> Unit = {},
    onApplyPreset: (CapPreset) -> Unit,
    onUpdateSmartProfiles: ((SmartProtectionProfiles) -> SmartProtectionProfiles) -> Unit = {},
    onOpenGuide: () -> Unit,
    onOpenTerms: () -> Unit,
    onSetStep: (Int) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onRequestPostNotifPermission: () -> Unit,
    onFinish: () -> Unit,
) {
    val totalSteps = 4
    val clampedStep = step.coerceIn(0, totalSteps - 1)
    val strings = LocalAppStrings.current
    val g = guideStringsFor(LocalAppLanguage.current)
    var termsAccepted by remember { mutableStateOf(false) }

    val visualSpec = LocalThemeVisualSpec.current
    ThemeCanvasBackdrop {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "NotiCap OG",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = g.stepOfFormat.format(clampedStep + 1, totalSteps),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = onFinish,
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_skip_button"),
                    ) {
                        Text(strings.skipLabel)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                repeat(totalSteps) { idx ->
                    val active = idx <= clampedStep
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(if (visualSpec.uppercaseEyebrows) 2.dp else 999.dp))
                            .background(
                                if (active) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                            ),
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            AnimatedContent(
                targetState = clampedStep,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(110)) },
                label = "og_onboarding_step",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) { activeStep ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    when (activeStep) {
                        0 -> {
                            LanguageAndCountryStep(
                                selectedLanguage = selectedLanguage,
                                selectedCountryCode = selectedCountryCode,
                                onSelectLanguage = onSelectLanguage,
                                onSelectCountry = onSelectCountry,
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Surface(
                                shape = RoundedCornerShape(visualSpec.cardRadius),
                                color = MaterialTheme.colorScheme.surfaceContainerLow,
                                border = BorderStroke(visualSpec.borderWidth, MaterialTheme.colorScheme.outlineVariant),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ThemeEyebrowLabel(text = "PICK YOUR VIBE")
                                        ThemeLedDot(color = visualSpec.ledAccent, size = 7.dp, glow = true)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .horizontalScroll(rememberScrollState()),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        DesignTheme.entries.forEach { theme ->
                                            val isSelected = theme == selectedTheme
                                            FilterChip(
                                                selected = isSelected,
                                                onClick = { onSelectDesignTheme(theme) },
                                                leadingIcon = {
                                                    Box(
                                                        modifier = Modifier
                                                            .size(12.dp)
                                                            .clip(CircleShape)
                                                            .background(theme.darkPrimaryPreview),
                                                    )
                                                },
                                                label = { Text(theme.label, maxLines = 1) },
                                                modifier = Modifier
                                                    .heightIn(min = 48.dp)
                                                    .testTag("onboarding_theme_${theme.name.lowercase()}"),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        1 -> PermissionStep(
                            checklist = checklist,
                            onToggleNotificationAccess = { onToggleChecklist("notificationAccess") },
                            onRequestPostNotifPermission = onRequestPostNotifPermission,
                        )
                        2 -> PresetsAndKeepAliveStep(
                            activePreset = activePreset,
                            smartProfiles = smartProfiles,
                            checklist = checklist,
                            hyperOsProfile = hyperOsProfile,
                            onApplyPreset = onApplyPreset,
                            onUpdateSmartProfiles = onUpdateSmartProfiles,
                            onSetHyperOsProfile = onSetHyperOsProfile,
                            onToggleChecklist = onToggleChecklist,
                        )
                        else -> HandbookAndTermsStep(
                            termsAccepted = termsAccepted,
                            onToggleTermsAccepted = { termsAccepted = it },
                            onOpenGuide = onOpenGuide,
                            onOpenTerms = onOpenTerms,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (clampedStep > 0) {
                    OutlinedButton(
                        onClick = { onSetStep(clampedStep - 1) },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("onboarding_back_button"),
                    ) {
                        Text(strings.backLabel)
                    }
                }
                val isLastStep = clampedStep == totalSteps - 1
                Button(
                    onClick = {
                        if (!isLastStep) onSetStep(clampedStep + 1) else onFinish()
                    },
                    enabled = !isLastStep || termsAccepted,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("onboarding_next_button"),
                ) {
                    Text(
                        text = when {
                            isLastStep -> strings.finishSetupLabel
                            clampedStep == 1 && !checklist.notificationAccess -> "Continue anyway"
                            else -> strings.continueLabel
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageAndCountryStep(
    selectedLanguage: AppLanguage,
    selectedCountryCode: String,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectCountry: (String) -> Unit,
) {
    val g = guideStringsFor(LocalAppLanguage.current)
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(Icons.Outlined.Translate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Text(g.langStepTitle, style = MaterialTheme.typography.headlineMedium)
    }
    Text(g.langStepSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppLanguage.entries.forEach { lang ->
            val selected = lang == selectedLanguage
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectLanguage(lang) }
                    .testTag("onboarding_lang_${lang.code}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column {
                        Text(lang.nativeLabel, style = MaterialTheme.typography.titleMedium)
                        Text(
                            text = lang.englishLabel + if (lang == AppLanguage.ARABIC) " · RTL" else "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = "Selected", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    Text(g.countryStepTitle, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
    Text(g.countryStepSubtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        SupportedCountries.forEach { country ->
            FilterChip(
                selected = country.code.equals(selectedCountryCode, ignoreCase = true),
                onClick = { onSelectCountry(country.code) },
                label = { Text("${country.code} · ${country.name}") },
            )
        }
    }
}

@Composable
private fun PermissionStep(
    checklist: KeepAliveChecklist,
    onToggleNotificationAccess: () -> Unit,
    onRequestPostNotifPermission: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val isDone = checklist.notificationAccess
    Text(
        text = "Enable Notification Access",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = "NotiCap OG applies all limits locally on your phone. Grant Notification Access to cap and hold noisy alerts.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = if (isDone) Icons.Outlined.CheckCircle else Icons.Outlined.Security,
                    contentDescription = null,
                    tint = if (isDone) semantic.allowed else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(26.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isDone) "Notification Access is on" else "Notification Access needed",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        text = "On-device only. Nothing ever leaves your phone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Button(
                onClick = onToggleNotificationAccess,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_enable_listener_button"),
            ) {
                Text(if (isDone) "Open settings again" else "Open Notification Access")
            }
            OutlinedButton(
                onClick = onRequestPostNotifPermission,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("onboarding_post_notif_button"),
            ) {
                Text(
                    if (checklist.postNotifications) "Summary & snooze alerts enabled"
                    else "Allow summary & snooze alerts (recommended)",
                )
            }
        }
    }
}

@Composable
private fun PresetsAndKeepAliveStep(
    activePreset: CapPreset?,
    smartProfiles: SmartProtectionProfiles,
    checklist: KeepAliveChecklist,
    hyperOsProfile: HyperOsProfile,
    onApplyPreset: (CapPreset) -> Unit,
    onUpdateSmartProfiles: ((SmartProtectionProfiles) -> SmartProtectionProfiles) -> Unit,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onToggleChecklist: (String) -> Unit,
) {
    Text(
        text = "Smart profiles & preset",
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
    Text(
        text = "Skip per-app setup. Smart shields keep music playback, navigation, timers, calls, and OTPs safe automatically.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    SmartRuleProfilesCard(
        profiles = smartProfiles,
        onUpdateProfiles = onUpdateSmartProfiles,
        headerTitle = "Auto-protection profiles",
        headerSubtitle = "Adjust anytime in Settings. Recommended shields are already ON.",
    )

    Text(
        text = "Starter capping preset",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )

    CapPreset.entries.forEach { preset ->
        val selected = activePreset == preset
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            else MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .clickable { onApplyPreset(preset) }
                .testTag("onboarding_preset_${preset.name.lowercase()}"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Tune,
                    contentDescription = null,
                    tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(preset.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(preset.tagline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(preset.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selected) {
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = "Selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }

    Text(
        text = "Phone brand background survival",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        HyperOsProfile.entries.forEach { profile ->
            FilterChip(
                selected = profile == hyperOsProfile,
                onClick = { onSetHyperOsProfile(profile) },
                label = { Text(profile.label) },
            )
        }
    }

    OutlinedButton(
        onClick = { onToggleChecklist("battery") },
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("onboarding_battery_button"),
    ) {
        Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.size(8.dp))
        Text(if (checklist.batteryNoRestrictions) "Battery unrestricted (check again)" else "Allow unrestricted battery")
    }

    if (hyperOsProfile.supportsAutostartSetting) {
        OutlinedButton(
            onClick = { onToggleChecklist("autostart") },
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
        ) {
            Text(hyperOsProfile.autostartTitle)
        }
    }
}

@Composable
private fun HandbookAndTermsStep(
    termsAccepted: Boolean,
    onToggleTermsAccepted: (Boolean) -> Unit,
    onOpenGuide: () -> Unit,
    onOpenTerms: () -> Unit,
) {
    val g = guideStringsFor(LocalAppLanguage.current)
    Text(g.tutorialTitle, style = MaterialTheme.typography.headlineMedium)
    Text(g.tutorialSubtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedButton(
            onClick = onOpenGuide,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("onboarding_open_handbook"),
        ) {
            Text(g.openHandbookBtn)
        }
        OutlinedButton(
            onClick = onOpenTerms,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .testTag("onboarding_open_terms"),
        ) {
            Icon(Icons.Outlined.Gavel, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.size(6.dp))
            Text("Terms")
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(g.termsCardTitle, style = MaterialTheme.typography.titleMedium)
            Text(g.termsCardSubtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
            Text(g.termsCardBody, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onToggleTermsAccepted(!termsAccepted) }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Checkbox(
                    checked = termsAccepted,
                    onCheckedChange = onToggleTermsAccepted,
                    modifier = Modifier.testTag("onboarding_terms_checkbox"),
                )
                Text(
                    text = g.termsAcceptLabel,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.weight(1f),
                )
            }
            if (!termsAccepted) {
                Text(
                    text = g.termsHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
