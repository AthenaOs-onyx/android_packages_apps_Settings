/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.app.settings.SettingsEnums
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.Configuration
import android.database.ContentObserver
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.Looper
import android.os.StatFs
import android.os.SystemProperties
import android.provider.Settings
import android.text.format.Formatter
import android.util.TypedValue
import android.view.Display
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DevicesOther
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.HealthAndSafety
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.ManageAccounts
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.deviceinfo.aboutphone.AboutDevice
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveSwitch
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.IconBadgeShape
import org.zeroone.support.expressive.KEY_ICON_BADGE_SHAPE
import org.zeroone.support.expressive.LocalIconBadgeShape
import org.zeroone.support.expressive.ZeroOneExpressiveTheme
import org.zeroone.support.expressive.rememberExpressiveCardShape
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.expressive.TonePair
import org.zeroone.support.expressive.rememberTonePair

private const val PROP_ZEROONE_VERSION = "ro.zeroone.version"

private const val KEY_HOME_LAYOUT = "zeroone_settings_home_layout"
private const val KEY_SHOW_HERO = "zeroone_settings_show_hero"
private const val KEY_SHOW_HUB = "zeroone_settings_show_hub"
private const val KEY_BENTO_COLUMNS = "zeroone_settings_bento_columns"
private const val KEY_BENTO_HIDDEN = "zeroone_settings_bento_hidden"

private const val LAYOUT_BENTO_FULL = 0
private const val LAYOUT_BENTO_COMPACT = 1
private const val LAYOUT_LIST = 2

private data class HomeLayoutConfig(
    val layoutMode: Int = LAYOUT_BENTO_FULL,
    val showHero: Boolean = true,
    val showHub: Boolean = true,
    val columnsOverride: Int = 0,
    val hiddenBentoKeys: Set<String> = emptySet(),
)

private fun readHomeLayoutConfig(context: Context): HomeLayoutConfig {
    val cr = context.contentResolver
    val mode = runCatching { Settings.System.getInt(cr, KEY_HOME_LAYOUT, LAYOUT_BENTO_FULL) }
        .getOrDefault(LAYOUT_BENTO_FULL).coerceIn(LAYOUT_BENTO_FULL, LAYOUT_LIST)
    val showHero = runCatching { Settings.System.getInt(cr, KEY_SHOW_HERO, 1) != 0 }.getOrDefault(true)
    val showHub = runCatching { Settings.System.getInt(cr, KEY_SHOW_HUB, 1) != 0 }.getOrDefault(true)
    val cols = runCatching { Settings.System.getInt(cr, KEY_BENTO_COLUMNS, 0) }.getOrDefault(0)
    val hidden = runCatching { Settings.System.getString(cr, KEY_BENTO_HIDDEN).orEmpty() }
        .getOrDefault("")
        .split(',')
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toSet()
    return HomeLayoutConfig(
        layoutMode = mode,
        showHero = showHero,
        showHub = showHub,
        columnsOverride = cols,
        hiddenBentoKeys = hidden,
    )
}

private fun saveHomeLayoutConfig(context: Context, cfg: HomeLayoutConfig) {
    val cr = context.contentResolver
    runCatching {
        Settings.System.putInt(cr, KEY_HOME_LAYOUT, cfg.layoutMode)
        Settings.System.putInt(cr, KEY_SHOW_HERO, if (cfg.showHero) 1 else 0)
        Settings.System.putInt(cr, KEY_SHOW_HUB, if (cfg.showHub) 1 else 0)
        Settings.System.putInt(cr, KEY_BENTO_COLUMNS, cfg.columnsOverride)
        Settings.System.putString(cr, KEY_BENTO_HIDDEN, cfg.hiddenBentoKeys.joinToString(","))
    }
}

private data class HomeTelemetry(
    val deviceName: String,
    val zeroOneVersion: String,
    val androidVersion: String,
    val patchLabel: String,
    val batteryPct: Int,
    val batteryCharging: Boolean,
    val storageUsedLabel: String,
    val refreshRateHz: Int,
    val isDarkMode: Boolean,
)

