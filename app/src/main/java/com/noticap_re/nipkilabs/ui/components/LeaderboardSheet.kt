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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.AuthUserSummary
import com.noticap_re.nipkilabs.data.LeaderboardEntry
import com.noticap_re.nipkilabs.data.LeaderboardPeriod
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily
import com.noticap_re.nipkilabs.util.LocalAppStrings
import com.noticap_re.nipkilabs.util.SupportedCountries

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LeaderboardSheet(
    signedInUser: AuthUserSummary?,
    isSigningIn: Boolean,
    authError: String?,
    period: LeaderboardPeriod,
    entries: List<LeaderboardEntry>,
    isLoading: Boolean,
    error: String?,
    nickname: String,
    countryCode: String,
    publicEntry: Boolean,
    onSignInWithGoogle: () -> Unit,
    onSignOut: () -> Unit,
    onSelectPeriod: (LeaderboardPeriod) -> Unit,
    onSelectCountry: (String) -> Unit,
    onSyncScore: (nickname: String, publicEntry: Boolean) -> Unit,
    onDeleteOwnEntry: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalAppStrings.current
    var draftNickname by remember(nickname, signedInUser) {
        mutableStateOf(nickname.ifBlank { signedInUser?.displayName ?: "Calm User" })
    }
    var draftPublic by remember(publicEntry) { mutableStateOf(publicEntry) }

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
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Text(strings.leaderboardTitle, style = MaterialTheme.typography.headlineSmall)
            }

            if (signedInUser == null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Sign in with Google to view or join the Daily, Weekly, and Monthly focus leaderboard.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        if (!authError.isNullOrBlank()) {
                            Text(
                                text = authError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Button(
                            onClick = onSignInWithGoogle,
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("leaderboard_signin_button"),
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                )
                                Spacer(Modifier.width(8.dp))
                            }
                            Text(if (isSigningIn) "Signing in…" else "Sign in with Google")
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Signed in as ${signedInUser.displayName}", style = MaterialTheme.typography.titleSmall)
                        signedInUser.email?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    TextButton(
                        onClick = onSignOut,
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) { Text("Sign out") }
                }

                // Period selector
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LeaderboardPeriod.entries.forEach { item ->
                        FilterChip(
                            selected = item == period,
                            onClick = { onSelectPeriod(item) },
                            label = { Text(item.label) },
                            modifier = Modifier.testTag("leaderboard_period_${item.name.lowercase()}"),
                        )
                    }
                }

                // Profile & Sync controls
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
                        OutlinedTextField(
                            value = draftNickname,
                            onValueChange = { draftNickname = it.take(30) },
                            label = { Text("Display nickname") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            SupportedCountries.take(10).forEach { country ->
                                FilterChip(
                                    selected = country.code.equals(countryCode, ignoreCase = true),
                                    onClick = { onSelectCountry(country.code) },
                                    label = { Text(country.code) },
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Show publicly on leaderboard", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = draftPublic, onCheckedChange = { draftPublic = it })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onSyncScore(draftNickname, draftPublic) },
                                enabled = !isLoading,
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .testTag("leaderboard_sync_button"),
                            ) {
                                Icon(Icons.Outlined.Sync, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Sync my score")
                            }
                            OutlinedButton(
                                onClick = onDeleteOwnEntry,
                                enabled = !isLoading,
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("leaderboard_delete_button"),
                            ) {
                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove my entry", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }

                if (!error.isNullOrBlank()) {
                    Text(error, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }

                if (isLoading) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(26.dp), strokeWidth = 2.5.dp)
                    }
                } else if (entries.isEmpty()) {
                    Text(
                        text = "No public entries yet for this ${period.label.lowercase()} board. Be the first to sync!",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    entries.forEachIndexed { idx, entry ->
                        val isMe = entry.userId == signedInUser.uid
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (isMe) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (isMe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "#${idx + 1}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = TelemetryMonoFamily),
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${entry.displayName} · ${entry.countryCode}",
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    Text(
                                        text = "${entry.focusMinutes}m focus · ${entry.streakDays}d streak",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(
                                    text = "${entry.heldCount} held",
                                    style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryMonoFamily),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
