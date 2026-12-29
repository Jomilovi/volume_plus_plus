package com.volume_plus_plus.app.data

import android.content.Context
import androidx.core.content.edit
import com.volume_plus_plus.app.audio.BoostPolicy
import com.volume_plus_plus.app.overlay.IconSet
import com.volume_plus_plus.app.overlay.LegacyVersion
import com.volume_plus_plus.app.overlay.OverlaySkin
import com.volume_plus_plus.app.overlay.SevenEightVersion
import com.volume_plus_plus.app.overlay.defaultSkin

/**
 * Remembers the user's chosen overlay skin. Defaults to the best match for the device's Android
 * version ([defaultSkin]) until the user picks one. Read by both the settings UI and the overlay
 * so a change applies the next time the panel shows.
 */
class OverlayPrefs(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("overlay", Context.MODE_PRIVATE)

    fun getSkin(): OverlaySkin {
        val name = prefs.getString(KEY_SKIN, null) ?: return defaultSkin()
        return runCatching { OverlaySkin.valueOf(name) }.getOrDefault(defaultSkin())
    }

    fun setSkin(skin: OverlaySkin) {
        prefs.edit().putString(KEY_SKIN, skin.name).apply()
    }

    /** The icon set for the Android 13–16 skin (which OS revision's panel to mimic). Defaults to
     *  Android 16 so a first-run install opens on the newest style (see [defaultSkin]). */
    fun getIconSet(): IconSet {
        val name = prefs.getString(KEY_ICON_SET, null) ?: return IconSet.ANDROID_16
        return runCatching { IconSet.valueOf(name) }.getOrDefault(IconSet.ANDROID_16)
    }

    fun setIconSet(set: IconSet) {
        prefs.edit().putString(KEY_ICON_SET, set.name).apply()
    }

    /** The sub-version for the Android 9–11 skin (which of 9 / 10 / 11 to mimic). */
    fun getLegacyVersion(): LegacyVersion {
        val name = prefs.getString(KEY_LEGACY_VERSION, null) ?: return LegacyVersion.ANDROID_11
        return runCatching { LegacyVersion.valueOf(name) }.getOrDefault(LegacyVersion.ANDROID_11)
    }

    fun setLegacyVersion(version: LegacyVersion) {
        prefs.edit().putString(KEY_LEGACY_VERSION, version.name).apply()
    }

    /** The sub-version for the Android 7–8 skin (which of 7 / 8 to mimic). */
    fun getSevenEightVersion(): SevenEightVersion {
        val name = prefs.getString(KEY_SEVEN_EIGHT_VERSION, null) ?: return SevenEightVersion.ANDROID_8
        return runCatching { SevenEightVersion.valueOf(name) }.getOrDefault(SevenEightVersion.ANDROID_8)
    }

    fun setSevenEightVersion(version: SevenEightVersion) {
        prefs.edit().putString(KEY_SEVEN_EIGHT_VERSION, version.name).apply()
    }

    /**
     * Whether the volume keys should be left to Android's own volume panel instead of opening the
     * Volume++ overlay. Off by default — the overlay is what the app is for; this is the opt-out.
     * While it's on the chosen skin drives nothing, so the settings UI greys the style picker out.
     */
    fun isSystemVolumePanelEnabled(): Boolean = prefs.getBoolean(KEY_SYSTEM_VOLUME_PANEL, false)

    fun setSystemVolumePanelEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SYSTEM_VOLUME_PANEL, enabled).apply()
    }

    /**
     * Whether the expanded sheet's SETTINGS / SEE MORE button should open Volume++ itself instead of
     * Android's Sound settings. Off by default: the skins reproduce the stock panels, and the stock
     * button goes to the system screen. Only the Android 9–15 skins draw that button at all, so
     * the Android 7–8 skin ignores this.
     */
    fun isSettingsOpensAppEnabled(): Boolean = prefs.getBoolean(KEY_SETTINGS_OPENS_APP, false)

    fun setSettingsOpensAppEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SETTINGS_OPENS_APP, enabled).apply()
    }

    /**
     * Whether the panel carries a Live Caption toggle, as stock Pixel panels do. Off by default —
     * not every user wants the extra button, and it only does anything on a device that has Live
     * Caption at all.
     */
    fun isLiveCaptionButtonEnabled(): Boolean = prefs.getBoolean(KEY_LIVE_CAPTION_BUTTON, false)

    fun setLiveCaptionButtonEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_LIVE_CAPTION_BUTTON, enabled).apply()
    }

    /**
     * Whether Volume Up past 100% may engage the media booster. Off by default, and deliberately so:
     * it drives the output above the level the manufacturer calibrated for, so it can distort, and
     * sustained listening up there can damage hearing. Never on unless the user asks for it.
     */
    fun isMediaBoostEnabled(): Boolean = prefs.getBoolean(KEY_MEDIA_BOOST, false)

    fun setMediaBoostEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MEDIA_BOOST, enabled).apply()
    }

    fun getMediaBoostMaxSteps(): Int = BoostPolicy.normalizeMaxSteps(
        prefs.getInt(KEY_MEDIA_BOOST_MAX_STEPS, BoostPolicy.DEFAULT_MAX_STEPS),
    )

    fun setMediaBoostMaxSteps(steps: Int) {
        prefs.edit { putInt(KEY_MEDIA_BOOST_MAX_STEPS, BoostPolicy.normalizeMaxSteps(steps)) }
    }

    /**
     * Whether a first volume-key press opens the panel straight into its expanded sheet — every
     * stream plus one slider per playing app — instead of the compact panel stock reopens with.
     * Off by default: the skins reproduce the stock panels, and those reopen collapsed.
     */
    fun isOpenExpandedEnabled(): Boolean = prefs.getBoolean(KEY_OPEN_EXPANDED, false)

    fun setOpenExpandedEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_OPEN_EXPANDED, enabled).apply()
    }

    /**
     * Whether the expanded sheet lists a slider per playing app above the stream rows rather
     * than below them. On by default: the per-app sliders are what Volume++ is for, so a fresh
     * setup puts them nearest; switching it off gives back the stock order (streams first).
     */
    fun isAppsFirstEnabled(): Boolean = prefs.getBoolean(KEY_APPS_FIRST, true)

    fun setAppsFirstEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_APPS_FIRST, enabled).apply()
    }

    /**
     * Whether a per-app volume should be remembered and restored the next time that app plays,
     * rather than every new playback starting at full. On by default — it is what people expect of a
     * per-app volume, and the levels are already stored per package either way; switching it off
     * restores the old behaviour, where a level lasted only as long as the playback session.
     */
    fun isRememberAppVolumesEnabled(): Boolean = prefs.getBoolean(KEY_REMEMBER_APP_VOLUMES, true)

    fun setRememberAppVolumesEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_REMEMBER_APP_VOLUMES, enabled).apply()
    }

    /** The user's order for the stream rows, or null to keep each skin's stock order. */
    fun getStreamOrder(): List<StreamRow>? {
        val saved = prefs.getString(KEY_STREAM_ORDER, null) ?: return null
        val rows = saved.split(',').mapNotNull { name -> StreamRow.entries.find { it.name == name } }
        return (rows + StreamRow.entries).distinct()
    }

    fun setStreamOrder(order: List<StreamRow>) {
        prefs.edit { putString(KEY_STREAM_ORDER, order.joinToString(",") { it.name }) }
    }

    fun getHiddenStreams(): Set<StreamRow> {
        val saved = prefs.getStringSet(KEY_HIDDEN_STREAMS, null).orEmpty()
        return StreamRow.entries.filter { it.name in saved }.toSet()
    }

    fun setHiddenStreams(hidden: Set<StreamRow>) {
        prefs.edit { putStringSet(KEY_HIDDEN_STREAMS, hidden.map { it.name }.toSet()) }
    }

    fun resetStreamLayout() {
        prefs.edit {
            remove(KEY_STREAM_ORDER)
            remove(KEY_HIDDEN_STREAMS)
        }
    }

    fun getPanelGeometry(): PanelGeometry {
        val d = PanelGeometry()
        return PanelGeometry(
            barWidth = prefs.getFloat("geo_bar_width", d.barWidth).coerceIn(0.8f, 1.6f),
            barHeight = prefs.getFloat("geo_bar_height", d.barHeight).coerceIn(0.6f, 1.5f),
            rowHeight = prefs.getFloat("geo_row_height", d.rowHeight).coerceIn(0.8f, 1.4f),
            edgeMarginDp = prefs.getFloat("geo_edge_margin", d.edgeMarginDp).coerceIn(0f, 48f),
            cornerDp = prefs.getFloat("geo_corner", d.cornerDp).coerceIn(0f, 40f),
            roundness = prefs.getFloat("geo_roundness", d.roundness).coerceIn(0f, 1f),
        )
    }

    fun setPanelGeometry(g: PanelGeometry) {
        prefs.edit {
            putFloat("geo_bar_width", g.barWidth)
            putFloat("geo_bar_height", g.barHeight)
            putFloat("geo_row_height", g.rowHeight)
            putFloat("geo_edge_margin", g.edgeMarginDp)
            putFloat("geo_corner", g.cornerDp)
            putFloat("geo_roundness", g.roundness)
        }
    }

    /** Surface settings. Anything not saved yet falls back to the earlier `look_*` keys. */
    fun getPanelSurface(): PanelSurface {
        val d = PanelSurface()
        fun flag(key: String, old: String?, def: Boolean) =
            prefs.getBoolean(key, old?.let { prefs.getBoolean(it, def) } ?: def)
        fun int(key: String, def: Int, range: IntRange) = prefs.getInt(key, def).coerceIn(range)
        val oldBorder = prefs.getFloat("look_border", 0f)
        return PanelSurface(
            sliderPanelBg = flag("slider_panel_bg", "look_slider_bg", d.sliderPanelBg),
            mergeContiguousPanels = flag("merge_contiguous_panels", "look_combine", d.mergeContiguousPanels),
            mergeShortcutBgs = flag("merge_shortcut_bgs", null, d.mergeShortcutBgs),
            bgPaddingDp = int("bg_padding_dp", d.bgPaddingDp, 0..24),
            panelCornerPct = int("panel_corner_radius_pct", d.panelCornerPct, -1..100),
            shortcutCornerPct = int("shortcut_corner_radius_pct", d.shortcutCornerPct, 0..100),
            surfaceColor = prefs.getInt("surface_color", d.surfaceColor),
            gradientEnabled = flag("surface_gradient_enabled", "look_gradient", d.gradientEnabled),
            gradientStart = prefs.getInt("surface_gradient_start", d.gradientStart),
            gradientEnd = prefs.getInt("surface_gradient_end", d.gradientEnd),
            gradientAngle = int("surface_gradient_angle", d.gradientAngle, 0..360),
            alphaPct = int("surface_alpha_pct", (prefs.getFloat("look_opacity", 1f) * 100).toInt(), 0..100),
            glowPct = int("surface_glow_pct", d.glowPct, 0..100),
            imageEnabled = flag("bg_image_enabled", "look_image", d.imageEnabled),
            imageScalePct = int("bg_image_scale_pct", d.imageScalePct, 10..300),
            imageOffsetXPct = int("bg_image_offset_x_pct", d.imageOffsetXPct, -100..100),
            imageOffsetYPct = int("bg_image_offset_y_pct", d.imageOffsetYPct, -100..100),
            imageTintPct = int("bg_image_tint_pct", (prefs.getFloat("look_tint", 0.4f) * 100).toInt(), 0..100),
            backdrop = BackdropEffect.entries.find { it.name == prefs.getString("backdrop_effect", null) }
                ?: d.backdrop,
            dimPct = int("backdrop_dim_pct", d.dimPct, 0..100),
            blurDp = int("backdrop_blur_radius_dp", d.blurDp, 1..60),
            borderEnabled = prefs.getBoolean("panel_border_enabled", oldBorder > 0f),
            borderWidthDp = int("panel_border_width_dp", if (oldBorder > 0f) oldBorder.toInt() else 2, 1..6),
            borderGlowPct = int("panel_border_glow_pct", d.borderGlowPct, 0..100),
        )
    }

    fun setPanelSurface(look: PanelSurface) {
        prefs.edit {
            putBoolean("slider_panel_bg", look.sliderPanelBg)
            putBoolean("merge_contiguous_panels", look.mergeContiguousPanels)
            putBoolean("merge_shortcut_bgs", look.mergeShortcutBgs)
            putInt("bg_padding_dp", look.bgPaddingDp)
            putInt("panel_corner_radius_pct", look.panelCornerPct)
            putInt("shortcut_corner_radius_pct", look.shortcutCornerPct)
            putInt("surface_color", look.surfaceColor)
            putBoolean("surface_gradient_enabled", look.gradientEnabled)
            putInt("surface_gradient_start", look.gradientStart)
            putInt("surface_gradient_end", look.gradientEnd)
            putInt("surface_gradient_angle", look.gradientAngle)
            putInt("surface_alpha_pct", look.alphaPct)
            putInt("surface_glow_pct", look.glowPct)
            putBoolean("bg_image_enabled", look.imageEnabled)
            putInt("bg_image_scale_pct", look.imageScalePct)
            putInt("bg_image_offset_x_pct", look.imageOffsetXPct)
            putInt("bg_image_offset_y_pct", look.imageOffsetYPct)
            putInt("bg_image_tint_pct", look.imageTintPct)
            putString("backdrop_effect", look.backdrop.name)
            putInt("backdrop_dim_pct", look.dimPct)
            putInt("backdrop_blur_radius_dp", look.blurDp)
            putBoolean("panel_border_enabled", look.borderEnabled)
            putInt("panel_border_width_dp", look.borderWidthDp)
            putInt("panel_border_glow_pct", look.borderGlowPct)
        }
    }

    fun getBgImageUri(): String? = prefs.getString("bg_image_uri", null)

    fun setBgImageUri(uri: String?) {
        prefs.edit { putString("bg_image_uri", uri) }
    }

    fun getVolumeLabelFormat(): VolumeLabelFormat {
        val saved = prefs.getString("volume_label_format", null)
        return VolumeLabelFormat.entries.find { it.name == saved }
            ?: if (prefs.getBoolean("show_percent", false)) VolumeLabelFormat.PERCENT else VolumeLabelFormat.OFF
    }

    fun setVolumeLabelFormat(format: VolumeLabelFormat) {
        prefs.edit { putString("volume_label_format", format.name) }
    }

    /** Packages on the shortcut bar, in the order chosen; at most [MAX_SHORTCUTS]. */
    fun getShortcutPackages(): List<String> = prefs.getString("shortcut_packages", null)
        .orEmpty().split(',').filter { it.isNotBlank() }.take(MAX_SHORTCUTS)

    fun setShortcutPackages(packages: List<String>) {
        prefs.edit { putString("shortcut_packages", packages.take(MAX_SHORTCUTS).joinToString(",")) }
    }

    // ── floating trigger ────────────────────────────────────────────────────────────────────────

    fun isTriggerEnabled(): Boolean = prefs.getBoolean("trigger_enabled", false)

    fun setTriggerEnabled(enabled: Boolean) {
        prefs.edit { putBoolean("trigger_enabled", enabled) }
    }

    fun getTriggerSize(): Float = prefs.getFloat("trigger_size", 1f).coerceIn(0.6f, 2f)

    fun getTriggerOpacity(): Float = prefs.getFloat("trigger_opacity", 0.7f).coerceIn(0.2f, 1f)

    fun setTriggerLook(size: Float, opacity: Float) {
        prefs.edit {
            putFloat("trigger_size", size)
            putFloat("trigger_opacity", opacity)
        }
    }

    fun isTriggerOnLeft(): Boolean = prefs.getBoolean("trigger_left", false)

    /** Vertical position as a fraction of the screen height. */
    fun getTriggerY(): Float = prefs.getFloat("trigger_y", 0.35f).coerceIn(0f, 0.9f)

    fun setTriggerPosition(left: Boolean, y: Float) {
        prefs.edit {
            putBoolean("trigger_left", left)
            putFloat("trigger_y", y)
        }
    }

    fun observe(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.registerOnSharedPreferenceChangeListener(listener)

    fun stopObserving(listener: android.content.SharedPreferences.OnSharedPreferenceChangeListener) =
        prefs.unregisterOnSharedPreferenceChangeListener(listener)

    /** Multiplier for the slider's follow speed while a held key is still stepping. */
    fun getHoldFollowScale(): Float = prefs.getFloat(KEY_HOLD_FOLLOW_SCALE, 1f)

    fun setHoldFollowScale(scale: Float) {
        prefs.edit().putFloat(KEY_HOLD_FOLLOW_SCALE, scale.coerceIn(MIN_HOLD_SCALE, MAX_HOLD_SCALE)).apply()
    }

    /** Multiplier for the slider's fine settle speed once it is close to the target. */
    fun getHoldSettleScale(): Float = prefs.getFloat(KEY_HOLD_SETTLE_SCALE, 1f)

    fun setHoldSettleScale(scale: Float) {
        prefs.edit().putFloat(KEY_HOLD_SETTLE_SCALE, scale.coerceIn(MIN_HOLD_SCALE, MAX_HOLD_SCALE)).apply()
    }

    /** Whether held volume-key steps should emit a gentle tap haptic. */
    fun isHoldStepHapticsEnabled(): Boolean = prefs.getBoolean(KEY_HOLD_STEP_HAPTICS, false)

    fun setHoldStepHapticsEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HOLD_STEP_HAPTICS, enabled).apply()
    }

    /** Strength of the held-step tap haptic (1 = current default intensity). */
    fun getHoldStepHapticIntensity(): Float = prefs.getFloat(KEY_HOLD_STEP_HAPTIC_INTENSITY, 1f)

    fun setHoldStepHapticIntensity(intensity: Float) {
        prefs.edit().putFloat(KEY_HOLD_STEP_HAPTIC_INTENSITY, intensity.coerceIn(MIN_HAPTIC_INTENSITY, MAX_HAPTIC_INTENSITY)).apply()
    }

    companion object {
        const val MAX_SHORTCUTS = 5

        private const val KEY_SKIN = "skin"
        private const val KEY_ICON_SET = "icon_set"
        private const val KEY_LEGACY_VERSION = "legacy_version"
        private const val KEY_SEVEN_EIGHT_VERSION = "seven_eight_version"
        private const val KEY_SYSTEM_VOLUME_PANEL = "system_volume_panel"
        private const val KEY_SETTINGS_OPENS_APP = "settings_opens_app"
        private const val KEY_OPEN_EXPANDED = "open_expanded"
        private const val KEY_LIVE_CAPTION_BUTTON = "live_caption_button"
        private const val KEY_APPS_FIRST = "apps_first"
        private const val KEY_STREAM_ORDER = "stream_order"
        private const val KEY_HIDDEN_STREAMS = "hidden_streams"
        private const val KEY_REMEMBER_APP_VOLUMES = "remember_app_volumes"
        private const val KEY_MEDIA_BOOST = "media_boost"
        private const val KEY_MEDIA_BOOST_MAX_STEPS = "media_boost_max_steps"
        private const val KEY_HOLD_FOLLOW_SCALE = "hold_follow_scale"
        private const val KEY_HOLD_SETTLE_SCALE = "hold_settle_scale"
        private const val KEY_HOLD_STEP_HAPTICS = "hold_step_haptics"
        private const val KEY_HOLD_STEP_HAPTIC_INTENSITY = "hold_step_haptic_intensity"
        private const val MIN_HOLD_SCALE = 0.5f
        private const val MAX_HOLD_SCALE = 2.0f
        private const val MIN_HAPTIC_INTENSITY = 0.5f
        private const val MAX_HAPTIC_INTENSITY = 2.0f
    }
}
