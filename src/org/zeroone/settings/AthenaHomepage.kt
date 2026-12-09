/*
 * SPDX-FileCopyrightText: 2026 ATHENA
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.app.ActivityManager
import android.app.settings.SettingsEnums
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemProperties
import android.provider.Settings
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.aboutphone.AboutDevice
import com.android.settings.display.SmartPixels
import com.android.settings.security.LockscreenDashboardFragment
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.rememberHaptic

/*
 * ATHENA homepage style (LAYOUT_ATHENA in ZeroOneHomepageHero.kt).
 *
 * Built on the ZeroOne homepage: it reads the same live snapshot of TopLevelSettings
 * (LiveHomepageItem), so injected tiles, summaries and visibility controllers keep working, and
 * every tap still goes through TopLevelSettings.triggerHomepagePreferenceClick(). It only changes
 * the presentation: an ATHENA device banner (opens AthenaCenter), the ATHENA Hub tile next to
 * Wi-Fi and Bluetooth tiles, then the top-level entries in rounded group cards. Every colour comes
 * from the Material You (Monet) scheme, so the page follows the system accent colour.
 */

/** ATHENA palette. */
internal object AthenaPalette {
    val Gold = Color(0xFFE2B85C)
    val GoldDeep = Color(0xFF7A5A12) // gold text on light surfaces (WCAG AA)
    val Night = Color(0xFF070916)
    val Indigo = Color(0xFF181F4A)
    val IndigoLight = Color(0xFF2A3370)
    val Ivory = Color(0xFFF6F1E6)
    val Ink = Color(0xFF1C2452)
}

private const val ATHENA_CENTER_PACKAGE = "org.athena.center"
private const val ATHENA_CENTER_ACTIVITY = "org.athena.center.MainActivity"

// ATHENA screens from the athena-17-ui-controls change. Referenced by name and shown only when
// the class is present, so this homepage does not depend on that change being merged.
private const val ATHENA_STATUSBAR_FRAGMENT = "com.android.settings.athena.AthenaStatusBarSettings"
private const val ATHENA_DOZE_FRAGMENT = "com.android.settings.athena.AthenaDozeBrightness"

private fun settingsClassExists(className: String): Boolean =
    runCatching { Class.forName(className, false, AthenaPalette::class.java.classLoader) }.isSuccess

private val ATHENA_VERSION_PROPS = listOf(
    "ro.athena.display.version",
    "ro.athena.version",
    "ro.lineage.version",
    "ro.zeroone.version",
)

/** Intent that opens AthenaCenter, or null when the app is not installed. */
internal fun athenaCenterIntent(context: Context): Intent? {
    val pm = context.packageManager
    val explicit = Intent(Intent.ACTION_MAIN)
        .setClassName(ATHENA_CENTER_PACKAGE, ATHENA_CENTER_ACTIVITY)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    if (explicit.resolveActivity(pm) != null) return explicit
    return pm.getLaunchIntentForPackage(ATHENA_CENTER_PACKAGE)
        ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
}

/** ro.athena.(display.)version, falling back to the Lineage/ZeroOne version, then Android's. */
internal fun readAthenaVersionLabel(): String =
    ATHENA_VERSION_PROPS.firstNotNullOfOrNull { prop ->
        runCatching { SystemProperties.get(prop, "") }.getOrDefault("").trim().ifEmpty { null }
    } ?: Build.VERSION.RELEASE

private fun openAboutDevice(context: Context) {
    SubSettingLauncher(context)
        .setDestination(AboutDevice::class.java.name)
        .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
        .setIsSecondLayerPage(true)
        .launch()
}

private fun openAthenaCenter(context: Context) {
    val intent = athenaCenterIntent(context)
    if (intent == null || runCatching { context.startActivity(intent) }.isFailure) {
        openAboutDevice(context)
    }
}

/** Where the ATHENA Hub tile goes: AthenaCenter, else ZeroOne Hub, else nothing. */
private enum class AthenaHubTarget { ATHENA_CENTER, ZEROONE_HUB, NONE }

private fun resolveHubTarget(context: Context): AthenaHubTarget = when {
    athenaCenterIntent(context) != null -> AthenaHubTarget.ATHENA_CENTER
    runCatching {
        ZeroOneHubLink.intent(null).resolveActivity(context.packageManager) != null
    }.getOrDefault(false) -> AthenaHubTarget.ZEROONE_HUB
    else -> AthenaHubTarget.NONE
}

