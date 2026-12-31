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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.AmbientEffect
import com.noticap_re.nipkilabs.data.BellHat
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily
import com.noticap_re.nipkilabs.util.LocalAppStrings

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ArcadeSheet(
    calmCoins: Int,
    unlockedHats: Set<BellHat>,
    equippedHat: BellHat,
    unlockedAmbients: Set<AmbientEffect>,
    equippedAmbient: AmbientEffect,
    onEarnCoins: (Int) -> Unit,
    onSelectHat: (BellHat) -> Unit,
    onSelectAmbient: (AmbientEffect) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strings = LocalAppStrings.current
    val semantic = LocalSemanticColors.current
    var mainTab by remember { mutableIntStateOf(0) }
    var selectedGame by remember { mutableIntStateOf(0) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = strings.calmArcadeTitle,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = semantic.coinGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, semantic.coinGold.copy(alpha = 0.45f)),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = "Calm Coins",
                            tint = semantic.coinGold,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "$calmCoins",
                            style = MaterialTheme.typography.labelLarge.copy(fontFamily = TelemetryMonoFamily),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            TabRow(selectedTabIndex = mainTab) {
                Tab(
                    selected = mainTab == 0,
                    onClick = { mainTab = 0 },
                    text = { Text("Mini-Games") },
                    icon = { Icon(Icons.Outlined.SportsEsports, contentDescription = null) },
                )
                Tab(
                    selected = mainTab == 1,
                    onClick = { mainTab = 1 },
                    text = { Text("Bell Shop") },
                    icon = { Icon(Icons.Outlined.AutoAwesome, contentDescription = null) },
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (mainTab == 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        listOf("Stroop Focus", "Schulte Grid", "Signal Echo").forEachIndexed { idx, name ->
                            FilterChip(
                                selected = selectedGame == idx,
                                onClick = { selectedGame = idx },
                                label = { Text(name, maxLines = 1) },
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .testTag("arcade_game_tab_$idx"),
                            )
                        }
                    }
                    when (selectedGame) {
                        0 -> StroopFocusGame(onEarnCoins = onEarnCoins)
                        1 -> SchulteGridGame(onEarnCoins = onEarnCoins)
                        else -> SignalEchoGame(onEarnCoins = onEarnCoins)
                    }
                } else {
                    Text(
                        text = "Bell Hats (shown on Splash & Home emblem)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    BellHat.entries.forEach { hat ->
                        val isUnlocked = hat in unlockedHats
                        val isEquipped = hat == equippedHat
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (isEquipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(hat.label, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        text = when {
                                            isEquipped -> "Equipped"
                                            isUnlocked -> "Unlocked"
                                            else -> "Unlock for ${hat.coinCost} ★"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                if (isEquipped) {
                                    OutlinedButton(
                                        onClick = { onSelectHat(BellHat.NONE) },
                                        modifier = Modifier.heightIn(min = 48.dp),
                                    ) { Text("Unequip") }
                                } else {
                                    Button(
                                        onClick = { onSelectHat(hat) },
                                        enabled = isUnlocked || calmCoins >= hat.coinCost,
                                        modifier = Modifier
                                            .heightIn(min = 48.dp)
                                            .testTag("hat_action_${hat.name.lowercase()}"),
                                    ) {
                                        Text(if (isUnlocked) "Equip" else "${hat.coinCost} ★")
                                    }
                                }
                            }
                        }
                    }

                    Text(
                        text = "Splash Ambient Effects",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    AmbientEffect.entries.forEach { effect ->
                        val isUnlocked = effect in unlockedAmbients
                        val isEquipped = effect == equippedAmbient
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (isEquipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(effect.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                                    Text(
                                        text = when {
                                            isEquipped -> "Active on Splash"
                                            isUnlocked -> "Unlocked"
                                            else -> "Unlock for ${effect.coinCost} ★"
                                        },
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Button(
                                    onClick = { onSelectAmbient(effect) },
                                    enabled = !isEquipped && (isUnlocked || calmCoins >= effect.coinCost),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Text(
                                        when {
                                            isEquipped -> "Active"
                                            isUnlocked -> "Equip"
                                            else -> "${effect.coinCost} ★"
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
