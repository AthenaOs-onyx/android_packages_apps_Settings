/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */
package com.android.settings.display

import android.content.Context
import android.hardware.display.DisplayManager
import android.provider.Settings
import android.view.Display
import androidx.preference.ListPreference
import androidx.preference.Preference
import com.android.settings.R
import com.android.settings.core.BasePreferenceController
import kotlin.math.roundToInt

class DisplayRefreshRateLimitController(context: Context, key: String) :
    BasePreferenceController(context, key), Preference.OnPreferenceChangeListener {

    private enum class Mode {
        ADAPTIVE,
        HIGH,
        STANDARD,
    }

    private fun supportedRates(): List<Float> {
        val display =
            mContext.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
                ?: return emptyList()
        val activeMode = display.mode
        return display.supportedModes
            .filter {
                it.physicalWidth == activeMode.physicalWidth &&
                    it.physicalHeight == activeMode.physicalHeight
            }
            .map { it.refreshRate }
            .distinctBy { it.roundToInt() }
            .sorted()
    }

    override fun getAvailabilityStatus() =
        if (supportedRates().size > 1) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun updateState(preference: Preference) {
        val list = preference as ListPreference
        val rates = supportedRates().takeIf { it.size > 1 } ?: return
        val lowest = rates.first().roundToInt()
        val highest = rates.last().roundToInt()
        val resolver = mContext.contentResolver
        val minRate = Settings.System.getFloat(resolver, Settings.System.MIN_REFRESH_RATE, 0f)
        val peakRate = Settings.System.getFloat(resolver, Settings.System.PEAK_REFRESH_RATE, 0f)
        val min = when {
            minRate == Float.POSITIVE_INFINITY -> highest
            minRate.isFinite() -> minRate.roundToInt()
            else -> 0
        }
        val peak = when {
            !peakRate.isFinite() || peakRate == 0f -> highest
            else -> peakRate.roundToInt().coerceAtLeast(min)
        }

        list.entries = arrayOf(
            mContext.getString(R.string.zo_display_refresh_rate_adaptive, lowest, highest),
            mContext.getString(R.string.zo_app_refresh_rate_value, highest),
            mContext.getString(R.string.zo_app_refresh_rate_value, lowest),
        )
        list.entryValues = Mode.entries.map { it.name }.toTypedArray()
        list.value = when {
            min <= lowest && peak == highest -> Mode.ADAPTIVE.name
            min == highest && peak == highest -> Mode.HIGH.name
            min == lowest && peak == lowest -> Mode.STANDARD.name
            else -> ""
        }
        list.summaryProvider = Preference.SummaryProvider<ListPreference> {
            it.entry ?: mContext.getString(R.string.zo_display_refresh_rate_custom)
        }
        list.onPreferenceChangeListener = this
    }

    override fun onPreferenceChange(preference: Preference, value: Any): Boolean {
        val rates = supportedRates().takeIf { it.size > 1 } ?: return false
        val lowest = rates.first()
        val highest = rates.last()
        val (min, peak) = when (value) {
            Mode.ADAPTIVE.name -> lowest to highest
            Mode.HIGH.name -> highest to highest
            Mode.STANDARD.name -> lowest to lowest
            else -> return false
        }
        val resolver = mContext.contentResolver
        val previousMin = Settings.System.getString(resolver, Settings.System.MIN_REFRESH_RATE)
        if (!Settings.System.putFloat(resolver, Settings.System.MIN_REFRESH_RATE, min)) {
            return false
        }
        if (!Settings.System.putFloat(resolver, Settings.System.PEAK_REFRESH_RATE, peak)) {
            Settings.System.putString(resolver, Settings.System.MIN_REFRESH_RATE, previousMin)
            return false
        }
        return true
    }
}
