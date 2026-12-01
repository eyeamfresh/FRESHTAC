package com.example.relaycontroller.model

import android.app.Activity
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Color

/**
 * 8 built-in themes for FRESHTAC.
 */
enum class AppTheme(val id: Int, val name: String, val resId: Int) {
    DARK_MIDNIGHT(0, "Dark Midnight", R.style.Theme_FRESHTAC_DarkMidnight),
    NEON_CYBER(1, "Neon Cyber", R.style.Theme_FRESHTAC_NeonCyber),
    OCEAN_DEEP(2, "Ocean Deep", R.style.Theme_FRESHTAC_OceanDeep),
    FOREST_GREEN(3, "Forest Green", R.style.Theme_FRESHTAC_ForestGreen),
    SUNSET_ORANGE(4, "Sunset Orange", R.style.Theme_FRESHTAC_SunsetOrange),
    ROYAL_PURPLE(5, "Royal Purple", R.style.Theme_FRESHTAC_RoyalPurple),
    STEEL_BLUE(6, "Steel Blue", R.style.Theme_FRESHTAC_SteelBlue),
    CARBON_GRAY(7, "Carbon Gray", R.style.Theme_FRESHTAC_CarbonGray);

    companion object {
        fun fromId(id: Int): AppTheme = values().firstOrNull { it.id == id } ?: DARK_MIDNIGHT
    }
}

/**
 * Manages theme selection and application across the app.
 */
object ThemeManager {
    private const val PREFS = "freshtac_theme_prefs"
    private const val KEY_THEME_ID = "selected_theme_id"

    fun saveTheme(context: Context, theme: AppTheme) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_THEME_ID, theme.id)
            .apply()
    }

    fun loadTheme(context: Context): AppTheme {
        val id = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getInt(KEY_THEME_ID, AppTheme.DARK_MIDNIGHT.id)
        return AppTheme.fromId(id)
    }

    /**
     * Applies the saved theme to the activity. Must be called BEFORE setContentView().
     */
    fun applyTo(activity: Activity) {
        val theme = loadTheme(activity)
        activity.setTheme(theme.resId)
    }

    fun accentColor(context: Context): Int {
        return when (loadTheme(context)) {
            AppTheme.DARK_MIDNIGHT -> Color.parseColor("#00FF00")
            AppTheme.NEON_CYBER -> Color.parseColor("#00FFFF")
            AppTheme.OCEAN_DEEP -> Color.parseColor("#00BFFF")
            AppTheme.FOREST_GREEN -> Color.parseColor("#228B22")
            AppTheme.SUNSET_ORANGE -> Color.parseColor("#FF4500")
            AppTheme.ROYAL_PURPLE -> Color.parseColor("#8A2BE2")
            AppTheme.STEEL_BLUE -> Color.parseColor("#4682B4")
            AppTheme.CARBON_GRAY -> Color.parseColor("#808080")
        }
    }
}