private data class BentoCategorySpec(
    val prefKeys: List<String>,
    val titleOverrideRes: Int? = null,
    val icon: ImageVector,
    val tone: ExpressiveTone,
    val lobes: Int,
    val fallbackSummary: (Context, HomeTelemetry) -> String,
)

private val PRIMARY_CATEGORIES = listOf(
    BentoCategorySpec(
        prefKeys = listOf("top_level_network"),
        icon = Icons.Rounded.Wifi,
        tone = ExpressiveTone.PRIMARY,
        lobes = 8,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.network_dashboard_summary_no_mobile) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_connected_devices"),
        icon = Icons.Rounded.DevicesOther,
        tone = ExpressiveTone.TEAL,
        lobes = 6,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.connected_devices_dashboard_default_summary) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_display"),
        titleOverrideRes = R.string.zeroone_cat_display_style,
        icon = Icons.Rounded.Palette,
        tone = ExpressiveTone.TERTIARY,
        lobes = 10,
        fallbackSummary = { ctx, t ->
            ctx.getString(
                if (t.isDarkMode) R.string.zeroone_home_tile_display_dark
                else R.string.zeroone_home_tile_display_light,
                t.refreshRateHz,
            )
        },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_sound"),
        titleOverrideRes = R.string.zeroone_cat_sound_haptics,
        icon = Icons.AutoMirrored.Rounded.VolumeUp,
        tone = ExpressiveTone.CORAL,
        lobes = 7,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.sound_dashboard_summary) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_battery"),
        titleOverrideRes = R.string.zeroone_cat_battery_perf,
        icon = Icons.Rounded.BatteryFull,
        tone = ExpressiveTone.MINT,
        lobes = 9,
        fallbackSummary = { ctx, t ->
            if (t.batteryCharging) ctx.getString(R.string.zeroone_home_tile_battery_charging, t.batteryPct)
            else ctx.getString(R.string.zeroone_home_tile_battery_pct, t.batteryPct)
        },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_apps"),
        icon = Icons.Rounded.Apps,
        tone = ExpressiveTone.AMBER,
        lobes = 12,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.app_and_notification_dashboard_summary) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_notifications"),
        icon = Icons.Rounded.Notifications,
        tone = ExpressiveTone.TEAL,
        lobes = 6,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.notification_dashboard_summary) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_safety_center", "top_level_security", "top_level_privacy"),
        titleOverrideRes = R.string.zeroone_cat_privacy_security,
        icon = Icons.Rounded.Shield,
        tone = ExpressiveTone.PRIMARY,
        lobes = 8,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.security_dashboard_summary) },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_storage"),
        icon = Icons.Rounded.Storage,
        tone = ExpressiveTone.CORAL,
        lobes = 7,
        fallbackSummary = { _, t -> t.storageUsedLabel },
    ),
    BentoCategorySpec(
        prefKeys = listOf("top_level_system"),
        icon = Icons.Rounded.Settings,
        tone = ExpressiveTone.TERTIARY,
        lobes = 10,
        fallbackSummary = { ctx, _ -> ctx.getString(R.string.system_dashboard_summary) },
    ),
)

// Keys promoted into top-level Hero / Hub cards so they are not duplicated in "More settings".
private val PROMOTED_KEYS = setOf(
    "top_level_zeroone_hub",
    "top_level_about_device",
)

