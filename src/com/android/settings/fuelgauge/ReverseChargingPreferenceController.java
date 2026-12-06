/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.fuelgauge;

import android.content.Context;
import android.database.ContentObserver;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemProperties;
import android.os.UserHandle;
import android.provider.Settings;

import androidx.preference.Preference;
import androidx.preference.PreferenceScreen;

import com.android.settings.R;
import com.android.settings.core.TogglePreferenceController;
import com.android.settingslib.core.lifecycle.LifecycleObserver;
import com.android.settingslib.core.lifecycle.events.OnStart;
import com.android.settingslib.core.lifecycle.events.OnStop;

/**
 * Toggle for ZeroOne reverse charging (wired or wireless) on devices that set
 * IS_DEVICE_SUPPORT_REVERSE_CHARGING := true in their product makefile.
 */
public class ReverseChargingPreferenceController extends TogglePreferenceController
        implements LifecycleObserver, OnStart, OnStop {

    private static final String PROP_SUPPORTED = "ro.zeroone.reverse_charging.supported";
    private static final String PROP_TYPE = "ro.zeroone.reverse_charging.type";
    private static final String TYPE_WIRELESS = "wireless";

    private final ContentObserver mObserver;
    private Preference mPreference;

    public ReverseChargingPreferenceController(Context context, String key) {
        super(context, key);
        mObserver = new ContentObserver(new Handler(Looper.getMainLooper())) {
            @Override
            public void onChange(boolean selfChange) {
                if (mPreference != null) {
                    updateState(mPreference);
                }
            }
        };
    }

    @Override
    public int getAvailabilityStatus() {
        return SystemProperties.getBoolean(PROP_SUPPORTED, false)
                ? AVAILABLE
                : UNSUPPORTED_ON_DEVICE;
    }

    @Override
    public void displayPreference(PreferenceScreen screen) {
        super.displayPreference(screen);
        mPreference = screen.findPreference(getPreferenceKey());
    }

    @Override
    public void onStart() {
        if (getAvailabilityStatus() != AVAILABLE) {
            return;
        }
        mContext.getContentResolver().registerContentObserver(
                Settings.System.getUriFor(Settings.System.ZEROONE_REVERSE_CHARGING_ENABLED),
                false, mObserver, UserHandle.USER_CURRENT);
    }

    @Override
    public void onStop() {
        mContext.getContentResolver().unregisterContentObserver(mObserver);
    }

    @Override
    public boolean isChecked() {
        return Settings.System.getIntForUser(
                mContext.getContentResolver(),
                Settings.System.ZEROONE_REVERSE_CHARGING_ENABLED,
                0,
                UserHandle.USER_CURRENT) == 1;
    }

    @Override
    public boolean setChecked(boolean isChecked) {
        return Settings.System.putIntForUser(
                mContext.getContentResolver(),
                Settings.System.ZEROONE_REVERSE_CHARGING_ENABLED,
                isChecked ? 1 : 0,
                UserHandle.USER_CURRENT);
    }

    @Override
    public CharSequence getSummary() {
        final String type = SystemProperties.get(PROP_TYPE, "wired");
        return mContext.getString(TYPE_WIRELESS.equalsIgnoreCase(type)
                ? R.string.zeroone_reverse_charging_summary_wireless
                : R.string.zeroone_reverse_charging_summary_wired);
    }

    @Override
    public int getSliceHighlightMenuRes() {
        return R.string.menu_key_battery;
    }
}
