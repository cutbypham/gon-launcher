package com.cutbypham.gon.ui

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ShortcutInfo
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.positionChange
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.abs
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.min
import androidx.compose.ui.unit.sp
import com.cutbypham.gon.data.AppEntry
import com.cutbypham.gon.data.AppStyle
import com.cutbypham.gon.data.ShortcutItem
import com.cutbypham.gon.data.SwipeAction
import com.cutbypham.gon.data.SwipeDirection
import com.cutbypham.gon.data.UpdateState
import com.cutbypham.gon.ui.components.AppMenuSheet
import com.cutbypham.gon.ui.components.HiddenAppsSheet
import com.cutbypham.gon.ui.theme.DimWhite
import com.cutbypham.gon.ui.theme.FullWhite
import com.cutbypham.gon.ui.theme.OledBlack
import com.cutbypham.gon.ui.theme.SurfaceElevated
import kotlin.math.ceil
import kotlin.math.sqrt

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun GonHomeScreen(
    apps: List<AppEntry>,
    appStyle: AppStyle,
    swipeLeft: SwipeAction?,
    swipeRight: SwipeAction?,
    homePressTick: Int,
    currentVersion: String,
    updateState: UpdateState,
    onCheckUpdate: () -> Unit,
    onOpenUpdate: (String) -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onSwipeAction: (SwipeAction) -> Unit,
    onSetSwipeAction: (SwipeDirection, SwipeAction?) -> Unit,
    onGetCachedShortcuts: (AppEntry) -> List<ShortcutItem>?,
    onLoadShortcuts: suspend (AppEntry) -> List<ShortcutItem>,
    onLaunchShortcut: (ShortcutInfo, AppEntry) -> Unit,
    onAppInfo: (AppEntry) -> Unit,
    onUninstall: (AppEntry) -> Unit,
    onHide: (AppEntry) -> Unit,
    onUnhide: (AppEntry) -> Unit,
    onChangeStyle: (AppStyle) -> Unit,
) {
    val visibleApps = remember(apps) { apps.filter { !it.isHidden } }
    val hiddenApps = remember(apps) { apps.filter { it.isHidden } }

    var showSheet by remember { mutableStateOf(false) }
    var menuApp by remember { mutableStateOf<AppEntry?>(null) }
    var menuShortcuts by remember { mutableStateOf<List<ShortcutItem>>(emptyList()) }
    var lastHidden by remember { mutableStateOf<AppEntry?>(null) }

    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val swipeThresholdPx = with(LocalDensity.current) { 42.dp.toPx() }

    // Back button closes open overlay first (3-button nav polish)
    BackHandler(enabled = showSheet || menuApp != null) {
        menuApp = null
        showSheet = false
    }

    // Pressing Home button (●) while an overlay is open also closes it
    LaunchedEffect(homePressTick) {
        if (homePressTick > 0) {
            menuApp = null
            showSheet = false
        }
    }

    // If already preloaded, show instantly on frame 0; only hit IO on cache miss.
    LaunchedEffect(menuApp) {
        val current = menuApp ?: return@LaunchedEffect
        if (onGetCachedShortcuts(current) == null) {
            menuShortcuts = onLoadShortcuts(current)
        }
    }

    fun handleOpenMenu(app: AppEntry) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        lastHidden = null
        menuShortcuts = onGetCachedShortcuts(app) ?: emptyList()
        menuApp = app
    }

    fun handleHide(app: AppEntry) {
        menuApp = null
        lastHidden = app
        onHide(app)
    }

    val currentSwipeLeft by rememberUpdatedState(swipeLeft)
    val currentSwipeRight by rememberUpdatedState(swipeRight)
    val overlayOpen by rememberUpdatedState(showSheet || menuApp != null)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (overlayOpen) return@awaitEachGesture
                    var dragX = 0f
                    var dragY = 0f
                    var triggered = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed || change.isConsumed || overlayOpen) break
                        val delta = change.positionChange()
                        dragX += delta.x
                        dragY += delta.y
                        if (!triggered) {
                            val absX = abs(dragX)
                            val absY = abs(dragY)
                            if (absY > swipeThresholdPx && absY >= absX) {
                                triggered = true
                                change.consume()
                                if (dragY < 0f) {
                                    // Swipe UP -> open Settings / Hidden Apps immediately
                                    lastHidden = null
                                    showSheet = true
                                } else {
                                    // Swipe DOWN -> expand Android notification shade
                                    expandNotificationShade(context)
                                }
                            } else if (absX > swipeThresholdPx && absX > absY) {
                                triggered = true
                                change.consume()
                                val action = if (dragX < 0f) currentSwipeLeft else currentSwipeRight
                                if (action != null) {
                                    lastHidden = null
                                    onSwipeAction(action)
                                }
                            }
                        }
                    }
                }
            }
            .combinedClickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = { lastHidden = null },
                onLongClick = {
                    if (menuApp == null) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        showSheet = true
                    }
                }
            )
    ) {
        // 100% pure app canvas — zero clock, zero widgets, zero animations, zero bottom bar.
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            if (visibleApps.isNotEmpty()) {
                SingleScreenAppGrid(
                    apps = visibleApps,
                    style = appStyle,
                    maxWidth = maxWidth,
                    maxHeight = maxHeight,
                    onLaunch = {
                        lastHidden = null
                        onLaunch(it)
                    },
                    onHide = ::handleOpenMenu,
                )
            }
        }

        // Instant zero-animation Undo bar when an app is hidden
        lastHidden?.let { hidden ->
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp, start = 16.dp, end = 16.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(SurfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "Hidden ${hidden.label}",
                    fontSize = 13.sp,
                    color = FullWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Text(
                    text = "Undo",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF4ADE80),
                    modifier = Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            onUnhide(hidden)
                            lastHidden = null
                        }
                    )
                )
            }
        }

        if (showSheet) {
            HiddenAppsSheet(
                allApps = apps,
                hiddenApps = hiddenApps,
                currentStyle = appStyle,
                swipeLeft = swipeLeft,
                swipeRight = swipeRight,
                currentVersion = currentVersion,
                updateState = updateState,
                onCheckUpdate = onCheckUpdate,
                onOpenUpdate = onOpenUpdate,
                onSelectStyle = onChangeStyle,
                onGetCachedShortcuts = onGetCachedShortcuts,
                onSetSwipeAction = onSetSwipeAction,
                onRestore = onUnhide,
                onDismiss = { showSheet = false },
            )
        }

        menuApp?.let { app ->
            AppMenuSheet(
                app = app,
                shortcuts = menuShortcuts,
                onLaunchShortcut = { shortcut ->
                    menuApp = null
                    onLaunchShortcut(shortcut, app)
                },
                onAppInfo = {
                    menuApp = null
                    onAppInfo(app)
                },
                onHide = { handleHide(app) },
                onUninstall = {
                    menuApp = null
                    onUninstall(app)
                },
                onDismiss = { menuApp = null },
            )
        }
    }
}

