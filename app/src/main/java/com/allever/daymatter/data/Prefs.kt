package com.allever.daymatter.data

import android.content.Context
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.content.edit

class Prefs(context: Context) {
    private val sp = context.applicationContext.getSharedPreferences("daysmatter_prefs", Context.MODE_PRIVATE)

    var currentSortId: Int
        get() = sp.getInt(KEY_SORT_ID, Repository.ALL_SORT)
        set(value) { sp.edit { putInt(KEY_SORT_ID, value) } }

    var themeMode: Int
        get() = sp.getInt(KEY_THEME, THEME_SYSTEM)
        set(value) {
            sp.edit { putInt(KEY_THEME, value) }
            applyTheme(value)
        }

    fun applyTheme(mode: Int = themeMode) {
        AppCompatDelegate.setDefaultNightMode(
            when (mode) {
                THEME_LIGHT -> AppCompatDelegate.MODE_NIGHT_NO
                THEME_DARK -> AppCompatDelegate.MODE_NIGHT_YES
                else -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }

    companion object {
        const val THEME_SYSTEM = 0
        const val THEME_LIGHT = 1
        const val THEME_DARK = 2
        private const val KEY_SORT_ID = "current_sort_id"
        private const val KEY_THEME = "theme_mode"
    }
}
