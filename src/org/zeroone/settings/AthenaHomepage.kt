/*
 * SPDX-FileCopyrightText: 2026 ATHENA
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.animation.ValueAnimator
import android.app.settings.SettingsEnums
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.hardware.display.DisplayManager
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.StatFs
import android.os.SystemProperties
import android.provider.Settings
import android.text.format.Formatter
import android.view.Display
import androidx.annotation.StringRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.FamilyRestroom
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.aboutphone.AboutDevice
import com.android.settings.display.SmartPixels
import com.android.settings.security.LockscreenDashboardFragment
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt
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

/** Live values for the device card, shortcuts and block tags. Null = unknown (item hidden). */
private data class AthenaDeviceStats(
    val batteryPct: Int?,
    val charging: Boolean?,
    val storageUsedPct: Int?,
    val storageFree: String?,
    val wifiOn: Boolean?,
    val bluetoothOn: Boolean?,
    val internetOn: Boolean?,
    val darkThemeOn: Boolean?,
    val batterySaverOn: Boolean?,
    val refreshRateHz: Int?,
)

/**
 * Cheap reads (battery property, StatFs, adapter/connectivity/power state, display mode).
 * Call off the main thread; every value is wrapped so one failure only hides its own item.
 */
private fun readAthenaDeviceStats(context: Context): AthenaDeviceStats {
    val bm = runCatching { context.getSystemService(BatteryManager::class.java) }.getOrNull()
    val battery = runCatching {
        bm?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)?.takeIf { it in 0..100 }
    }.getOrNull()
    val charging = runCatching { bm?.isCharging }.getOrNull()
    var storagePct: Int? = null
    var storageFree: String? = null
    runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val total = stat.totalBytes
        val free = stat.availableBytes.coerceAtLeast(0L)
        if (total > 0L) {
            storagePct = (((total - free).coerceAtLeast(0L) * 100L) / total).toInt().coerceIn(0, 100)
            storageFree = Formatter.formatShortFileSize(context, free)
        }
    }
    val wifi = runCatching { context.getSystemService(WifiManager::class.java)?.isWifiEnabled }
        .getOrNull()
    val bluetooth = runCatching {
        context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled
    }.getOrNull()
    val internet = runCatching {
        context.getSystemService(ConnectivityManager::class.java)?.let { it.activeNetwork != null }
    }.getOrNull()
    val dark = runCatching {
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
    }.getOrNull()
    val saver = runCatching { context.getSystemService(PowerManager::class.java)?.isPowerSaveMode }
        .getOrNull()
    val refresh = runCatching {
        context.getSystemService(DisplayManager::class.java)
            ?.getDisplay(Display.DEFAULT_DISPLAY)?.mode?.refreshRate?.roundToInt()
    }.getOrNull()
    return AthenaDeviceStats(
        batteryPct = battery,
        charging = charging,
        storageUsedPct = storagePct,
        storageFree = storageFree,
        wifiOn = wifi,
        bluetoothOn = bluetooth,
        internetOn = internet,
        darkThemeOn = dark,
        batterySaverOn = saver,
        refreshRateHz = refresh,
    )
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

/** A home block: a few top-level entries shown as one tile in the 2-column grid. */
private enum class AthenaBlockTone { PRIMARY, SECONDARY, TERTIARY }

private data class AthenaBlockSpec(
    val id: String,
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    val tone: AthenaBlockTone,
    val keys: List<String>,
)

