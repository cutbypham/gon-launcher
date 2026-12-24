package com.cutbypham.gon

import android.content.Intent
import android.content.pm.LauncherApps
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
import com.cutbypham.gon.data.UpdateChecker
import com.cutbypham.gon.data.UpdateState
import com.cutbypham.gon.ui.GonHomeScreen
import com.cutbypham.gon.ui.theme.GonTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private lateinit var prefs: LauncherPreferences
    private lateinit var repository: AppRepository
    private var launcherAppsService: LauncherApps? = null

    private var apps by mutableStateOf<List<AppEntry>>(emptyList())
    private var appStyle by mutableStateOf(AppStyle.ICONS)
    private var updateState by mutableStateOf<UpdateState>(UpdateState.Idle)
    private var currentVersion by mutableStateOf("0.1.0")

    private val packageCallback = object : LauncherApps.Callback() {
        override fun onPackageRemoved(packageName: String?, user: UserHandle?) = refreshApps()
        override fun onPackageAdded(packageName: String?, user: UserHandle?) = refreshApps()
        override fun onPackageChanged(packageName: String?, user: UserHandle?) = refreshApps()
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
                            refreshApps()
                        }
                    },
                    onLoadShortcuts = { app -> repository.getShortcuts(app) },
                    onLaunchShortcut = { shortcut, app ->
                        if (repository.launchShortcut(shortcut, app.packageName)) {
                            refreshApps()
                        }
                    },
                    onAppInfo = { app -> repository.openAppInfo(app) },
                    onUninstall = { app -> repository.uninstall(app) },
                    onHide = { app ->
                        repository.hide(app.packageName)
                        refreshApps()
                    },
                    onUnhide = { app ->
                        repository.unhide(app.packageName)
                        refreshApps()
                    },
                    onChangeStyle = { style ->
                        prefs.setAppStyle(style)
                        appStyle = style
                    },
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshApps()
    }

    override fun onDestroy() {
        launcherAppsService?.unregisterCallback(packageCallback)
        super.onDestroy()
    }

    private fun refreshApps() {
        lifecycleScope.launch {
            apps = repository.loadApps()
        }
    }
}
