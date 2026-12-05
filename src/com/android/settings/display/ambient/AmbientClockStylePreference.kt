/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */
package com.android.settings.display.ambient

import android.content.Context
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.preference.ListPreference
import androidx.preference.Preference
import com.android.settings.R
import com.android.settingslib.metadata.PreferenceMetadata
import com.android.settingslib.preference.PreferenceBinding
import org.json.JSONObject

/** Uses the same clock selection as Wallpaper & style. */
class AmbientClockStylePreference : PreferenceMetadata, PreferenceBinding {
    override val key = "zeroone_ambient_clock_style"
    override val title = R.string.zo_aod_clock_style
    override val purpose = R.string.zo_aod_clock_shared

    override fun createWidget(context: Context) = ListPreference(context).apply {
        isPersistent = false
    }

    override fun bind(preference: Preference, metadata: PreferenceMetadata) {
        super.bind(preference, metadata)
        val list = preference as ListPreference
        val context = list.context
        val resolver = context.contentResolver
        val setting = Settings.Secure.LOCK_SCREEN_CUSTOM_CLOCK_FACE
        val styles = linkedMapOf(DEFAULT to context.getString(R.string.zo_aod_clock_default))
        try {
            val resources = context.packageManager.getResourcesForApplication(CLOCK_PACKAGE)
            CLOCK_NAMES.forEach { (id, nameResource) ->
                val resId = resources.getIdentifier(nameResource, "string", CLOCK_PACKAGE)
                if (resId != 0) styles[id] = resources.getString(resId)
            }
        } catch (_: PackageManager.NameNotFoundException) {
            // The default clock works on builds without the optional clock plugin.
        }

        fun readClockSettings(): JSONObject {
            val raw = Settings.Secure.getString(resolver, setting) ?: return JSONObject()
            return runCatching { JSONObject(raw) }.getOrElse { JSONObject() }
        }

        val selected = readClockSettings().optString("clockId", DEFAULT)
        list.entries = styles.values.toTypedArray()
        list.entryValues = styles.keys.toTypedArray()
        list.value = selected.takeIf { it in styles }
        list.summaryProvider = Preference.SummaryProvider<ListPreference> {
            val shared = context.getString(R.string.zo_aod_clock_shared)
            it.entry?.let { entry -> "$entry · $shared" } ?: shared
        }
        list.setOnPreferenceChangeListener { _, value ->
            val id = value as? String ?: return@setOnPreferenceChangeListener false
            if (id !in styles) return@setOnPreferenceChangeListener false
            val updated = readClockSettings().put("clockId", id)
            Settings.Secure.putString(resolver, setting, updated.toString())
        }
    }

    private companion object {
        const val DEFAULT = "DEFAULT"
        const val CLOCK_PACKAGE = "com.libremobileos.clock"
        val CLOCK_NAMES = mapOf(
            "AlbertSansClock" to "clock_albert_sans_name",
            "BlakaClock" to "clock_blaka_name",
            "CreepsterClock" to "clock_creepster_name",
            "KablammoClock" to "clock_kablammo_name",
            "ModakClock" to "clock_modak_name",
            "MysteryQuestClock" to "clock_mystery_quest_name",
            "RubikDirtClock" to "clock_rubik_dirt_name",
            "RubikDistressedClock" to "clock_rubik_distressed_name",
            "RubikGemstonesClock" to "clock_rubik_gemstones_name",
            "RubikMarkerHatchClock" to "clock_rubik_market_hatch_name",
        )
    }
}
