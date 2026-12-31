package com.noticap_re.nipkilabs.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Navigation
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.SmartProtectionProfiles
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import com.noticap_re.nipkilabs.ui.theme.LocalThemeVisualSpec
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily

@Composable
fun SmartRuleProfilesCard(
    profiles: SmartProtectionProfiles,
    onUpdateProfiles: ((SmartProtectionProfiles) -> SmartProtectionProfiles) -> Unit,
    modifier: Modifier = Modifier,
    showApplyButton: Boolean = false,
    onApplyNow: (() -> Unit)? = null,
    headerTitle: String = "Smart Rule Profiles",
    headerSubtitle: String = "Auto-shields essential apps so you don't need to edit rules one by one.",
) {
    val visualSpec = LocalThemeVisualSpec.current
    val semantic = LocalSemanticColors.current

    Surface(
        shape = RoundedCornerShape(visualSpec.cardRadius),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(visualSpec.borderWidth, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth(),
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
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ThemeLedDot(color = visualSpec.ledAccent, size = 7.dp, glow = true)
                        ThemeEyebrowLabel(text = "AUTOMATIC SHIELDS")
                    }
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = headerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Text(
                        text = "${profiles.activeShieldCount}/6 ON",
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = TelemetryMonoFamily),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))

            SmartProfileToggleRow(
                icon = Icons.Outlined.MusicNote,
                title = "Music, Media & Podcasts",
                subtitle = "Never pauses Spotify, YouTube Music, podcasts, or media controls",
                checked = profiles.protectMediaPlayback,
                onCheckedChange = { checked ->
                    onUpdateProfiles { it.copy(protectMediaPlayback = checked) }
                },
                testTag = "profile_toggle_media",
                accentTint = semantic.allowed,
            )

            SmartProfileToggleRow(
                icon = Icons.Outlined.Navigation,
                title = "Navigation, Timers & Live",
                subtitle = "Keeps Maps, rides, deliveries, downloads & timers uninterrupted",
                checked = profiles.protectLiveActivities,
                onCheckedChange = { checked ->
                    onUpdateProfiles { it.copy(protectLiveActivities = checked) }
                },
                testTag = "profile_toggle_live",
                accentTint = MaterialTheme.colorScheme.primary,
            )

            SmartProfileToggleRow(
                icon = Icons.Outlined.Shield,
                title = "Ongoing & Foreground Shield",
                subtitle = "Never cancels active system, Bluetooth, or non-clearable alerts",
                checked = profiles.protectOngoingServices,
                onCheckedChange = { checked ->
                    onUpdateProfiles { it.copy(protectOngoingServices = checked) }
                },
                testTag = "profile_toggle_ongoing",
                accentTint = MaterialTheme.colorScheme.secondary,
            )

            SmartProfileToggleRow(
                icon = Icons.Outlined.Call,
                title = "Calls, Alarms & Critical",
                subtitle = "Incoming/missed calls, VoIP rings & alarms always break through",
                checked = profiles.protectCallsAlarms,
                onCheckedChange = { checked ->
                    onUpdateProfiles { it.copy(protectCallsAlarms = checked) }
                },
                testTag = "profile_toggle_calls",
                accentTint = semantic.allowed,
            )

            SmartProfileToggleRow(
                icon = Icons.Outlined.VerifiedUser,
                title = "OTP, Banking & Default SMS",
                subtitle = "2FA codes, passkeys, bank alerts & SMS security always pass",
                checked = profiles.protectOtpBanking,
                onCheckedChange = { checked ->
                    onUpdateProfiles { it.copy(protectOtpBanking = checked) }
                },
                testTag = "profile_toggle_otp",
                accentTint = MaterialTheme.colorScheme.primary,
            )

            SmartProfileToggleRow(
                icon = Icons.Outlined.AutoAwesome,
                title = "Smart Promo & Noise Auto-Cap",
                subtitle = "Quietly bundles flash sales, coupons & nag alerts automatically",
                checked = profiles.autoCapNoisyCategories,
                onCheckedChange = { checked ->
                    onUpdateProfiles { it.copy(autoCapNoisyCategories = checked) }
                },
                testTag = "profile_toggle_noise",
                accentTint = MaterialTheme.colorScheme.tertiary,
            )

            if (showApplyButton && onApplyNow != null) {
                FilledTonalButton(
                    onClick = onApplyNow,
                    shape = RoundedCornerShape(visualSpec.buttonRadius),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .testTag("profiles_sync_apps_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Sync,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Sync shields across installed apps")
                }
            }
        }
    }
}

@Composable
private fun SmartProfileToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String,
    accentTint: androidx.compose.ui.graphics.Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    if (checked) accentTint.copy(alpha = 0.14f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (checked) accentTint else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp),
            )
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag),
        )
    }
}
