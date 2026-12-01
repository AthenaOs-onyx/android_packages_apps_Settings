/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.app.settings.SettingsEnums
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.net.ConnectivityManager
import android.net.wifi.WifiManager
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.telephony.TelephonyManager
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AirplanemodeActive
import androidx.compose.material.icons.rounded.SignalCellularAlt
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.preference.PreferenceScreen
import com.android.settings.R
import com.android.settings.core.SubSettingLauncher
import com.android.settings.network.tether.TetherSettings
import com.android.settingslib.widget.LayoutPreference
import org.zeroone.support.expressive.CookieIconBadge
import org.zeroone.support.expressive.ExpressiveQuickTile
import org.zeroone.support.expressive.ExpressiveTone
import org.zeroone.support.expressive.ZeroOneExpressiveTheme
import org.zeroone.support.expressive.rememberTonePair

/**
 * Attaches the Material 3 Expressive 2x2 quick-tile header (Wi-Fi, Mobile data, Hotspot, Airplane)
 * to [com.android.settings.network.NetworkDashboardFragment] as a top [LayoutPreference] so it
 * scrolls smoothly with the connected preference groups without touching Search indexing.
 */
object ZeroOneNetworkQuickTiles {
    private const val PREF_KEY = "zeroone_network_quick_tiles"

    @JvmStatic
    fun attach(context: Context, screen: PreferenceScreen?) {
        if (screen == null) return
        if (screen.findPreference<LayoutPreference>(PREF_KEY) != null) return

        val composeView = ComposeView(context).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setContent {
                ZeroOneExpressiveTheme {
                    NetworkQuickTilesHeader()
                }
            }
        }

        val pref = LayoutPreference(context, composeView).apply {
            key = PREF_KEY
            order = -100
            isSelectable = false
        }
        screen.addPreference(pref)
    }
}

private data class NetworkQuickState(
    val wifiOn: Boolean,
    val wifiLabel: String?,
    val dataOn: Boolean,
    val hotspotOn: Boolean,
    val airplaneOn: Boolean,
)

private fun readNetworkQuickState(context: Context): NetworkQuickState {
    val wifiManager = context.getSystemService(WifiManager::class.java)
    val wifiOn = runCatching { wifiManager?.isWifiEnabled == true }.getOrDefault(false)
    val ssid = runCatching {
        if (!wifiOn) null
        else wifiManager?.connectionInfo?.ssid
            ?.takeIf { it.isNotBlank() && it != WifiManager.UNKNOWN_SSID && it != "<unknown ssid>" }
            ?.removeSurrounding("\"")
    }.getOrNull()

    val telephony = context.getSystemService(TelephonyManager::class.java)
    val dataOn = runCatching { telephony?.isDataEnabled == true }.getOrDefault(false)
    val hotspotOn = runCatching { wifiManager?.isWifiApEnabled == true }.getOrDefault(false)
    val airplaneOn = Settings.Global.getInt(
        context.contentResolver,
        Settings.Global.AIRPLANE_MODE_ON,
        0,
    ) != 0

    return NetworkQuickState(
        wifiOn = wifiOn,
        wifiLabel = ssid,
        dataOn = dataOn,
        hotspotOn = hotspotOn,
        airplaneOn = airplaneOn,
    )
}

@Composable
private fun NetworkQuickTilesHeader() {
    val context = LocalContext.current
    var state by remember { mutableStateOf(readNetworkQuickState(context)) }
    val tone = rememberTonePair(ExpressiveTone.PRIMARY)

    DisposableEffect(context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context, intent: Intent) {
                state = readNetworkQuickState(context)
            }
        }
        val filter = IntentFilter().apply {
            addAction(WifiManager.WIFI_STATE_CHANGED_ACTION)
            addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION)
            addAction(WifiManager.WIFI_AP_STATE_CHANGED_ACTION)
            addAction(Intent.ACTION_AIRPLANE_MODE_CHANGED)
        }
        runCatching { context.registerReceiver(receiver, filter) }

        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) {
                state = readNetworkQuickState(context)
            }
        }
        runCatching {
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.MOBILE_DATA),
                true,
                observer,
            )
            context.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.AIRPLANE_MODE_ON),
                false,
                observer,
            )
        }
        onDispose {
            runCatching { context.unregisterReceiver(receiver) }
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    val onText = stringResource(R.string.zeroone_qt_on)
    val offText = stringResource(R.string.zeroone_qt_off)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .padding(top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Shaped category badge matching the prototype's expressive category top icon
        CookieIconBadge(
            icon = Icons.Rounded.Wifi,
            containerColor = tone.container,
            iconTint = tone.onContainer,
            lobes = 8,
            size = 48.dp,
            iconSize = 24.dp,
        )
        Spacer(Modifier.height(2.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ExpressiveQuickTile(
                title = stringResource(R.string.zeroone_qt_wifi),
                subtitle = when {
                    !state.wifiOn -> offText
                    !state.wifiLabel.isNullOrBlank() -> state.wifiLabel!!
                    else -> onText
                },
                icon = Icons.Rounded.Wifi,
                active = state.wifiOn,
                onClick = {
                    val next = !state.wifiOn
                    runCatching {
                        @Suppress("DEPRECATION")
                        context.getSystemService(WifiManager::class.java)?.isWifiEnabled = next
                    }
                    state = state.copy(wifiOn = next)
                },
                modifier = Modifier.weight(1f),
            )
            ExpressiveQuickTile(
                title = stringResource(R.string.zeroone_qt_mobile_data),
                subtitle = if (state.dataOn && !state.airplaneOn) onText else offText,
                icon = Icons.Rounded.SignalCellularAlt,
                active = state.dataOn && !state.airplaneOn,
                enabled = !state.airplaneOn,
                onClick = {
                    val next = !state.dataOn
                    runCatching {
                        context.getSystemService(TelephonyManager::class.java)?.isDataEnabled = next
                    }
                    state = state.copy(dataOn = next)
                },
                modifier = Modifier.weight(1f),
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            ExpressiveQuickTile(
                title = stringResource(R.string.zeroone_qt_hotspot),
                subtitle = if (state.hotspotOn) onText else offText,
                icon = Icons.Rounded.WifiTethering,
                active = state.hotspotOn,
                enabled = !state.airplaneOn,
                onClick = {
                    SubSettingLauncher(context)
                        .setDestination(TetherSettings::class.java.name)
                        .setSourceMetricsCategory(SettingsEnums.SETTINGS_NETWORK_CATEGORY)
                        .launch()
                },
                modifier = Modifier.weight(1f),
            )
            ExpressiveQuickTile(
                title = stringResource(R.string.zeroone_qt_airplane),
                subtitle = if (state.airplaneOn) onText else offText,
                icon = Icons.Rounded.AirplanemodeActive,
                active = state.airplaneOn,
                onClick = {
                    val next = !state.airplaneOn
                    runCatching {
                        context.getSystemService(ConnectivityManager::class.java)
                            ?.setAirplaneMode(next)
                    }
                    state = state.copy(airplaneOn = next)
                },
                modifier = Modifier.weight(1f),
            )
        }
    }
}