/** Grid blocks, in order. Keys that are not on the device are skipped; empty blocks are hidden. */
private val ATHENA_BLOCKS = listOf(
    AthenaBlockSpec(
        id = "network",
        titleRes = R.string.athena_home_block_network,
        icon = Icons.Rounded.Wifi,
        tone = AthenaBlockTone.PRIMARY,
        keys = listOf("top_level_network", "top_level_connected_devices"),
    ),
    AthenaBlockSpec(
        id = "apps",
        titleRes = R.string.athena_home_block_apps,
        icon = Icons.Rounded.Apps,
        tone = AthenaBlockTone.SECONDARY,
        keys = listOf("top_level_apps", "top_level_notifications", "top_level_priority_modes"),
    ),
    AthenaBlockSpec(
        id = "display",
        titleRes = R.string.athena_home_block_display,
        icon = Icons.Rounded.Palette,
        tone = AthenaBlockTone.TERTIARY,
        keys = listOf("top_level_display", "top_level_sound", "top_level_wallpaper"),
    ),
    AthenaBlockSpec(
        id = "security",
        titleRes = R.string.athena_home_block_security,
        icon = Icons.Rounded.Shield,
        tone = AthenaBlockTone.PRIMARY,
        keys = listOf(
            "top_level_safety_center",
            "top_level_security",
            "top_level_privacy",
            "top_level_location",
            "top_level_emergency",
        ),
    ),
    AthenaBlockSpec(
        id = "power",
        titleRes = R.string.athena_home_block_power,
        icon = Icons.Rounded.BatteryFull,
        tone = AthenaBlockTone.SECONDARY,
        keys = listOf("top_level_battery", "top_level_storage"),
    ),
    AthenaBlockSpec(
        id = "system",
        titleRes = R.string.athena_home_block_system,
        icon = Icons.Rounded.Settings,
        tone = AthenaBlockTone.TERTIARY,
        keys = listOf("top_level_system", "top_level_about_device"),
    ),
)

private data class AthenaBlock(
    val id: String,
    val title: String,
    val summary: String,
    val tag: String?,
    val icon: ImageVector,
    val tone: AthenaBlockTone,
    val rows: List<AthenaRow>,
)

/**
 * The ATHENA homepage body (modern layout): device card (storage / battery meters and four
 * shortcuts), the ATHENA HUB card, a 2-column grid of blocks that group the top-level entries,
 * then every other entry in rounded groups. Every visible top-level preference stays reachable:
 * a block opens it directly (one entry) or lists its entries in a bottom sheet (several), and
 * anything no block or group lists goes to "More settings".
 */