/** Live values for the device banner chips and the Wi-Fi / Bluetooth tiles. Null = unknown. */
private data class AthenaDeviceStats(
    val batteryPct: Int?,
    val storageUsedPct: Int?,
    val ramGb: Int?,
    val wifiOn: Boolean?,
    val bluetoothOn: Boolean?,
)

/** Cheap reads (battery property, StatFs, MemoryInfo, adapter state). Call off the main thread. */
private fun readAthenaDeviceStats(context: Context): AthenaDeviceStats {
    val battery = runCatching {
        context.getSystemService(BatteryManager::class.java)
            ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
            ?.takeIf { it in 0..100 }
    }.getOrNull()
    val storage = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        if (total > 0L) {
            (((total - stat.availableBytes).coerceAtLeast(0L) * 100L) / total).toInt().coerceIn(0, 100)
        } else {
            null
        }
    }.getOrNull()
    val ram = runCatching {
        val am = context.getSystemService(ActivityManager::class.java) ?: return@runCatching null
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        val gib = info.totalMem / (1024.0 * 1024.0 * 1024.0)
        if (gib > 0.0) ceil(gib).toInt() else null
    }.getOrNull()
    val wifi = runCatching { context.getSystemService(WifiManager::class.java)?.isWifiEnabled }
        .getOrNull()
    val bluetooth = runCatching {
        context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled
    }.getOrNull()
    return AthenaDeviceStats(battery, storage, ram, wifi, bluetooth)
}

/** Opens a Settings action (e.g. Wi-Fi settings) inside this app; false when it cannot. */
private fun openSettingsAction(context: Context, action: String): Boolean = runCatching {
    val intent = Intent(action).setPackage(context.packageName)
    if (intent.resolveActivity(context.packageManager) == null) return@runCatching false
    context.startActivity(intent)
    true
}.getOrDefault(false)

private enum class AthenaAccent { PRIMARY, SECONDARY, TERTIARY, GOLD, INDIGO }

private data class AthenaGroupSpec(
    @StringRes val titleRes: Int,
    val accent: AthenaAccent,
    val keys: List<String>,
)

/** Top-level preference keys (zeroone_top_level_settings.xml) per group, in display order. */
private val ATHENA_GROUPS = listOf(
    AthenaGroupSpec(
        titleRes = R.string.athena_home_group_personalization,
        accent = AthenaAccent.GOLD,
        keys = listOf("top_level_wallpaper", "top_level_zeroone_hub"),
    ),
    AthenaGroupSpec(
        titleRes = R.string.athena_home_group_connectivity,
        accent = AthenaAccent.PRIMARY,
        keys = listOf("top_level_network", "top_level_connected_devices"),
    ),
    AthenaGroupSpec(
        titleRes = R.string.athena_home_group_device,
        accent = AthenaAccent.TERTIARY,
        keys = listOf(
            "top_level_display",
            "top_level_sound",
            "top_level_battery",
            "top_level_storage",
            "top_level_notifications",
            "top_level_priority_modes",
        ),
    ),
    AthenaGroupSpec(
        titleRes = R.string.athena_home_group_privacy,
        accent = AthenaAccent.SECONDARY,
        keys = listOf(
            "top_level_safety_center",
            "top_level_security",
            "top_level_privacy",
            "top_level_location",
            "top_level_accounts",
            "top_level_accounts_and_backup",
            "top_level_wb",
            "top_level_supervision",
            "top_level_emergency",
        ),
    ),
    AthenaGroupSpec(
        titleRes = R.string.athena_home_group_system,
        accent = AthenaAccent.INDIGO,
        keys = listOf(
            "top_level_apps",
            "top_level_accessibility",
            "top_level_communal",
            "top_level_system",
            "top_level_support",
            "top_level_about_device",
        ),
    ),
)

