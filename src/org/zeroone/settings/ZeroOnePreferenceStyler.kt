/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.LayerDrawable
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.CompoundButton
import android.widget.ImageView
import android.widget.Switch
import android.widget.TextView
import androidx.appcompat.widget.SwitchCompat
import androidx.core.content.ContextCompat
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceGroupAdapter
import androidx.recyclerview.widget.RecyclerView
import com.android.settings.R
import com.android.settings.SettingsPreferenceFragment
import com.android.settings.homepage.TopLevelSettings
import com.android.settingslib.widget.FooterPreference
import com.android.settingslib.widget.GroupSectionDividerMixin
import com.android.settingslib.widget.LayoutPreference
import com.android.settingslib.widget.MainSwitchPreference
import com.android.settingslib.widget.SpacePreference
import com.android.settingslib.widget.UntitledPreferenceCategory
import com.google.android.material.materialswitch.MaterialSwitch
import org.zeroone.support.expressive.ConnectedRowDrawable
import org.zeroone.support.expressive.CookieBadgeDrawable
import org.zeroone.support.expressive.GroupPosition

/**
 * Recycle-safe Material 3 Expressive styler for all XML Settings category & sub-pages:
 * - Connected group geometry (ATHENA MD3: 28 dp outer corners, 4 dp inner corners, 3 dp gaps)
 *   on the athena_md_surface_container_high tonal surface
 * - MD3 title-small section labels (14 sp, 500) in athena_md_section_title
 * - MD3 switches: athena_md_switch_track_on track, check icon in the thumb when on
 * - Scalloped cookie tonal icon badges (skipping full-color app/adaptive icons)
 */
object ZeroOnePreferenceStyler {

    private data class OrigTitleState(
        val typeface: Typeface?,
        val textColors: ColorStateList?,
        val textSizePx: Float,
        val letterSpacing: Float,
        val allCaps: Boolean,
        val padStart: Int,
        val padTop: Int,
        val padEnd: Int,
        val padBottom: Int,
    )

    private data class OrigIconState(
        val width: Int,
        val height: Int,
        val padStart: Int,
        val padTop: Int,
        val padEnd: Int,
        val padBottom: Int,
        val background: Drawable?,
        val tint: ColorStateList?,
    )

    @JvmStatic
    fun attach(fragment: SettingsPreferenceFragment, recyclerView: RecyclerView?) {
        if (recyclerView == null) return
        val isHomepage = fragment is TopLevelSettings
        if (isHomepage) return

        // Remove default divider lines so connected-group 2 dp gaps stay crisp.
        recyclerView.itemAnimator?.changeDuration = 120L

        var observedAdapter: RecyclerView.Adapter<*>? = null
        val restyleRunnable = Runnable {
            for (i in 0 until recyclerView.childCount) {
                styleChild(recyclerView, recyclerView.getChildAt(i))
            }
        }
        val dataObserver = object : RecyclerView.AdapterDataObserver() {
            private fun scheduleRestyle() {
                recyclerView.removeCallbacks(restyleRunnable)
                recyclerView.post(restyleRunnable)
            }

            override fun onChanged() = scheduleRestyle()
            override fun onItemRangeChanged(positionStart: Int, itemCount: Int) = scheduleRestyle()
            override fun onItemRangeChanged(positionStart: Int, itemCount: Int, payload: Any?) = scheduleRestyle()
            override fun onItemRangeInserted(positionStart: Int, itemCount: Int) = scheduleRestyle()
            override fun onItemRangeRemoved(positionStart: Int, itemCount: Int) = scheduleRestyle()
            override fun onItemRangeMoved(fromPosition: Int, toPosition: Int, itemCount: Int) = scheduleRestyle()
        }

        fun ensureAdapterObserved() {
            val adapter = recyclerView.adapter
            if (adapter === observedAdapter) return
            try {
                observedAdapter?.unregisterAdapterDataObserver(dataObserver)
            } catch (_: IllegalStateException) {
            }
            observedAdapter = adapter
            if (adapter != null) {
                try {
                    adapter.registerAdapterDataObserver(dataObserver)
                } catch (_: IllegalStateException) {
                }
            }
        }

        recyclerView.addOnAttachStateChangeListener(
            object : View.OnAttachStateChangeListener {
                override fun onViewAttachedToWindow(v: View) {
                    ensureAdapterObserved()
                }

                override fun onViewDetachedFromWindow(v: View) {
                    recyclerView.removeCallbacks(restyleRunnable)
                    try {
                        observedAdapter?.unregisterAdapterDataObserver(dataObserver)
                    } catch (_: IllegalStateException) {
                    }
                    observedAdapter = null
                }
            },
        )

        recyclerView.addOnChildAttachStateChangeListener(
            object : RecyclerView.OnChildAttachStateChangeListener {
                override fun onChildViewAttachedToWindow(view: View) {
                    ensureAdapterObserved()
                    styleChild(recyclerView, view)
                }

                override fun onChildViewDetachedFromWindow(view: View) = Unit
            },
        )
    }

