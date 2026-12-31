package com.noticap_re.nipkilabs.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.CapPreset
import com.noticap_re.nipkilabs.data.FestivalModeOverride
import com.noticap_re.nipkilabs.data.HyperOsProfile
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.NotiCapUiState
import com.noticap_re.nipkilabs.ui.components.SettingsThemeGalleryCard
import com.noticap_re.nipkilabs.ui.components.ThemeEyebrowLabel
import com.noticap_re.nipkilabs.ui.theme.AppFontStyle
import com.noticap_re.nipkilabs.ui.theme.DesignTheme
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import com.noticap_re.nipkilabs.ui.theme.ThemeMode
import com.noticap_re.nipkilabs.ui.theme.fontPairForStyle
import com.noticap_re.nipkilabs.util.AppLanguage
import com.noticap_re.nipkilabs.util.SupportedCountries

enum class SettingsSheetType {
    THEME_STUDIO,
    RULES_PRESETS,
    KEEP_ALIVE_OEM,
    LANGUAGE_FONT,
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsDetailSheet(
    sheetType: SettingsSheetType,
    state: NotiCapUiState,
    onDismiss: () -> Unit,
    onUpdateGlobalDefault: (Int, LimitWindow) -> Unit,
    onApplyGlobalToManual: () -> Unit,
    onApplyPreset: (CapPreset) -> Unit,
    onSetAutoPurgeDays: (Int) -> Unit,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onRequestPostNotifPermission: () -> Unit,
    onOpenOemBatterySaver: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit = {},
    onSelectFontStyle: (AppFontStyle) -> Unit = {},
    onSelectCountry: (String) -> Unit = {},
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onSelectDesignTheme: (DesignTheme) -> Unit = {},
    onSelectFestivalOverride: (FestivalModeOverride) -> Unit = {},
    onOpenPresetsHub: () -> Unit = {},
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (sheetType) {
                SettingsSheetType.THEME_STUDIO -> ThemeStudioSheetContent(
                    state = state,
                    onSelectThemeMode = onSelectThemeMode,
                    onSelectDesignTheme = { theme ->
                        onDismiss()
                        onSelectDesignTheme(theme)
                    },
                    onSelectFestivalOverride = onSelectFestivalOverride,
                )
                SettingsSheetType.RULES_PRESETS -> RulesPresetsSheetContent(
                    state = state,
                    onUpdateGlobalDefault = onUpdateGlobalDefault,
                    onApplyGlobalToManual = onApplyGlobalToManual,
                    onApplyPreset = onApplyPreset,
                    onSetAutoPurgeDays = onSetAutoPurgeDays,
                    onOpenPresetsHub = {
                        onDismiss()
                        onOpenPresetsHub()
                    },
                )
                SettingsSheetType.KEEP_ALIVE_OEM -> KeepAliveOemSheetContent(
                    state = state,
                    onSetHyperOsProfile = onSetHyperOsProfile,
                    onToggleChecklist = onToggleChecklist,
                    onRequestPostNotifPermission = onRequestPostNotifPermission,
                    onOpenOemBatterySaver = onOpenOemBatterySaver,
                )
                SettingsSheetType.LANGUAGE_FONT -> LanguageFontSheetContent(
                    selectedLanguage = state.appLanguage,
                    selectedCountryCode = state.countryCode,
                    selectedFontStyle = state.appFontStyle,
                    onSelectLanguage = onSelectLanguage,
                    onSelectCountry = onSelectCountry,
                    onSelectFontStyle = onSelectFontStyle,
                )
            }
        }
    }
}

@Composable
private fun ThemeStudioSheetContent(
    state: NotiCapUiState,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectDesignTheme: (DesignTheme) -> Unit,
    onSelectFestivalOverride: (FestivalModeOverride) -> Unit,
) {
    Text("Theme Studio", style = MaterialTheme.typography.headlineSmall)
    Text(
        text = "Choose one of 6 visual themes with its own System, Light, Dark, and AMOLED modes. Switching designs refreshes the app from the splash screen.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    SettingsThemeGalleryCard(
        selectedMode = state.themeMode,
        selectedTheme = state.designTheme,
        onSelectMode = onSelectThemeMode,
        onSelectTheme = onSelectDesignTheme,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ThemeEyebrowLabel(text = "Seasonal theme override")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FestivalModeOverride.entries.forEach { mode ->
                FilterChip(
                    selected = state.festivalOverride == mode,
                    onClick = { onSelectFestivalOverride(mode) },
                    label = { Text(mode.label) },
                    modifier = Modifier.heightIn(min = 48.dp),
                )
            }
        }
    }
}

