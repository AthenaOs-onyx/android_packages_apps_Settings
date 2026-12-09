/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.ImageButton
import android.widget.Toolbar
import androidx.core.content.ContextCompat
import com.android.settings.R
import com.android.settings.core.SettingsBaseActivity
import com.android.settingslib.widget.theme.R as ThemeR
import com.google.android.material.appbar.AppBarLayout
import com.google.android.material.appbar.CollapsingToolbarLayout

/**
 * Applies ZeroOne OS's expressive header styling to every category & sub-page inside
 * [SettingsBaseActivity]: 48 dp touch-target back button, bold system-font collapsing title,
 * and zero elevation seam over the tonal surface.
 */
object ZeroOneSubPageStyler {

    @JvmStatic
    fun attach(
        activity: SettingsBaseActivity,
        toolbar: Toolbar?,
        collapsingToolbar: CollapsingToolbarLayout?,
        appBarLayout: AppBarLayout?,
    ) {
        val density = activity.resources.displayMetrics.density
        val dp = { v: Int -> (v * density).toInt() }

        collapsingToolbar?.apply {
            setExpandedTitleTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD))
            setCollapsedTitleTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD))
            expandedTitleMarginStart = dp(20)
            expandedTitleMarginEnd = dp(20)
            expandedTitleMarginBottom = dp(16)
        }

        appBarLayout?.elevation = 0f

        if (toolbar != null) {
            val listener = object : ViewTreeObserver.OnGlobalLayoutListener {
                override fun onGlobalLayout() {
                    if (styleNavigationButton(activity, toolbar, dp)) {
                        if (toolbar.viewTreeObserver.isAlive) {
                            toolbar.viewTreeObserver.removeOnGlobalLayoutListener(this)
                        }
                    }
                }
            }
            toolbar.viewTreeObserver.addOnGlobalLayoutListener(listener)
            toolbar.post { styleNavigationButton(activity, toolbar, dp) }
        }
    }

    private fun styleNavigationButton(
        activity: SettingsBaseActivity,
        toolbar: Toolbar,
        dp: (Int) -> Int,
    ): Boolean {
        val navButton = findNavigationButton(toolbar) ?: return false
        if (navButton.getTag(R.id.zeroone_tag_nav_styled) == true) return true
        navButton.setTag(R.id.zeroone_tag_nav_styled, true)

        // Ensure >= 48 dp accessible touch target while keeping a clean 44 dp visual disc
        // (zeroone_circle_nav_bg is inset by 2 dp).
        // Replace SettingsLib's layered expressive back drawable (which embeds its own filled
        // circle and turns into a solid dot when imageTintList is applied) with a crisp vector
        // arrow over ZeroOne's borderless tonal circular disc.
        val size = dp(48)
        navButton.minimumWidth = size
        navButton.minimumHeight = size
        navButton.setBackgroundResource(R.drawable.zeroone_circle_nav_bg)
        navButton.setImageResource(R.drawable.ic_arrow_back)
        navButton.scaleType = android.widget.ImageView.ScaleType.CENTER_INSIDE
        navButton.imageTintList = ColorStateList.valueOf(
            ContextCompat.getColor(activity, ThemeR.color.settingslib_materialColorOnSurface),
        )
        navButton.setPadding(dp(12), dp(12), dp(12), dp(12))
        // MD3 icon button: an icon-only control needs a label for screen readers.
        if (navButton.contentDescription.isNullOrBlank()) {
            navButton.contentDescription = activity.getString(R.string.athena_navigate_up)
        }
        (navButton.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            lp.width = size
            lp.height = size
            lp.marginStart = dp(8)
            lp.marginEnd = dp(4)
            navButton.layoutParams = lp
        }
        return true
    }

    private fun findNavigationButton(toolbar: Toolbar): ImageButton? {
        for (i in 0 until toolbar.childCount) {
            val child: View = toolbar.getChildAt(i)
            if (child is ImageButton) {
                return child
            }
        }
        return null
    }
}
