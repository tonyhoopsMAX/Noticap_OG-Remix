package com.noticap_re.nipkilabs.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.DigestSlot
import com.noticap_re.nipkilabs.data.RecurringFocusSchedule
import java.util.Calendar
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusSchedulesSheet(
    schedules: List<RecurringFocusSchedule>,
    digestSlots: Set<DigestSlot>,
    smartDigestEnabled: Boolean,
    onAddSchedule: (RecurringFocusSchedule) -> Unit,
    onToggleSchedule: (String, Boolean) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onToggleDigestSlot: (DigestSlot) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var newLabel by remember { mutableStateOf("Deep Work") }
    var startHour by remember { mutableIntStateOf(9) }
    var endHour by remember { mutableIntStateOf(12) }
    var selectedDays by remember {
        mutableStateOf(
            setOf(
                Calendar.MONDAY,
                Calendar.TUESDAY,
                Calendar.WEDNESDAY,
                Calendar.THURSDAY,
                Calendar.FRIDAY,
            ),
        )
    }

    val dayOptions = listOf(
        Calendar.MONDAY to "Mon",
        Calendar.TUESDAY to "Tue",
        Calendar.WEDNESDAY to "Wed",
        Calendar.THURSDAY to "Thu",
        Calendar.FRIDAY to "Fri",
        Calendar.SATURDAY to "Sat",
        Calendar.SUNDAY to "Sun",
    )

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
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text("Focus Schedules & Digests", style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Create recurring quiet blocks (including overnight windows like 22:00–06:00) and pick when Held digest summaries arrive.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            // Add new schedule builder
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text("New Recurring Focus Block", style = MaterialTheme.typography.titleSmall)
                    OutlinedTextField(
                        value = newLabel,
                        onValueChange = { newLabel = it.take(28) },
                        label = { Text("Label") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Start: %02d:00".format(startHour), style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = false, onClick = { startHour = (startHour + 23) % 24 }, label = { Text("-1h") })
                                FilterChip(selected = false, onClick = { startHour = (startHour + 1) % 24 }, label = { Text("+1h") })
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("End: %02d:00".format(endHour), style = MaterialTheme.typography.labelMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                FilterChip(selected = false, onClick = { endHour = (endHour + 23) % 24 }, label = { Text("-1h") })
                                FilterChip(selected = false, onClick = { endHour = (endHour + 1) % 24 }, label = { Text("+1h") })
                            }
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        dayOptions.forEach { (dayConst, shortLabel) ->
                            val picked = dayConst in selectedDays
                            FilterChip(
                                selected = picked,
                                onClick = {
                                    selectedDays = if (picked && selectedDays.size > 1) {
                                        selectedDays - dayConst
                                    } else {
                                        selectedDays + dayConst
                                    }
                                },
                                label = { Text(shortLabel) },
                            )
                        }
                    }
                    Button(
                        onClick = {
                            onAddSchedule(
                                RecurringFocusSchedule(
                                    id = UUID.randomUUID().toString().take(8),
                                    label = newLabel.trim().ifBlank { "Quiet block" },
                                    startHour = startHour,
                                    startMinute = 0,
                                    endHour = endHour,
                                    endMinute = 0,
                                    daysOfWeek = selectedDays,
                                    enabled = true,
                                ),
                            )
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("add_focus_schedule_button"),
                    ) {
                        Icon(Icons.Outlined.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text("Add Focus Schedule")
                    }
                }
            }

            if (schedules.isNotEmpty()) {
                Text("Active Schedules", style = MaterialTheme.typography.titleMedium)
                schedules.forEach { sched ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(sched.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    text = "${sched.formatWindow()} · ${sched.daysOfWeek.size} days",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = sched.enabled,
                                onCheckedChange = { onToggleSchedule(sched.id, it) },
                            )
                            IconButton(onClick = { onDeleteSchedule(sched.id) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Delete schedule ${sched.label}",
                                    tint = MaterialTheme.colorScheme.error,
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider()

            Text("Scheduled Digest Summary Slots", style = MaterialTheme.typography.titleMedium)
            if (!smartDigestEnabled) {
                Text(
                    text = "Enable Smart digest bundles in Settings to receive scheduled summaries.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DigestSlot.entries.forEach { slot ->
                    FilterChip(
                        selected = slot in digestSlots,
                        onClick = { onToggleDigestSlot(slot) },
                        label = { Text(slot.label) },
                        modifier = Modifier.testTag("digest_slot_${slot.name.lowercase()}"),
                    )
                }
            }
        }
    }
}