private fun resolveExtraSettingIcon(key: String, title: String, summary: String?): ImageVector {
    val k = key.lowercase(Locale.US)
    val t = title.lowercase(Locale.US)
    val s = summary.orEmpty().lowercase(Locale.US)
    return when {
        "wallpaper" in k || "theme" in k || "wallpaper" in t || "style" in t -> Icons.Rounded.Palette
        "accessibility" in k || "accessibility" in t -> Icons.Rounded.AccessibilityNew
        "location" in k || "location" in t -> Icons.Rounded.LocationOn
        "password" in k || "credential" in k || "autofill" in k || "password" in t || "passkey" in t -> Icons.Rounded.Key
        "emergency" in k || "safety" in t || "emergency" in t || "sos" in s -> Icons.Rounded.HealthAndSafety
        "wellbeing" in k || "wellbeing" in t || "parental" in t || "screen time" in s -> Icons.Rounded.SelfImprovement
        "mode" in k || "zen" in k || "priority" in k || "do not disturb" in s || t == "modes" -> Icons.Rounded.DoNotDisturbOn
        "backup" in k || "accounts" in k || "backup" in t || "accounts" in t -> Icons.Rounded.ManageAccounts
        "google" in k || "gms" in k || "google" in s || "account" in k -> Icons.Rounded.AccountCircle
        "security" in k || "privacy" in k || "security" in t || "privacy" in t -> Icons.Rounded.Shield
        "system" in k || "update" in k || "ota" in k || "update" in t -> Icons.Rounded.SystemUpdate
        "display" in k || "brightness" in k -> Icons.Rounded.Brightness6
        "sound" in k || "audio" in k -> Icons.AutoMirrored.Rounded.VolumeUp
        "battery" in k -> Icons.Rounded.BatteryFull
        "storage" in k -> Icons.Rounded.Storage
        "help" in k || "support" in k || "tip" in k || "help" in t -> Icons.AutoMirrored.Rounded.HelpOutline
        "about" in k -> Icons.Rounded.Info
        else -> Icons.Rounded.Tune
    }
}

private fun formatSecurityPatchShort(): String {
    val raw = Build.VERSION.SECURITY_PATCH
    if (raw.isNullOrBlank()) return ""
    return runCatching {
        val parsed = SimpleDateFormat("yyyy-MM-dd", Locale.US).parse(raw)
        if (parsed != null) SimpleDateFormat("MMM yyyy", Locale.getDefault()).format(parsed) else raw
    }.getOrDefault(raw)
}

private fun readHomeTelemetry(context: Context): HomeTelemetry {
    val deviceName = Settings.Global.getString(
        context.contentResolver,
        Settings.Global.DEVICE_NAME,
    )?.takeIf { it.isNotBlank() } ?: Build.MODEL

    val zoVersion = SystemProperties.get(PROP_ZEROONE_VERSION, Build.VERSION.RELEASE)
        .ifBlank { Build.VERSION.RELEASE }

    val battIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = battIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val batteryPct = if (level >= 0 && scale > 0) {
        ((level * 100f) / scale).roundToInt().coerceIn(0, 100)
    } else {
        100
    }
    val status = battIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
    val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
        status == BatteryManager.BATTERY_STATUS_FULL

    val storageUsed = runCatching {
        val stat = StatFs(Environment.getDataDirectory().path)
        val used = (stat.totalBytes - stat.availableBytes).coerceAtLeast(0L)
        "${Formatter.formatShortFileSize(context, used)} used"
    }.getOrDefault("--")

    val dm = context.getSystemService(DisplayManager::class.java)
    val rate = dm?.getDisplay(Display.DEFAULT_DISPLAY)?.mode?.refreshRate?.roundToInt() ?: 60
    val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES

    return HomeTelemetry(
        deviceName = deviceName,
        zeroOneVersion = zoVersion,
        androidVersion = Build.VERSION.RELEASE,
        patchLabel = formatSecurityPatchShort(),
        batteryPct = batteryPct,
        batteryCharging = charging,
        storageUsedLabel = storageUsed,
        refreshRateHz = rate,
        isDarkMode = isDark,
    )
}

