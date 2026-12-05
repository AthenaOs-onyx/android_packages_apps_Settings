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

    private fun supportedRates(): List<Int> {
        val display =
            mContext.getSystemService(DisplayManager::class.java)?.getDisplay(Display.DEFAULT_DISPLAY)
                ?: return emptyList()
        val activeMode = display.mode
        return display.supportedModes
            .filter {
                it.physicalWidth == activeMode.physicalWidth &&
                    it.physicalHeight == activeMode.physicalHeight
            }
            .map { it.refreshRate.roundToInt() }
            .distinct()
            .sorted()
    }

    override fun getAvailabilityStatus() =
        if (supportedRates().size > 1) AVAILABLE else UNSUPPORTED_ON_DEVICE

    override fun updateState(preference: Preference) {
        val list = preference as ListPreference
        val rates = supportedRates()
        val resolver = mContext.contentResolver
        val limit = Settings.System.getFloat(resolver, Settings.System.PEAK_REFRESH_RATE, 0f)
        list.entries = (listOf(mContext.getString(R.string.zo_app_refresh_rate_default)) +
            rates.map { mContext.getString(R.string.zo_app_refresh_rate_value, it) }).toTypedArray()
        list.entryValues = (listOf("") + rates.map { it.toString() }).toTypedArray()
        list.value = rates.firstOrNull { limit.isFinite() && it == limit.roundToInt() }
            ?.toString().orEmpty()
        list.summaryProvider = ListPreference.SimpleSummaryProvider.getInstance()
        list.onPreferenceChangeListener = this
    }

    override fun onPreferenceChange(preference: Preference, value: Any): Boolean {
        val selected = value as? String ?: return false
        val resolver = mContext.contentResolver
        if (selected.isEmpty()) {
            return Settings.System.putString(resolver, Settings.System.PEAK_REFRESH_RATE, null)
        }
        val rate = selected.toIntOrNull()?.takeIf { it in supportedRates() } ?: return false
        return Settings.System.putFloat(resolver, Settings.System.PEAK_REFRESH_RATE, rate.toFloat())
    }
}
