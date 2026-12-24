package com.cutbypham.gon.data

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Bitmap
import android.net.Uri
import android.os.Process
import android.os.UserHandle
import android.os.UserManager
import android.provider.Settings
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    val icon: ImageBitmap?,
    val launchCount: Int,
    val isHidden: Boolean,
    val userHandle: UserHandle,
)

@Immutable
data class ShortcutItem(
    val info: ShortcutInfo,
    val label: String,
    val icon: ImageBitmap?,
)

class AppRepository(
    private val context: Context,
    private val prefs: LauncherPreferences,
) {
    private val iconCache = ConcurrentHashMap<String, ImageBitmap>()
    private val shortcutCache = ConcurrentHashMap<String, List<ShortcutItem>>()

    private fun cacheKey(pkg: String, user: UserHandle): String = "${user.hashCode()}:$pkg"

    fun evictIcon(packageName: String?, user: UserHandle?) {
        if (packageName == null) return
        if (user != null) {
            val key = cacheKey(packageName, user)
            iconCache.remove(key)
            shortcutCache.remove(key)
        } else {
            iconCache.keys.removeIf { it.endsWith(":$packageName") }
            shortcutCache.keys.removeIf { it.endsWith(":$packageName") }
        }
    }

    suspend fun loadApps(): List<AppEntry> = withContext(Dispatchers.IO) {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        val userManager = context.getSystemService(Context.USER_SERVICE) as UserManager
        val selfPackage = context.packageName
        val hidden = prefs.getHiddenPackages()
        val counts = prefs.getLaunchCounts()

        val result = mutableListOf<AppEntry>()
        val seen = mutableSetOf<String>()

        for (profile in userManager.userProfiles) {
            val activities = launcherApps.getActivityList(null, profile)
            for (info in activities) {
                val pkg = info.componentName.packageName
                if (pkg == selfPackage) continue
                val key = cacheKey(pkg, profile)
                if (!seen.add(key)) continue

                val icon = iconCache.getOrPut(key) {
                    info.getBadgedIcon(0)
                        .toBitmap(width = 128, height = 128, config = Bitmap.Config.ARGB_8888)
                        .asImageBitmap()
                }

                result.add(
                    AppEntry(
                        packageName = pkg,
                        activityName = info.componentName.className,
                        label = info.label?.toString() ?: pkg,
                        icon = icon,
                        launchCount = counts[pkg] ?: 0,
                        isHidden = pkg in hidden,
                        userHandle = profile,
                    )
                )
            }
        }

        // Prune uninstalled apps from both caches.
        iconCache.keys.retainAll(seen)
        shortcutCache.keys.retainAll(seen)

        // Descending order: index 0 is #1 most-used (placed in bottom-right thumb arc)
        result.sortedWith(
            compareByDescending<AppEntry> { it.launchCount }
                .thenBy { it.label.lowercase() }
        )
    }

    fun launch(entry: AppEntry): Boolean {
        return try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val component = ComponentName(entry.packageName, entry.activityName)
            val opts = ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
            launcherApps.startMainActivity(component, entry.userHandle, null, opts)
            prefs.incrementLaunchCount(entry.packageName)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun evictShortcuts(packageName: String?, user: UserHandle?) {
        if (packageName == null) return
        if (user != null) {
            shortcutCache.remove(cacheKey(packageName, user))
        } else {
            shortcutCache.keys.removeIf { it.endsWith(":$packageName") }
        }
    }

    fun getCachedShortcuts(entry: AppEntry): List<ShortcutItem>? =
        shortcutCache[cacheKey(entry.packageName, entry.userHandle)]

    suspend fun preloadShortcuts(
        entries: List<AppEntry>,
        priorityPackages: Set<String> = emptySet(),
    ) = withContext(Dispatchers.IO) {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        if (!launcherApps.hasShortcutHostPermission()) return@withContext
        // Warm top 20 most-used visible apps + any active swipe-shortcut targets (even if hidden).
        val targets = (entries.filter { !it.isHidden }.take(20) +
            entries.filter { it.packageName in priorityPackages })
            .distinctBy { cacheKey(it.packageName, it.userHandle) }
        for (entry in targets) {
            val key = cacheKey(entry.packageName, entry.userHandle)
            if (!shortcutCache.containsKey(key)) {
                shortcutCache[key] = fetchShortcutsInternal(launcherApps, entry)
            }
        }
    }

    suspend fun getShortcuts(entry: AppEntry): List<ShortcutItem> = withContext(Dispatchers.IO) {
        val key = cacheKey(entry.packageName, entry.userHandle)
        shortcutCache[key]?.let { return@withContext it }
        try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            if (!launcherApps.hasShortcutHostPermission()) return@withContext emptyList()
            val items = fetchShortcutsInternal(launcherApps, entry)
            shortcutCache[key] = items
            items
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun fetchShortcutsInternal(
        launcherApps: LauncherApps,
        entry: AppEntry,
    ): List<ShortcutItem> {
        return try {
            val query = LauncherApps.ShortcutQuery().apply {
                setQueryFlags(
                    LauncherApps.ShortcutQuery.FLAG_MATCH_DYNAMIC or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_MANIFEST or
                        LauncherApps.ShortcutQuery.FLAG_MATCH_PINNED
                )
                setPackage(entry.packageName)
            }
            val densityDpi = context.resources.displayMetrics.densityDpi
            launcherApps.getShortcuts(query, entry.userHandle)
                ?.take(5)
                ?.mapNotNull { info ->
                    val label = info.shortLabel?.toString()
                        ?: info.longLabel?.toString()
                        ?: return@mapNotNull null
                    val icon = try {
                        launcherApps.getShortcutIconDrawable(info, densityDpi)
                            ?.toBitmap(width = 96, height = 96, config = Bitmap.Config.ARGB_8888)
                            ?.asImageBitmap()
                    } catch (_: Exception) {
                        null
                    }
                    ShortcutItem(info = info, label = label, icon = icon)
                }
                ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun launchShortcut(shortcut: ShortcutInfo, parentPackage: String): Boolean {
        return try {
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val opts = ActivityOptions.makeCustomAnimation(context, 0, 0).toBundle()
            launcherApps.startShortcut(shortcut, null, opts)
            prefs.incrementLaunchCount(parentPackage)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun launchSwipeAction(action: SwipeAction, allApps: List<AppEntry>): Boolean {
        val entry = allApps.firstOrNull { it.packageName == action.packageName } ?: return false
        if (action.shortcutId != null) {
            val cached = getCachedShortcuts(entry)
                ?.firstOrNull { it.info.id == action.shortcutId }
            if (cached != null) {
                return launchShortcut(cached.info, entry.packageName)
            }
            // Fallback if cold-started before preload finished
            val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
            val fresh = fetchShortcutsInternal(launcherApps, entry)
                .also { shortcutCache[cacheKey(entry.packageName, entry.userHandle)] = it }
                .firstOrNull { it.info.id == action.shortcutId }
            if (fresh != null) {
                return launchShortcut(fresh.info, entry.packageName)
            }
        }
        return launch(entry)
    }

    fun openAppInfo(entry: AppEntry) {
        try {
            val intent = Intent(
                Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                Uri.parse("package:${entry.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun uninstall(entry: AppEntry) {
        try {
            val intent = Intent(
                Intent.ACTION_DELETE,
                Uri.parse("package:${entry.packageName}")
            ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun hide(packageName: String) {
        prefs.setHidden(packageName, true)
    }

    fun unhide(packageName: String) {
        prefs.setHidden(packageName, false)
    }

    fun registerPackageCallback(callback: LauncherApps.Callback): LauncherApps {
        val launcherApps = context.getSystemService(Context.LAUNCHER_APPS_SERVICE) as LauncherApps
        launcherApps.registerCallback(callback)
        return launcherApps
    }

    fun currentUserHandle() = Process.myUserHandle()
}