@OptIn(ExperimentalMaterial3Api::class)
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
    val itemKeys = remember(items) { items.mapTo(HashSet()) { it.key } }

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

    fun rowFor(item: LiveHomepageItem): AthenaRow = AthenaRow(
        key = item.key,
        title = item.title,
        summary = item.summary,
        icon = ATHENA_ICONS[item.key] ?: iconForExtraTile(item),
        onClick = {
            haptic(Haptic.CLICK)
            onItemClick(item.key)
        },
    )

    // Blocks: only keys present on this device; a block with no entries is not shown.
    val blockTitles = ATHENA_BLOCKS.associate { it.id to stringResource(it.titleRes) }
    val blocks = remember(items) {
        val byKey = items.associateBy { it.key }
        ATHENA_BLOCKS.mapNotNull { spec ->
            val rows = spec.keys.mapNotNull { key -> byKey[key]?.let { rowFor(it) } }
            if (rows.isEmpty()) {
                null
            } else {
                AthenaBlock(
                    id = spec.id,
                    title = blockTitles[spec.id].orEmpty(),
                    summary = rows.joinToString(", ") { it.title },
                    tag = null,
                    icon = spec.icon,
                    tone = spec.tone,
                    rows = rows,
                )
            }
        }
    }
    val blockKeys = remember(blocks) { blocks.flatMap { b -> b.rows.map { it.key } }.toHashSet() }

    // Everything else, in the existing groups; leftovers (injected tiles...) in "More settings".
    val groups = remember(items, blockKeys, hasStatusBarScreen, hasDozeScreen) {
        val byKey = items.associateBy { it.key }
        val used = HashSet<String>(blockKeys)
        fun live(key: String): AthenaRow? {
            if (key in used) return null
            val item = byKey[key] ?: return null
            used += key
            return rowFor(item)
        }

        val out = ATHENA_GROUPS.map { spec ->
            val rows = mutableListOf<AthenaRow>()
            if (spec.accent == AthenaAccent.GOLD) {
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

    var openBlock by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        AthenaDeviceCard(
            deviceName = deviceName,
            versionLabel = versionLabel,
            stats = stats,
            onOpenAbout = {
                haptic(Haptic.CLICK)
                openAboutDevice(context)
            },
            onOpenStorage = if ("top_level_storage" in itemKeys) {
                { haptic(Haptic.CLICK); onItemClick("top_level_storage") }
            } else {
                null
            },
            onOpenBattery = if ("top_level_battery" in itemKeys) {
                { haptic(Haptic.CLICK); onItemClick("top_level_battery") }
            } else {
                null
            },
            onShortcut = { shortcut ->
                haptic(Haptic.CLICK)
                if (shortcut == AthenaShortcut.INTERNET && "top_level_network" in itemKeys) {
                    // Internet is the top-level "Network & internet" screen itself.
                    onItemClick("top_level_network")
                } else {
                    val (action, fallbackKey) = when (shortcut) {
                        AthenaShortcut.INTERNET ->
                            Settings.ACTION_WIRELESS_SETTINGS to "top_level_network"
                        AthenaShortcut.BLUETOOTH ->
                            Settings.ACTION_BLUETOOTH_SETTINGS to "top_level_connected_devices"
                        AthenaShortcut.DARK_THEME -> ACTION_DARK_THEME_SETTINGS to "top_level_display"
                        AthenaShortcut.BATTERY_SAVER ->
                            Settings.ACTION_BATTERY_SAVER_SETTINGS to "top_level_battery"
                    }
                    if (!openSettingsAction(context, action) && fallbackKey in itemKeys) {
                        onItemClick(fallbackKey)
                    }
                }
            },
        )

        if (hubTarget != AthenaHubTarget.NONE || hasHubItem) {
            AthenaHubCard(
                onCustomize = {
                    haptic(Haptic.CLICK)
                    val opened = when (hubTarget) {
                        AthenaHubTarget.ATHENA_CENTER -> athenaCenterIntent(context)
                            ?.let { runCatching { context.startActivity(it) }.isSuccess } ?: false
                        AthenaHubTarget.ZEROONE_HUB ->
                            runCatching { context.startActivity(ZeroOneHubLink.intent(null)) }.isSuccess
                        AthenaHubTarget.NONE -> false
                    }
                    if (!opened && hasHubItem) onItemClick("top_level_zeroone_hub")
                },
            )
        }

        if (blocks.isNotEmpty()) {
            val percent = remember { NumberFormat.getPercentInstance() }
            val wifiTag = stringResource(R.string.wifi_settings)
            val hzTag = stats?.refreshRateHz?.takeIf { it >= 90 }
                ?.let { stringResource(R.string.athena_home_tag_hz, it) }
            val batteryTag = stats?.batteryPct?.let { percent.format(it / 100.0) }
            val tagged = blocks.map { block ->
                block.copy(
                    tag = when (block.id) {
                        "network" -> if (stats?.wifiOn == true) wifiTag else null
                        "display" -> hzTag
                        "power" -> batteryTag
                        else -> null
                    },
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                tagged.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        pair.forEach { block ->
                            AthenaBlockTile(
                                block = block,
                                onClick = {
                                    if (block.rows.size == 1) {
                                        block.rows.first().onClick()
                                    } else {
                                        haptic(Haptic.CLICK)
                                        openBlock = block.id
                                    }
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }

        groups.forEach { group -> AthenaGroupCard(group) }
    }

    // Intermediate page for a block with several entries: the original entries as a list.
    val sheetBlock = blocks.firstOrNull { it.id == openBlock }
    if (sheetBlock != null) {
        val roles = athenaRoles()
        ModalBottomSheet(
            onDismissRequest = { openBlock = null },
            containerColor = roles.surfaceContainer,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, bottom = 24.dp),
            ) {
                AthenaGroupCard(
                    AthenaGroup(
                        title = sheetBlock.title,
                        accent = AthenaAccent.PRIMARY,
                        rows = sheetBlock.rows.map { row ->
                            row.copy(onClick = {
                                openBlock = null
                                row.onClick()
                            })
                        },
                    ),
                )
            }
        }
    }
}

/*
 * MD3 Expressive rules used below (translated from the md3-expressive kit to Compose):
 * - Colour by role: AthenaRoles reads the Brazil roles (res/values(-night)/athena_brazil_colors).
 * - Tonal surfaces, no shadows: cards are 0 dp-elevation Surfaces on surface containers, with a
 *   1 dp outline where the modern layout asks for one.
 * - Shape: 28 dp cards and blocks, 4 dp inner corners in groups, pills for bars, chips, buttons
 *   and shortcuts; the logo square in the device card is 20 dp as designed.
 * - Type by role (sp): device name 24 bold, ATHENA HUB 22 bold, block and section titles,
 *   body-large 16, body-medium 14, labels 13-14. Nothing below 11 sp.
 * - Motion: cards and blocks spring from 28 to 16 dp while pressed; no animation when the system
 *   animator scale is 0.
 */

private val ShapeLarge = 28.dp
private val ShapePressed = 16.dp
private val ShapeInner = 4.dp

/** ATHENA Brazil MD3 colour roles; light/dark come from the resource qualifiers. */
private data class AthenaRoles(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val primaryContainerDim: Color,
    val containerOutline: Color,
    val secondary: Color,
    val onSecondary: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val cardOutline: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val sectionTitle: Color,
    val logo: Color,
    val meterStorage: Color,
    val toggleOn: Color,
    val onToggleOn: Color,
    val hubTitle: Color,
    val hubButton: Color,
    val onHubButton: Color,
    val green: Color,
    val yellow: Color,
    val white: Color,
)

@Composable
private fun athenaRoles(): AthenaRoles = AthenaRoles(
    primary = colorResource(R.color.athena_md_primary),
    onPrimary = colorResource(R.color.athena_md_on_primary),
    primaryContainer = colorResource(R.color.athena_md_primary_container),
    onPrimaryContainer = colorResource(R.color.athena_md_on_primary_container),
    primaryContainerDim = colorResource(R.color.athena_md_primary_container_dim),
    containerOutline = colorResource(R.color.athena_md_container_outline),
    secondary = colorResource(R.color.athena_md_secondary),
    onSecondary = colorResource(R.color.athena_md_on_secondary),
    tertiary = colorResource(R.color.athena_md_tertiary),
    onTertiary = colorResource(R.color.athena_md_on_tertiary),
    tertiaryContainer = colorResource(R.color.athena_md_tertiary_container),
    onTertiaryContainer = colorResource(R.color.athena_md_on_tertiary_container),
    surfaceContainer = colorResource(R.color.athena_md_surface_container),
    surfaceContainerHigh = colorResource(R.color.athena_md_surface_container_high),
    cardOutline = colorResource(R.color.athena_md_card_outline),
    onSurface = colorResource(R.color.athena_md_on_surface),
    onSurfaceVariant = colorResource(R.color.athena_md_on_surface_variant),
    sectionTitle = colorResource(R.color.athena_md_section_title),
    logo = colorResource(R.color.athena_md_logo_a),
    meterStorage = colorResource(R.color.athena_md_meter_storage),
    toggleOn = colorResource(R.color.athena_md_toggle_on),
    onToggleOn = colorResource(R.color.athena_md_on_toggle_on),
    hubTitle = colorResource(R.color.athena_md_hub_title),
    hubButton = colorResource(R.color.athena_md_hub_button),
    onHubButton = colorResource(R.color.athena_md_on_hub_button),
    green = colorResource(R.color.athena_br_green),
    yellow = colorResource(R.color.athena_br_yellow),
    white = colorResource(R.color.athena_br_white),
)

/** True unless the system animator duration scale is 0 (animations off). */
@Composable
private fun rememberAnimationsEnabled(): Boolean =
    remember { runCatching { ValueAnimator.areAnimatorsEnabled() }.getOrDefault(true) }

/**
 * Expressive press morph: [ShapeLarge] corners that spring to [ShapePressed] while pressed.
 * Snaps (no animation) when animations are off.
 */
@Composable
private fun rememberPressMorphShape(interactionSource: MutableInteractionSource): Shape {
    val pressed by interactionSource.collectIsPressedAsState()
    val animate = rememberAnimationsEnabled()
    val target = if (pressed) ShapePressed else ShapeLarge
    val radius by animateDpAsState(
        targetValue = target,
        animationSpec = if (animate) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMediumLow)
        } else {
            snap()
        },
        label = "athenaPressMorph",
    )
    return RoundedCornerShape(radius)
}

/** Light press feedback for small controls: scale to 0.94 with a spring (none if animations off). */
@Composable
private fun rememberPressScale(interactionSource: MutableInteractionSource): Float {
    val pressed by interactionSource.collectIsPressedAsState()
    val animate = rememberAnimationsEnabled()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = if (animate) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            snap()
        },
        label = "athenaPressScale",
    )
    return scale
}