@Composable
fun ZeroOneHomepageDashboard(
    state: HomepageBentoState,
    modifier: Modifier = Modifier,
) {
    ZeroOneExpressiveTheme {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val haptic = rememberHaptic()
        var telemetry by remember { mutableStateOf(readHomeTelemetry(context)) }
        var layoutConfig by remember { mutableStateOf(readHomeLayoutConfig(context)) }
        var showLayoutEditor by remember { mutableStateOf(false) }
        val liveItems by state.items

        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    telemetry = readHomeTelemetry(context)
                    layoutConfig = readHomeLayoutConfig(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    layoutConfig = readHomeLayoutConfig(context)
                }
            }
            listOf(KEY_HOME_LAYOUT, KEY_SHOW_HERO, KEY_SHOW_HUB, KEY_BENTO_COLUMNS, KEY_BENTO_HIDDEN).forEach { key ->
                runCatching {
                    context.contentResolver.registerContentObserver(
                        Settings.System.getUriFor(key),
                        false,
                        settingsObserver,
                    )
                }
            }
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
                runCatching { context.contentResolver.unregisterContentObserver(settingsObserver) }
            }
        }

        // Map live preferences & injected tiles into the primary Bento candidates + remaining rows.
        val byKey = remember(liveItems) { liveItems.associateBy { it.key } }
        val allBentoCandidates = remember(liveItems, telemetry) {
            PRIMARY_CATEGORIES.mapNotNull { spec ->
                val live = spec.prefKeys.firstNotNullOfOrNull { k -> byKey[k] }
                if (live != null) {
                    val title = spec.titleOverrideRes?.let { context.getString(it) } ?: live.title
                    val summary = live.summary ?: spec.fallbackSummary(context, telemetry)
                    val icon = if (live.key == "top_level_battery" && telemetry.batteryCharging) {
                        Icons.Rounded.BatteryChargingFull
                    } else {
                        spec.icon
                    }
                    BentoCardModel(
                        key = live.key,
                        title = title,
                        summary = summary,
                        icon = icon,
                        tone = spec.tone,
                        lobes = spec.lobes,
                    )
                } else {
                    null
                }
            }
        }

        val bentoCards = remember(allBentoCandidates, layoutConfig) {
            when (layoutConfig.layoutMode) {
                LAYOUT_LIST -> emptyList()
                LAYOUT_BENTO_COMPACT -> allBentoCandidates
                    .filter { it.key !in layoutConfig.hiddenBentoKeys }
                    .take(4)
                else -> allBentoCandidates
                    .filter { it.key !in layoutConfig.hiddenBentoKeys }
            }
        }

        val hubTitle = stringResource(R.string.zeroone_home_hub_title)
        val extraItems = remember(liveItems, bentoCards, hubTitle, layoutConfig) {
            val used = bentoCards.mapTo(HashSet()) { it.key }
            val promoted = buildSet {
                if (layoutConfig.showHero) add("top_level_about_device")
                if (layoutConfig.showHub) add("top_level_zeroone_hub")
            }
            liveItems.filter { item ->
                item.key !in used &&
                    item.key !in promoted &&
                    (!layoutConfig.showHub || !item.key.contains("zeroone.hub", ignoreCase = true)) &&
                    (!layoutConfig.showHub || !item.title.equals(hubTitle, ignoreCase = true))
            }
        }

        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(top = 10.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Device Hero Card (taps open About phone)
            if (layoutConfig.showHero) {
                DeviceHeroCard(
                    telemetry = telemetry,
                    onClick = {
                        haptic(Haptic.CLICK)
                        SubSettingLauncher(context)
                            .setDestination(AboutDevice::class.java.name)
                            .setSourceMetricsCategory(SettingsEnums.SETTINGS_HOMEPAGE)
                            .setIsSecondLayerPage(true)
                            .launch()
                    },
                )
            }

            // 2. ZeroOne Hub Wide Card
            if (layoutConfig.showHub) {
                ZeroOneHubBannerCard(
                    onClick = {
                        haptic(Haptic.CLICK)
                        runCatching { context.startActivity(ZeroOneHubLink.intent(null)) }
                    },
                )
            }

            // 3. Responsive Bento Grid (2 columns on phone, 3–4 on landscape/large screens, or user override)
            if (bentoCards.isNotEmpty()) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val autoColumns = when {
                        maxWidth >= 820.dp -> 4
                        maxWidth >= 560.dp -> 3
                        else -> 2
                    }
                    val columns = when (layoutConfig.columnsOverride) {
                        2 -> 2
                        3 -> 3
                        else -> autoColumns
                    }
                    val compactTile = columns >= 3
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        bentoCards.chunked(columns).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowItems.forEach { card ->
                                    CategoryBentoCard(
                                        model = card,
                                        compact = compactTile,
                                        onClick = {
                                            haptic(Haptic.CLICK)
                                            state.onItemClick(card.key)
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                repeat(columns - rowItems.size) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }
            }

            // 4. All remaining top-level preferences & dynamically injected GMS/OEM tiles
            if (extraItems.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                val groupLabel = if (bentoCards.isEmpty()) null
                else stringResource(R.string.zeroone_home_more_settings)
                ConnectedGroup(label = groupLabel) {
                    extraItems.forEachIndexed { index, item ->
                        ConnectedNavRow(
                            title = item.title,
                            summary = item.summary,
                            icon = resolveExtraSettingIcon(item.key, item.title, item.summary),
                            tone = ExpressiveTone.forIndex(index),
                            index = index,
                            count = extraItems.size,
                            onClick = { state.onItemClick(item.key) },
                        )
                    }
                }
            }

            // 5. Sleek pill button to edit Settings homepage composition & icon shape
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp),
                contentAlignment = Alignment.Center,
            ) {
                Surface(
                    onClick = {
                        haptic(Haptic.CLICK)
                        showLayoutEditor = true
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = stringResource(R.string.zeroone_home_customize),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        }

        if (showLayoutEditor) {
            SettingsLayoutEditorDialog(
                config = layoutConfig,
                candidates = allBentoCandidates,
                onConfigChange = { updated ->
                    layoutConfig = updated
                    saveHomeLayoutConfig(context, updated)
                },
                onIconShapeChange = { shape ->
                    runCatching {
                        Settings.System.putInt(context.contentResolver, KEY_ICON_BADGE_SHAPE, shape.id)
                    }
                },
                onReset = {
                    val defaults = HomeLayoutConfig()
                    layoutConfig = defaults
                    saveHomeLayoutConfig(context, defaults)
                    runCatching {
                        Settings.System.putInt(
                            context.contentResolver,
                            KEY_ICON_BADGE_SHAPE,
                            IconBadgeShape.SCALLOP.id,
                        )
                    }
                },
                onDismiss = { showLayoutEditor = false },
            )
        }
    }
}

