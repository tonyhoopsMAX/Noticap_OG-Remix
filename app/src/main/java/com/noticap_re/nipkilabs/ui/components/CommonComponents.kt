package com.noticap_re.nipkilabs.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Apps
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.NotificationsPaused
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.noticap_re.nipkilabs.data.ActiveBanner
import com.noticap_re.nipkilabs.data.AppMode
import com.noticap_re.nipkilabs.data.MainTab
import com.noticap_re.nipkilabs.data.ToastMessage
import com.noticap_re.nipkilabs.ui.theme.LocalSemanticColors
import com.noticap_re.nipkilabs.ui.theme.LocalThemeVisualSpec
import com.noticap_re.nipkilabs.ui.theme.ThemeBackdropStyle
import com.noticap_re.nipkilabs.ui.theme.TelemetryMonoFamily

fun iconForKey(key: String): ImageVector = when (key) {
    "chat" -> Icons.Outlined.ChatBubbleOutline
    "photo" -> Icons.Outlined.PhotoCamera
    "play" -> Icons.Outlined.PlayArrow
    "mail" -> Icons.Outlined.Email
    "send" -> Icons.AutoMirrored.Outlined.Send
    "bolt" -> Icons.Outlined.Bolt
    "group" -> Icons.Outlined.Group
    "bag" -> Icons.Outlined.ShoppingBag
    "game" -> Icons.Outlined.SportsEsports
    "bank" -> Icons.Outlined.AccountBalance
    else -> Icons.Outlined.Apps
}

private val imageBitmapCache = android.util.LruCache<String, androidx.compose.ui.graphics.ImageBitmap>(128)

@Composable
fun AppIconBadge(
    iconKey: String,
    color: Color,
    size: Dp = 44.dp,
    packageName: String? = null,
    modifier: Modifier = Modifier,
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val cached = if (packageName != null) imageBitmapCache.get(packageName) else null
    val realIcon by androidx.compose.runtime.produceState(
        initialValue = cached,
        key1 = packageName,
    ) {
        if (value == null && packageName != null && packageName.contains('.')) {
            val loaded = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.noticap_re.nipkilabs.util.DeviceIntegration.loadAppIconBitmap(context, packageName)
                    ?.asImageBitmap()
            }
            if (loaded != null) {
                imageBitmapCache.put(packageName, loaded)
                value = loaded
            }
        }
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.30f))
            .background(if (realIcon != null) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainerHigh),
        contentAlignment = Alignment.Center,
    ) {
        val bmp = realIcon
        if (bmp != null) {
            androidx.compose.foundation.Image(
                bitmap = bmp,
                contentDescription = null,
                modifier = Modifier
                    .size(size)
                    .clip(RoundedCornerShape(size * 0.28f)),
            )
        } else {
            Icon(
                imageVector = iconForKey(iconKey),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(size * 0.54f),
            )
        }
    }
}

@Composable
fun ModePill(mode: AppMode, modifier: Modifier = Modifier) {
    val semantic = LocalSemanticColors.current
    val (bg, fg) = when (mode) {
        AppMode.AUTO -> semantic.exceptionContainer to semantic.onExceptionContainer
        AppMode.FIRST_THEN_HOLD -> MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        AppMode.UNLIMITED -> semantic.allowedContainer to semantic.onAllowedContainer
        AppMode.MANUAL -> MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    }
    Surface(
        color = bg,
        shape = RoundedCornerShape(999.dp),
        modifier = modifier,
    ) {
        Text(
            text = mode.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
        )
    }
}

@Composable
fun AllowanceDots(
    used: Int,
    limit: Int,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.outlineVariant,
    modifier: Modifier = Modifier,
) {
    val safeLimit = limit.coerceIn(1, 5)
    val safeUsed = used.coerceIn(0, safeLimit)
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(safeLimit) { idx ->
            val filled = idx < safeUsed
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(if (filled) activeColor else Color.Transparent)
                    .then(
                        if (!filled) {
                            Modifier.background(trackColor.copy(alpha = 0.45f))
                        } else {
                            Modifier
                        },
                    ),
            )
        }
    }
}

@Composable
fun SectionHeader(
    title: String,
    subtitle: String? = null,
    showWavyAccent: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (subtitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (trailing != null) {
                trailing()
            }
        }
        if (showWavyAccent) {
            Spacer(modifier = Modifier.height(4.dp))
            ExpressiveWavyDivider(
                color = MaterialTheme.colorScheme.outlineVariant,
                amplitude = 1.6.dp,
                wavelength = 24.dp,
                strokeWidth = 1.25.dp,
            )
        }
    }
}