private val ATHENA_ICONS: Map<String, ImageVector> = mapOf(
    "top_level_network" to Icons.Rounded.Wifi,
    "top_level_connected_devices" to Icons.Rounded.Bluetooth,
    "top_level_display" to Icons.Rounded.Palette,
    "top_level_sound" to Icons.AutoMirrored.Rounded.VolumeUp,
    "top_level_battery" to Icons.Rounded.BatteryFull,
    "top_level_storage" to Icons.Rounded.Storage,
    "top_level_notifications" to Icons.Rounded.Notifications,
    "top_level_priority_modes" to Icons.Rounded.DoNotDisturbOn,
    "top_level_wallpaper" to Icons.Rounded.Wallpaper,
    "top_level_zeroone_hub" to Icons.Rounded.AutoAwesome,
    "top_level_safety_center" to Icons.Rounded.Shield,
    "top_level_security" to Icons.Rounded.Shield,
    "top_level_privacy" to Icons.Rounded.PrivacyTip,
    "top_level_location" to Icons.Rounded.LocationOn,
    "top_level_accounts" to Icons.Rounded.Key,
    "top_level_accounts_and_backup" to Icons.Rounded.ManageAccounts,
    "top_level_wb" to Icons.Rounded.SelfImprovement,
    "top_level_supervision" to Icons.Rounded.FamilyRestroom,
    "top_level_emergency" to Icons.Rounded.HealthAndSafety,
    "top_level_apps" to Icons.Rounded.Apps,
    "top_level_accessibility" to Icons.Rounded.AccessibilityNew,
    "top_level_communal" to Icons.Rounded.Widgets,
    "top_level_system" to Icons.Rounded.Settings,
    "top_level_support" to Icons.AutoMirrored.Rounded.HelpOutline,
    "top_level_about_device" to Icons.Rounded.Info,
)

/** Icon for an injected tile (GMS/OEM EXTRA_SETTINGS) that is not in [ATHENA_ICONS]. */
private fun iconForExtraTile(item: LiveHomepageItem): ImageVector {
    val k = item.key.lowercase(Locale.US)
    val t = item.title.lowercase(Locale.US)
    return when {
        "google" in k || "account" in k -> Icons.Rounded.AccountCircle
        "wellbeing" in k || "parental" in k -> Icons.Rounded.SelfImprovement
        "emergency" in k || "safety" in k -> Icons.Rounded.HealthAndSafety
        "password" in k || "autofill" in k || "passkey" in t -> Icons.Rounded.Key
        "privacy" in k -> Icons.Rounded.PrivacyTip
        "security" in k -> Icons.Rounded.Shield
        "help" in k || "support" in k || "tip" in k -> Icons.AutoMirrored.Rounded.HelpOutline
        else -> Icons.Rounded.Tune
    }
}

private data class AthenaRow(
    val key: String,
    val title: String,
    val summary: String?,
    val icon: ImageVector,
    val onClick: () -> Unit,
)

private data class AthenaGroup(
    val title: String,
    val accent: AthenaAccent,
    val rows: List<AthenaRow>,
)

/**
 * The ATHENA homepage body: device banner, ATHENA Hub + Wi-Fi/Bluetooth tiles, then the
 * top-level entries grouped in cards.
 * Every visible top-level preference ends up in exactly one group; injected tiles and keys no
 * group lists go to "More settings", so nothing that TopLevelSettings shows is lost.
 */
