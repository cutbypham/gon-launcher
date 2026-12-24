package com.cutbypham.gon

import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.ShortcutInfo
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.os.UserHandle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.cutbypham.gon.data.AppEntry
import com.cutbypham.gon.data.AppRepository
import com.cutbypham.gon.data.AppStyle
import com.cutbypham.gon.data.LauncherPreferences
import com.cutbypham.gon.data.SwipeAction
import com.cutbypham.gon.data.SwipeDirection
import com.cutbypham.gon.data.UpdateChecker
import com.cutbypham.gon.data.UpdateState
import com.cutbypham.gon.ui.GonHomeScreen
import com.cutbypham.gon.ui.theme.GonTheme
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var prefs: LauncherPreferences
    private lateinit var repository: AppRepository
    private var launcherAppsService: LauncherApps? = null

    private var apps by mutableStateOf<List<AppEntry>>(emptyList())
    private var appStyle by mutableStateOf(AppStyle.ICONS)
    private var swipeLeft by mutableStateOf<SwipeAction?>(null)
    private var swipeRight by mutableStateOf<SwipeAction?>(null)
    private var updateState by mutableStateOf<UpdateState>(UpdateState.Idle)
    private var currentVersion by mutableStateOf("0.1.0")
    private var homePressTick by mutableStateOf(0)
    private var refreshJob: Job? = null

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) {
            repository.evictIcon(packageName, user)
            refreshApps()
        }

        override fun onPackageAdded(packageName: String?, user: UserHandle?) = refreshApps()

        override fun onPackageChanged(packageName: String?, user: UserHandle?) {
            repository.evictIcon(packageName, user)
            refreshApps()
        }

        override fun onPackagesAvailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) = refreshApps()

        override fun onPackagesUnavailable(
            packageNames: Array<out String>?,
            user: UserHandle?,
            replacing: Boolean
        ) = refreshApps()

        override fun onShortcutsChanged(
            packageName: String,
            shortcuts: MutableList<ShortcutInfo>,
            user: UserHandle
        ) {
            repository.evictShortcuts(packageName, user)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.BLACK),
            navigationBarStyle = SystemBarStyle.dark(Color.BLACK),
        )

        prefs = LauncherPreferences(this)
        repository = AppRepository(this, prefs)
        appStyle = prefs.getAppStyle()
        swipeLeft = prefs.getSwipeAction(SwipeDirection.LEFT)
        swipeRight = prefs.getSwipeAction(SwipeDirection.RIGHT)
        currentVersion = try {
            packageManager.getPackageInfo(packageName, 0).versionName ?: "0.1.0"
        } catch (_: Exception) {
            "0.1.0"
        }

        launcherAppsService = repository.registerPackageCallback(packageCallback)
        refreshApps()

        setContent {
            // Home launchers should stay on home when pressing Back.
            BackHandler(enabled = true) { }

            GonTheme {
                GonHomeScreen(
                    apps = apps,
                    appStyle = appStyle,
                    swipeLeft = swipeLeft,
                    swipeRight = swipeRight,
                    homePressTick = homePressTick,
                    currentVersion = currentVersion,
                    updateState = updateState,
                    onCheckUpdate = {
                        lifecycleScope.launch {
                            updateState = UpdateState.Checking
                            updateState = UpdateChecker.check(currentVersion)
                        }
                    },
                    onOpenUpdate = { url ->
                        try {
                            startActivity(
                                Intent(Intent.ACTION_VIEW, Uri.parse(url))
                                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            )
                        } catch (_: Exception) {
                        }
                    },
                    onLaunch = { app ->
                        if (repository.launch(app)) {
                            updateInMemory { entry ->
                                if (entry.packageName == app.packageName && entry.userHandle == app.userHandle) {
                                    entry.copy(launchCount = entry.launchCount + 1)
                                } else {
                                    entry
                                }
                            }
                        }
                    },
                    onSwipeAction = { action ->
                        if (repository.launchSwipeAction(action, apps)) {
                            updateInMemory { entry ->
                                if (entry.packageName == action.packageName) {
                                    entry.copy(launchCount = entry.launchCount + 1)
                                } else {
                                    entry
                                }
                            }
                        }
                    },
                    onSetSwipeAction = { dir, action ->
                        prefs.setSwipeAction(dir, action)
                        when (dir) {
                            SwipeDirection.LEFT -> swipeLeft = action
                            SwipeDirection.RIGHT -> swipeRight = action
                        }
                    },
                    onGetCachedShortcuts = { app -> repository.getCachedShortcuts(app) },
                    onLoadShortcuts = { app -> repository.getShortcuts(app) },
                    onLaunchShortcut = { shortcut, app ->
                        if (repository.launchShortcut(shortcut, app.packageName)) {
                            updateInMemory { entry ->
                                if (entry.packageName == app.packageName && entry.userHandle == app.userHandle) {
                                    entry.copy(launchCount = entry.launchCount + 1)
                                } else {
                                    entry
                                }
                            }
                        }
                    },
                    onAppInfo = { app -> repository.openAppInfo(app) },
                    onUninstall = { app -> repository.uninstall(app) },
                    onHide = { app ->
                        repository.hide(app.packageName)
                        updateInMemory { entry ->
                            if (entry.packageName == app.packageName) entry.copy(isHidden = true) else entry
                        }
                    },
                    onUnhide = { app ->
                        repository.unhide(app.packageName)
                        updateInMemory { entry ->
                            if (entry.packageName == app.packageName) entry.copy(isHidden = false) else entry
                        }
                    },
                    onChangeStyle = { style ->
                        prefs.setAppStyle(style)
                        appStyle = style
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        homePressTick++
    }

    override fun onDestroy() {
        launcherAppsService?.unregisterCallback(packageCallback)
        super.onDestroy()
    }

    private fun updateInMemory(transform: (AppEntry) -> AppEntry) {
        apps = apps.map(transform).sortedWith(
            compareByDescending<AppEntry> { it.launchCount }
                .thenBy { it.label.lowercase() }
        )
    }

    private fun refreshApps() {
        refreshJob?.cancel()
        refreshJob = lifecycleScope.launch {
            val loaded = repository.loadApps()
            apps = loaded
            val priority = setOfNotNull(swipeLeft?.packageName, swipeRight?.packageName)
            repository.preloadShortcuts(loaded, priority)
        }
    }
}