    private fun styleChild(recyclerView: RecyclerView, view: View) {
        val adapter = recyclerView.adapter as? PreferenceGroupAdapter ?: return
        val pos = recyclerView.getChildAdapterPosition(view)
        if (pos == RecyclerView.NO_POSITION || pos >= adapter.itemCount) return
        val pref = adapter.getItem(pos) ?: return
        val context = view.context

        applyConnectedRowBackground(context, adapter, pos, pref, view)
        styleCategoryTitle(context, pref, view)
        styleIconBadge(context, pref, pos, view)
        tintSwitch(context, view)
    }

    private fun isRowItem(pref: Preference?): Boolean {
        if (pref == null) return false
        if (pref is PreferenceCategory) return false
        if (pref is GroupSectionDividerMixin) return false
        if (pref is SpacePreference) return false
        if (pref is LayoutPreference) return false
        if (pref is MainSwitchPreference) return false
        if (pref is FooterPreference) return false
        return true
    }

    private fun applyConnectedRowBackground(
        context: Context,
        adapter: PreferenceGroupAdapter,
        pos: Int,
        pref: Preference,
        view: View,
    ) {
        if (!isRowItem(pref)) return
        val prevIsRow = pos > 0 && isRowItem(adapter.getItem(pos - 1)) &&
            adapter.getItem(pos - 1)?.parent === pref.parent
        val nextIsRow = pos + 1 < adapter.itemCount && isRowItem(adapter.getItem(pos + 1)) &&
            adapter.getItem(pos + 1)?.parent === pref.parent

        val groupPos = when {
            !prevIsRow && !nextIsRow -> GroupPosition.SINGLE
            !prevIsRow && nextIsRow -> GroupPosition.FIRST
            prevIsRow && nextIsRow -> GroupPosition.MIDDLE
            else -> GroupPosition.LAST
        }

        // ATHENA MD3: tonal surface (no shadow) from the Brazil colour roles.
        val surfaceColor = ContextCompat.getColor(
            context,
            R.color.athena_md_surface_container_high,
        )
        val density = context.resources.displayMetrics.density
        // settingslib_expressive_preference already enforces minHeight=72dp and 16dp vertical
        // text-frame padding; keep vertical padding equal to the 3dp gap inset (matching
        // SettingsLib's round background) and report the exact same padding from the drawable so
        // SettingsPreferenceGroupAdapter in-place rebinds (e.g. toggling a SwitchPreferenceCompat)
        // never shrink or shift the row.
        val padH = (32 * density).toInt()
        val padV = (3 * density).toInt()
        view.background = ConnectedRowDrawable.create(
            context = context,
            position = groupPos,
            surfaceColor = surfaceColor,
            horizontalInsetDp = 16f,
            outerRadiusDp = 28f,
            innerRadiusDp = 4f,
            gapDp = 3f,
            contentPaddingHorizontalDp = 32f,
            contentPaddingVerticalDp = 3f,
        )
        view.setPaddingRelative(padH, padV, padH, padV)
    }

