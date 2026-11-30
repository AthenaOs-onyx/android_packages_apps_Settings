/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.customizations.compose.components

import android.app.WallpaperManager
import android.graphics.drawable.Drawable
import android.view.HapticFeedbackConstants
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.graphics.ColorUtils
import com.android.settings.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun rememberHaptic(): (Int) -> Unit {
    val view = LocalView.current
    return remember(view) { { type: Int -> view.performHapticFeedback(type) } }
}

object Haptic {
    const val CLICK = HapticFeedbackConstants.CONTEXT_CLICK
    const val TOGGLE_ON = HapticFeedbackConstants.TOGGLE_ON
    const val TOGGLE_OFF = HapticFeedbackConstants.TOGGLE_OFF
    const val TICK = HapticFeedbackConstants.CLOCK_TICK
    const val CONFIRM = HapticFeedbackConstants.CONFIRM
}

/** Spring-based squish feedback on press, matching ZeroEngine & ZeroLauncher. */
@Composable
fun Modifier.squishable(enabled: Boolean = true, scaleDown: Float = 0.94f): Modifier {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) scaleDown else 1f,
        animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
        label = "squish",
    )
    return this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .pointerInput(enabled) {
            if (!enabled) return@pointerInput
            awaitPointerEventScope {
                while (true) {
                    when (awaitPointerEvent().type) {
                        PointerEventType.Press -> pressed = true
                        PointerEventType.Release, PointerEventType.Exit -> pressed = false
                    }
                }
            }
        }
}

/** Main Bento section card with large rounded corners and Monet tonal depth. */
@Composable
fun SettingsCard(
    title: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceBright,
        ),
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 16.dp),
            ) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                trailing?.invoke()
            }
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
        }
    }
}

private fun contrastOver(ink: Color, background: Color): Float {
    val a = ink.compositeOver(background).luminance() + 0.05f
    val b = background.luminance() + 0.05f
    return maxOf(a, b) / minOf(a, b)
}

private fun readableGradientEnd(start: Color, end: Color, ink: Color): Color {
    val dim = ink.copy(alpha = 0.78f)
    val target = minOf(4.5f, contrastOver(dim, start))
    val toward = if (ink.luminance() > 0.5f) Color.Black else Color.White
    for (step in 0..20) {
        val candidate = lerp(end, toward, step / 20f)
        if (contrastOver(dim, candidate) >= target) return candidate
    }
    return start
}

/** Bento Hero Card at the top of the hub with contrast-verified dynamic Monet gradient. */
@Composable
fun HeroOverviewCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    trailingAction: (@Composable () -> Unit)? = null,
    metricsContent: (@Composable RowScope.() -> Unit)? = null,
    chipsContent: (@Composable RowScope.() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    val startColor = colors.primaryContainer
    val inkColor = colors.onPrimaryContainer
    val endColor = remember(startColor, colors.tertiaryContainer, inkColor) {
        readableGradientEnd(startColor, colors.tertiaryContainer, inkColor)
    }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(startColor, endColor)))
                .padding(22.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = MaterialTheme.shapes.large,
                    color = inkColor.copy(alpha = 0.14f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = inkColor,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = inkColor,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = inkColor.copy(alpha = 0.8f),
                    )
                }
                trailingAction?.invoke()
            }

            metricsContent?.let {
                Spacer(modifier = Modifier.height(18.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    content = it,
                )
            }

            chipsContent?.let {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    content = it,
                )
            }
        }
    }
}

