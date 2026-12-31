package com.noticap_re.nipkilabs.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.CapPreset
import com.noticap_re.nipkilabs.data.CommunityPresetsState
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.SmartProtectionProfiles
import com.noticap_re.nipkilabs.data.UserPreset
import com.noticap_re.nipkilabs.ui.theme.LocalThemeVisualSpec
import com.noticap_re.nipkilabs.util.PresetsManager
import java.util.UUID

/**
 * Unified Presets Hub opened from the Held tab (swipe up & hold) or Settings:
 * - Built-in & User-made presets (apply, export JSON, delete)
 * - Create custom preset & import JSON (file picker or paste)
 * - Community / Creator presets fetched live from GitHub repository
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserPresetsSheet(
    activeCapPreset: CapPreset?,
    activeUserPresetId: String?,
    userPresets: List<UserPreset>,
    currentSmartProfiles: SmartProtectionProfiles,
    communityState: CommunityPresetsState,
    onApplyCapPreset: (CapPreset) -> Unit,
    onApplyUserPreset: (UserPreset) -> Unit,
    onSaveUserPreset: (UserPreset) -> Unit,
    onDeleteUserPreset: (String) -> Unit,
    onExportPreset: (UserPreset) -> Unit,
    onImportFromFile: () -> Unit,
    onImportFromJson: (String) -> Int,
    onFetchCommunity: () -> Unit,
    onOpenGitHubUrl: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val visualSpec = LocalThemeVisualSpec.current

    LaunchedEffect(selectedTab) {
        if (selectedTab == 2 && communityState is CommunityPresetsState.Idle) {
            onFetchCommunity()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                ThemeEyebrowLabel(
                    text = "PRESETS HUB",
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Notification presets",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    text = { Text("Library", maxLines = 1, softWrap = false) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("presets_tab_library"),
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    text = { Text("Create", maxLines = 1, softWrap = false) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("presets_tab_create"),
                )
                Tab(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    text = { Text("GitHub", maxLines = 1, softWrap = false) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("presets_tab_community"),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (selectedTab) {
                    0 -> PresetsLibraryTab(
                        activeCapPreset = activeCapPreset,
                        activeUserPresetId = activeUserPresetId,
                        userPresets = userPresets,
                        onApplyCapPreset = {
                            onApplyCapPreset(it)
                            onDismiss()
                        },
                        onApplyUserPreset = {
                            onApplyUserPreset(it)
                            onDismiss()
                        },
                        onExportPreset = onExportPreset,
                        onDeleteUserPreset = onDeleteUserPreset,
                        onJumpToCreate = { selectedTab = 1 },
                        onJumpToCommunity = { selectedTab = 2 },
                        buttonRadius = visualSpec.buttonRadius,
                    )
                    1 -> PresetsCreateImportTab(
                        initialProfiles = currentSmartProfiles,
                        onSavePreset = { preset ->
                            onSaveUserPreset(preset)
                            selectedTab = 0
                        },
                        onImportFromFile = onImportFromFile,
                        onImportFromJson = { raw ->
                            val count = onImportFromJson(raw)
                            if (count > 0) selectedTab = 0
                            count
                        },
                        buttonRadius = visualSpec.buttonRadius,
                    )
                    2 -> PresetsCommunityTab(
                        communityState = communityState,
                        savedPresetNames = remember(userPresets) { userPresets.map { it.name.lowercase() }.toSet() },
                        onRefresh = onFetchCommunity,
                        onOpenGitHubUrl = onOpenGitHubUrl,
                        onSaveCommunityPreset = { preset ->
                            onSaveUserPreset(preset.copy(isCommunity = true))
                        },
                        onApplyCommunityPreset = { preset ->
                            onSaveUserPreset(preset.copy(isCommunity = true))
                            onApplyUserPreset(preset)
                            onDismiss()
                        },
                        buttonRadius = visualSpec.buttonRadius,
                    )
                }
            }
        }
    }
}

@Composable
private fun PresetsLibraryTab(
    activeCapPreset: CapPreset?,
    activeUserPresetId: String?,
    userPresets: List<UserPreset>,
    onApplyCapPreset: (CapPreset) -> Unit,
    onApplyUserPreset: (UserPreset) -> Unit,
    onExportPreset: (UserPreset) -> Unit,
    onDeleteUserPreset: (String) -> Unit,
    onJumpToCreate: () -> Unit,
    onJumpToCommunity: () -> Unit,
    buttonRadius: androidx.compose.ui.unit.Dp,
) {
    Text(
        text = "Built-in presets",
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    CapPreset.entries.forEach { preset ->
        val selected = activeCapPreset == preset && activeUserPresetId == null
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
                .clickable { onApplyCapPreset(preset) }
                .testTag("preset_builtin_${preset.name.lowercase()}"),
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(preset.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                    Text(
                        preset.summary,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (selected) {
                    Icon(Icons.Rounded.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    Spacer(modifier = Modifier.height(4.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "Your & imported presets (${userPresets.size})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        TextButton(
            onClick = onJumpToCreate,
            modifier = Modifier.heightIn(min = 48.dp),
        ) {
            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text("New")
        }
    }

    if (userPresets.isEmpty()) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "No custom presets yet",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Build your own ruleset, import a shared JSON file, or browse creator presets on GitHub.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onJumpToCreate,
                        shape = RoundedCornerShape(buttonRadius),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Create / Import")
                    }
                    OutlinedButton(
                        onClick = onJumpToCommunity,
                        shape = RoundedCornerShape(buttonRadius),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("GitHub Hub")
                    }
                }
            }
        }
    } else {
        userPresets.forEach { preset ->
            val selected = activeUserPresetId == preset.id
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
                    .testTag("preset_user_${preset.id}"),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = preset.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (preset.isCommunity) {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.surfaceContainerHigh
                                    },
                                ) {
                                    Text(
                                        text = if (preset.isCommunity) "Community" else preset.author,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (preset.isCommunity) {
                                            MaterialTheme.colorScheme.onSecondaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                    )
                                }
                            }
                            if (preset.description.isNotBlank()) {
                                Text(
                                    text = preset.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = preset.summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (selected) {
                            Icon(Icons.Rounded.Check, contentDescription = "Active", tint = MaterialTheme.colorScheme.primary)
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Button(
                            onClick = { onApplyUserPreset(preset) },
                            shape = RoundedCornerShape(buttonRadius),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("apply_user_preset_${preset.id}"),
                        ) {
                            Text(if (selected) "Re-apply" else "Apply")
                        }
                        Row {
                            IconButton(
                                onClick = { onExportPreset(preset) },
                                modifier = Modifier.testTag("export_user_preset_${preset.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.FileUpload,
                                    contentDescription = "Export ${preset.name} JSON",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                            IconButton(
                                onClick = { onDeleteUserPreset(preset.id) },
                                modifier = Modifier.testTag("delete_user_preset_${preset.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete ${preset.name}",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PresetsCreateImportTab(
    initialProfiles: SmartProtectionProfiles,
    onSavePreset: (UserPreset) -> Unit,
    onImportFromFile: () -> Unit,
    onImportFromJson: (String) -> Int,
    buttonRadius: androidx.compose.ui.unit.Dp,
) {
    var name by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var messaging by remember { mutableIntStateOf(6) }
    var email by remember { mutableIntStateOf(6) }
    var social by remember { mutableIntStateOf(2) }
    var video by remember { mutableIntStateOf(2) }
    var shopping by remember { mutableIntStateOf(1) }
    var games by remember { mutableIntStateOf(1) }
    var defaultLimit by remember { mutableIntStateOf(3) }
    var defaultWindow by remember { mutableStateOf(LimitWindow.DAY) }
    var protectMedia by remember { mutableStateOf(initialProfiles.protectMediaPlayback) }
    var protectLive by remember { mutableStateOf(initialProfiles.protectLiveActivities) }
    var pasteJson by remember { mutableStateOf("") }
    var pasteError by remember { mutableStateOf<String?>(null) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text("Import preset JSON", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
                text = "Load a preset shared by friends or downloaded from the NotiCap GitHub repository.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = onImportFromFile,
                shape = RoundedCornerShape(buttonRadius),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("presets_import_file_button"),
            ) {
                Icon(Icons.Outlined.FileDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Choose JSON file")
            }
            OutlinedTextField(
                value = pasteJson,
                onValueChange = {
                    pasteJson = it
                    pasteError = null
                },
                label = { Text("Or paste preset JSON") },
                isError = pasteError != null,
                supportingText = pasteError?.let { msg -> { Text(msg) } },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("presets_import_paste_input"),
            )
            if (pasteJson.isNotBlank()) {
                Button(
                    onClick = {
                        if (onImportFromJson(pasteJson) > 0) {
                            pasteJson = ""
                            pasteError = null
                        } else {
                            pasteError = "Invalid preset JSON. Check formatting and try again."
                        }
                    },
                    shape = RoundedCornerShape(buttonRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("presets_import_paste_button"),
                ) {
                    Text("Import pasted JSON")
                }
            }
        }
    }

    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

    Text("Create custom preset", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
    OutlinedTextField(
        value = name,
        onValueChange = { name = it.take(48) },
        label = { Text("Preset name") },
        placeholder = { Text("e.g., Deep Coding, Weekend Calm") },
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("preset_name_input"),
    )
    OutlinedTextField(
        value = description,
        onValueChange = { description = it.take(160) },
        label = { Text("Notes (optional)") },
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
    )

    PresetLimitStepper("Messaging (/day)", messaging) { messaging = it }
    PresetLimitStepper("Email (/day)", email) { email = it }
    PresetLimitStepper("Social (/day)", social) { social = it }
    PresetLimitStepper("Video (/day)", video) { video = it }
    PresetLimitStepper("Shopping (/day)", shopping) { shopping = it }
    PresetLimitStepper("Games (/week)", games) { games = it }
    PresetLimitStepper("Other apps default", defaultLimit) { defaultLimit = it }

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(LimitWindow.HOUR, LimitWindow.DAY, LimitWindow.WEEK).forEach { w ->
            FilterChip(
                selected = defaultWindow == w,
                onClick = { defaultWindow = w },
                label = { Text(w.label) },
                modifier = Modifier.heightIn(min = 48.dp),
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Keep music & media safe", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = protectMedia, onCheckedChange = { protectMedia = it })
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("Keep maps & live timers safe", style = MaterialTheme.typography.bodyMedium)
        Switch(checked = protectLive, onCheckedChange = { protectLive = it })
    }

    Button(
        onClick = {
            val trimmed = name.trim()
            if (trimmed.isNotEmpty()) {
                onSavePreset(
                    UserPreset(
                        id = "preset_${UUID.randomUUID().toString().take(8)}",
                        name = trimmed,
                        description = description.trim(),
                        author = "You",
                        isCommunity = false,
                        messagingLimit = messaging,
                        emailLimit = email,
                        socialLimit = social,
                        videoLimit = video,
                        shoppingLimit = shopping,
                        gameLimitPerWeek = games,
                        globalDefaultLimit = defaultLimit,
                        globalDefaultWindow = defaultWindow,
                        smartProfiles = initialProfiles.copy(
                            protectMediaPlayback = protectMedia,
                            protectLiveActivities = protectLive,
                        ),
                    ),
                )
                name = ""
                description = ""
            }
        },
        enabled = name.trim().isNotEmpty(),
        shape = RoundedCornerShape(buttonRadius),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("save_custom_preset_button"),
    ) {
        Text("Save preset")
    }
}

@Composable
private fun PresetLimitStepper(
    label: String,
    value: Int,
    onValueChange: (Int) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = { if (value > 0) onValueChange(value - 1) },
            ) {
                Icon(Icons.Rounded.Remove, contentDescription = "Decrease $label")
            }
            Box(modifier = Modifier.width(28.dp), contentAlignment = Alignment.Center) {
                Text("$value", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = { if (value < 50) onValueChange(value + 1) },
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Increase $label")
            }
        }
    }
}

@Composable
private fun PresetsCommunityTab(
    communityState: CommunityPresetsState,
    savedPresetNames: Set<String>,
    onRefresh: () -> Unit,
    onOpenGitHubUrl: (String) -> Unit,
    onSaveCommunityPreset: (UserPreset) -> Unit,
    onApplyCommunityPreset: (UserPreset) -> Unit,
    buttonRadius: androidx.compose.ui.unit.Dp,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Public,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Creator & Community GitHub Repo",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Text(
                text = "Browse official presets from the creator and community-submitted JSON packs on GitHub.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Button(
                    onClick = { onOpenGitHubUrl(PresetsManager.GITHUB_PRESETS_PAGE_URL) },
                    shape = RoundedCornerShape(buttonRadius),
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .testTag("presets_visit_github_button"),
                ) {
                    Icon(Icons.AutoMirrored.Outlined.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Visit GitHub", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onRefresh,
                    shape = RoundedCornerShape(buttonRadius),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("presets_refresh_github_button"),
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = "Refresh presets", modifier = Modifier.size(18.dp))
                }
            }
        }
    }

    when (communityState) {
        CommunityPresetsState.Idle -> {
            OutlinedButton(
                onClick = onRefresh,
                shape = RoundedCornerShape(buttonRadius),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Icon(Icons.Outlined.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Check GitHub for community presets")
            }
        }
        CommunityPresetsState.Loading -> {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CircularProgressIndicator(strokeWidth = 2.5.dp, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(10.dp))
                Text("Checking GitHub repository…", style = MaterialTheme.typography.bodyMedium)
            }
        }
        is CommunityPresetsState.Empty -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = communityState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    TextButton(
                        onClick = { onOpenGitHubUrl(PresetsManager.GITHUB_REPO_URL) },
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Open main repository")
                    }
                }
            }
        }
        is CommunityPresetsState.Error -> {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = communityState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    OutlinedButton(
                        onClick = onRefresh,
                        shape = RoundedCornerShape(buttonRadius),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text("Retry")
                    }
                }
            }
        }
        is CommunityPresetsState.Loaded -> {
            communityState.presets.forEach { preset ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(preset.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                "by ${preset.author}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            if (preset.description.isNotBlank()) {
                                Text(
                                    preset.description,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(
                                preset.summary,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        val alreadySaved = preset.name.lowercase() in savedPresetNames
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onApplyCommunityPreset(preset) },
                                shape = RoundedCornerShape(buttonRadius),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text("Save & Apply")
                            }
                            OutlinedButton(
                                onClick = { onSaveCommunityPreset(preset) },
                                enabled = !alreadySaved,
                                shape = RoundedCornerShape(buttonRadius),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Text(if (alreadySaved) "Saved" else "Save")
                            }
                        }
                    }
                }
            }
        }
    }
}
