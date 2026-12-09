/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.content.res.ColorStateList
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.content.ContextCompat
import androidx.preference.Preference
import com.android.settings.R
import com.android.settings.activityembedding.ActivityEmbeddingUtils
import com.android.settings.homepage.SettingsHomepageActivity
import com.android.settings.homepage.TopLevelSettings
import com.google.android.material.card.MaterialCardView

/**
 * Snapshot of a live top-level preference or injected dashboard tile from [TopLevelSettings].
 */
data class LiveHomepageItem(
    val key: String,
    val title: String,
    val summary: String?,
    val icon: Drawable?,
    val order: Int,
)

/** Reactive bridge between [TopLevelSettings]'s live PreferenceScreen and the Compose Bento home. */
class HomepageBentoState {
    val items = mutableStateOf<List<LiveHomepageItem>>(emptyList())
    var onItemClick: (String) -> Unit = {}
}

/**
 * Wires ZeroOne OS's Material 3 Expressive homepage into [SettingsHomepageActivity]:
 * - ATHENA logo + 34 sp "Settings" header
 * - Floating "Search ATHENA" pill at the bottom that forwards to the real [SearchFeatureProvider]
 *   search toolbar (hidden in the app bar)
 * - Live-bound Bento dashboard (Device Hero, Hub card, 10 category cards, and More settings group)
 *   populated directly from [TopLevelSettings] so injected tiles & live summaries stay intact.
 */
object ZeroOneHomepageEnhancer {
    private const val TAG_HEADER_ROW = "zeroone_editorial_header"
    private const val TAG_BENTO_DASHBOARD = "zeroone_bento_dashboard"
    private const val TAG_FLOATING_SEARCH = "athena_floating_search"

    @JvmStatic
    fun attach(activity: SettingsHomepageActivity) {
        restyleTopAppBar(activity)
        injectBentoDashboard(activity)
    }

    @JvmStatic
    fun onPreferencesChanged(activity: SettingsHomepageActivity, fragment: TopLevelSettings) {
        val homepageContainer = activity.findViewById<LinearLayout>(R.id.homepage_container) ?: return
        val composeView = homepageContainer.findViewWithTag<View>(TAG_BENTO_DASHBOARD) ?: return
        val state = composeView.getTag(R.id.zeroone_tag_bento_state) as? HomepageBentoState ?: return

        val isTwoPane = ActivityEmbeddingUtils.isAlreadyEmbedded(activity)
        val mainContent = activity.findViewById<View>(R.id.main_content)

        if (isTwoPane) {
            // Preserve native 2-pane left rail selection highlighting on tablets/foldables.
            composeView.visibility = View.GONE
            mainContent?.visibility = View.VISIBLE
            return
        }

        val visiblePrefs: List<Preference> = fragment.collectVisibleHomepagePreferences()
        val placeholder = activity.getString(R.string.summary_placeholder)
        val snapshot = visiblePrefs.mapNotNull { pref ->
            val key = pref.key ?: return@mapNotNull null
            val title = pref.title?.toString()?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val rawSummary = pref.summary?.toString()?.trim()
            val cleanSummary = rawSummary?.takeIf { it.isNotEmpty() && it != placeholder }
            LiveHomepageItem(
                key = key,
                title = title,
                summary = cleanSummary,
                icon = pref.icon,
                order = pref.order,
            )
        }

        state.onItemClick = { key -> fragment.triggerHomepagePreferenceClick(key) }
        state.items.value = snapshot

        composeView.visibility = View.VISIBLE
        // Keep TopLevelSettings alive for DashboardFragment/controllers while avoiding duplicate rows.
        mainContent?.visibility = if (snapshot.isNotEmpty()) View.GONE else View.VISIBLE
    }

