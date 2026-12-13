package com.sockdoh.app.theme

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate

object ThemeManager {
    private const val PREF_NAME = "sockdoh_prefs"
    private const val KEY_THEME = "theme_mode" // "light" | "dark"

    fun getTheme(context: Context): String {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        return sp.getString(KEY_THEME, "light") ?: "light"
    }

    fun setAndApplyTheme(context: Context, mode: String) {
        val sp = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        sp.edit().putString(KEY_THEME, mode).apply()
        applySavedTheme(context)
    }

    fun applySavedTheme(context: Context) {
        when (getTheme(context)) {
            "dark" -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES)
            else -> AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO)
        }
    }
}