    private fun styleCategoryTitle(context: Context, pref: Preference, view: View) {
        val title = view.findViewById<TextView>(android.R.id.title) ?: return
        val isTitledCategory = pref is PreferenceCategory &&
            pref !is UntitledPreferenceCategory &&
            !pref.title.isNullOrBlank()

        if (isTitledCategory) {
            if (title.getTag(R.id.zeroone_tag_orig_title_state) == null) {
                title.setTag(
                    R.id.zeroone_tag_orig_title_state,
                    OrigTitleState(
                        typeface = title.typeface,
                        textColors = title.textColors,
                        textSizePx = title.textSize,
                        letterSpacing = title.letterSpacing,
                        allCaps = title.isAllCaps,
                        padStart = title.paddingStart,
                        padTop = title.paddingTop,
                        padEnd = title.paddingEnd,
                        padBottom = title.paddingBottom,
                    ),
                )
            }
            val dp = { v: Int -> (v * context.resources.displayMetrics.density).toInt() }
            title.isAllCaps = false
            title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            title.letterSpacing = 0f
            // Medium weight (500).
            title.typeface = Typeface.create(Typeface.DEFAULT, 500, false)
            title.setTextColor(
                ContextCompat.getColor(context, R.color.athena_md_section_title),
            )
            title.setPaddingRelative(dp(12), dp(14), dp(12), dp(6))
        } else {
            val orig = title.getTag(R.id.zeroone_tag_orig_title_state) as? OrigTitleState
            if (orig != null) {
                title.isAllCaps = orig.allCaps
                title.setTextSize(TypedValue.COMPLEX_UNIT_PX, orig.textSizePx)
                title.letterSpacing = orig.letterSpacing
                title.typeface = orig.typeface
                if (orig.textColors != null) {
                    title.setTextColor(orig.textColors)
                }
                title.setPaddingRelative(orig.padStart, orig.padTop, orig.padEnd, orig.padBottom)
                title.setTag(R.id.zeroone_tag_orig_title_state, null)
            }
        }
    }

    private fun styleIconBadge(context: Context, pref: Preference, pos: Int, view: View) {
        val iconView = view.findViewById<ImageView>(android.R.id.icon) ?: return
        if (shouldBadgeIcon(context, pref, iconView)) {
            applyCookieIconBadge(context, iconView, pos)
        } else {
            restoreIconIfNeeded(iconView)
        }
    }

    private fun shouldBadgeIcon(
        context: Context,
        pref: Preference,
        iconView: ImageView,
    ): Boolean {
        if (!isRowItem(pref)) return false
        if (iconView.visibility != View.VISIBLE) return false
        val drawable = iconView.drawable ?: return false
        if (drawable is BitmapDrawable || drawable is AdaptiveIconDrawable || drawable is LayerDrawable) {
            return false
        }
        val maxPx = (28 * context.resources.displayMetrics.density).toInt()
        if (drawable.intrinsicWidth > maxPx || drawable.intrinsicHeight > maxPx) {
            return false
        }
        return true
    }

    private fun applyCookieIconBadge(context: Context, iconView: ImageView, pos: Int) {
        if (iconView.getTag(R.id.zeroone_tag_orig_icon_state) == null) {
            val lp = iconView.layoutParams
            iconView.setTag(
                R.id.zeroone_tag_orig_icon_state,
                OrigIconState(
                    width = lp?.width ?: ViewGroup.LayoutParams.WRAP_CONTENT,
                    height = lp?.height ?: ViewGroup.LayoutParams.WRAP_CONTENT,
                    padStart = iconView.paddingStart,
                    padTop = iconView.paddingTop,
                    padEnd = iconView.paddingEnd,
                    padBottom = iconView.paddingBottom,
                    background = iconView.background,
                    tint = iconView.imageTintList,
                ),
            )
        }
        val dp = { v: Int -> (v * context.resources.displayMetrics.density).toInt() }
        val styleMode = CookieBadgeDrawable.readStyleMode(context)
        val badgeSize = dp(40)
        val pad = if (styleMode == CookieBadgeDrawable.STYLE_NONE) dp(6) else dp(9)
        val lobes = when (pos % 4) {
            0 -> 8
            1 -> 6
            2 -> 10
            else -> 7
        }
        iconView.background = if (styleMode == CookieBadgeDrawable.STYLE_NONE) {
            null
        } else {
            CookieBadgeDrawable(
                fillColor = ContextCompat.getColor(
                    context,
                    R.color.athena_md_primary_container,
                ),
                lobes = lobes,
                styleMode = styleMode,
            )
        }
        iconView.setPaddingRelative(pad, pad, pad, pad)
        iconView.scaleType = ImageView.ScaleType.FIT_CENTER
        iconView.imageTintList = ColorStateList.valueOf(
            ContextCompat.getColor(
                context,
                if (styleMode == CookieBadgeDrawable.STYLE_NONE) {
                    R.color.athena_md_primary
                } else {
                    R.color.athena_md_on_primary_container
                },
            ),
        )
        iconView.layoutParams?.let { lp ->
            if (lp.width != badgeSize || lp.height != badgeSize) {
                lp.width = badgeSize
                lp.height = badgeSize
                iconView.layoutParams = lp
            }
        }
    }