private enum class AthenaShortcut { INTERNET, BLUETOOTH, DARK_THEME, BATTERY_SAVER }

/** Settings.ACTION_DARK_THEME_SETTINGS, as a literal so it does not depend on the SDK stubs. */
private const val ACTION_DARK_THEME_SETTINGS = "android.settings.DARK_THEME_SETTINGS"

/**
 * Device card: logo square, device name and version (opens About phone), storage and battery
 * meters (open their screens), and four round shortcuts that open their screens and show the
 * current state.
 */
@Composable
private fun AthenaDeviceCard(
    deviceName: String,
    versionLabel: String,
    stats: AthenaDeviceStats?,
    onOpenAbout: () -> Unit,
    onOpenStorage: (() -> Unit)?,
    onOpenBattery: (() -> Unit)?,
    onShortcut: (AthenaShortcut) -> Unit,
) {
    val roles = athenaRoles()
    val versionLine = stringResource(R.string.athena_home_version, versionLabel, Build.VERSION.RELEASE)
    val aboutCd = stringResource(R.string.athena_home_about_cd)
    val percent = remember { NumberFormat.getPercentInstance() }

    Surface(
        shape = RoundedCornerShape(ShapeLarge),
        color = roles.primaryContainer,
        border = BorderStroke(1.dp, roles.containerOutline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Big translucent "A" triangle in the bottom-end corner (decorative).
            Image(
                painter = painterResource(R.drawable.athena_banner_triangle),
                contentDescription = null,
                colorFilter = ColorFilter.tint(roles.logo),
                alpha = 0.18f,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .offset(x = 32.dp, y = 28.dp)
                    .size(170.dp),
            )
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                // Device row: opens About phone.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onOpenAbout, role = Role.Button)
                        .semantics(mergeDescendants = true) {
                            contentDescription = "$deviceName, $versionLine. $aboutCd"
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(roles.primaryContainerDim),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.drawable.athena_logo_a),
                            contentDescription = null,
                            modifier = Modifier.size(width = 32.dp, height = 29.dp),
                        )
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = deviceName,
                            fontSize = 24.sp,
                            lineHeight = 32.sp,
                            fontWeight = FontWeight.Bold,
                            color = roles.onPrimaryContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = versionLine,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            color = roles.onPrimaryContainer.copy(alpha = 0.85f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = roles.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }

                // Storage and battery meters.
                val storagePct = stats?.storageUsedPct
                val batteryPct = stats?.batteryPct
                if (storagePct != null || batteryPct != null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (storagePct != null) {
                            AthenaMeter(
                                label = stringResource(R.string.athena_home_chip_storage),
                                value = percent.format(storagePct / 100.0),
                                fraction = storagePct / 100f,
                                fill = roles.meterStorage,
                                caption = stats?.storageFree
                                    ?.let { stringResource(R.string.athena_home_storage_free, it) },
                                roles = roles,
                                onClick = onOpenStorage,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (batteryPct != null) {
                            AthenaMeter(
                                label = stringResource(R.string.athena_home_chip_battery),
                                value = percent.format(batteryPct / 100.0),
                                fraction = batteryPct / 100f,
                                fill = roles.primary,
                                caption = when (stats?.charging) {
                                    true -> stringResource(R.string.athena_home_battery_charging)
                                    false -> stringResource(R.string.athena_home_battery_discharging)
                                    null -> null
                                },
                                roles = roles,
                                onClick = onOpenBattery,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Four shortcuts.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    AthenaShortcutButton(
                        label = stringResource(R.string.athena_home_qs_internet),
                        icon = Icons.Rounded.Language,
                        on = stats?.internetOn,
                        roles = roles,
                        onClick = { onShortcut(AthenaShortcut.INTERNET) },
                    )
                    AthenaShortcutButton(
                        label = stringResource(R.string.bluetooth_settings_title),
                        icon = Icons.Rounded.Bluetooth,
                        on = stats?.bluetoothOn,
                        roles = roles,
                        onClick = { onShortcut(AthenaShortcut.BLUETOOTH) },
                    )
                    AthenaShortcutButton(
                        label = stringResource(R.string.athena_home_qs_dark_theme),
                        icon = Icons.Rounded.DarkMode,
                        on = stats?.darkThemeOn,
                        roles = roles,
                        onClick = { onShortcut(AthenaShortcut.DARK_THEME) },
                    )
                    AthenaShortcutButton(
                        label = stringResource(R.string.athena_home_qs_battery_saver),
                        icon = Icons.Rounded.BatterySaver,
                        on = stats?.batterySaverOn,
                        roles = roles,
                        onClick = { onShortcut(AthenaShortcut.BATTERY_SAVER) },
                    )
                }
            }
        }
    }
}

/** Storage / battery meter: label, value, 8 dp pill progress bar and a caption. */
@Composable
private fun AthenaMeter(
    label: String,
    value: String,
    fraction: Float,
    fill: Color,
    caption: String?,
    roles: AthenaRoles,
    onClick: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val description = listOfNotNull(label, value, caption).joinToString(", ")
    val base = modifier
        .clip(RoundedCornerShape(20.dp))
        .let { if (onClick != null) it.clickable(onClick = onClick, role = Role.Button) else it }
        .clearAndSetSemantics { contentDescription = description }
        .padding(horizontal = 8.dp, vertical = 8.dp)
    Column(modifier = base) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = label,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                fontWeight = FontWeight.Medium,
                color = roles.onPrimaryContainer,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = value,
                fontSize = 16.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.Bold,
                color = roles.onPrimaryContainer,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(6.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(roles.onPrimaryContainer.copy(alpha = 0.18f)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0f, 1f))
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(fill),
            )
        }
        if (caption != null) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = caption,
                fontSize = 13.sp,
                lineHeight = 18.sp,
                color = roles.onPrimaryContainer.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/**
 * Round 60 dp shortcut with a 13 sp label. Filled (toggleOn) when on, outlined when off or
 * unknown. It opens its screen; the state is only shown (and given to screen readers).
 */
@Composable
private fun AthenaShortcutButton(
    label: String,
    icon: ImageVector,
    on: Boolean?,
    roles: AthenaRoles,
    onClick: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    val state = when (on) {
        true -> stringResource(R.string.switch_on_text)
        false -> stringResource(R.string.switch_off_text)
        null -> null
    }
    Column(
        modifier = Modifier
            .width(76.dp)
            .clip(RoundedCornerShape(20.dp))
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics(mergeDescendants = true) {
                if (state != null) stateDescription = state
            }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .size(60.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .then(
                    if (on == true) {
                        Modifier.background(roles.toggleOn)
                    } else {
                        Modifier.border(2.dp, roles.onPrimaryContainer, CircleShape)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (on == true) roles.onToggleOn else roles.onPrimaryContainer,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = 13.sp,
            lineHeight = 16.sp,
            color = roles.onPrimaryContainer,
            maxLines = 2,
            textAlign = TextAlign.Center,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/** ATHENA HUB card on the blue tertiary container, with a "Customize" pill and a flag stripe. */
@Composable
private fun AthenaHubCard(onCustomize: () -> Unit) {
    val roles = athenaRoles()
    val interaction = remember { MutableInteractionSource() }
    val scale = rememberPressScale(interaction)
    Surface(
        shape = RoundedCornerShape(ShapeLarge),
        color = roles.tertiaryContainer,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = stringResource(R.string.athena_home_hub_banner_title),
                    fontSize = 22.sp,
                    lineHeight = 28.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.SansSerif,
                    letterSpacing = 2.sp,
                    color = roles.hubTitle,
                    modifier = Modifier.semantics { heading() },
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = stringResource(R.string.athena_home_hub_banner_body),
                    fontSize = 14.sp,
                    lineHeight = 20.sp,
                    color = roles.onTertiaryContainer,
                )
                Spacer(Modifier.height(16.dp))
                Surface(
                    onClick = onCustomize,
                    shape = CircleShape,
                    color = roles.hubButton,
                    tonalElevation = 0.dp,
                    shadowElevation = 0.dp,
                    interactionSource = interaction,
                    modifier = Modifier
                        .height(48.dp)
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = roles.onHubButton,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.athena_home_hub_customize),
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = FontWeight.Medium,
                            color = roles.onHubButton,
                        )
                    }
                }
            }
            // Green / yellow / white stripe along the bottom edge (decorative).
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(4.dp),
            ) {
                listOf(roles.green, roles.yellow, roles.white).forEach { stripe ->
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

/** Grid block: outlined icon circle, optional tag pill, title and the titles it groups. */
@Composable
private fun AthenaBlockTile(block: AthenaBlock, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val roles = athenaRoles()
    val (tone, onTone) = when (block.tone) {
        AthenaBlockTone.PRIMARY -> roles.primary to roles.onPrimary
        AthenaBlockTone.SECONDARY -> roles.secondary to roles.onSecondary
        AthenaBlockTone.TERTIARY -> roles.tertiary to roles.onTertiary
    }
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = rememberPressMorphShape(interaction),
        color = roles.surfaceContainer,
        border = BorderStroke(1.dp, roles.cardOutline),
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        interactionSource = interaction,
        modifier = modifier.defaultMinSize(minHeight = 168.dp),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .border(2.dp, tone, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = block.icon,
                        contentDescription = null,
                        tint = tone,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Spacer(Modifier.weight(1f))
                if (block.tag != null) {
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(tone)
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = block.tag,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = onTone,
                            maxLines = 1,
                        )
                    }
                }
            }
            Spacer(Modifier.weight(1f, fill = true).defaultMinSize(minHeight = 16.dp))
            Text(
                text = block.title,
                fontSize = 16.sp,
                lineHeight = 22.sp,
                fontWeight = FontWeight.Bold,
                color = roles.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = block.summary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = roles.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Connected group: 28 dp outside corners, 4 dp inner corners, 3 dp gaps, tonal surface. */
@Composable
private fun AthenaGroupCard(group: AthenaGroup) {
    val roles = athenaRoles()

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        // title-small, marked as a heading for screen readers
        Text(
            text = group.title,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            fontWeight = FontWeight.Medium,
            color = roles.sectionTitle,
            modifier = Modifier
                .padding(start = 16.dp)
                .semantics { heading() },
        )
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            val last = group.rows.lastIndex
            group.rows.forEachIndexed { index, row ->
                val top = if (index == 0) ShapeLarge else ShapeInner
                val bottom = if (index == last) ShapeLarge else ShapeInner
                AthenaRowItem(
                    row = row,
                    roles = roles,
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
private fun AthenaRowItem(row: AthenaRow, roles: AthenaRoles, shape: Shape) {
    Surface(
        onClick = row.onClick,
        shape = shape,
        color = roles.surfaceContainerHigh,
        tonalElevation = 0.dp,
        shadowElevation = 0.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(lerp(roles.surfaceContainerHigh, roles.primary, 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = row.icon,
                    contentDescription = null,
                    tint = roles.primary,
                    modifier = Modifier.size(24.dp),
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = row.title,
                    fontSize = 16.sp,
                    lineHeight = 24.sp,
                    color = roles.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!row.summary.isNullOrBlank()) {
                    Text(
                        text = row.summary,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = roles.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
