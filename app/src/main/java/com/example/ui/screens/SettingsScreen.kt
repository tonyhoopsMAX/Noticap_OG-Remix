package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BlurOn
import androidx.compose.material.icons.outlined.CloudSync
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.ViewCarousel
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.Widgets
import androidx.compose.material.icons.rounded.PlayCircleOutline
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.CapPreset
import com.example.data.FestivalModeOverride
import com.example.data.HyperOsProfile
import com.example.data.LimitWindow
import com.example.data.NotiCapUiState
import com.example.data.SoundPack
import com.example.ui.components.ExpressiveSectionLabel
import com.example.ui.components.ExpressiveSettingRow
import com.example.ui.components.ExpressiveSettingSwitchRow
import com.example.ui.components.SegmentedPosition
import com.example.ui.theme.AccentPalette
import com.example.ui.theme.AppFontStyle
import com.example.ui.theme.LocalSemanticColors
import com.example.ui.theme.ThemeMode
import com.example.util.AppLanguage
import com.example.util.DeviceIntegration
import com.example.util.LocalAppStrings
import com.example.util.countryByCode

@Composable
fun SettingsScreen(
    state: NotiCapUiState,
    onUpdateGlobalDefault: (Int, LimitWindow) -> Unit,
    onApplyGlobalToManual: () -> Unit,
    onApplyPreset: (CapPreset) -> Unit,
    onSetRepeatBreakthrough: (Boolean) -> Unit,
    onSetAutoPurgeDays: (Int) -> Unit,
    onSetHyperOsProfile: (HyperOsProfile) -> Unit,
    onToggleChecklist: (String) -> Unit,
    onRequestPostNotifPermission: () -> Unit,
    onOpenOemBatterySaver: () -> Unit,
    onOpenRuleTester: () -> Unit,
    onReplayOnboarding: () -> Unit,
    onOpenGuide: () -> Unit,
    onOpenTerms: () -> Unit,
    onSetSmartDigest: (Boolean) -> Unit,
    onOpenFocusSchedules: () -> Unit,
    onSetBiometricLock: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onSelectCountry: (String) -> Unit,
    onSelectFontStyle: (AppFontStyle) -> Unit,
    onSelectThemeMode: (ThemeMode) -> Unit,
    onSelectAccentPalette: (AccentPalette) -> Unit,
    onSelectFestivalOverride: (FestivalModeOverride) -> Unit,
    onSetInAppSounds: (Boolean) -> Unit,
    onSelectSoundPack: (SoundPack) -> Unit,
    onSetIntroMelody: (Boolean) -> Unit,
    onSetFloatingNavBar: (Boolean) -> Unit,
    onSetNavBarBlur: (Boolean) -> Unit,
    onSetFunExtras: (Boolean) -> Unit,
    onSetOnlineQuotesAndHolidays: (Boolean) -> Unit,
    onOpenArcade: () -> Unit,
    onOpenLeaderboard: () -> Unit,
    onPinClassicWidget: () -> Unit,
    onOpenCloudBackup: () -> Unit,
    onOpenAppVersion: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val strings = LocalAppStrings.current
    var activeSheet by rememberSaveable { mutableStateOf<SettingsSheetType?>(null) }

    val checklistDone = state.checklist.completedCount(state.hyperOsProfile)
    val checklistTotal = state.checklist.totalCount(state.hyperOsProfile)
    val isListenerStopped = !state.listenerPermissionGranted || !state.serviceRunning
    val hasBatteryWarning = !state.checklist.batteryNoRestrictions ||
        (state.hyperOsProfile.supportsAutostartSetting && !state.checklist.autostartEnabled)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        item(key = "settings_header") {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineLarge,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }

        if (isListenerStopped) {
            item(key = "settings_stopped_alert") {
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Security,
                    title = if (!state.listenerPermissionGranted) {
                        "Notification Access is off"
                    } else {
                        "Filtering service stopped"
                    },
                    subtitle = "Tap to restore filtering so app caps can run.",
                    position = SegmentedPosition.SINGLE,
                    iconBg = MaterialTheme.colorScheme.error,
                    iconTint = MaterialTheme.colorScheme.onError,
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    titleColor = MaterialTheme.colorScheme.onErrorContainer,
                    subtitleColor = MaterialTheme.colorScheme.onErrorContainer,
                    badgeText = "Fix",
                    badgeBg = MaterialTheme.colorScheme.error,
                    badgeFg = MaterialTheme.colorScheme.onError,
                    onClick = { onToggleChecklist("notificationAccess") },
                    modifier = Modifier.testTag("settings_urgent_listener_row"),
                )
            }
        }

        // Appearance, Palettes, Typography, Festivals & Sound
        item(key = "group_appearance") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "Appearance & sound")
                Spacer(modifier = Modifier.height(6.dp))

                // 4 Theme Modes + 5 Accent Palettes card
                Surface(
                    shape = RoundedCornerShape(
                        topStart = 20.dp,
                        topEnd = 20.dp,
                        bottomStart = 6.dp,
                        bottomEnd = 6.dp,
                    ),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Palette,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Column {
                                Text(
                                    text = "Theme mode & accent palette",
                                    style = MaterialTheme.typography.titleSmall,
                                )
                                Text(
                                    text = "${state.themeMode.label} · ${state.accentPalette.label}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = state.themeMode == mode,
                                    onClick = { onSelectThemeMode(mode) },
                                    label = { Text(mode.label, maxLines = 1) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("theme_chip_${mode.name.lowercase()}"),
                                )
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AccentPalette.entries.forEach { palette ->
                                val selected = state.accentPalette == palette
                                FilterChip(
                                    selected = selected,
                                    onClick = { onSelectAccentPalette(palette) },
                                    leadingIcon = {
                                        Box(
                                            modifier = Modifier
                                                .size(14.dp)
                                                .clip(CircleShape)
                                                .background(palette.previewSwatch),
                                        )
                                    },
                                    label = { Text(palette.label) },
                                    modifier = Modifier
                                        .heightIn(min = 48.dp)
                                        .testTag("palette_chip_${palette.name.lowercase()}"),
                                )
                            }
                        }
                        Text(
                            text = "Seasonal theme override",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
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

                ExpressiveSettingRow(
                    icon = Icons.Outlined.Translate,
                    title = "${strings.languageLabel}, country & font",
                    subtitle = "${state.appLanguage.nativeLabel} · ${countryByCode(state.countryCode).name} · ${state.appFontStyle.label}",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = { activeSheet = SettingsSheetType.LANGUAGE_FONT },
                    modifier = Modifier.testTag("settings_row_language_font"),
                )

                // In-app Sounds & Sound Pack selector
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.VolumeUp,
                    title = "In-app sounds",
                    subtitle = "Synthesized AudioTrack chimes (${state.soundPack.label})",
                    checked = state.inAppSoundsEnabled,
                    onCheckedChange = onSetInAppSounds,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.secondaryContainer,
                    iconTint = MaterialTheme.colorScheme.secondary,
                )

                if (state.inAppSoundsEnabled) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            SoundPack.entries.forEach { pack ->
                                FilterChip(
                                    selected = state.soundPack == pack,
                                    onClick = { onSelectSoundPack(pack) },
                                    label = { Text(pack.label) },
                                    modifier = Modifier.heightIn(min = 48.dp),
                                )
                            }
                        }
                    }
                }

                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.MusicNote,
                    title = "Splash intro melody",
                    subtitle = "Play soft music-box chime on app launch",
                    checked = state.introMelodyEnabled,
                    onCheckedChange = onSetIntroMelody,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.ViewCarousel,
                    title = "Floating navigation bar",
                    subtitle = "Pill-style floating bottom bar over content",
                    checked = state.floatingNavBarEnabled,
                    onCheckedChange = onSetFloatingNavBar,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.BlurOn,
                    title = "Frosted nav blur style",
                    subtitle = "Translucent surface for the bottom navigation bar",
                    checked = state.navBarBlurEnabled,
                    onCheckedChange = onSetNavBarBlur,
                    position = SegmentedPosition.BOTTOM,
                    iconBg = MaterialTheme.colorScheme.primaryContainer,
                    iconTint = MaterialTheme.colorScheme.primary,
                )
            }
        }

        // Protection, Focus, Privacy & OEM Keep-Alive
        item(key = "group_protection") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "Protection, focus & privacy")
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Tune,
                    title = "Presets & default cap",
                    subtitle = buildString {
                        state.activePreset?.let { append("${it.label} preset · ") }
                        append("${state.globalDefaultLimit} / ${state.globalDefaultWindow.shortLabel} · auto-clean ${if (state.autoPurgeDays == 0) "Off" else "${state.autoPurgeDays}d"}")
                    },
                    position = SegmentedPosition.TOP,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = { activeSheet = SettingsSheetType.RULES_PRESETS },
                    modifier = Modifier.testTag("settings_row_rules_presets"),
                )
                val (badgeLabel, badgeBg, badgeFg) = when {
                    isListenerStopped -> Triple("Stopped", MaterialTheme.colorScheme.errorContainer, MaterialTheme.colorScheme.onErrorContainer)
                    hasBatteryWarning -> Triple("Check", semantic.warningContainer, semantic.onWarningContainer)
                    else -> Triple("Ready", MaterialTheme.colorScheme.surfaceContainerHigh, MaterialTheme.colorScheme.onSurfaceVariant)
                }
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Security,
                    title = "Permissions & OEM battery guide",
                    subtitle = "${state.hyperOsProfile.label} · $checklistDone/$checklistTotal checks ready",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = when {
                        isListenerStopped -> MaterialTheme.colorScheme.errorContainer
                        hasBatteryWarning -> semantic.warningContainer
                        else -> MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    iconTint = when {
                        isListenerStopped -> MaterialTheme.colorScheme.error
                        hasBatteryWarning -> semantic.warning
                        else -> MaterialTheme.colorScheme.primary
                    },
                    badgeText = badgeLabel,
                    badgeBg = badgeBg,
                    badgeFg = badgeFg,
                    onClick = { activeSheet = SettingsSheetType.KEEP_ALIVE_OEM },
                    modifier = Modifier.testTag("settings_row_keep_alive"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Schedule,
                    title = "Focus schedules & digest slots",
                    subtitle = "${state.recurringFocusSchedules.size} schedules · ${state.digestSlots.size} digest slots",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenFocusSchedules,
                    modifier = Modifier.testTag("settings_row_focus_schedules"),
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.Layers,
                    title = "Smart digest bundles",
                    subtitle = "Group overflow alerts into quiet low-priority summaries",
                    checked = state.smartDigestEnabled,
                    onCheckedChange = onSetSmartDigest,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.Security,
                    title = "Repeat breakthrough",
                    subtitle = "Let urgent repeat alerts (3+ in 10 min) break through caps",
                    checked = state.repeatBreakthroughEnabled,
                    onCheckedChange = onSetRepeatBreakthrough,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                )
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.Fingerprint,
                    title = strings.biometricLockTitle,
                    subtitle = "Require fingerprint, face, or device PIN to read Held inbox",
                    checked = state.biometricLockEnabled,
                    onCheckedChange = onSetBiometricLock,
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    switchModifier = Modifier.testTag("settings_biometric_switch"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Science,
                    title = "Test filtering rules locally",
                    subtitle = "Simulate incoming alerts, VIPs, and OTPs safely",
                    position = SegmentedPosition.BOTTOM,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenRuleTester,
                    modifier = Modifier.testTag("open_rule_tester_button"),
                )
            }
        }

        // Optional Fun Extras & Online Opt-Ins (OFF by default)
        item(key = "group_optional_extras") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "Optional extras & online sync")
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.AutoAwesome,
                    title = strings.funExtrasTitle,
                    subtitle = "Reveals Calm Arcade mini-games, Bell Cosmetics & Community Leaderboard",
                    checked = state.funExtrasEnabled,
                    onCheckedChange = onSetFunExtras,
                    position = SegmentedPosition.TOP,
                    iconBg = MaterialTheme.colorScheme.tertiaryContainer,
                    iconTint = MaterialTheme.colorScheme.tertiary,
                    switchModifier = Modifier.testTag("settings_fun_extras_switch"),
                )
                if (state.funExtrasEnabled) {
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.SportsEsports,
                        title = strings.calmArcadeTitle,
                        subtitle = "${state.calmCoins} ★ Calm Coins · Equipped: ${state.equippedHat.label}",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = MaterialTheme.colorScheme.primary,
                        onClick = onOpenArcade,
                        modifier = Modifier.testTag("settings_row_arcade"),
                    )
                    ExpressiveSettingRow(
                        icon = Icons.Outlined.EmojiEvents,
                        title = strings.leaderboardTitle,
                        subtitle = if (state.signedInUser != null) "Signed in as ${state.signedInUser.displayName}" else "Optional Google Sign-In required",
                        position = SegmentedPosition.MIDDLE,
                        iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                        iconTint = semantic.coinGold,
                        onClick = onOpenLeaderboard,
                        modifier = Modifier.testTag("settings_row_leaderboard"),
                    )
                }
                ExpressiveSettingSwitchRow(
                    icon = Icons.Outlined.Public,
                    title = strings.onlineToggleTitle,
                    subtitle = strings.onlineToggleSubtitle,
                    checked = state.onlineQuotesAndHolidaysEnabled,
                    onCheckedChange = onSetOnlineQuotesAndHolidays,
                    position = SegmentedPosition.BOTTOM,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurfaceVariant,
                    switchModifier = Modifier.testTag("settings_online_sync_switch"),
                )
            }
        }

        // Widgets, Backups & About
        item(key = "group_widgets_backups_about") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ExpressiveSectionLabel(title = "Widgets, backups & about")
                Spacer(modifier = Modifier.height(6.dp))
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Widgets,
                    title = "Pin Classic Pill Widget",
                    subtitle = "Add 1-tap Pause/Resume & 30m Focus pill widget to home screen",
                    position = SegmentedPosition.TOP,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onPinClassicWidget,
                    modifier = Modifier.testTag("settings_row_classic_widget"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.CloudSync,
                    title = "Cloud & local JSON backups",
                    subtitle = if (state.signedInUser != null) "Google Cloud Backup ready + offline JSON" else "Offline JSON export/import or Google Cloud Backup",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    onClick = onOpenCloudBackup,
                    modifier = Modifier.testTag("settings_row_cloud_backup"),
                )
                ExpressiveSettingRow(
                    icon = Icons.AutoMirrored.Outlined.MenuBook,
                    title = "NotiCap OG guide (3 pages)",
                    subtitle = "What the app does, 5 tabs, Insights & Focus",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenGuide,
                    modifier = Modifier.testTag("settings_open_guide_button"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Gavel,
                    title = "Privacy & terms",
                    subtitle = "100% free indie release · local notification storage",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onOpenTerms,
                    modifier = Modifier.testTag("settings_open_terms_button"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Rounded.PlayCircleOutline,
                    title = "Setup walkthrough",
                    subtitle = "Revisit language, preset and battery tips",
                    position = SegmentedPosition.MIDDLE,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    onClick = onReplayOnboarding,
                    modifier = Modifier.testTag("replay_onboarding_button"),
                )
                ExpressiveSettingRow(
                    icon = Icons.Outlined.Info,
                    title = "App version",
                    subtitle = "NotiCap OG v${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · Licenses & updates",
                    position = SegmentedPosition.BOTTOM,
                    iconBg = MaterialTheme.colorScheme.surfaceContainerHigh,
                    iconTint = MaterialTheme.colorScheme.primary,
                    badgeText = "v${BuildConfig.VERSION_NAME}",
                    badgeBg = MaterialTheme.colorScheme.primaryContainer,
                    badgeFg = MaterialTheme.colorScheme.primary,
                    onClick = onOpenAppVersion,
                    modifier = Modifier.testTag("settings_row_app_version"),
                )
            }
        }

        // Honest Local-First Footer
        item(key = "settings_privacy_footer") {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                tonalElevation = 0.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PrivacyTip,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = strings.privateByDesign,
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Notification text, Held items, and rules stay locally on your device. Online quotes, holiday lookups, and Google-signed Cloud features are strictly opt-in.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }

    val openSheet = activeSheet
    if (openSheet != null) {
        SettingsDetailSheet(
            sheetType = openSheet,
            state = state,
            onDismiss = { activeSheet = null },
            onUpdateGlobalDefault = onUpdateGlobalDefault,
            onApplyGlobalToManual = onApplyGlobalToManual,
            onApplyPreset = onApplyPreset,
            onSetAutoPurgeDays = onSetAutoPurgeDays,
            onSetHyperOsProfile = onSetHyperOsProfile,
            onToggleChecklist = onToggleChecklist,
            onRequestPostNotifPermission = onRequestPostNotifPermission,
            onOpenOemBatterySaver = onOpenOemBatterySaver,
            onSelectLanguage = onSelectLanguage,
            onSelectFontStyle = onSelectFontStyle,
            onSelectCountry = onSelectCountry,
        )
    }
}
