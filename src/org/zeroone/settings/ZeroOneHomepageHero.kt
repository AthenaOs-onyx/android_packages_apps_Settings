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
import android.hardware.display.DisplayManager
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.os.SystemProperties
import android.provider.Settings
import android.text.format.Formatter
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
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
import kotlin.math.roundToInt
import org.zeroone.support.expressive.ConnectedGroup
import org.zeroone.support.expressive.ConnectedNavRow
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveChip
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.Haptic
import org.zeroone.support.expressive.ZeroOneExpressiveTheme
import org.zeroone.support.expressive.rememberExpressiveCardShape
import org.zeroone.support.expressive.rememberHaptic
import org.zeroone.support.expressive.rememberTonePair

private const val PROP_ZEROONE_VERSION = "ro.zeroone.version"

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
        val liveItems by state.items

        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    telemetry = readHomeTelemetry(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        // Map live preferences & injected tiles into the 10 primary Bento cards + remaining rows.
        val byKey = remember(liveItems) { liveItems.associateBy { it.key } }
        val matchedKeys = remember(liveItems) { mutableSetOf<String>() }
        val bentoCards = remember(liveItems, telemetry) {
            matchedKeys.clear()
            PRIMARY_CATEGORIES.mapNotNull { spec ->
                val live = spec.prefKeys.firstNotNullOfOrNull { k -> byKey[k] }
                if (live != null) {
                    matchedKeys.add(live.key)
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

        val hubTitle = stringResource(R.string.zeroone_home_hub_title)
        val extraItems = remember(liveItems, bentoCards, hubTitle) {
            val used = bentoCards.mapTo(HashSet()) { it.key }
            liveItems.filter { item ->
                item.key !in used &&
                    item.key !in PROMOTED_KEYS &&
                    !item.key.contains("zeroone.hub", ignoreCase = true) &&
                    !item.title.equals(hubTitle, ignoreCase = true)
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

            // 2. ZeroOne Hub Wide Card
            ZeroOneHubBannerCard(
                onClick = {
                    haptic(Haptic.CLICK)
                    runCatching { context.startActivity(ZeroOneHubLink.intent(null)) }
                },
            )

            // 3. Responsive Bento Grid (2 columns on phone, 3–4 on landscape/large screens)
            if (bentoCards.isNotEmpty()) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val columns = when {
                        maxWidth >= 820.dp -> 4
                        maxWidth >= 560.dp -> 3
                        else -> 2
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        bentoCards.chunked(columns).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                rowItems.forEach { card ->
                                    CategoryBentoCard(
                                        model = card,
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
                ConnectedGroup(label = stringResource(R.string.zeroone_home_more_settings)) {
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

@Composable
private fun ZeroOneHubBannerCard(onClick: () -> Unit) {
    val tone = rememberTonePair(ExpressiveTone.PRIMARY)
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
) {
    val tone = rememberTonePair(model.tone)
    val interactionSource = remember { MutableInteractionSource() }
    val (shape, scale) = rememberExpressiveCardShape(interactionSource, baseRadius = 32.dp)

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
                .defaultMinSize(minHeight = 148.dp)
                .padding(horizontal = 18.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            CookieIconBadge(
                icon = model.icon,
                containerColor = tone.badge,
                iconTint = tone.onBadge,
                lobes = model.lobes,
                size = 46.dp,
                iconSize = 22.dp,
            )
            Spacer(Modifier.height(16.dp))
            Column {
                Text(
                    text = model.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = tone.onContainer,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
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