@Composable
private fun RulesPresetsSheetContent(
    state: NotiCapUiState,
    onUpdateGlobalDefault: (Int, LimitWindow) -> Unit,
    onApplyGlobalToManual: () -> Unit,
    onApplyPreset: (CapPreset) -> Unit,
    onSetAutoPurgeDays: (Int) -> Unit,
    onOpenPresetsHub: () -> Unit,
) {
    Text("Presets & default cap", style = MaterialTheme.typography.headlineSmall)

    Button(
        onClick = onOpenPresetsHub,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Text("Open User & GitHub Presets Hub")
    }

    Text("Starter presets", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    CapPreset.entries.forEach { preset ->
        val selected = state.activePreset == preset
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (selected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surfaceContainerLow
            },
            border = BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onApplyPreset(preset) },
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(preset.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(preset.summary, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    Text("Default cap for newly capped apps", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = "${state.globalDefaultLimit} / ${state.globalDefaultWindow.shortLabel}",
            style = MaterialTheme.typography.titleLarge,
        )
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = {
                    if (state.globalDefaultLimit > 0) {
                        onUpdateGlobalDefault(state.globalDefaultLimit - 1, state.globalDefaultWindow)
                    }
                },
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease limit")
            }
            IconButton(
                onClick = {
                    onUpdateGlobalDefault((state.globalDefaultLimit + 1).coerceAtMost(50), state.globalDefaultWindow)
                },
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase limit")
            }
        }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(LimitWindow.HOUR, LimitWindow.DAY, LimitWindow.WEEK).forEach { w ->
            FilterChip(
                selected = state.globalDefaultWindow == w,
                onClick = { onUpdateGlobalDefault(state.globalDefaultLimit, w) },
                label = { Text(w.label) },
            )
        }
    }
    OutlinedButton(
        onClick = onApplyGlobalToManual,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Text("Apply default to all capped apps")
    }

    Text("Auto-clean old held alerts", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(0 to "Off", 7 to "7d", 14 to "14d", 30 to "30d").forEach { (days, label) ->
            FilterChip(
                selected = state.autoPurgeDays == days,
                onClick = { onSetAutoPurgeDays(days) },
                label = { Text(label) },
            )
        }
    }
}

@Composable
private fun KeepAliveOemSheetContent(
    state: NotiCapUiState,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onRequestPostNotifPermission: () -> Unit,
    onOpenOemBatterySaver: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val profile = state.hyperOsProfile
    val checklist = state.checklist

    Text("OEM battery keep-alive guide", style = MaterialTheme.typography.headlineSmall)
    Text(
        text = "Select your phone manufacturer so NotiCap OG shows the exact background settings needed to stay alive.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        HyperOsProfile.entries.forEach { p ->
            val selected = p == profile
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSetHyperOsProfile(p) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RadioButton(selected = selected, onClick = { onSetHyperOsProfile(p) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.label, style = MaterialTheme.typography.titleSmall)
                        Text(p.subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }

    profile.note?.let { note ->
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = semantic.warningContainer,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = note,
                style = MaterialTheme.typography.bodySmall,
                color = semantic.onWarningContainer,
                modifier = Modifier.padding(12.dp),
            )
        }
    }

    CheckRow(
        title = "Notification Access",
        subtitle = "Required to hold noisy notifications",
        done = checklist.notificationAccess,
        onClick = { onToggleChecklist("notificationAccess") },
    )
    CheckRow(
        title = "Unrestricted battery",
        subtitle = profile.batterySubtitle,
        done = checklist.batteryNoRestrictions,
        onClick = { onToggleChecklist("battery") },
    )
    if (profile.supportsAutostartSetting) {
        CheckRow(
            title = profile.autostartTitle,
            subtitle = profile.autostartSubtitle,
            done = checklist.autostartEnabled,
            onClick = { onToggleChecklist("autostart") },
        )
    }
    if (profile.supportsRecentsLock) {
        CheckRow(
            title = "Lock in Recents",
            subtitle = "Pin NotiCap OG in your recent apps switcher",
            done = checklist.lockedInRecents,
            onClick = { onToggleChecklist("lockedInRecents") },
        )
    } else {
        CheckRow(
            title = "Turn off Pause unused app activity",
            subtitle = "Prevents Android from revoking access",
            done = checklist.pauseUnusedOff,
            onClick = { onToggleChecklist("pauseUnusedOff") },
        )
    }
    CheckRow(
        title = "Summary notifications (optional)",
        subtitle = "Needed only if you choose Bundle overflow",
        done = checklist.postNotifications,
        onClick = onRequestPostNotifPermission,
    )

    Button(
        onClick = onOpenOemBatterySaver,
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp),
    ) {
        Icon(Icons.Outlined.BatteryChargingFull, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.size(8.dp))
        Text("Open battery settings")
    }
}

@Composable
private fun CheckRow(
    title: String,
    subtitle: String,
    done: Boolean,
    onClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = if (done) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (done) semantic.allowed else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall)
                Text(subtitle, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun LanguageFontSheetContent(
    selectedLanguage: AppLanguage,
    selectedCountryCode: String,
    selectedFontStyle: AppFontStyle,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectCountry: (String) -> Unit,
    onSelectFontStyle: (AppFontStyle) -> Unit,
) {
    Text("Languages, region & fonts", style = MaterialTheme.typography.headlineSmall)
    Text(
        text = "Choose your interface language, public holiday region, and locally bundled typeface. Zero fonts are fetched from the internet.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Text(
        text = "Country / Region",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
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

    Text(
        text = "Language",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        AppLanguage.entries.forEach { lang ->
            val selected = lang == selectedLanguage
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectLanguage(lang) },
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RadioButton(selected = selected, onClick = { onSelectLanguage(lang) })
                    Column(modifier = Modifier.weight(1f)) {
                        Text(lang.nativeLabel, style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = lang.englishLabel + if (lang == AppLanguage.ARABIC) " · RTL layout" else "",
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

    Spacer(modifier = Modifier.height(6.dp))

    Text(
        text = "Font style",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
    )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        AppFontStyle.entries.forEach { style ->
            val selected = style == selectedFontStyle
            val (displayFamily, bodyFamily) = fontPairForStyle(style)
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (selected) {
                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                border = BorderStroke(
                    width = if (selected) 1.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onSelectFontStyle(style) },
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = style.label,
                            style = MaterialTheme.typography.titleMedium.copy(fontFamily = displayFamily),
                        )
                        Text(
                            text = style.sample,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = bodyFamily),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = style.subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                        )
                    }
                    if (selected) {
                        Icon(Icons.Rounded.Check, contentDescription = "Active font", tint = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }
}
