/*
 * SPDX-FileCopyrightText: 2026 ZeroOne OS
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings;

import android.content.Intent;

/** Opens ZeroOne Hub, which has the ZeroOne settings, at one of its pages (null: its home). */
public final class ZeroOneHubLink {
    public static final String ACTION = "org.zeroone.hub.OPEN";
    public static final String EXTRA_PAGE = "org.zeroone.hub.extra.PAGE";

    private ZeroOneHubLink() {}

    public static Intent intent(String page) {
        Intent intent = new Intent(ACTION).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if (page != null) intent.putExtra(EXTRA_PAGE, page);
        return intent;
    }
}