    private fun restyleTopAppBar(activity: SettingsHomepageActivity) {
        val appBarContainer = activity.findViewById<LinearLayout>(R.id.app_bar_container) ?: return
        val density = activity.resources.displayMetrics.density
        val dp = { v: Int -> (v * density).toInt() }

        appBarContainer.orientation = LinearLayout.VERTICAL
        if (appBarContainer.paddingBottom < dp(10)) {
            appBarContainer.setPadding(
                appBarContainer.paddingLeft,
                appBarContainer.paddingTop,
                appBarContainer.paddingRight,
                dp(10),
            )
        }

        // ATHENA modern header: logo + "Settings" (headline-medium, 34 sp, 500). No search here;
        // search is the floating pill at the bottom (see attachFloatingSearch).
        if (appBarContainer.findViewWithTag<View>(TAG_HEADER_ROW) == null) {
            val headerRow = LinearLayout(activity).apply {
                tag = TAG_HEADER_ROW
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    bottomMargin = dp(8)
                }
                setPadding(dp(4), dp(8), dp(2), 0)
            }

            val logo = ImageView(activity).apply {
                setImageResource(R.drawable.athena_logo_a)
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                layoutParams = LinearLayout.LayoutParams(dp(38), dp(34)).apply {
                    marginEnd = dp(12)
                }
            }

            val titleView = TextView(activity).apply {
                text = activity.getString(R.string.settings_label)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 34f)
                typeface = Typeface.create(Typeface.DEFAULT, 500, false)
                letterSpacing = 0f
                maxLines = 2
                setTextColor(ContextCompat.getColor(activity, R.color.athena_md_on_surface))
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f,
                )
            }

            headerRow.addView(logo)
            headerRow.addView(titleView)
            appBarContainer.addView(headerRow, 0)
        }

        attachFloatingSearch(activity, dp)
    }

    /**
     * Floating search pill (56 dp) pinned to the bottom of the home, above the navigation bar
     * (the content view is already padded by the system bar insets in SettingsHomepageActivity).
     * It forwards the tap to the real search toolbar, so SearchFeatureProvider still handles it.
     * The original search bar in the app bar is hidden. Without a search toolbar nothing changes.
     */
    private fun attachFloatingSearch(activity: SettingsHomepageActivity, dp: (Int) -> Int) {
        val searchActionBar = activity.findViewById<View>(R.id.search_action_bar) ?: return
        val root = activity.findViewById<CoordinatorLayout>(R.id.settings_homepage_container)
            ?: return
        if (root.findViewWithTag<View>(TAG_FLOATING_SEARCH) != null) return

        val hint = activity.getString(R.string.athena_home_search_hint)
        val background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(28).toFloat()
            setColor(ContextCompat.getColor(activity, R.color.athena_md_search_bar))
            setStroke(dp(1), ContextCompat.getColor(activity, R.color.athena_md_card_outline))
        }
        val ripple = RippleDrawable(
            ColorStateList.valueOf(
                ContextCompat.getColor(activity, R.color.athena_md_on_surface) and 0x1FFFFFFF,
            ),
            background,
            null,
        )
        val bar = LinearLayout(activity).apply {
            tag = TAG_FLOATING_SEARCH
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            this.background = ripple
            setPaddingRelative(dp(20), 0, dp(20), 0)
            isClickable = true
            isFocusable = true
            contentDescription = hint
            setOnClickListener { runCatching { searchActionBar.performClick() } }
        }
        bar.addView(
            ImageView(activity).apply {
                setImageResource(R.drawable.ic_homepage_search)
                imageTintList = ColorStateList.valueOf(
                    ContextCompat.getColor(activity, R.color.athena_md_section_title),
                )
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                layoutParams = LinearLayout.LayoutParams(dp(24), dp(24))
            },
        )
        bar.addView(
            TextView(activity).apply {
                text = hint
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
                setTextColor(ContextCompat.getColor(activity, R.color.athena_md_on_surface_variant))
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f,
                ).apply {
                    marginStart = dp(14)
                }
            },
        )
        root.addView(
            bar,
            CoordinatorLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, dp(56)).apply {
                gravity = Gravity.BOTTOM
                leftMargin = dp(16)
                rightMargin = dp(16)
                bottomMargin = dp(12)
            },
        )

        // Hide the original search bar (its view and click listener stay, for the forward above).
        ((searchActionBar.parent as? MaterialCardView) ?: searchActionBar).visibility = View.GONE

        // Keep the last item visible above the floating pill.
        activity.findViewById<ViewGroup>(R.id.main_content_scrollable_container)?.apply {
            setPadding(paddingLeft, paddingTop, paddingRight, dp(56 + 12 + 16))
            clipToPadding = false
        }
    }

    private fun injectBentoDashboard(activity: SettingsHomepageActivity) {
        val homepageContainer = activity.findViewById<LinearLayout>(R.id.homepage_container) ?: return
        if (homepageContainer.findViewWithTag<View>(TAG_BENTO_DASHBOARD) != null) return

        (homepageContainer.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            if (lp.topMargin < 0) {
                lp.topMargin = 0
                homepageContainer.layoutParams = lp
            }
        }

        val state = HomepageBentoState()
        val composeView = ComposeView(activity).apply {
            tag = TAG_BENTO_DASHBOARD
            setTag(R.id.zeroone_tag_bento_state, state)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT,
            )
            setContent {
                ZeroOneHomepageDashboard(state = state)
            }
        }

        homepageContainer.addView(composeView, 0)
    }
}
