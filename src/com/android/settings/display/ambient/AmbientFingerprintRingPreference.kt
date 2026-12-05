/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */
package com.android.settings.display.ambient

import android.content.Context
import com.android.settings.R
import com.android.settingslib.datastore.SettingsSecureStore
import com.android.settingslib.metadata.SwitchPreference

class AmbientFingerprintRingPreference : SwitchPreference(
    key = KEY,
    purpose = R.string.zo_aod_fingerprint_ring_summary,
    title = R.string.zo_aod_fingerprint_ring,
    summary = R.string.zo_aod_fingerprint_ring_summary,
) {
    override fun storage(context: Context) =
        SettingsSecureStore.get(context).apply { setDefaultValue(KEY, false) }

    companion object {
        private const val KEY = "zeroone_screen_off_fingerprint_ring"
    }
}