@Composable
internal fun AthenaHomepageSections(
    items: List<LiveHomepageItem>,
    deviceName: String,
    onItemClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val haptic = rememberHaptic()
    val versionLabel = remember { readAthenaVersionLabel() }
    val hubTarget = remember(items) { resolveHubTarget(context) }
    val hasHubItem = items.any { it.key == "top_level_zeroone_hub" }
    val appContext = context.applicationContext
    val stats by produceState<AthenaDeviceStats?>(initialValue = null, items) {
        value = withContext(Dispatchers.IO) {
            runCatching { readAthenaDeviceStats(appContext) }.getOrNull()
        }
    }
    val hasNetwork = items.any { it.key == "top_level_network" }
    val hasConnectedDevices = items.any { it.key == "top_level_connected_devices" }

    val lockTitle = stringResource(R.string.lockscreen_settings_title)
    val lockSummary = stringResource(R.string.athena_home_lockscreen_summary)
    val pixelsTitle = stringResource(R.string.smart_pixels_title)
    val pixelsSummary = stringResource(R.string.athena_home_smart_pixels_summary)
    val moreTitle = stringResource(R.string.athena_home_group_more)
    val statusBarTitle = stringResource(R.string.athena_home_statusbar_title)
    val statusBarSummary = stringResource(R.string.athena_home_statusbar_summary)
    val dozeTitle = stringResource(R.string.athena_home_doze_brightness_title)
    val dozeSummary = stringResource(R.string.athena_home_doze_brightness_summary)
    val hasStatusBarScreen = remember { settingsClassExists(ATHENA_STATUSBAR_FRAGMENT) }
    val hasDozeScreen = remember { settingsClassExists(ATHENA_DOZE_FRAGMENT) }

    val groups = remember(items, hasStatusBarScreen, hasDozeScreen) {
        val byKey = items.associateBy { it.key }
        val used = HashSet<String>()
        fun live(key: String): AthenaRow? {
            val item = byKey[key] ?: return null
            used += key
            return AthenaRow(
                key = key,
                title = item.title,
                summary = item.summary,
                icon = ATHENA_ICONS[key] ?: iconForExtraTile(item),
                onClick = {
                    haptic(Haptic.CLICK)
                    onItemClick(key)
                },
            )
        }

        val out = ATHENA_GROUPS.map { spec ->
            val rows = mutableListOf<AthenaRow>()
            if (spec.accent == AthenaAccent.GOLD) {
                // Personalization: the ATHENA customization screens first. AthenaCenter itself is
                // the ATHENA Hub tile above the list, so it has no row here.
                rows += AthenaRow("athena_lockscreen", lockTitle, lockSummary, Icons.Rounded.Lock) {
                    haptic(Haptic.CLICK)
                    SubSettingLauncher(context)
                        .setDestination(LockscreenDashboardFragment::class.java.name)
                        .setTitleRes(R.string.lockscreen_settings_title)
                        .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                        .launch()
                }
                rows += AthenaRow("athena_smart_pixels", pixelsTitle, pixelsSummary, Icons.Rounded.GridView) {
                    haptic(Haptic.CLICK)
                    SubSettingLauncher(context)
                        .setDestination(SmartPixels::class.java.name)
                        .setTitleRes(R.string.smart_pixels_title)
                        .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                        .launch()
                }
                if (hasStatusBarScreen) {
                    rows += AthenaRow("athena_statusbar", statusBarTitle, statusBarSummary, Icons.Rounded.Tune) {
                        haptic(Haptic.CLICK)
                        SubSettingLauncher(context)
                            .setDestination(ATHENA_STATUSBAR_FRAGMENT)
                            .setTitleRes(R.string.athena_home_statusbar_title)
                            .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                            .launch()
                    }
                }
                if (hasDozeScreen) {
                    rows += AthenaRow("athena_doze_brightness", dozeTitle, dozeSummary, Icons.Rounded.Brightness6) {
                        haptic(Haptic.CLICK)
                        SubSettingLauncher(context)
                            .setDestination(ATHENA_DOZE_FRAGMENT)
                            .setTitleRes(R.string.athena_home_doze_brightness_title)
                            .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                            .launch()
                    }
                }
            }
            spec.keys.forEach { key -> live(key)?.let { rows += it } }
            AthenaGroup(context.getString(spec.titleRes), spec.accent, rows)
        }.filter { it.rows.isNotEmpty() }

        val extra = items.filter { it.key !in used }.mapNotNull { live(it.key) }
        if (extra.isEmpty()) out else out + AthenaGroup(moreTitle, AthenaAccent.PRIMARY, extra)
    }

    val showHubTile = hubTarget != AthenaHubTarget.NONE || hasHubItem
    val showConnectivityTiles = hasNetwork && hasConnectedDevices

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        AthenaDeviceBanner(
            deviceName = deviceName,
            versionLabel = versionLabel,
            stats = stats,
            onClick = {
                haptic(Haptic.CLICK)
                openAthenaCenter(context)
            },
        )

        if (showHubTile) {
            val openHub: () -> Unit = {
                haptic(Haptic.CLICK)
                val opened = when (hubTarget) {
                    AthenaHubTarget.ATHENA_CENTER -> athenaCenterIntent(context)
                        ?.let { runCatching { context.startActivity(it) }.isSuccess } ?: false
                    AthenaHubTarget.ZEROONE_HUB ->
                        runCatching { context.startActivity(ZeroOneHubLink.intent(null)) }.isSuccess
                    AthenaHubTarget.NONE -> false
                }
                if (!opened && hasHubItem) onItemClick("top_level_zeroone_hub")
            }
            if (showConnectivityTiles) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AthenaHubTile(
                        onClick = openHub,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        AthenaToggleTile(
                            title = stringResource(R.string.wifi_settings),
                            on = stats?.wifiOn,
                            icon = Icons.Rounded.Wifi,
                            onClick = {
                                haptic(Haptic.CLICK)
                                if (!openSettingsAction(context, Settings.ACTION_WIFI_SETTINGS)) {
                                    onItemClick("top_level_network")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                        AthenaToggleTile(
                            title = stringResource(R.string.bluetooth_settings_title),
                            on = stats?.bluetoothOn,
                            icon = Icons.Rounded.Bluetooth,
                            onClick = {
                                haptic(Haptic.CLICK)
                                if (!openSettingsAction(context, Settings.ACTION_BLUETOOTH_SETTINGS)) {
                                    onItemClick("top_level_connected_devices")
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                        )
                    }
                }
            } else {
                AthenaHubTile(onClick = openHub, modifier = Modifier.fillMaxWidth())
            }
        }

        groups.forEach { group -> AthenaGroupCard(group) }
    }
}

/**
 * ATHENA colours. The ATHENA elements use the fixed Brazil palette (res/values/athena_brazil_colors,
 * dark variants in values-night); cards and body text keep the Material You surfaces.
 */
private data class AthenaColors(
    val card: Color,
    val banner: Color,
    val onBanner: Color,
    val onBannerVariant: Color,
    val chip: Color,
    val logo: Color,
    val onLogo: Color,
    val hub: Color,
    val onHub: Color,
    val hubDots: List<Color>,
    val stripe: List<Color>,
    val accent: Color,
    val groupTitle: Color,
    val iconTile: Color,
    val onIconTile: Color,
    val text: Color,
    val textVariant: Color,
)

@Composable
private fun athenaColors(): AthenaColors {
    val cs = MaterialTheme.colorScheme
    val dark = isSystemInDarkTheme()
    val green = colorResource(R.color.athena_br_green)
    val greenDark = colorResource(R.color.athena_br_green_dark)
    val yellow = colorResource(R.color.athena_br_yellow)
    val blue = colorResource(R.color.athena_br_blue)
    val white = colorResource(R.color.athena_br_white)
    val accent = colorResource(R.color.athena_br_accent)
    return AthenaColors(
        card = if (dark) cs.surfaceContainerHigh else cs.surfaceContainerLowest,
        banner = greenDark,
        onBanner = white,
        onBannerVariant = white.copy(alpha = 0.85f),
        chip = colorResource(R.color.athena_br_chip),
        logo = yellow,
        onLogo = blue,
        hub = yellow,
        onHub = blue,
        hubDots = listOf(green, blue, white),
        stripe = listOf(green, yellow, blue),
        accent = accent,
        groupTitle = colorResource(R.color.athena_br_category_title),
        iconTile = colorResource(R.color.athena_br_icon_tile),
        onIconTile = accent,
        text = cs.onSurface,
        textVariant = cs.onSurfaceVariant,
    )
}

/** Device banner: "A" logo, device name, ATHENA/Android version and battery/storage/RAM chips. */
@Composable
private fun AthenaDeviceBanner(
    deviceName: String,
    versionLabel: String,
    stats: AthenaDeviceStats?,
    onClick: () -> Unit,
) {
    val colors = athenaColors()
    val versionLine = stringResource(R.string.athena_home_version, versionLabel, Build.VERSION.RELEASE)
    val headerCd = stringResource(R.string.athena_home_header_cd)
    val percent = remember { NumberFormat.getPercentInstance() }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = colors.banner,
        modifier = Modifier
            .fillMaxWidth()
            .semantics { contentDescription = "$deviceName, $versionLine. $headerCd" },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Big translucent "A" triangle in the top-end corner.
            Image(
                painter = painterResource(R.drawable.athena_banner_triangle),
                contentDescription = null,
                colorFilter = ColorFilter.tint(colors.logo),
                alpha = 0.22f,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .offset(x = 28.dp, y = (-24).dp)
                    .size(150.dp),
            )
            Column(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AthenaLogoSquare(size = 52.dp, corner = 18.dp, colors = colors)
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = deviceName,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = colors.onBanner,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = versionLine,
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.onBannerVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    val chips = buildList<Pair<String, String>> {
                        stats?.batteryPct?.let {
                            add(stringResource(R.string.athena_home_chip_battery) to percent.format(it / 100.0))
                        }
                        stats?.storageUsedPct?.let {
                            add(stringResource(R.string.athena_home_chip_storage) to percent.format(it / 100.0))
                        }
                        stats?.ramGb?.let {
                            add(stringResource(R.string.athena_home_chip_ram) to
                                stringResource(R.string.athena_home_ram_value, it))
                        }
                    }
                    if (chips.isNotEmpty()) {
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            chips.forEach { (label, value) ->
                                AthenaBannerChip(
                                    label = label,
                                    value = value,
                                    colors = colors,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
                // Thin green / yellow / blue stripe along the bottom edge.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp),
                ) {
                    colors.stripe.forEach { stripe ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(stripe),
                        )
                    }
                }
            }
        }
    }
}

/** Accent square with the ATHENA "A". */
@Composable
private fun AthenaLogoSquare(size: Dp, corner: Dp, colors: AthenaColors) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(corner))
            .background(colors.logo),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "A",
            fontSize = (size.value * 0.46f).sp,
            fontWeight = FontWeight.Bold,
            color = colors.onLogo,
        )
    }
}

