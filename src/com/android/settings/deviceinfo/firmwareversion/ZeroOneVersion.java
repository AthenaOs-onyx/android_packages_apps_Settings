/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package com.android.settings.deviceinfo.firmwareversion;

import android.content.Context;
import android.content.Intent;
import android.os.SystemProperties;

import com.android.settings.R;

import java.text.DateFormat;
import java.util.Date;

/**
 * The ZeroOne version shown in About phone. ZeroOne has rolling releases without version numbers:
 * a build is named by its build date (ro.build.date.utc).
 */
public final class ZeroOneVersion {

    /** Opened by tapping the version three times: ZeroOne Hub. */
    public static final String HUB_ACTION = "org.zeroone.hub.OPEN";

    private ZeroOneVersion() {}

    public static CharSequence getSummary(Context context) {
        final long utcSeconds = SystemProperties.getLong("ro.build.date.utc", 0);
        if (utcSeconds <= 0) {
            return context.getString(R.string.unknown);
        }
        final String date = DateFormat.getDateInstance(DateFormat.LONG)
                .format(new Date(utcSeconds * 1000L));
        return context.getString(R.string.zeroone_version_rolling, date);
    }

    public static Intent hubIntent() {
        return new Intent(HUB_ACTION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
    }
}
