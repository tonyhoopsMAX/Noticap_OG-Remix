package com.noticap_re.nipkilabs.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.AppsFilter
import com.noticap_re.nipkilabs.data.CapPreset
import com.noticap_re.nipkilabs.data.LimitWindow
import com.noticap_re.nipkilabs.data.ManagedApp
import com.noticap_re.nipkilabs.data.NotiCapUiState
import com.noticap_re.nipkilabs.data.OverflowAction
import com.noticap_re.nipkilabs.ui.components.AllowanceDots
import com.noticap_re.nipkilabs.ui.components.AppIconBadge
import com.noticap_re.nipkilabs.ui.components.AppQuickEditSheet
import com.noticap_re.nipkilabs.ui.components.EmptyStateCard
import com.noticap_re.nipkilabs.ui.components.ExpressiveSearchPill
import com.noticap_re.nipkilabs.ui.components.ExpressiveWavyProgress
import com.noticap_re.nipkilabs.ui.components.PermissionAlertBanner
import com.noticap_re.nipkilabs.ui.components.SegmentedPosition
import com.noticap_re.nipkilabs.ui.components.TemporaryPassSheet
import com.noticap_re.nipkilabs.ui.components.segmentedPositionFor
import com.noticap_re.nipkilabs.ui.components.segmentedShape
import com.noticap_re.nipkilabs.ui.components.ThemeCanvasBackdrop
import com.noticap_re.nipkilabs.ui.components.ThemeEyebrowLabel
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors

private enum class AppsSort(val label: String) {
    NOISIEST("Noisiest"),
    NAME("A–Z"),
    MOST_USED("Most used"),
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppsScreen(
    state: NotiCapUiState,
    onSearchChange: (String) -> Unit,
    onFilterChange: (AppsFilter) -> Unit,
    onOpenAppDetail: (String) -> Unit,
    onToggleBulkSelect: (String) -> Unit,
    onClearBulkSelection: () -> Unit,
    onApplyBulkRule: (AppMode, Int, LimitWindow) -> Unit,
    onGrantTempPass: (pkg: String, untilMs: Long) -> Unit = { _, _ -> },
    onApplyPreset: (CapPreset) -> Unit = {},
    onSyncApps: () -> Unit = {},
    onFixService: () -> Unit = {},
    onUpdateAppMode: (String, AppMode) -> Unit = { _, _ -> },
    onUpdateAppLimit: (String, Int) -> Unit = { _, _ -> },
    onUpdateAppWindow: (String, LimitWindow) -> Unit = { _, _ -> },
    onUpdateAppOverflow: (String, OverflowAction) -> Unit = { _, _ -> },
    onToggleAppQuiet: (String, Boolean) -> Unit = { _, _ -> },
) {
    val haptics = LocalHapticFeedback.current
    var bulkModeActive by remember { mutableStateOf(false) }
    var showBulkDialog by remember { mutableStateOf(false) }
    var showPresetsSheet by remember { mutableStateOf(false) }
    var sortMode by remember { mutableStateOf(AppsSort.NOISIEST) }
    var quickEditAppId by remember { mutableStateOf<String?>(null) }
    var passTargetApp by remember { mutableStateOf<ManagedApp?>(null) }

    val quickEditApp = quickEditAppId?.let { id -> state.apps.find { it.id == id } }
    val inSelectMode = bulkModeActive || state.selectedAppIdsForBulk.isNotEmpty()

    val filteredApps = remember(state.apps, state.searchQuery, state.appsFilter, sortMode) {
        val base = state.apps.filter { app ->
            val matchesQuery = state.searchQuery.isBlank() ||
                app.name.contains(state.searchQuery, ignoreCase = true) ||
                app.category.label.contains(state.searchQuery, ignoreCase = true)
            val matchesFilter = when (state.appsFilter) {
                AppsFilter.ALL -> true
                AppsFilter.LIMITED -> app.mode == AppMode.MANUAL || app.mode == AppMode.AUTO || app.mode == AppMode.FIRST_THEN_HOLD
                AppsFilter.AUTO -> app.mode == AppMode.AUTO
                AppsFilter.UNLIMITED -> app.mode == AppMode.UNLIMITED
            }
            matchesQuery && matchesFilter
        }
        when (sortMode) {
            AppsSort.NOISIEST -> base.sortedByDescending { it.heldToday + it.allowedToday }
            AppsSort.NAME -> base.sortedBy { it.name.lowercase() }
            AppsSort.MOST_USED -> base.sortedByDescending { it.usageProgress }
        }
    }

    ThemeCanvasBackdrop {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 104.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "apps_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    ThemeEyebrowLabel(
                        text = "RULE MATRIX",
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = "Apps",
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSyncApps()
                        },
                        modifier = Modifier.testTag("sync_apps_button"),
                    ) {
                        Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Sync installed apps")
                    }
                    TextButton(
                        onClick = {
                            if (inSelectMode) {
                                bulkModeActive = false
                                onClearBulkSelection()
                            } else {
                                bulkModeActive = true
                            }
                        },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("bulk_select_toggle"),
                    ) {
                        Text(if (inSelectMode) "Cancel" else "Bulk edit")
                    }
                }
            }
        }


        if (!state.listenerPermissionGranted) {
            item(key = "apps_missing_listener") {
                PermissionAlertBanner(
                    title = "Rules paused — Notification Access is off",
                    reason = "Your per-app caps are saved, but NotiCap can't apply them until Notification Access is enabled.",
                    actionLabel = "Enable Notification Access",
                    onAction = onFixService,
                    modifier = Modifier.padding(bottom = 14.dp),
                )
            }
        }

        item(key = "apps_bulk_bar") {
            AnimatedVisibility(visible = inSelectMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 14.dp),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${state.selectedAppIdsForBulk.size} selected",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            TextButton(
                                onClick = {
                                    filteredApps.forEach { app ->
                                        if (app.id !in state.selectedAppIdsForBulk) {
                                            onToggleBulkSelect(app.id)
                                        }
                                    }
                                },
                                modifier = Modifier.testTag("bulk_select_all_button"),
                            ) {
                                Text("Select all (${filteredApps.size})")
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = { showBulkDialog = true },
                            enabled = state.selectedAppIdsForBulk.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("bulk_edit_button"),
                        ) {
                            Text("Edit rule")
                        }
                    }
                }
            }
        }

        item(key = "apps_search") {
            ExpressiveSearchPill(
                query = state.searchQuery,
                onQueryChange = onSearchChange,
                placeholder = "Search apps",
                modifier = Modifier
                    .padding(bottom = 12.dp)
                    .testTag("apps_search_input"),
            )
        }

        item(key = "apps_filters") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 14.dp)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(AppsFilter.ALL, AppsFilter.LIMITED, AppsFilter.AUTO, AppsFilter.UNLIMITED).forEach { filter ->
                    FilterChip(
                        selected = state.appsFilter == filter,
                        onClick = { onFilterChange(filter) },
                        label = { Text(filter.label) },
                        modifier = Modifier
                            .heightIn(min = 48.dp)
                            .testTag("filter_${filter.name.lowercase()}"),
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = {
                        val entries = AppsSort.entries
                        sortMode = entries[(sortMode.ordinal + 1) % entries.size]
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Sort,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    },
                    label = { Text(sortMode.label) },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("sort_${sortMode.name.lowercase()}"),
                )
                OutlinedButton(
                    onClick = { showPresetsSheet = true },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("apps_presets_button"),
                ) {
                    Icon(Icons.Outlined.Tune, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Presets", maxLines = 1, softWrap = false)
                }
            }
        }

        if (filteredApps.isEmpty()) {
            item(key = "apps_empty") {
                EmptyStateCard(
                    title = "No matching apps",
                    subtitle = "Try another filter or clear your search query.",
                )
            }
        } else {
            itemsIndexed(filteredApps, key = { _, app -> app.id }) { idx, app ->
                val isSelected = app.id in state.selectedAppIdsForBulk
                AppRowCard(
                    app = app,
                    position = segmentedPositionFor(idx, filteredApps.size),
                    inSelectMode = inSelectMode,
                    isSelected = isSelected,
                    modifier = Modifier.animateItem(),
                    onClick = {
                        if (inSelectMode) onToggleBulkSelect(app.id) else quickEditAppId = app.id
                    },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        bulkModeActive = true
                        onToggleBulkSelect(app.id)
                    },
                )
            }
        }
    }
    }

    if (showPresetsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPresetsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp)
                    .navigationBarsPadding(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Cap presets",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "Apply a calm starting point across your installed apps. You can adjust any app afterward.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                CapPreset.entries.forEach { preset ->
                    val active = state.activePreset == preset
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(
                            1.dp,
                            if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onApplyPreset(preset)
                                showPresetsSheet = false
                            }
                            .testTag("preset_${preset.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = preset.tagline,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (active) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f) else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            if (active) {
                                Icon(
                                    imageVector = Icons.Rounded.Check,
                                    contentDescription = "Active preset",
                                    tint = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Info,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = "Banking, authenticator, and detected 2FA apps stay on Unlimited by default.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }

    if (quickEditApp != null) {
        AppQuickEditSheet(
            app = quickEditApp,
            onDismiss = { quickEditAppId = null },
            onModeChange = { onUpdateAppMode(quickEditApp.id, it) },
            onLimitChange = { onUpdateAppLimit(quickEditApp.id, it) },
            onWindowChange = { onUpdateAppWindow(quickEditApp.id, it) },
            onOverflowChange = { onUpdateAppOverflow(quickEditApp.id, it) },
            onToggleQuiet = { onToggleAppQuiet(quickEditApp.id, it) },
            onOpenTempPass = {
                passTargetApp = quickEditApp
                quickEditAppId = null
            },
            onOpenFullDetail = {
                val id = quickEditApp.id
                quickEditAppId = null
                onOpenAppDetail(id)
            },
        )
    }

    if (showBulkDialog) {
        BulkEditDialog(
            count = state.selectedAppIdsForBulk.size,
            defaultLimit = state.globalDefaultLimit,
            defaultWindow = state.globalDefaultWindow,
            onDismiss = { showBulkDialog = false },
            onApply = { mode, limit, window ->
                onApplyBulkRule(mode, limit, window)
                bulkModeActive = false
                showBulkDialog = false
            },
        )
    }

    val target = passTargetApp
    if (target != null) {
        TemporaryPassSheet(
            app = target,
            onDismiss = { passTargetApp = null },
            onGrantPassUntil = { untilMs -> onGrantTempPass(target.id, untilMs) },
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppRowCard(
    app: ManagedApp,
    position: SegmentedPosition,
    inSelectMode: Boolean,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    val atCap = app.mode != AppMode.UNLIMITED && app.usedInWindow >= app.effectiveLimit
    val shape = segmentedShape(position)
    val subtitle = when {
        app.isTempPassActive -> "Temporary pass active · ${app.allowedToday} allowed today"
        app.mode == AppMode.UNLIMITED -> "Unlimited"
        app.mode == AppMode.FIRST_THEN_HOLD -> "Capped · 1st per chat · ${app.usedInWindow} used"
        else -> "Capped · ${app.limit}/${app.window.shortLabel} · ${app.usedInWindow} used today"
    }

    Surface(
        shape = shape,
        color = if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        tonalElevation = 0.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .semantics {
                contentDescription = "${app.name}, $subtitle"
            }
            .testTag("app_row_${app.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 68.dp)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (inSelectMode) {
                Icon(
                    imageVector = if (isSelected) Icons.Rounded.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                    contentDescription = if (isSelected) "Selected" else "Not selected",
                    tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(12.dp))
            }

            AppIconBadge(
                iconKey = app.iconKey,
                color = app.color,
                size = 42.dp,
                packageName = app.id,
            )
            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = app.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = when {
                        app.isTempPassActive -> MaterialTheme.colorScheme.primary
                        atCap -> semantic.warning
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(10.dp))

            if (!inSelectMode && app.mode != AppMode.UNLIMITED) {
                if (app.effectiveLimit in 1..5) {
                    AllowanceDots(
                        used = app.usedInWindow,
                        limit = app.effectiveLimit,
                        activeColor = if (atCap) semantic.warning else MaterialTheme.colorScheme.primary,
                    )
                } else {
                    Box(modifier = Modifier.width(56.dp)) {
                        ExpressiveWavyProgress(
                            progress = app.usageProgress,
                            color = if (atCap) semantic.warning else MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                            strokeWidth = 3.dp,
                            amplitude = 1.6.dp,
                            wavelength = 16.dp,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(4.dp))
            }

            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun BulkEditDialog(
    count: Int,
    defaultLimit: Int,
    defaultWindow: LimitWindow,
    onDismiss: () -> Unit,
    onApply: (AppMode, Int, LimitWindow) -> Unit,
) {
    var mode by remember { mutableStateOf(AppMode.MANUAL) }
    var limit by remember { mutableIntStateOf(defaultLimit) }
    var window by remember { mutableStateOf(defaultWindow) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit $count apps") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    AppMode.entries.forEach { m ->
                        val label = if (m == AppMode.MANUAL) "Capped" else m.label
                        FilterChip(
                            selected = mode == m,
                            onClick = { mode = m },
                            label = { Text(label) },
                        )
                    }
                }
                if (mode != AppMode.UNLIMITED && mode != AppMode.FIRST_THEN_HOLD) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        IconButton(onClick = { if (limit > 0) limit-- }) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Decrease limit")
                        }
                        Text(text = "$limit", style = MaterialTheme.typography.headlineSmall)
                        IconButton(onClick = { if (limit < 100) limit++ }) {
                            Icon(Icons.Rounded.Add, contentDescription = "Increase limit")
                        }
                    }
                }
                if (mode != AppMode.UNLIMITED) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        LimitWindow.entries.forEach { w ->
                            FilterChip(
                                selected = window == w,
                                onClick = { window = w },
                                label = { Text(w.label) },
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = { onApply(mode, limit, window) }) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}
