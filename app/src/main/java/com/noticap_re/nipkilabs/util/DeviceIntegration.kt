package com.noticap_re.nipkilabs.util

import android.Manifest
import android.app.Activity
import android.app.ActivityOptions
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ComponentName
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.util.LruCache
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object DeviceIntegration {

    const val DIGEST_CHANNEL_ID = "noticap_digest"
    const val STATUS_CHANNEL_ID = "noticap_status"
    const val KOFI_URL = "https://ko-fi.com/noticap"

    private val iconCache = LruCache<String, Bitmap>(64)

    fun isNotificationListenerEnabled(context: Context): Boolean {
        return NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)
    }

    fun isPostNotificationsGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun isBatteryUnrestricted(context: Context): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    const val MILESTONE_CHANNEL_ID = "noticap_milestone"

    fun createNotificationChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val digest = NotificationChannel(
                DIGEST_CHANNEL_ID,
                "Held digests",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Quiet bundled summaries of held notifications"
                setShowBadge(true)
            }
            val status = NotificationChannel(
                STATUS_CHANNEL_ID,
                "NotiCap status",
                NotificationManager.IMPORTANCE_MIN,
            ).apply {
                description = "Low-priority service and focus status alerts"
                setShowBadge(false)
            }
            val milestone = NotificationChannel(
                MILESTONE_CHANNEL_ID,
                "Daily held milestones",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Celebratory reminders when Held collects a big daily total"
                setShowBadge(false)
                setSound(null, null) // Sound Bucket handles custom synthesized audio cleanly
            }
            nm.createNotificationChannel(digest)
            nm.createNotificationChannel(status)
            nm.createNotificationChannel(milestone)
        }
    }

    fun openNotificationListenerSettings(context: Context): Boolean {
        return tryLaunch(context, Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) ||
            openAppDetailsSettings(context)
    }

    fun openAppNotificationSettings(context: Context, packageName: String = context.packageName): Boolean {
        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
        } else {
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
            }
        }
        return tryLaunch(context, intent) || openAppDetailsSettings(context)
    }

    fun openBatteryOptimizationSettings(context: Context): Boolean {
        val direct = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
        val list = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        return tryLaunch(context, direct) ||
            tryLaunch(context, list) ||
            openAppDetailsSettings(context)
    }

    fun detectDeviceProfile(): com.noticap_re.nipkilabs.data.HyperOsProfile {
        val combined = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        return when {
            combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco") ->
                com.noticap_re.nipkilabs.data.HyperOsProfile.STANDARD
            combined.contains("samsung") ->
                com.noticap_re.nipkilabs.data.HyperOsProfile.SAMSUNG
            combined.contains("oneplus") || combined.contains("oppo") || combined.contains("realme") ->
                com.noticap_re.nipkilabs.data.HyperOsProfile.ONEPLUS_OPPO
            combined.contains("vivo") || combined.contains("iqoo") || combined.contains("honor") ||
                combined.contains("huawei") || combined.contains("tecno") ||
                combined.contains("infinix") || combined.contains("itel") ->
                com.noticap_re.nipkilabs.data.HyperOsProfile.VIVO_HONOR
            else -> com.noticap_re.nipkilabs.data.HyperOsProfile.UNIVERSAL
        }
    }

    fun strictOemAdvice(profile: com.noticap_re.nipkilabs.data.HyperOsProfile): String = when (profile) {
        com.noticap_re.nipkilabs.data.HyperOsProfile.STANDARD, com.noticap_re.nipkilabs.data.HyperOsProfile.BUDGET_GLOBAL ->
            "Xiaomi / HyperOS kills listeners aggressively. Enable Autostart, set Battery Saver to 'No restrictions', and lock NotiCap in Recents."
        com.noticap_re.nipkilabs.data.HyperOsProfile.ONEPLUS_OPPO ->
            "ColorOS / OxygenOS / Realme UI pauses background services. Allow Auto-launch, Background Activity, and disable Sleep Standby Optimization."
        com.noticap_re.nipkilabs.data.HyperOsProfile.VIVO_HONOR ->
            "Vivo / iQOO / Honor / Huawei / Tecno / Infinix block background apps. Enable Auto-start / Manual launch and allow High Background Power."
        com.noticap_re.nipkilabs.data.HyperOsProfile.SAMSUNG ->
            "One UI puts apps to sleep automatically. Add NotiCap to 'Never sleeping apps' under Battery settings and set Battery to Unrestricted."
        com.noticap_re.nipkilabs.data.HyperOsProfile.UNIVERSAL ->
            "Stock Android is gentler, but keep Battery on Unrestricted and disable 'Pause app activity if unused' so NotiCap never stops capping."
    }

    fun isStrictChineseOem(): Boolean {
        val combined = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        return listOf(
            "xiaomi", "redmi", "poco", "oppo", "realme", "oneplus",
            "vivo", "iqoo", "huawei", "honor", "tecno", "infinix", "itel", "meizu", "nubia",
        ).any { combined.contains(it) }
    }

    fun openHyperOsAutostart(context: Context): Boolean {
        val combined = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        val xiaomi = listOf(
            Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.permcenter.autostart.AutoStartManagementActivity")),
            Intent("miui.intent.action.OP_AUTO_START").addCategory(Intent.CATEGORY_DEFAULT),
        )
        val oppoOnePlus = listOf(
            Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.permission.startup.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.coloros.safecenter", "com.coloros.safecenter.startupapp.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.oppo.safe", "com.oppo.safe.permission.startup.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.oplus.safecenter", "com.oplus.safecenter.permission.startup.StartupAppListActivity")),
            Intent().setComponent(ComponentName("com.oneplus.security", "com.oneplus.security.chainlaunch.view.ChainLaunchAppListActivity")),
        )
        val vivo = listOf(
            Intent().setComponent(ComponentName("com.iqoo.secure", "com.iqoo.secure.ui.phoneoptimize.AddWhiteListActivity")),
            Intent().setComponent(ComponentName("com.vivo.permissionmanager", "com.vivo.permissionmanager.activity.BgStartUpManagerActivity")),
        )
        val huaweiHonor = listOf(
            Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.startupmgr.ui.StartupNormalAppListActivity")),
            Intent().setComponent(ComponentName("com.hihonor.systemmanager", "com.hihonor.systemmanager.startupmgr.ui.StartupNormalAppListActivity")),
            Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.optimize.process.ProtectActivity")),
        )
        val transsion = listOf(
            Intent().setComponent(ComponentName("com.transsion.phonemaster", "com.cyin.himgr.autostart.AutoStartActivity")),
            Intent().setComponent(ComponentName("com.itel.autobootmanager", "com.itel.autobootmanager.activity.AutoBootMgrActivity")),
        )
        val asus = listOf(
            Intent().setComponent(ComponentName("com.asus.mobilemanager", "com.asus.mobilemanager.autostart.AutoStartActivity")),
        )
        val ordered = when {
            combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco") -> xiaomi
            combined.contains("oppo") || combined.contains("realme") || combined.contains("oneplus") -> oppoOnePlus
            combined.contains("vivo") || combined.contains("iqoo") -> vivo
            combined.contains("huawei") || combined.contains("honor") -> huaweiHonor
            combined.contains("tecno") || combined.contains("infinix") || combined.contains("itel") -> transsion
            combined.contains("asus") -> asus
            else -> emptyList()
        } + xiaomi + oppoOnePlus + vivo + huaweiHonor + transsion + asus

        return ordered.any { tryLaunch(context, it) } || openAppDetailsSettings(context)
    }

    fun openOemBatterySaver(context: Context): Boolean {
        val combined = "${Build.MANUFACTURER} ${Build.BRAND}".lowercase()
        val oemPowerIntents = buildList {
            if (combined.contains("xiaomi") || combined.contains("redmi") || combined.contains("poco")) {
                add(Intent().setComponent(ComponentName("com.miui.powerkeeper", "com.miui.powerkeeper.ui.HiddenAppsConfigActivity")).apply {
                    putExtra("package_name", context.packageName)
                    putExtra("package_label", "NotiCap")
                })
                add(Intent().setComponent(ComponentName("com.miui.securitycenter", "com.miui.powercenter.PowerSettings")))
            }
            if (combined.contains("huawei") || combined.contains("honor")) {
                add(Intent().setComponent(ComponentName("com.huawei.systemmanager", "com.huawei.systemmanager.power.ui.HwPowerManagerActivity")))
                add(Intent().setComponent(ComponentName("com.hihonor.systemmanager", "com.hihonor.systemmanager.power.ui.HwPowerManagerActivity")))
            }
            if (combined.contains("samsung")) {
                add(Intent().setComponent(ComponentName("com.samsung.android.lool", "com.samsung.android.sm.ui.battery.BatteryActivity")))
                add(Intent().setComponent(ComponentName("com.samsung.android.sm", "com.samsung.android.sm.ui.battery.BatteryActivity")))
            }
            if (combined.contains("vivo") || combined.contains("iqoo")) {
                add(Intent().setComponent(ComponentName("com.vivo.abe", "com.vivo.applicationbehaviorengine.ui.ExcessivePowerManagerActivity")))
            }
        }
        return oemPowerIntents.any { tryLaunch(context, it) } || openBatteryOptimizationSettings(context)
    }

    fun openAppDetailsSettings(context: Context, packageName: String = context.packageName): Boolean {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
        }
        return tryLaunch(context, intent)
    }

    fun openKofiInBrowser(context: Context): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(KOFI_URL))
        return tryLaunch(context, intent)
    }

    fun isAppInstalled(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        return runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName) != null
        }.getOrDefault(false)
    }

    fun launchApp(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        val launchIntent = runCatching {
            context.packageManager.getLaunchIntentForPackage(packageName)
        }.getOrNull() ?: return false
        launchIntent.addFlags(Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        return tryLaunch(context, launchIntent)
    }

    fun openUrl(context: Context, url: String): Boolean {
        val trimmed = url.trim()
        if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            return false
        }
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(trimmed))
        return tryLaunch(context, intent)
    }

    fun launchPendingIntent(context: Context, pendingIntent: PendingIntent): Boolean {
        val launchContext = unwrapActivity(context) ?: context
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val opts = ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(
                        ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED,
                    )
                pendingIntent.send(launchContext, 0, null, null, null, null, opts.toBundle())
            } else {
                pendingIntent.send(launchContext, 0, null)
            }
            true
        }.getOrDefault(false)
    }

    private tailrec fun unwrapActivity(context: Context): Activity? = when (context) {
        is Activity -> context
        is ContextWrapper -> unwrapActivity(context.baseContext)
        else -> null
    }

    fun loadAppIconBitmap(context: Context, packageName: String): Bitmap? {
        iconCache.get(packageName)?.let { return it }
        return runCatching {
            val drawable: Drawable = context.packageManager.getApplicationIcon(packageName)
            val size = 84
            val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawable.setBounds(0, 0, size, size)
            drawable.draw(canvas)
            iconCache.put(packageName, bitmap)
            bitmap
        }.getOrNull()
    }

    private fun tryLaunch(context: Context, intent: Intent): Boolean {
        return runCatching {
            if (unwrapActivity(context) == null) {
                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
