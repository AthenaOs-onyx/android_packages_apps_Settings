# ZeroOne OS Settings Material 3 Expressive Redesign

## What Changed

1. **Shared Expressive Design System (`vendor/support` -> `ZeroOneExpressiveUI` & `VendorSupport-preference`):**
   - `ExpressiveTheme.kt`: Monet-driven `ZeroOneExpressiveTheme` wrapping `MaterialExpressiveTheme` + `MotionScheme.expressive()`, with cobalt fallback, system-font expressive typography (`40sp` bold display title), and live `ANIMATOR_DURATION_SCALE` observation (`LocalAnimationsEnabled`).
   - `ExpressiveTone.kt`: Six harmonized Monet tonal container roles (`PRIMARY`, `TEAL`, `TERTIARY`, `CORAL`, `MINT`, `AMBER`) with WCAG AA contrast verification in both light and dark themes.
   - `CookieShape.kt` & `CookieBadgeDrawable.kt`: Smooth polar scalloped "cookie" silhouette with configurable lobe counts shared identically across Compose and Android Views.
   - `ConnectedGroup.kt` & `ConnectedRowDrawable.kt`: Connected preference groups (`28dp` outer corners, `8dp` inner corners, `2dp` vertical gap, `28dp` single-item cards), uppercase section headers, checkmark `ExpressiveSwitch`, pill-to-square morphing `ExpressiveQuickTile`, and `ConnectedSegmentedGroup`.
   - `ExpressiveMotion.kt`: Spring press-morph (`0.96` scale + asymmetric corner morph) and tile shape morphing, automatically snapping when animations are turned off.
   - `WavyProgress.kt`: Zero-allocation Canvas sinusoidal wavy progress bar (determinate & indeterminate) respecting `LocalAnimationsEnabled`.

2. **Settings Homepage (`SettingsHomepageActivity`, `TopLevelSettings`, `ZeroOneHomepageEnhancer`, `ZeroOneHomepageHero`):**
   - `40sp` bold `"Settings"` header + 48 dp scalloped ZeroOne Hub avatar button.
   - Real `SearchFeatureProvider` search pill (all SettingsIntelligence search indexing preserved).
   - Device hero card (device name, `ZeroOne OS · Android 17`, update & security patch chips; opens `AboutDevice`).
   - Full-width ZeroOne Hub card.
   - Responsive Bento category grid (2 columns on phones, reflows to 3–4 columns on landscape/large screens) populated dynamically from `TopLevelSettings`'s live `PreferenceScreen`.
   - `"More settings"` connected group underneath automatically renders every remaining visible preference and dynamically injected GMS/OEM `EXTRA_SETTINGS` tile so nothing is ever hidden.
   - Two-pane `ActivityEmbedding` mode automatically preserves the native left-pane highlightable rail.

3. **Category Pages & Connected Lists (`ZeroOnePreferenceStyler`, `ZeroOneSubPageStyler`, `ZeroOneNetworkQuickTiles`):**
   - All XML category/sub-pages receive `28dp`/`8dp`/`2dp` connected-group geometry, uppercase section labels, and scalloped cookie tonal icon badges (app/adaptive icons stay unclipped).
   - `NetworkDashboardFragment` includes a live 2×2 quick-tile strip (`Wi-Fi`, `Mobile data`, `Hotspot`, `Airplane`) wired to real system services.

4. **About Phone (`AboutDeviceScreen.kt`, `my_device_info.xml`):**
   - Shaped backdrop + stylized `01` handset hero, `codename · RAM · storage`, Android / ZeroOne OS / SoC chips, `Copy info` and `Open Hub` action pills.
   - Storage card with determinate `WavyLinearProgressBar`.
   - Connected `Software`, `Hardware`, and `Details` groups preserving 7-tap developer unlock (`BuildNumberPreferenceController`), rename dialog, long-press copy, IMEI, Legal, Regulatory, and `MyDeviceInfoFragment`.

## How Bento Cards Map to Dashboard Categories

The Bento grid does **not** duplicate dashboard logic. `TopLevelSettings` observes its `PreferenceGroupAdapter` and pushes a live snapshot of visible preferences (including injected tiles) to `ZeroOneHomepageHero.kt`:

| Bento Card | Live Preference Key(s) in `TopLevelSettings` | Tone / Lobes |
|---|---|---|
| Network & internet | `top_level_network` | `PRIMARY` / 8 |
| Connected devices | `top_level_connected_devices` | `TEAL` / 6 |
| Display & style | `top_level_display` | `TERTIARY` / 10 |
| Sound & haptics | `top_level_sound` | `CORAL` / 7 |
| Battery & performance | `top_level_battery` | `MINT` / 9 |
| Apps | `top_level_apps` | `AMBER` / 12 |
| Notifications | `top_level_notifications` | `TEAL` / 6 |
| Privacy & security | `top_level_safety_center`, `top_level_security`, `top_level_privacy` | `PRIMARY` / 8 |
| Storage | `top_level_storage` | `CORAL` / 7 |
| System | `top_level_system` | `TERTIARY` / 10 |

All other visible top-level preferences (`Wallpaper & style`, `Modes`, `Accessibility`, `Location`, `Passwords & accounts`, `Digital Wellbeing`, `Safety & emergency`, `Tips & support`, and any injected GMS/OEM `EXTRA_SETTINGS` tiles) appear automatically in the **More settings** connected group below the grid. Tapping any card or row routes through `TopLevelSettings.triggerHomepagePreferenceClick(key)`.

## How to Add a New Card or Group

- **Add a new top-level Bento card:**
  1. Ensure the preference exists in `res-zeroone/xml/zeroone_top_level_settings.xml` (or is injected into `com.android.settings.category.ia.homepage`).
  2. Add a `BentoCategorySpec` entry to `PRIMARY_CATEGORIES` in `src/org/zeroone/settings/ZeroOneHomepageHero.kt` referencing its preference key, `ImageVector`, `ExpressiveTone`, lobe count, and fallback summary.
- **Add a new connected group on a Compose screen:**
  ```kotlin
  ConnectedGroup(label = "My section") {
      ConnectedNavRow(
          title = "Item",
          summary = "Details",
          icon = Icons.Rounded.Tune,
          tone = ExpressiveTone.PRIMARY,
          index = 0,
          count = 2,
          onClick = { ... },
      )
      // ...
  }
  ```
- **Add a new connected group on an XML screen:** Just place preferences inside a standard `<PreferenceCategory>` in XML — `ZeroOnePreferenceStyler` computes `SINGLE` / `FIRST` / `MIDDLE` / `LAST` automatically.

## How to Turn Animations Down

ZeroOne's expressive components observe `Settings.Global.ANIMATOR_DURATION_SCALE` live:
- Set **ZeroOne Hub -> System animations -> Off** (or **Developer options -> Animator duration scale -> Animation off**, or `adb shell settings put global animator_duration_scale 0`).
- Spring scales, corner morphs, and wavy progress phase drift automatically snap/pause with zero flashing while keeping full interactivity.