/**
 * Places apps radially by Euclidean distance from the bottom-right corner so the
 * #1, #2, #3, #4 most-used apps form a natural right-thumb arc instead of jumping
 * across to the far-left edge.
 */
private fun placeByThumbZone(
    apps: List<AppEntry>,
    columns: Int,
): List<List<AppEntry?>> {
    val rowsCount = ceil(apps.size.toFloat() / columns).toInt().coerceAtLeast(1)
    val grid = Array(rowsCount) { arrayOfNulls<AppEntry>(columns) }

    val targetRow = rowsCount - 1
    val targetCol = columns - 1

    val slots = buildList {
        for (r in 0 until rowsCount) {
            for (c in 0 until columns) {
                val dr = (targetRow - r).toDouble()
                val dc = (targetCol - c).toDouble()
                // Slightly favor bottom rows (natural thumb arc)
                val dist = sqrt(dr * dr * 1.15 + dc * dc)
                add(Triple(r, c, dist))
            }
        }
    }.sortedWith(
        compareBy<Triple<Int, Int, Double>> { it.third }
            .thenByDescending { it.first }
            .thenByDescending { it.second }
    )

    apps.forEachIndexed { index, app ->
        val (r, c, _) = slots[index]
        grid[r][c] = app
    }

    return grid.map { it.toList() }
}

