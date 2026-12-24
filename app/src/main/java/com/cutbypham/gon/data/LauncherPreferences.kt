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

data class SwipeAction(
    val packageName: String,
    val label: String,
    val shortcutId: String? = null,
)

enum class SwipeDirection(val keyPrefix: String, val title: String) {
    LEFT("swipe_left", "Swipe Left"),
    RIGHT("swipe_right", "Swipe Right"),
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

    fun getSwipeAction(direction: SwipeDirection): SwipeAction? {
        val pkg = prefs.getString("${direction.keyPrefix}_pkg", null) ?: return null
        val label = prefs.getString("${direction.keyPrefix}_label", null) ?: pkg
        val shortcutId = prefs.getString("${direction.keyPrefix}_shortcut", null)
        return SwipeAction(packageName = pkg, label = label, shortcutId = shortcutId)
    }

    fun setSwipeAction(direction: SwipeDirection, action: SwipeAction?) {
        val editor = prefs.edit()
        if (action == null) {
            editor.remove("${direction.keyPrefix}_pkg")
            editor.remove("${direction.keyPrefix}_label")
            editor.remove("${direction.keyPrefix}_shortcut")
        } else {
            editor.putString("${direction.keyPrefix}_pkg", action.packageName)
            editor.putString("${direction.keyPrefix}_label", action.label)
            if (action.shortcutId != null) {
                editor.putString("${direction.keyPrefix}_shortcut", action.shortcutId)
            } else {
                editor.remove("${direction.keyPrefix}_shortcut")
            }
        }
        editor.apply()
    }

    private companion object {
        const val KEY_HIDDEN = "hidden_packages"
        const val KEY_STYLE = "app_style"
        const val PREFIX_COUNT = "count_"
    }
}