@Composable
fun NotiCapBottomBar(
    currentTab: MainTab,
    heldCount: Int,
    hasMissingPermission: Boolean = false,
    floating: Boolean = true,
    blurEnabled: Boolean = true,
    onSelectTab: (MainTab) -> Unit,
) {
    val strings = com.noticap_re.nipkilabs.util.LocalAppStrings.current
    val isDark = com.noticap_re.nipkilabs.ui.theme.LocalIsDarkTheme.current
    val spec = LocalThemeVisualSpec.current
    val baseSurface = MaterialTheme.colorScheme.surfaceContainerLow
    val useGlass = spec.usesTranslucentCards || blurEnabled
    val barBg = when {
        spec.usesTranslucentCards && isDark -> baseSurface.copy(alpha = 0.80f)
        spec.usesTranslucentCards && !isDark -> Color.White.copy(alpha = 0.84f)
        blurEnabled && isDark -> baseSurface.copy(alpha = 0.90f)
        blurEnabled && !isDark -> baseSurface.copy(alpha = 0.92f)
        else -> baseSurface
    }
    val borderColor = when {
        spec.usesTranslucentCards && isDark -> Color.White.copy(alpha = 0.14f)
        spec.usesTranslucentCards -> MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
        else -> MaterialTheme.colorScheme.outlineVariant
    }
    val dockShape = RoundedCornerShape(spec.navCornerRadius)
    val itemShape = RoundedCornerShape((spec.navCornerRadius - 8.dp).coerceAtLeast(6.dp))
    val isHardwareStyle = spec.backdropStyle == ThemeBackdropStyle.DOT_GRID ||
        spec.backdropStyle == ThemeBackdropStyle.EDITORIAL_FLAT

    if (floating) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                shape = dockShape,
                color = barBg,
                tonalElevation = if (useGlass && !isHardwareStyle) 2.dp else 0.dp,
                shadowElevation = if (isHardwareStyle) 2.dp else 10.dp,
                border = BorderStroke(spec.borderWidth, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("floating_nav_bar"),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    MainTab.entries.forEach { tab ->
                        val selected = tab == currentTab
                        val icon = when (tab) {
                            MainTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                            MainTab.APPS -> if (selected) Icons.Rounded.Apps else Icons.Outlined.Apps
                            MainTab.HELD -> if (selected) Icons.Rounded.Inbox else Icons.Outlined.Inbox
                            MainTab.INSIGHTS -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
                            MainTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                        }
                        val localizedLabel = when (tab) {
                            MainTab.HOME -> strings.tabHome
                            MainTab.APPS -> strings.tabApps
                            MainTab.HELD -> strings.tabHeld
                            MainTab.INSIGHTS -> strings.tabInsights
                            MainTab.SETTINGS -> strings.tabSettings
                        }
                        val badgeCount = if (tab == MainTab.HELD) heldCount else 0
                        val showErrorDot = hasMissingPermission && tab == MainTab.SETTINGS

                        Surface(
                            onClick = { onSelectTab(tab) },
                            shape = itemShape,
                            color = when {
                                selected && isHardwareStyle -> MaterialTheme.colorScheme.surfaceContainerHigh
                                selected -> MaterialTheme.colorScheme.primaryContainer
                                else -> Color.Transparent
                            },
                            border = if (selected && isHardwareStyle) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                            } else {
                                null
                            },
                            modifier = Modifier
                                .weight(1f)
                                .heightIn(min = 52.dp)
                                .testTag("nav_${tab.name.lowercase()}"),
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.padding(vertical = 5.dp, horizontal = 2.dp),
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (showErrorDot) {
                                            Badge(containerColor = MaterialTheme.colorScheme.error)
                                        } else if (badgeCount > 0) {
                                            Badge(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                                contentColor = MaterialTheme.colorScheme.onPrimary,
                                            ) {
                                                Text(
                                                    text = if (badgeCount > 99) "99+" else "$badgeCount",
                                                    style = MaterialTheme.typography.labelSmall,
                                                )
                                            }
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = tab.label,
                                        tint = when {
                                            selected && isHardwareStyle -> MaterialTheme.colorScheme.primary
                                            selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                            else -> MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(21.dp),
                                    )
                                }
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = if (spec.uppercaseEyebrows) localizedLabel.uppercase() else localizedLabel,
                                    style = if (spec.uppercaseEyebrows) {
                                        MaterialTheme.typography.labelSmall.copy(
                                            fontFamily = TelemetryMonoFamily,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        )
                                    } else {
                                        MaterialTheme.typography.labelSmall
                                    },
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (selected && isHardwareStyle) {
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Box(
                                        modifier = Modifier
                                            .size(width = 12.dp, height = 2.5.dp)
                                            .clip(CircleShape)
                                            .background(spec.ledAccent),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.background(
                brush = if (useGlass) {
                    androidx.compose.ui.graphics.Brush.verticalGradient(
                        colors = listOf(barBg.copy(alpha = 0.72f), barBg),
                    )
                } else {
                    androidx.compose.ui.graphics.SolidColor(MaterialTheme.colorScheme.surfaceContainerLow)
                },
            ),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(spec.borderWidth)
                    .background(borderColor),
            )
            NavigationBar(
                containerColor = if (useGlass) barBg else MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 0.dp,
            ) {
                MainTab.entries.forEach { tab ->
                    val selected = tab == currentTab
                    val icon = when (tab) {
                        MainTab.HOME -> if (selected) Icons.Rounded.Home else Icons.Outlined.Home
                        MainTab.APPS -> if (selected) Icons.Rounded.Apps else Icons.Outlined.Apps
                        MainTab.HELD -> if (selected) Icons.Rounded.Inbox else Icons.Outlined.Inbox
                        MainTab.INSIGHTS -> if (selected) Icons.Rounded.Insights else Icons.Outlined.Insights
                        MainTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
                    }
                    val badgeCount = if (tab == MainTab.HELD) heldCount else 0
                    val showErrorDot = hasMissingPermission && tab == MainTab.SETTINGS
                    NavigationBarItem(
                        selected = selected,
                        onClick = { onSelectTab(tab) },
                        modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (showErrorDot) {
                                        Badge(containerColor = MaterialTheme.colorScheme.error)
                                    } else if (badgeCount > 0) {
                                        Badge(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = MaterialTheme.colorScheme.onPrimary,
                                        ) {
                                            Text(
                                                text = if (badgeCount > 99) "99+" else "$badgeCount",
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                        }
                                    }
                                },
                            ) {
                                Icon(imageVector = icon, contentDescription = tab.label)
                            }
                        },
                        label = {
                            val localizedLabel = when (tab) {
                                MainTab.HOME -> strings.tabHome
                                MainTab.APPS -> strings.tabApps
                                MainTab.HELD -> strings.tabHeld
                                MainTab.INSIGHTS -> strings.tabInsights
                                MainTab.SETTINGS -> strings.tabSettings
                            }
                            Text(
                                text = localizedLabel,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
fun HeadsUpNotificationBanner(
    banner: ActiveBanner?,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onClose: () -> Unit,
) {
    val semantic = LocalSemanticColors.current
    AnimatedVisibility(
        visible = banner != null,
        enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        if (banner != null) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = 8.dp,
                shadowElevation = 10.dp,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (banner.exceptionReason != null) {
                        semantic.exception
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("heads_up_banner"),
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AppIconBadge(iconKey = banner.appIconKey, color = banner.appColor, size = 38.dp)
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = banner.appName,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Allowed now",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = semantic.allowed,
                                )
                            }
                            if (banner.exceptionReason != null) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = semantic.exception,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "Exception: ${banner.exceptionReason}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = semantic.exception,
                                    )
                                }
                            }
                        }
                        IconButton(onClick = onClose) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close banner",
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = banner.sender,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = banner.preview,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(
                            onClick = onOpen,
                            modifier = Modifier.testTag("banner_open_button"),
                        ) {
                            Text("Open")
                        }
                        TextButton(
                            onClick = onDismiss,
                            modifier = Modifier.testTag("banner_dismiss_button"),
                        ) {
                            Text("Dismiss")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingToastPill(
    toast: ToastMessage?,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AnimatedVisibility(
        visible = toast != null,
        enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        modifier = modifier,
    ) {
        if (toast != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.inverseSurface,
                shadowElevation = 6.dp,
                modifier = Modifier.padding(horizontal = 16.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    Text(
                        text = toast.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.inverseOnSurface,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    if (toast.actionLabel != null) {
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(onClick = onAction) {
                            Text(
                                text = toast.actionLabel,
                                color = MaterialTheme.colorScheme.inversePrimary,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    useMascotArt: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val spec = LocalThemeVisualSpec.current
    ThemeCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(spec.cardRadius))
                    .background(
                        if (useMascotArt) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainerHigh,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = if (useMascotArt) Icons.Outlined.NotificationsPaused else Icons.Outlined.NotificationsOff,
                    contentDescription = null,
                    tint = if (useMascotArt) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
    }
}

/**
 * High-contrast red warning card shown whenever a required Android permission or listener
 * is missing, clearly explaining why NotiCap cannot act until the user enables it.
 */
@Composable
fun PermissionAlertBanner(
    title: String,
    reason: String,
    actionLabel: String,
    onAction: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryActionLabel: String? = null,
    onSecondaryAction: (() -> Unit)? = null,
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        tonalElevation = 2.dp,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.Top,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.error),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.ErrorOutline,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onError,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = reason,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                    )
                }
            }
            androidx.compose.material3.Button(
                onClick = onAction,
                shape = RoundedCornerShape(14.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text(
                    text = actionLabel,
                    maxLines = 2,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                )
            }
            if (!secondaryActionLabel.isNullOrBlank() && onSecondaryAction != null) {
                androidx.compose.material3.OutlinedButton(
                    onClick = onSecondaryAction,
                    shape = RoundedCornerShape(14.dp),
                    colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(
                        text = secondaryActionLabel,
                        maxLines = 2,
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                    )
                }
            }
        }
    }
}