@Composable
private fun SingleScreenAppGrid(
    apps: List<AppEntry>,
    style: AppStyle,
    maxWidth: Dp,
    maxHeight: Dp,
    onLaunch: (AppEntry) -> Unit,
    onHide: (AppEntry) -> Unit,
) {
    val count = apps.size
    val columns = when (style) {
        AppStyle.TEXT -> when {
            count <= 48 -> 3
            else -> 4
        }
        AppStyle.GRID, AppStyle.ICONS -> when {
            count <= 32 -> 4
            count <= 45 -> 5
            count <= 66 -> 6
            else -> 7
        }
    }

    val rows = remember(apps, columns) { placeByThumbZone(apps, columns) }
    val rowsCount = rows.size
    val rowGap = if (style == AppStyle.TEXT) 6.dp else 8.dp
    val colGap = if (style == AppStyle.TEXT) 6.dp else 4.dp

    val cellWidth = (maxWidth - colGap * (columns - 1)) / columns
    val cellHeight = ((maxHeight - rowGap * (rowsCount - 1)) / rowsCount)
        .coerceIn(18.dp, if (style == AppStyle.TEXT) 48.dp else 88.dp)

    val labelReserve = if (style == AppStyle.GRID) 16.dp else 0.dp
    val iconSize = min(cellWidth * 0.78f, (cellHeight - labelReserve).coerceAtLeast(24.dp))
        .coerceIn(26.dp, 56.dp)
    val iconShape = remember(iconSize) { RoundedCornerShape(iconSize * 0.28f) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(rowGap, Alignment.Bottom)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(colGap)
            ) {
                rowItems.forEach { app ->
                    if (app == null) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .height(cellHeight)
                        )
                    } else {
                        key("${app.userHandle.hashCode()}:${app.packageName}") {
                            AppCell(
                                app = app,
                                style = style,
                                cellHeight = cellHeight,
                                iconSize = iconSize,
                                iconShape = iconShape,
                                onClick = { onLaunch(app) },
                                onLongClick = { onHide(app) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppCell(
    app: AppEntry,
    style: AppStyle,
    cellHeight: Dp,
    iconSize: Dp,
    iconShape: RoundedCornerShape,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Explicit 160ms hold timer + frame-0 press scale; consume `down` so root combinedClickable never fires.
    var pressed by remember { mutableStateOf(false) }
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val touchModifier = modifier
        .graphicsLayer {
            val s = if (pressed) 0.92f else 1f
            scaleX = s
            scaleY = s
        }
        .pointerInput(app.packageName, app.userHandle) {
            val touchSlop = 16.dp.toPx()
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                down.consume()
                pressed = true
                val startPos = down.position

                var movedTooFar = false
                var released = false
                withTimeoutOrNull(160L) {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) {
                            change.consume()
                            released = true
                            break
                        }
                        if ((change.position - startPos).getDistance() > touchSlop) {
                            movedTooFar = true
                            break
                        }
                    }
                }

                pressed = false
                if (movedTooFar) return@awaitEachGesture

                if (released) {
                    // Released before 160ms -> instant tap launch
                    currentOnClick()
                } else {
                    // Held for 160ms -> open menu immediately and consume release
                    currentOnLongClick()
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        change.consume()
                        if (!change.pressed) break
                    }
                }
            }
        }

    when (style) {
        AppStyle.TEXT -> {
            Box(
                modifier = touchModifier
                    .height(cellHeight)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = app.label,
                    fontSize = 13.sp,
                    fontWeight = if (app.launchCount > 0) FontWeight.Medium else FontWeight.Normal,
                    color = if (app.launchCount > 0) FullWhite else DimWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                )
            }
        }

        AppStyle.GRID, AppStyle.ICONS -> {
            Column(
                modifier = touchModifier
                    .height(cellHeight),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(iconSize)
                            .clip(iconShape)
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(iconSize)
                            .clip(iconShape)
                            .background(SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = app.label.take(2),
                            fontSize = 12.sp,
                            color = FullWhite,
                        )
                    }
                }

                if (style == AppStyle.GRID) {
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = app.label,
                        fontSize = 10.sp,
                        lineHeight = 11.sp,
                        color = if (app.launchCount > 0) FullWhite else DimWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 2.dp)
                    )
                }
            }
        }
    }
}

@SuppressLint("WrongConstant", "PrivateApi")
private fun expandNotificationShade(context: Context) {
    try {
        val statusBarService = context.getSystemService("statusbar") ?: return
        val statusBarManager = Class.forName("android.app.StatusBarManager")
        statusBarManager.getMethod("expandNotificationsPanel").invoke(statusBarService)
    } catch (_: Exception) {
        // Ignore on OEMs that restrict StatusBarManager reflection.
    }
}