    private fun restoreIconIfNeeded(iconView: ImageView) {
        val orig = iconView.getTag(R.id.zeroone_tag_orig_icon_state) as? OrigIconState ?: return
        iconView.background = orig.background
        iconView.setPaddingRelative(orig.padStart, orig.padTop, orig.padEnd, orig.padBottom)
        iconView.imageTintList = orig.tint
        iconView.layoutParams?.let { lp ->
            lp.width = orig.width
            lp.height = orig.height
            iconView.layoutParams = lp
        }
        iconView.setTag(R.id.zeroone_tag_orig_icon_state, null)
    }

    /** First switch (framework or AppCompat/Material) inside [root], depth first. */
    private fun findSwitch(root: View): CompoundButton? {
        if (root is SwitchCompat || root is Switch) return root as CompoundButton
        if (root is ViewGroup) {
            for (i in 0 until root.childCount) {
                findSwitch(root.getChildAt(i))?.let { return it }
            }
        }
        return null
    }

    /**
     * ATHENA MD3: a switch that is on gets the athena_md_switch_track_on track and thumb colours. Other states keep
     * the colours the theme gave the switch. Tinted once per view; the row layout of a recycled
     * view does not change, so this is recycle-safe.
     */
    private fun tintSwitch(context: Context, view: View) {
        val frame = view.findViewById<View>(android.R.id.widget_frame) ?: view
        val switchView = findSwitch(frame) ?: return
        if (switchView.getTag(R.id.athena_tag_switch_tinted) == true) return
        val green = ContextCompat.getColor(context, R.color.athena_md_switch_track_on)
        val white = ContextCompat.getColor(context, R.color.athena_md_switch_thumb_on)
        val disabled = intArrayOf(-android.R.attr.state_enabled)
        val checked = intArrayOf(android.R.attr.state_checked)
        fun withChecked(orig: ColorStateList?, onColor: Int): ColorStateList? {
            orig ?: return null
            return ColorStateList(
                arrayOf(disabled, checked, intArrayOf()),
                intArrayOf(
                    orig.getColorForState(disabled, orig.defaultColor),
                    onColor,
                    orig.defaultColor,
                ),
            )
        }
        runCatching {
            when (switchView) {
                is SwitchCompat -> {
                    withChecked(switchView.trackTintList, green)?.let { switchView.trackTintList = it }
                    withChecked(switchView.thumbTintList, white)?.let { switchView.thumbTintList = it }
                    // MD3: check icon in the thumb when on (only if the theme set none).
                    if (switchView is MaterialSwitch && switchView.thumbIconDrawable == null) {
                        switchView.thumbIconDrawable =
                            ContextCompat.getDrawable(context, R.drawable.athena_switch_thumb_icon)
                        switchView.thumbIconTintList = ColorStateList.valueOf(green)
                    }
                }
                is Switch -> {
                    withChecked(switchView.trackTintList, green)?.let { switchView.trackTintList = it }
                    withChecked(switchView.thumbTintList, white)?.let { switchView.thumbTintList = it }
                }
            }
        }
        switchView.setTag(R.id.athena_tag_switch_tinted, true)
    }
}
