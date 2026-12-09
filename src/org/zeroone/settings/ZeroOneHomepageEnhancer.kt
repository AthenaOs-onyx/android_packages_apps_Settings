/*
 * SPDX-FileCopyrightText: 2026 Fakhri Adi Saputra
 * SPDX-License-Identifier: Apache-2.0
 */

package org.zeroone.settings

import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.Drawable
import android.graphics.drawable.InsetDrawable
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
import androidx.core.content.ContextCompat
import androidx.preference.Preference
import com.android.settings.R
import com.android.settings.activityembedding.ActivityEmbeddingUtils
import com.android.settings.homepage.SettingsHomepageActivity
import com.android.settings.homepage.TopLevelSettings
import com.android.settingslib.widget.theme.R as ThemeR
import com.google.android.material.card.MaterialCardView
import org.zeroone.support.expressive.CookieBadgeDrawable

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
 * - 28 sp "Settings" header (MD3 headline-medium, ATHENA style)
 * - Styled real [SearchFeatureProvider] search pill ("Search ATHENA") with the ZeroOne Hub avatar
 *   button at its end
 * - Live-bound Bento dashboard (Device Hero, Hub card, 10 category cards, and More settings group)
 *   populated directly from [TopLevelSettings] so injected tiles & live summaries stay intact.
 */
object ZeroOneHomepageEnhancer {
    private const val TAG_HEADER_ROW = "zeroone_editorial_header"
    private const val TAG_BENTO_DASHBOARD = "zeroone_bento_dashboard"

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

        if (appBarContainer.findViewWithTag<View>(TAG_HEADER_ROW) == null) {
            val headerRow = LinearLayout(activity).apply {
                tag = TAG_HEADER_ROW
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                ).apply {
                    bottomMargin = dp(14)
                }
                setPadding(dp(4), dp(8), dp(2), 0)
            }

            val titleView = TextView(activity).apply {
                text = activity.getString(R.string.settings_label)
                // MD3 headline-medium: 28 sp, regular weight.
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 28f)
                typeface = Typeface.create(Typeface.DEFAULT, 400, false)
                letterSpacing = 0f
                maxLines = 2
                setTextColor(
                    ContextCompat.getColor(activity, ThemeR.color.settingslib_materialColorOnSurface),
                )
                layoutParams = LinearLayout.LayoutParams(
                    0,
                    ViewGroup.LayoutParams.WRAP_CONTENT,
                    1f,
                )
            }

            // 36 dp round avatar inside a 48 dp touch target, at the end of the search pill.
            val hubButtonSize = dp(48)
            // ATHENA avatar: round disc in the secondary container (yellow) with an
            // onSecondaryContainer (blue) "A", 10.2:1.
            val badgeStyle = CookieBadgeDrawable.STYLE_CIRCLE
            val hubButton = TextView(activity).apply {
                contentDescription = activity.getString(R.string.zeroone_home_hub_cd)
                background = InsetDrawable(
                    CookieBadgeDrawable(
                        fillColor = ContextCompat.getColor(
                            activity,
                            R.color.athena_md_secondary_container,
                        ),
                        lobes = 8,
                        styleMode = badgeStyle,
                    ),
                    dp(6),
                )
                text = "A"
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_YES
                gravity = Gravity.CENTER
                includeFontPadding = false
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                setTextColor(
                    ContextCompat.getColor(activity, R.color.athena_md_on_secondary_container),
                )
                isClickable = true
                isFocusable = true
                layoutParams = LinearLayout.LayoutParams(hubButtonSize, hubButtonSize).apply {
                    gravity = Gravity.CENTER_VERTICAL
                    marginStart = dp(2)
                }
                setOnClickListener {
                    runCatching { activity.startActivity(ZeroOneHubLink.intent(null)) }
                }
            }

            headerRow.addView(titleView)
            appBarContainer.addView(headerRow, 0)

            // Avatar at the end of the search pill; next to the title when the pill is missing.
            val searchRow = activity.findViewById<View>(R.id.search_action_bar) as? LinearLayout
            if (searchRow != null) {
                searchRow.addView(hubButton)
            } else {
                headerRow.addView(hubButton)
            }
        }

        val searchActionBar = activity.findViewById<View>(R.id.search_action_bar) ?: return
        searchActionBar.minimumHeight = dp(52)
        searchActionBar.setPaddingRelative(dp(18), dp(0), dp(2), dp(0))
        searchActionBar.setBackgroundResource(R.drawable.zeroone_search_pill_bg)

        val cardParent = searchActionBar.parent as? MaterialCardView
        cardParent?.apply {
            setCardBackgroundColor(Color.TRANSPARENT)
            strokeWidth = 0
            cardElevation = 0f
            radius = dp(26).toFloat()
        }

        activity.findViewById<ImageView>(R.id.imageView)?.imageTintList = ColorStateList.valueOf(
            ContextCompat.getColor(activity, ThemeR.color.settingslib_materialColorOnSurfaceVariant),
        )
        activity.findViewById<TextView>(R.id.search_bar_title)?.apply {
            setText(R.string.athena_home_search_hint)
            // Take the free width so the avatar stays at the end of the pill.
            (layoutParams as? LinearLayout.LayoutParams)?.let { lp ->
                lp.width = 0
                lp.weight = 1f
                lp.gravity = Gravity.CENTER_VERTICAL
                layoutParams = lp
            }
            ellipsize = android.text.TextUtils.TruncateAt.END
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTextColor(
                ContextCompat.getColor(activity, ThemeR.color.settingslib_materialColorOnSurfaceVariant),
            )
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