/** Metric tile inside the Hero Card (Theme style, Blur %, QS style). */
@Composable
fun RowScope.MetricTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    highlight: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val bgColor = if (highlight) {
        colors.primary.copy(alpha = 0.22f)
    } else {
        colors.onPrimaryContainer.copy(alpha = 0.11f)
    }
    val valueColor = colors.onPrimaryContainer
    val labelColor = colors.onPrimaryContainer.copy(alpha = 0.78f)

    Surface(
        onClick = {
            onClick?.let {
                haptic(Haptic.CLICK)
                it()
            }
        },
        enabled = onClick != null,
        modifier = modifier
            .weight(1f)
            .squishable(enabled = onClick != null, scaleDown = 0.96f),
        shape = MaterialTheme.shapes.medium,
        color = bgColor,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                icon?.let {
                    Icon(
                        imageVector = it,
                        contentDescription = null,
                        tint = valueColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = valueColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = labelColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

/** Capsule status or action chip on the Hero Card. */
@Composable
fun StatusChip(
    label: String,
    icon: ImageVector? = null,
    modifier: Modifier = Modifier,
    onHero: Boolean = true,
    onClick: (() -> Unit)? = null,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val bgColor = if (onHero) {
        if (onClick != null) colors.onPrimaryContainer.copy(alpha = 0.16f)
        else colors.onPrimaryContainer.copy(alpha = 0.11f)
    } else {
        colors.secondaryContainer.copy(alpha = 0.8f)
    }
    val fgColor = if (onHero) colors.onPrimaryContainer else colors.onSecondaryContainer

    Surface(
        onClick = {
            onClick?.let {
                haptic(Haptic.CLICK)
                it()
            }
        },
        enabled = onClick != null,
        shape = CircleShape,
        color = bgColor,
        modifier = modifier.squishable(enabled = onClick != null, scaleDown = 0.95f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let {
                Icon(
                    imageVector = it,
                    contentDescription = null,
                    tint = fgColor,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = fgColor,
            )
        }
    }
}

/** 2x2 Quick Toggle Tile styled with dynamic Monet tokens. */
@Composable
fun QuickToggleTile(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme

    val containerColor by animateColorAsState(
        if (checked && enabled) colors.primaryContainer else colors.surfaceBright,
        label = "quick_toggle_container",
    )
    val contentColor by animateColorAsState(
        if (checked && enabled) colors.onPrimaryContainer else colors.onSurface,
        label = "quick_toggle_content",
    )
    val subtextColor by animateColorAsState(
        if (checked && enabled) colors.onPrimaryContainer.copy(alpha = 0.78f)
        else colors.onSurfaceVariant,
        label = "quick_toggle_subtext",
    )
    val badgeBg by animateColorAsState(
        if (checked && enabled) colors.primary else colors.secondaryContainer.copy(alpha = 0.75f),
        label = "quick_toggle_badge_bg",
    )
    val badgeFg by animateColorAsState(
        if (checked && enabled) colors.onPrimary else colors.onSecondaryContainer,
        label = "quick_toggle_badge_fg",
    )

    Surface(
        onClick = {
            haptic(if (!checked) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
            onCheckedChange(!checked)
        },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .height(112.dp)
            .alpha(if (enabled) 1f else 0.5f)
            .squishable(enabled, scaleDown = 0.94f),
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        border = if (checked && enabled) BorderStroke(1.5.dp, colors.primary.copy(alpha = 0.5f))
        else null,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = badgeBg,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = badgeFg,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (checked && enabled) colors.primary.copy(alpha = 0.18f)
                    else colors.surfaceContainerHigh,
                ) {
                    Text(
                        text = stringResource(
                            if (checked && enabled) R.string.zeroone_state_on
                            else R.string.zeroone_state_off,
                        ),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = if (checked && enabled) colors.primary else colors.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
                    )
                }
            }

            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = subtextColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** Navigation row for opening category fragments and DerpFestParts activities. */
@Composable
fun NavRow(
    title: String,
    summary: String?,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    badgeText: String? = null,
    enabled: Boolean = true,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = {
            haptic(Haptic.CLICK)
            onClick()
        },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .squishable(enabled, scaleDown = 0.96f),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerHigh.copy(alpha = 0.7f),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                shape = CircleShape,
                color = colors.secondaryContainer.copy(alpha = 0.85f),
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = colors.onSecondaryContainer,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    badgeText?.let {
                        Spacer(modifier = Modifier.width(8.dp))
                        Surface(
                            shape = CircleShape,
                            color = colors.primaryContainer,
                        ) {
                            Text(
                                text = it,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = colors.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                if (!summary.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = summary,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

/** Expressive switch row with embedded check/cross thumb icons. */
@Composable
fun SettingSwitch(
    title: String,
    subtitle: String?,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: ImageVector? = null,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    val container by animateColorAsState(
        if (checked && enabled) colors.primaryContainer.copy(alpha = 0.55f)
        else colors.surfaceContainerHigh.copy(alpha = 0.7f),
        label = "switch_container",
    )
    val toggle = { value: Boolean ->
        haptic(if (value) Haptic.TOGGLE_ON else Haptic.TOGGLE_OFF)
        onCheckedChange(value)
    }

    Surface(
        onClick = { toggle(!checked) },
        enabled = enabled,
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f)
            .squishable(enabled, scaleDown = 0.98f),
        shape = MaterialTheme.shapes.large,
        color = container,
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            icon?.let {
                Surface(
                    shape = CircleShape,
                    color = if (checked && enabled) colors.primary.copy(alpha = 0.18f)
                    else colors.secondaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = it,
                            contentDescription = null,
                            tint = if (checked && enabled) colors.primary else colors.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.onSurface,
                )
                if (!subtitle.isNullOrEmpty()) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Switch(
                checked = checked,
                enabled = enabled,
                onCheckedChange = toggle,
                thumbContent = {
                    Icon(
                        imageVector = if (checked) Icons.Rounded.Check else Icons.Rounded.Close,
                        contentDescription = null,
                        modifier = Modifier.size(14.dp),
                    )
                },
            )
        }
    }
}

/** Expressive slider with dynamic value pill and tactile haptics on step snap. */
@Composable
fun SettingSlider(
    title: String,
    value: Int,
    min: Int,
    max: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    step: Int = 1,
    unit: String = "",
    enabled: Boolean = true,
    continuous: Boolean = false,
    valueLabel: (@Composable (Int) -> String)? = null,
    onValueChangeFinished: ((Int) -> Unit)? = null,
) {
    val haptic = rememberHaptic()
    var dragging by remember { mutableStateOf<Float?>(null) }
    val shown = dragging?.let {
        if (continuous) it.roundToInt().coerceIn(min, max) else snap(it, min, step).coerceIn(min, max)
    } ?: value.coerceIn(min, max)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.7f),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    val labelText = valueLabel?.invoke(shown) ?: "$shown$unit"
                    Text(
                        text = labelText,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Slider(
                value = (dragging ?: value.toFloat()).coerceIn(min.toFloat(), max.toFloat()),
                enabled = enabled,
                onValueChange = { raw ->
                    val beforeBucket = snap(dragging ?: value.toFloat(), min, step)
                    dragging = raw
                    val now = if (continuous) raw.roundToInt().coerceIn(min, max)
                    else snap(raw, min, step).coerceIn(min, max)
                    val afterBucket = snap(raw, min, step)
                    if (afterBucket != beforeBucket) {
                        haptic(Haptic.TICK)
                    }
                    if (now != shown) {
                        onValueChange(now)
                    }
                },
                onValueChangeFinished = {
                    val finalVal = shown
                    dragging = null
                    onValueChangeFinished?.invoke(finalVal)
                },
                valueRange = min.toFloat()..max.toFloat(),
                steps = if (continuous) 0 else ((max - min) / step - 1).coerceAtLeast(0),
                colors = SliderDefaults.colors(
                    thumbColor = MaterialTheme.colorScheme.primary,
                    activeTrackColor = MaterialTheme.colorScheme.primary,
                    inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                ),
            )
        }
    }
}

private fun snap(raw: Float, min: Int, step: Int) = min + ((raw - min) / step).roundToInt() * step

data class ChoiceItem<T>(
    val value: T,
    val title: String,
    val summary: String? = null,
    val icon: ImageVector? = null,
)

/** Single-select radio card list with dynamic Monet primaryContainer highlight. */
@Composable
fun <T> ChoiceList(
    choices: List<ChoiceItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        choices.forEach { choice ->
            val isSelected = choice.value == selected
            val containerColor by animateColorAsState(
                if (isSelected) colors.primaryContainer
                else colors.surfaceContainerHigh.copy(alpha = 0.7f),
                label = "choice_container",
            )
            val titleColor by animateColorAsState(
                if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                label = "choice_title",
            )
            val subColor by animateColorAsState(
                if (isSelected) colors.onPrimaryContainer.copy(alpha = 0.8f)
                else colors.onSurfaceVariant,
                label = "choice_sub",
            )

            Surface(
                onClick = {
                    if (!isSelected) {
                        haptic(Haptic.CLICK)
                        onSelect(choice.value)
                    }
                },
                enabled = enabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .squishable(enabled, scaleDown = 0.96f),
                shape = if (isSelected) MaterialTheme.shapes.extraLarge else MaterialTheme.shapes.large,
                color = containerColor,
                border = if (isSelected) BorderStroke(1.5.dp, colors.primary) else null,
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    choice.icon?.let { icon ->
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) colors.primary
                                    else colors.secondaryContainer.copy(alpha = 0.65f),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (isSelected) colors.onPrimary else colors.onSecondaryContainer,
                                modifier = Modifier.size(19.dp),
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = choice.title,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = titleColor,
                        )
                        if (!choice.summary.isNullOrEmpty()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = choice.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = subColor,
                            )
                        }
                    }
                    if (isSelected) {
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = colors.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Compact 2-column Monet choice grid for selecting visual styles without long scrolling. */
@Composable
fun <T> CompactChoiceGrid(
    choices: List<ChoiceItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val haptic = rememberHaptic()
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else 0.5f),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        choices.chunked(2).forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                rowItems.forEach { choice ->
                    val isSelected = choice.value == selected
                    val bg by animateColorAsState(
                        if (isSelected) colors.primaryContainer
                        else colors.surfaceContainerHigh.copy(alpha = 0.7f),
                        label = "grid_choice_bg",
                    )
                    val titleColor by animateColorAsState(
                        if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                        label = "grid_choice_fg",
                    )
                    Surface(
                        onClick = {
                            if (!isSelected) {
                                haptic(Haptic.CLICK)
                                onSelect(choice.value)
                            }
                        },
                        enabled = enabled,
                        modifier = Modifier
                            .weight(1f)
                            .squishable(enabled, scaleDown = 0.95f),
                        shape = MaterialTheme.shapes.large,
                        color = bg,
                        border = if (isSelected) BorderStroke(1.5.dp, colors.primary) else null,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                choice.icon?.let { icon ->
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isSelected) colors.primary
                                                else colors.secondaryContainer.copy(alpha = 0.7f),
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = icon,
                                            contentDescription = null,
                                            tint = if (isSelected) colors.onPrimary
                                            else colors.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                                if (isSelected) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = colors.primary,
                                        modifier = Modifier.size(18.dp),
                                    )
                                }
                            }
                            Text(
                                text = choice.title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                color = titleColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (!choice.summary.isNullOrEmpty()) {
                                Text(
                                    text = choice.summary,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) colors.onPrimaryContainer.copy(alpha = 0.8f)
                                    else colors.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                if (rowItems.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

/** Row showing the active choice pill; tapping opens a scrollable Monet choice dialog. */
@Composable
fun <T> ChoiceDialogRow(
    title: String,
    summary: String?,
    icon: ImageVector,
    choices: List<ChoiceItem<T>>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    badgeOverride: String? = null,
) {
    var open by remember { mutableStateOf(false) }
    val selectedLabel = badgeOverride ?: choices.firstOrNull { it.value == selected }?.title

    NavRow(
        title = title,
        summary = summary,
        icon = icon,
        badgeText = selectedLabel,
        enabled = enabled,
        onClick = { open = true },
        modifier = modifier,
    )

    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                )
            },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                ) {
                    ChoiceList(
                        choices = choices,
                        selected = selected,
                        onSelect = { value ->
                            onSelect(value)
                            open = false
                        },
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { open = false }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

/** Expressive tonal banner card with optional action chip (e.g. Dual Shade notice). */
@Composable
fun InfoBannerCard(
    title: String,
    summary: String,
    modifier: Modifier = Modifier,
    icon: ImageVector = Icons.Rounded.Info,
    actionLabel: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    val colors = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(
            containerColor = colors.secondaryContainer.copy(alpha = 0.72f),
        ),
    ) {
        Column(modifier = Modifier.padding(18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = colors.secondary.copy(alpha = 0.16f),
                    modifier = Modifier.size(36.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = colors.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.onSecondaryContainer,
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = summary,
                style = MaterialTheme.typography.bodySmall,
                color = colors.onSecondaryContainer.copy(alpha = 0.85f),
            )
            if (actionLabel != null && onActionClick != null) {
                Spacer(modifier = Modifier.height(12.dp))
                StatusChip(
                    label = actionLabel,
                    onHero = false,
                    onClick = onActionClick,
                )
            }
        }
    }
}