@Composable
private fun AthenaBannerChip(label: String, value: String, colors: AthenaColors, modifier: Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(colors.chip)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            text = value,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            color = colors.onBanner,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        Text(
            text = label,
            fontSize = 12.sp,
            color = colors.onBannerVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Big accent tile that opens the ATHENA Hub, with three overlapping Monet dots. */
@Composable
private fun AthenaHubTile(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = athenaColors()
    val cd = stringResource(R.string.athena_home_hub_cd)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(28.dp),
        color = colors.hub,
        modifier = modifier
            .defaultMinSize(minHeight = 168.dp)
            .semantics { contentDescription = cd },
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
        ) {
            Box(modifier = Modifier.height(30.dp)) {
                colors.hubDots
                    .forEachIndexed { index, dot ->
                        Box(
                            modifier = Modifier
                                .offset(x = (index * 20).dp)
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(dot)
                                .border(2.dp, colors.hub, CircleShape),
                        )
                    }
            }
            Spacer(Modifier.weight(1f, fill = true).defaultMinSize(minHeight = 24.dp))
            Text(
                text = stringResource(R.string.athena_home_hub_title),
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = colors.onHub,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = stringResource(R.string.athena_home_hub_summary),
                fontSize = 13.sp,
                color = colors.onHub.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Wi-Fi / Bluetooth tile: accent icon, title and on/off status. */
@Composable
private fun AthenaToggleTile(
    title: String,
    on: Boolean?,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = athenaColors()
    val status = when (on) {
        true -> stringResource(R.string.switch_on_text)
        false -> stringResource(R.string.switch_off_text)
        null -> null
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = colors.card,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (status != null) {
                    Text(
                        text = status,
                        fontSize = 12.sp,
                        color = colors.textVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

/**
 * Group of entries: rounded 24 dp outer corners, 6 dp corners between items, 3 dp gaps.
 */
@Composable
private fun AthenaGroupCard(group: AthenaGroup) {
    val colors = athenaColors()
    val outer = 24.dp
    val inner = 6.dp

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = group.title,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = colors.groupTitle,
            modifier = Modifier.padding(start = 16.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val last = group.rows.lastIndex
            group.rows.forEachIndexed { index, row ->
                val top = if (index == 0) outer else inner
                val bottom = if (index == last) outer else inner
                AthenaRowItem(
                    row = row,
                    colors = colors,
                    shape = RoundedCornerShape(
                        topStart = top,
                        topEnd = top,
                        bottomStart = bottom,
                        bottomEnd = bottom,
                    ),
                )
            }
        }
    }
}

@Composable
private fun AthenaRowItem(row: AthenaRow, colors: AthenaColors, shape: Shape) {
    Surface(
        onClick = row.onClick,
        shape = shape,
        color = colors.card,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.iconTile),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = row.icon,
                    contentDescription = null,
                    tint = colors.onIconTile,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.text,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!row.summary.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = row.summary,
                        fontSize = 12.sp,
                        color = colors.textVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