private data class BentoCardModel(
    val key: String,
    val title: String,
    val summary: String,
    val icon: ImageVector,
    val tone: ExpressiveTone,
    val lobes: Int,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DeviceHeroCard(
    telemetry: HomeTelemetry,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val isDark = isSystemInDarkTheme()
    val container = if (isDark) colors.primaryContainer else colors.primary
    val ink = if (isDark) colors.onPrimaryContainer else colors.onPrimary
    val chipBg = ink.copy(alpha = 0.16f)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 32.dp)
    val subtitle = stringResource(
        R.string.zeroone_home_os_subtitle,
        telemetry.zeroOneVersion,
        telemetry.androidVersion,
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = container,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = "${telemetry.deviceName}, $subtitle"
            },
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            // Subtle static orbital accent in top-right (zero frame loop overhead)
            Canvas(modifier = Modifier.matchParentSize()) {
                drawCircle(
                    color = ink.copy(alpha = 0.12f),
                    radius = size.height * 0.56f,
                    center = Offset(size.width * 0.90f, size.height * 0.12f),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp, vertical = 20.dp),
            ) {
                Text(
                    text = stringResource(R.string.zeroone_home_this_device),
                    style = MaterialTheme.typography.labelMedium,
                    color = ink.copy(alpha = 0.80f),
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = telemetry.deviceName,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ink.copy(alpha = 0.86f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ExpressiveChip(
                        label = stringResource(R.string.zeroone_home_up_to_date),
                        icon = Icons.Rounded.CheckCircle,
                        containerColor = chipBg,
                        contentColor = ink,
                    )
                    if (telemetry.patchLabel.isNotBlank()) {
                        ExpressiveChip(
                            label = stringResource(R.string.zeroone_home_patch, telemetry.patchLabel),
                            containerColor = chipBg,
                            contentColor = ink,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Card colors are picked against the page background, not copied from Monet roles. Monet's
 * container roles share the hue of the tinted page background and sit a few lightness points
 * from it, so cards blended into the page. Each card keeps its own tone's hue, but:
 * - on a tinted background, a hue within [MIN_HUE_GAP] of the background turns to the
 *   opposite side of the color wheel;
 * - lightness steps away from the background until the card reaches [CARD_CONTRAST_DARK] /
 *   [CARD_CONTRAST_LIGHT] against it (pure black included);
 * - text and badge colors are then chosen for the resulting card.
 */
@Composable
private fun settingsTone(tone: ExpressiveTone): TonePair {
    val background = rememberPageBackground()
    val base = rememberTonePair(tone)
    return remember(base, background) { separateFromBackground(base, background) }
}

@Composable
private fun rememberPageBackground(): Color {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val fallback = MaterialTheme.colorScheme.surfaceContainerLow
    return remember(context, configuration, fallback) {
        val value = TypedValue()
        val resolved = context.theme.resolveAttribute(android.R.attr.colorBackground, value, true)
        if (resolved && value.type in TypedValue.TYPE_FIRST_COLOR_INT..TypedValue.TYPE_LAST_COLOR_INT) {
            Color(value.data).copy(alpha = 1f)
        } else {
            fallback
        }
    }
}

private const val MIN_HUE_GAP = 45f
private const val CARD_CONTRAST_DARK = 1.6f
private const val CARD_CONTRAST_LIGHT = 1.3f

private class Hsl(val hue: Float, val saturation: Float, val lightness: Float)

private fun Color.toHsl(): Hsl {
    val max = maxOf(red, green, blue)
    val min = minOf(red, green, blue)
    val lightness = (max + min) / 2f
    val delta = max - min
    if (delta < 1e-4f) return Hsl(0f, 0f, lightness)
    val saturation = delta / (1f - abs(2f * lightness - 1f))
    val hue = when (max) {
        red -> 60f * (((green - blue) / delta) % 6f)
        green -> 60f * ((blue - red) / delta + 2f)
        else -> 60f * ((red - green) / delta + 4f)
    }
    return Hsl((hue + 360f) % 360f, saturation.coerceIn(0f, 1f), lightness)
}

private fun hsl(hue: Float, saturation: Float, lightness: Float): Color = Color.hsl(
    hue = ((hue % 360f) + 360f) % 360f,
    saturation = saturation.coerceIn(0f, 1f),
    lightness = lightness.coerceIn(0f, 1f),
)

private fun hueGap(a: Float, b: Float): Float {
    val d = abs(a - b) % 360f
    return if (d > 180f) 360f - d else d
}

private fun contrast(a: Color, b: Color): Float {
    val la = a.compositeOver(b).luminance() + 0.05f
    val lb = b.luminance() + 0.05f
    return maxOf(la, lb) / minOf(la, lb)
}

private fun readableOn(ink: Color, surface: Color, minRatio: Float): Color {
    if (contrast(ink, surface) >= minRatio) return ink
    val target = if (surface.luminance() > 0.35f) Color(0xFF0E1118) else Color(0xFFF6F7FB)
    for (step in 1..20) {
        val candidate = lerp(ink, target, step / 20f)
        if (contrast(candidate, surface) >= minRatio) return candidate
    }
    return target
}

private fun separateFromBackground(base: TonePair, background: Color): TonePair {
    val bg = background.toHsl()
    val card = base.container.toHsl()
    val bgLuminance = background.luminance()
    val darkPage = bgLuminance < 0.18f

    // A tinted page (Monet surfaces are) must not share the card's hue.
    val tintedPage = bg.saturation > 0.12f && bg.lightness in 0.05f..0.97f
    val hue = if (tintedPage && hueGap(card.hue, bg.hue) < MIN_HUE_GAP) card.hue + 180f else card.hue
    // Grey or washed-out cards need chroma to read as their own surface.
    val saturation = card.saturation.coerceIn(if (darkPage) 0.28f else 0.34f, 0.62f)

    // Step lightness away from the page until the card separates from it.
    val (minLight, maxLight) = if (darkPage) 0.14f to 0.42f else 0.58f to 0.92f
    val direction = when {
        darkPage -> 1f
        bgLuminance > 0.5f -> -1f
        base.container.luminance() >= bgLuminance -> 1f
        else -> -1f
    }
    val target = if (darkPage) CARD_CONTRAST_DARK else CARD_CONTRAST_LIGHT
    var lightness = card.lightness.coerceIn(minLight, maxLight)
    var container = hsl(hue, saturation, lightness)
    while (contrast(container, background) < target) {
        val next = (lightness + direction * 0.01f).coerceIn(minLight, maxLight)
        if (next == lightness) break
        lightness = next
        container = hsl(hue, saturation, lightness)
    }

    val lightCard = container.luminance() > 0.35f
    val badge = if (lightCard) {
        lerp(container, Color.White, 0.70f)
    } else {
        hsl(hue, saturation + 0.06f, (lightness + 0.13f).coerceAtMost(0.55f))
    }
    val onContainer = readableOn(
        if (lightCard) hsl(hue, 0.50f, 0.17f) else hsl(hue, 0.32f, 0.94f),
        container,
        minRatio = 7.0f,
    )
    val onBadge = readableOn(
        if (badge.luminance() > 0.35f) hsl(hue, 0.60f, 0.32f) else hsl(hue, 0.38f, 0.96f),
        badge,
        minRatio = 4.5f,
    )
    return TonePair(
        container = container,
        onContainer = onContainer,
        supporting = readableOn(onContainer.copy(alpha = 0.78f), container, minRatio = 4.5f),
        badge = badge,
        onBadge = onBadge,
        accent = hsl(hue, saturation + 0.18f, if (lightCard) 0.36f else 0.78f),
    )
}

@Composable
private fun ZeroOneHubBannerCard(onClick: () -> Unit) {
    val tone = settingsTone(ExpressiveTone.PRIMARY)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 32.dp)
    val title = stringResource(R.string.zeroone_home_hub_title)
    val summary = stringResource(R.string.zeroone_home_hub_summary)

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = tone.container,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics { contentDescription = "$title, $summary" },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 84.dp)
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CookieIconBadge(
                icon = Icons.Rounded.AutoAwesome,
                containerColor = tone.badge,
                iconTint = tone.onBadge,
                lobes = 8,
                size = 48.dp,
                iconSize = 24.dp,
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tone.onContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = summary,
                    style = MaterialTheme.typography.bodyMedium,
                    color = tone.supporting,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = tone.supporting,
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun CategoryBentoCard(
    model: BentoCardModel,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
) {
    val tone = settingsTone(model.tone)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(
        interactionSource,
        baseRadius = if (compact) 26.dp else 32.dp,
    )

    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        shape = shape,
        color = tone.container,
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .semantics {
                contentDescription = "${model.title}, ${model.summary}"
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (compact) 124.dp else 148.dp)
                .padding(horizontal = if (compact) 12.dp else 18.dp, vertical = if (compact) 14.dp else 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            CookieIconBadge(
                icon = model.icon,
                containerColor = tone.badge,
                iconTint = tone.onBadge,
                lobes = model.lobes,
                size = if (compact) 40.dp else 46.dp,
                iconSize = if (compact) 20.dp else 22.dp,
            )
            Spacer(Modifier.height(if (compact) 10.dp else 16.dp))
            Column {
                Text(
                    text = model.title,
                    style = if (compact) MaterialTheme.typography.titleSmall else MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tone.onContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!compact) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = model.summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = tone.supporting,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SettingsLayoutEditorDialog(
    config: HomeLayoutConfig,
    candidates: List<BentoCardModel>,
    onConfigChange: (HomeLayoutConfig) -> Unit,
    onIconShapeChange: (IconBadgeShape) -> Unit,
    onReset: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val haptic = rememberHaptic()
    val currentIconShape = LocalIconBadgeShape.current

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(30.dp),
        containerColor = colors.surfaceContainerHigh,
        title = {
            Text(
                text = stringResource(R.string.zeroone_home_customize_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // 1. Homepage composition style
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.zeroone_home_layout_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        listOf(
                            LAYOUT_BENTO_FULL to R.string.zeroone_home_layout_bento_full,
                            LAYOUT_BENTO_COMPACT to R.string.zeroone_home_layout_bento_compact,
                            LAYOUT_LIST to R.string.zeroone_home_layout_list,
                        ).forEach { (mode, labelRes) ->
                            val selected = config.layoutMode == mode
                            Surface(
                                onClick = {
                                    haptic(Haptic.TICK)
                                    onConfigChange(config.copy(layoutMode = mode))
                                },
                                shape = CircleShape,
                                color = if (selected) colors.primary else colors.surfaceContainerHighest,
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) colors.onPrimary else colors.onSurfaceVariant,
                                        maxLines = 1,
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Grid columns (when Bento is active)
                if (config.layoutMode != LAYOUT_LIST) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.zeroone_home_columns_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            listOf(
                                0 to R.string.zeroone_home_columns_auto,
                                2 to R.string.zeroone_home_columns_two,
                                3 to R.string.zeroone_home_columns_three,
                            ).forEach { (cols, labelRes) ->
                                val selected = config.columnsOverride == cols
                                Surface(
                                    onClick = {
                                        haptic(Haptic.TICK)
                                        onConfigChange(config.copy(columnsOverride = cols))
                                    },
                                    shape = CircleShape,
                                    color = if (selected) colors.secondaryContainer else colors.surfaceContainerHighest,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 9.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = stringResource(labelRes),
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Global Icon Badge Shape picker (applies to Settings + ZeroOne Hub)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.zeroone_home_icon_shape_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    val shapeItems = listOf(
                        IconBadgeShape.SCALLOP to R.string.zeroone_icon_shape_scallop,
                        IconBadgeShape.CIRCLE to R.string.zeroone_icon_shape_circle,
                        IconBadgeShape.SQUIRCLE to R.string.zeroone_icon_shape_squircle,
                        IconBadgeShape.ROUNDED_SQUARE to R.string.zeroone_icon_shape_rounded,
                        IconBadgeShape.NONE to R.string.zeroone_icon_shape_none,
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        shapeItems.forEach { (shapeOpt, labelRes) ->
                            val selected = currentIconShape == shapeOpt
                            Surface(
                                onClick = {
                                    haptic(Haptic.TICK)
                                    onIconShapeChange(shapeOpt)
                                },
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) colors.primaryContainer else colors.surfaceContainerHighest,
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    CookieIconBadge(
                                        icon = Icons.Rounded.Palette,
                                        containerColor = if (selected) colors.primary else colors.surfaceContainerLow,
                                        iconTint = if (selected) colors.onPrimary else colors.onSurface,
                                        badgeStyle = shapeOpt,
                                        size = 34.dp,
                                        iconSize = 18.dp,
                                    )
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (selected) colors.onPrimaryContainer else colors.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Header card visibility toggles
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(R.string.zeroone_home_cards_section),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.primary,
                    )
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = colors.surfaceContainerHighest,
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.zeroone_home_show_hero),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                )
                                ExpressiveSwitch(
                                    checked = config.showHero,
                                    onCheckedChange = { checked ->
                                        onConfigChange(config.copy(showHero = checked))
                                    },
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.zeroone_home_show_hub),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.onSurface,
                                )
                                ExpressiveSwitch(
                                    checked = config.showHub,
                                    onCheckedChange = { checked ->
                                        onConfigChange(config.copy(showHub = checked))
                                    },
                                )
                            }
                        }
                    }
                }

                // 5. Pick which categories stay as Bento tiles vs move to Connected List
                if (config.layoutMode != LAYOUT_LIST && candidates.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = stringResource(R.string.zeroone_home_bento_tiles_section),
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.primary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            candidates.forEach { card ->
                                val shownInBento = card.key !in config.hiddenBentoKeys
                                FilterChip(
                                    selected = shownInBento,
                                    onClick = {
                                        haptic(Haptic.TICK)
                                        val next = config.hiddenBentoKeys.toMutableSet()
                                        if (shownInBento) next.add(card.key) else next.remove(card.key)
                                        onConfigChange(config.copy(hiddenBentoKeys = next))
                                    },
                                    label = { Text(card.title, maxLines = 1) },
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    haptic(Haptic.CLICK)
                    onReset()
                },
            ) {
                Text(stringResource(R.string.zeroone_home_reset_layout))
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.zeroone_home_done))
            }
        },
    )
}
