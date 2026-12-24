package com.cutbypham.gon.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.cutbypham.gon.ui.components.HiddenAppsSheet
import com.cutbypham.gon.ui.theme.DimWhite
import com.cutbypham.gon.ui.theme.FullWhite
import com.cutbypham.gon.ui.theme.OledBlack
import com.cutbypham.gon.ui.theme.SubtleWhite
import com.cutbypham.gon.ui.theme.SurfaceElevated
import kotlinx.coroutines.launch
import kotlin.math.ceil

@Composable
fun GonHomeScreen(
    apps: List<AppEntry>,
    appStyle: AppStyle,
    onLaunch: (AppEntry) -> Unit,
    onHide: (AppEntry) -> Unit,
    onUnhide: (AppEntry) -> Unit,
    onChangeStyle: (AppStyle) -> Unit,
) {
    val visibleApps = remember(apps) { apps.filter { !it.isHidden } }
    val hiddenApps = remember(apps) { apps.filter { it.isHidden } }

    var showSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current

    fun handleHide(app: AppEntry) {
        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
        onHide(app)
        scope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = "Hidden ${app.label}",
                actionLabel = "Undo",
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed) {
                onUnhide(app)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(OledBlack)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp, vertical = 6.dp)
        ) {
            // Single-screen app canvas — no clock, no widgets, no horizontal swipe.
            // Apps flow bottom-right so most-used sit under the right thumb.
            BoxWithConstraints(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.BottomCenter
            ) {
                if (visibleApps.isNotEmpty()) {
                    SingleScreenAppGrid(
                        apps = visibleApps,
                        style = appStyle,
                        maxWidth = maxWidth,
                        maxHeight = maxHeight,
                        onLaunch = onLaunch,
                        onHide = ::handleHide,
                    )
                }
            }

            // Ultra-minimal bottom control line
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 6.dp, bottom = 2.dp, start = 4.dp, end = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (hiddenApps.isEmpty()) "options" else "${hiddenApps.size} hidden",
                    fontSize = 11.sp,
                    color = SubtleWhite,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { showSheet = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )

                Text(
                    text = "${visibleApps.size}",
                    fontSize = 11.sp,
                    color = SubtleWhite.copy(alpha = 0.3f),
                    modifier = Modifier.padding(end = 6.dp)
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp, start = 16.dp, end = 16.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = SurfaceElevated,
                contentColor = FullWhite,
                actionColor = FullWhite,
                shape = RoundedCornerShape(12.dp),
            )
        }

        if (showSheet) {
            HiddenAppsSheet(
                hiddenApps = hiddenApps,
                currentStyle = appStyle,
                onSelectStyle = onChangeStyle,
                onRestore = onUnhide,
                onDismiss = { showSheet = false },
            )
        }
    }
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
            count <= 24 -> 3
            count <= 48 -> 3
            else -> 4
        }
        AppStyle.GRID, AppStyle.ICONS -> when {
            count <= 20 -> 4
            count <= 32 -> 4
            count <= 45 -> 5
            count <= 66 -> 6
            else -> 7
        }
    }

    val rowsCount = ceil(count.toFloat() / columns).toInt().coerceAtLeast(1)
    val rowGap = if (style == AppStyle.TEXT) 6.dp else 8.dp
    val colGap = if (style == AppStyle.TEXT) 6.dp else 4.dp

    val cellWidth = (maxWidth - colGap * (columns - 1)) / columns
    val cellHeight = ((maxHeight - rowGap * (rowsCount - 1)) / rowsCount)
        .coerceIn(28.dp, if (style == AppStyle.TEXT) 48.dp else 88.dp)

    val labelReserve = if (style == AppStyle.GRID) 16.dp else 0.dp
    val iconSize = min(cellWidth * 0.78f, (cellHeight - labelReserve).coerceAtLeast(24.dp))
        .coerceIn(26.dp, 56.dp)

    // Group into rows; top partial row gets leading empty slots so the last row
    // is ALWAYS completely filled and anchored flush against the bottom-right corner.
    val padCount = (columns - (count % columns)) % columns
    val padded: List<AppEntry?> = List(padCount) { null } + apps
    val rows = padded.chunked(columns)

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(rowGap, Alignment.Bottom)
    ) {
        rows.forEachIndexed { rowIndex, rowItems ->
            val isHotRow = rowIndex >= rows.size - 2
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
                        val rankFromEnd = apps.size - 1 - apps.indexOf(app)
                        val isTopUsed = rankFromEnd < 6 && app.launchCount > 0

                        AppCell(
                            app = app,
                            style = style,
                            cellHeight = cellHeight,
                            iconSize = iconSize,
                            emphasize = isTopUsed || isHotRow,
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AppCell(
    app: AppEntry,
    style: AppStyle,
    cellHeight: Dp,
    iconSize: Dp,
    emphasize: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (style) {
        AppStyle.TEXT -> {
            Box(
                modifier = modifier
                    .height(cellHeight)
                    .clip(RoundedCornerShape(8.dp))
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    )
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                Text(
                    text = app.label,
                    fontSize = 13.sp,
                    fontWeight = if (emphasize) FontWeight.Medium else FontWeight.Normal,
                    color = if (emphasize) FullWhite else DimWhite,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.End,
                )
            }
        }

        AppStyle.GRID, AppStyle.ICONS -> {
            Column(
                modifier = modifier
                    .height(cellHeight)
                    .clip(RoundedCornerShape(12.dp))
                    .combinedClickable(
                        onClick = onClick,
                        onLongClick = onLongClick,
                    ),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                if (app.icon != null) {
                    Image(
                        bitmap = app.icon,
                        contentDescription = app.label,
                        modifier = Modifier
                            .size(iconSize)
                            .clip(RoundedCornerShape(iconSize * 0.28f))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(iconSize)
                            .clip(RoundedCornerShape(iconSize * 0.28f))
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
                        color = if (emphasize) FullWhite else DimWhite,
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
