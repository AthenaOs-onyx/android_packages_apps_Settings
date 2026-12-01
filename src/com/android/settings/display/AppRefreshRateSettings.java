/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.display;

import android.app.settings.SettingsEnums;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Display;

import androidx.preference.ListPreference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.SettingsPreferenceFragment;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringJoiner;
import java.util.TreeSet;

/** Picks a refresh rate for each app; system_server's AppRefreshRateObserver applies it. */
public class AppRefreshRateSettings extends SettingsPreferenceFragment {

    // AppRefreshRateObserver.SETTING: "package=rate" pairs split by commas
    private static final String SETTING = "zeroone_app_refresh_rates";

    private final Map<String, String> mRates = new LinkedHashMap<>();

    @Override
    public void onCreate(Bundle icicle) {
        super.onCreate(icicle);
        read();

        final PreferenceScreen screen = getPreferenceManager().createPreferenceScreen(
                getPrefContext());
        setPreferenceScreen(screen);

        final TreeSet<Integer> rates = new TreeSet<>();
        for (Display.Mode mode : getContext().getDisplay().getSupportedModes()) {
            rates.add(Math.round(mode.getRefreshRate()));
        }
        final List<CharSequence> entries = new ArrayList<>();
        final List<CharSequence> values = new ArrayList<>();
        entries.add(getString(R.string.zo_app_refresh_rate_default));
        values.add("");
        for (int rate : rates) {
            entries.add(getString(R.string.zo_app_refresh_rate_value, rate));
            values.add(String.valueOf(rate));
        }

        final PackageManager pm = getContext().getPackageManager();
        final List<ResolveInfo> apps = pm.queryIntentActivities(
                new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0);
        apps.sort(new ResolveInfo.DisplayNameComparator(pm));
        final TreeSet<String> added = new TreeSet<>();
        for (ResolveInfo app : apps) {
            final String packageName = app.activityInfo.packageName;
            if (!added.add(packageName)) continue;
            final ListPreference preference = new ListPreference(getPrefContext());
            preference.setKey(packageName);
            preference.setPersistent(false);
            preference.setTitle(app.loadLabel(pm));
            preference.setIcon(app.loadIcon(pm));
            preference.setEntries(entries.toArray(new CharSequence[0]));
            preference.setEntryValues(values.toArray(new CharSequence[0]));
            preference.setValue(mRates.getOrDefault(packageName, ""));
            preference.setSummary("%s");
            preference.setOnPreferenceChangeListener((p, value) -> {
                if (((String) value).isEmpty()) {
                    mRates.remove(packageName);
                } else {
                    mRates.put(packageName, (String) value);
                }
                write();
                return true;
            });
            screen.addPreference(preference);
        }
    }

    private void read() {
        mRates.clear();
        final String value = Settings.System.getString(getContext().getContentResolver(), SETTING);
        if (value == null) return;
        for (String entry : value.split(",")) {
            final int split = entry.indexOf('=');
            if (split > 0) {
                mRates.put(entry.substring(0, split), entry.substring(split + 1));
            }
        }
    }

    private void write() {
        final StringJoiner value = new StringJoiner(",");
        mRates.forEach((packageName, rate) -> value.add(packageName + "=" + rate));
        Settings.System.putString(getContext().getContentResolver(), SETTING, value.toString());
    }

    @Override
    public int getMetricsCategory() {
        return SettingsEnums.DISPLAY;
    }
}
