package com.volume_plus_plus.app.data

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import com.volume_plus_plus.app.overlay.OverlayVersion
import org.json.JSONObject

/**
 * Named snapshots of the panel's look (style, colours, positions, sizes, backgrounds and slider
 * layout). The panel image itself is not part of a theme.
 */
class ThemeStore(context: Context) {
    private val app = context.applicationContext
    private val themes = app.getSharedPreferences("overlay_themes", Context.MODE_PRIVATE)
    private val overlay = app.getSharedPreferences("overlay", Context.MODE_PRIVATE)
    private val custom = app.getSharedPreferences("overlay_customization", Context.MODE_PRIVATE)

    fun names(): List<String> = themes.all.keys.sorted()

    fun save(name: String) {
        themes.edit { putString(name, snapshot(name).toString()) }
    }

    fun delete(name: String) {
        themes.edit { remove(name) }
    }

    fun export(name: String): String? = themes.getString(name, null)

    fun apply(name: String): Boolean =
        runCatching { restore(JSONObject(themes.getString(name, null)!!)) }.isSuccess

    /** Validates and stores a theme file; returns its name, or null if it isn't one of ours. */
    fun import(text: String): String? = runCatching {
        require(text.length <= MAX_FILE_CHARS)
        val json = JSONObject(text)
        require(json.getString("app") == MARKER)
        val name = json.getString("name").trim().take(40)
        require(name.isNotEmpty())
        themes.edit { putString(name, json.toString()) }
        name
    }.getOrNull()

    private fun snapshot(name: String) = JSONObject().apply {
        put("app", MARKER)
        put("name", name)
        val look = JSONObject()
        val all = overlay.all
        KEYS.keys.forEach { key ->
            when (val value = all[key]) {
                is Set<*> -> put(look, key, value.joinToString(","))
                null -> {}
                else -> put(look, key, value)
            }
        }
        put("overlay", look)
        val colors = JSONObject()
        custom.all.forEach { (key, value) -> colors.put(key, value) }
        put("custom", colors)
    }

    private fun put(json: JSONObject, key: String, value: Any) {
        json.put(key, if (value is Float) value.toDouble() else value)
    }

    private fun restore(json: JSONObject) {
        val look = json.getJSONObject("overlay")
        val colors = json.getJSONObject("custom")
        // Only known keys, each read as its expected type, so a hand-edited file can't break prefs.
        overlay.edit {
            KEYS.forEach { (key, type) ->
                remove(key)
                if (look.has(key)) write(this, key, type, look)
            }
        }
        custom.edit {
            clear()
            OverlayVersion.entries.forEach { version ->
                if (colors.has(version.name)) {
                    putString(version.name, JSONObject(colors.getString(version.name)).toString())
                }
            }
        }
    }

    private fun write(editor: SharedPreferences.Editor, key: String, type: Type, json: JSONObject) {
        when (type) {
            Type.TEXT -> editor.putString(key, json.getString(key))
            Type.FLAG -> editor.putBoolean(key, json.getBoolean(key))
            Type.NUMBER -> {
                val number = json.getDouble(key).toFloat()
                if (number.isFinite()) editor.putFloat(key, number.coerceIn(0f, 48f))
            }
            Type.INT -> editor.putInt(key, json.getInt(key).coerceIn(-360, 360))
            Type.COLOR -> editor.putInt(key, json.getInt(key))
            Type.SET -> editor.putStringSet(key, json.getString(key).split(',').toSet())
        }
    }

    private enum class Type { TEXT, FLAG, NUMBER, INT, COLOR, SET }

    private companion object {
        const val MARKER = "volumepp-theme"
        const val MAX_FILE_CHARS = 200_000
        val KEYS = mapOf(
            "skin" to Type.TEXT,
            "icon_set" to Type.TEXT,
            "legacy_version" to Type.TEXT,
            "seven_eight_version" to Type.TEXT,
            "apps_first" to Type.FLAG,
            "show_percent" to Type.FLAG,
            "open_expanded" to Type.FLAG,
            "stream_order" to Type.TEXT,
            "hidden_streams" to Type.SET,
            "geo_bar_width" to Type.NUMBER,
            "geo_bar_height" to Type.NUMBER,
            "geo_row_height" to Type.NUMBER,
            "geo_edge_margin" to Type.NUMBER,
            "geo_corner" to Type.NUMBER,
            "geo_roundness" to Type.NUMBER,
            "look_slider_bg" to Type.FLAG,
            "look_combine" to Type.FLAG,
            "look_image" to Type.FLAG,
            "look_gradient" to Type.FLAG,
            "look_tint" to Type.NUMBER,
            "look_opacity" to Type.NUMBER,
            "look_border" to Type.NUMBER,
            "slider_panel_bg" to Type.FLAG,
            "merge_contiguous_panels" to Type.FLAG,
            "merge_shortcut_bgs" to Type.FLAG,
            "surface_gradient_enabled" to Type.FLAG,
            "bg_image_enabled" to Type.FLAG,
            "panel_border_enabled" to Type.FLAG,
            "bg_padding_dp" to Type.INT,
            "panel_corner_radius_pct" to Type.INT,
            "shortcut_corner_radius_pct" to Type.INT,
            "surface_gradient_angle" to Type.INT,
            "surface_alpha_pct" to Type.INT,
            "surface_glow_pct" to Type.INT,
            "bg_image_scale_pct" to Type.INT,
            "bg_image_offset_x_pct" to Type.INT,
            "bg_image_offset_y_pct" to Type.INT,
            "bg_image_tint_pct" to Type.INT,
            "backdrop_dim_pct" to Type.INT,
            "backdrop_blur_radius_dp" to Type.INT,
            "panel_border_width_dp" to Type.INT,
            "panel_border_glow_pct" to Type.INT,
            "surface_color" to Type.COLOR,
            "surface_gradient_start" to Type.COLOR,
            "surface_gradient_end" to Type.COLOR,
            "backdrop_effect" to Type.TEXT,
            "volume_label_format" to Type.TEXT,
            "shortcut_packages" to Type.TEXT,
        )
    }
}
