package com.cutbypham.gon.data

import android.content.Context
import android.content.SharedPreferences

enum class AppStyle(val label: String) {
    GRID("Icons + Labels"),
    ICONS("Icons Only"),
    TEXT("Text List");

    companion object {
        fun fromName(name: String?): AppStyle =
            entries.firstOrNull { it.name == name } ?: ICONS
    }
}

/**
 * Lightweight local storage using SharedPreferences (zero extra dependencies,
 * zero special UsageStats permissions required).
 */
class LauncherPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.getSharedPreferences("gon_prefs", Context.MODE_PRIVATE)

    fun getHiddenPackages(): Set<String> =
        prefs.getStringSet(KEY_HIDDEN, emptySet())?.toSet() ?: emptySet()

    fun setHidden(packageName: String, hidden: Boolean) {
        val updated = getHiddenPackages().toMutableSet()
        if (hidden) updated.add(packageName) else updated.remove(packageName)
        prefs.edit().putStringSet(KEY_HIDDEN, updated).apply()
    }

    fun getLaunchCounts(): Map<String, Int> {
        val map = mutableMapOf<String, Int>()
        for ((key, value) in prefs.all) {
            if (key.startsWith(PREFIX_COUNT) && value is Int) {
                map[key.removePrefix(PREFIX_COUNT)] = value
            }
        }
        return map
    }

    fun incrementLaunchCount(packageName: String): Int {
        val key = "$PREFIX_COUNT$packageName"
        val next = prefs.getInt(key, 0) + 1
        prefs.edit().putInt(key, next).apply()
        return next
    }

    fun getAppStyle(): AppStyle =
        AppStyle.fromName(prefs.getString(KEY_STYLE, AppStyle.ICONS.name))

    fun setAppStyle(style: AppStyle) {
        prefs.edit().putString(KEY_STYLE, style.name).apply()
    }

    private companion object {
        const val KEY_HIDDEN = "hidden_packages"
        const val KEY_STYLE = "app_style"
        const val PREFIX_COUNT = "count_"
    }
}
