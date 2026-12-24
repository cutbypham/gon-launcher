package com.cutbypham.gon.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cutbypham.gon.data.AppEntry
import com.cutbypham.gon.data.AppStyle
import com.cutbypham.gon.data.ShortcutItem
import com.cutbypham.gon.data.SwipeAction
import com.cutbypham.gon.data.SwipeDirection
import com.cutbypham.gon.data.UpdateState
import com.cutbypham.gon.ui.theme.DimWhite
import com.cutbypham.gon.ui.theme.FullWhite
import com.cutbypham.gon.ui.theme.OledBlack
import com.cutbypham.gon.ui.theme.SubtleWhite
import com.cutbypham.gon.ui.theme.SurfaceElevated

/**
 * Instant, zero-animation bottom panel for display style and hidden apps.
 */
@Composable
fun HiddenAppsSheet(
    allApps: List<AppEntry>,
    hiddenApps: List<AppEntry>,
    currentStyle: AppStyle,
    swipeLeft: SwipeAction?,
    swipeRight: SwipeAction?,
    currentVersion: String,
    updateState: UpdateState,
    onCheckUpdate: () -> Unit,
    onOpenUpdate: (String) -> Unit,
    onSelectStyle: (AppStyle) -> Unit,
    onGetCachedShortcuts: (AppEntry) -> List<ShortcutItem>?,
    onSetSwipeAction: (SwipeDirection, SwipeAction?) -> Unit,
    onRestore: (AppEntry) -> Unit,
    onDismiss: () -> Unit,
) {
    val noRipple = remember { MutableInteractionSource() }
    val dismissThresholdPx = with(LocalDensity.current) { 36.dp.toPx() }
    var showHiddenList by remember { mutableStateOf(false) }
    var pickingDirection by remember { mutableStateOf<SwipeDirection?>(null) }
    var pickingAppForShortcuts by remember { mutableStateOf<AppEntry?>(null) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) {
                var dragSum = 0f
                var dismissed = false
                detectVerticalDragGestures(
                    onDragStart = {
                        dragSum = 0f
                        dismissed = false
                    },
                    onVerticalDrag = { _, dragAmount ->
                        dragSum += dragAmount
                        if (!dismissed && dragSum > dismissThresholdPx) {
                            dismissed = true
                            onDismiss()
                        }
                    }
                )
            }
            .clickable(
                indication = null,
                interactionSource = noRipple,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                .background(SurfaceElevated)
                .clickable(
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = {}
                )
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Settings",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = FullWhite,
                )
                Text(
                    text = "Done",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = FullWhite,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0x1AFFFFFF))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = onDismiss
                        )
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }

            // App style switcher
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Display Style",
                    fontSize = 12.sp,
                    color = DimWhite,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppStyle.entries.forEach { style ->
                        val selected = style == currentStyle
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (selected) FullWhite else Color(0x14FFFFFF))
                                .border(
                                    width = 1.dp,
                                    color = if (selected) FullWhite else Color(0x1FFFFFFF),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    onClick = { onSelectStyle(style) }
                                )
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when (style) {
                                    AppStyle.GRID -> "Icons + Text"
                                    AppStyle.ICONS -> "Icons"
                                    AppStyle.TEXT -> "Text"
                                },
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = if (selected) OledBlack else FullWhite,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            // Swipe Left / Right shortcuts
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Swipe Shortcuts",
                    fontSize = 12.sp,
                    color = DimWhite,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        SwipeDirection.LEFT to swipeLeft,
                        SwipeDirection.RIGHT to swipeRight,
                    ).forEach { (dir, action) ->
                        val active = pickingDirection == dir
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (active) Color(0x26FFFFFF) else Color(0x0DFFFFFF))
                                .border(
                                    width = 1.dp,
                                    color = if (active) FullWhite else Color(0x14FFFFFF),
                                    shape = RoundedCornerShape(10.dp)
                                )
                                .clickable(
                                    indication = null,
                                    interactionSource = remember { MutableInteractionSource() },
                                    onClick = {
                                        pickingAppForShortcuts = null
                                        pickingDirection = if (active) null else dir
                                    }
                                )
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                        ) {
                            Text(
                                text = dir.title,
                                fontSize = 10.sp,
                                color = SubtleWhite,
                            )
                            Text(
                                text = action?.label ?: "None",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = FullWhite,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                pickingDirection?.let { dir ->
                    val selectedApp = pickingAppForShortcuts
                    val appShortcuts = if (selectedApp != null) {
                        onGetCachedShortcuts(selectedApp).orEmpty()
                    } else {
                        emptyList()
                    }

                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 220.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x0AFFFFFF))
                            .padding(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (selectedApp != null && appShortcuts.isNotEmpty()) {
                            item(key = "back") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(
                                            indication = null,
                                            interactionSource = remember { MutableInteractionSource() },
                                            onClick = { pickingAppForShortcuts = null }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 7.dp)
                                ) {
                                    Text(
                                        text = "← Back to apps",
                                        fontSize = 12.sp,
                                        color = SubtleWhite,
                                    )
                                }
                            }
                            item(key = "open_app") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(
                                            indication = null,
                                            interactionSource = remember { MutableInteractionSource() },
                                            onClick = {
                                                onSetSwipeAction(
                                                    dir,
                                                    SwipeAction(
                                                        packageName = selectedApp.packageName,
                                                        label = selectedApp.label,
                                                    )
                                                )
                                                pickingAppForShortcuts = null
                                                pickingDirection = null
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    selectedApp.icon?.let { icon ->
                                        Image(
                                            bitmap = icon,
                                            contentDescription = selectedApp.label,
                                            modifier = Modifier
                                                .size(22.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Text(
                                        text = "Open ${selectedApp.label}",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = FullWhite,
                                    )
                                }
                            }
                            items(appShortcuts, key = { it.info.id }) { shortcut ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(
                                            indication = null,
                                            interactionSource = remember { MutableInteractionSource() },
                                            onClick = {
                                                onSetSwipeAction(
                                                    dir,
                                                    SwipeAction(
                                                        packageName = selectedApp.packageName,
                                                        label = "${selectedApp.label}: ${shortcut.label}",
                                                        shortcutId = shortcut.info.id,
                                                    )
                                                )
                                                pickingAppForShortcuts = null
                                                pickingDirection = null
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    shortcut.icon?.let { icon ->
                                        Image(
                                            bitmap = icon,
                                            contentDescription = shortcut.label,
                                            modifier = Modifier
                                                .size(20.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                        )
                                        Spacer(modifier = Modifier.width(10.dp))
                                    }
                                    Text(
                                        text = shortcut.label,
                                        fontSize = 13.sp,
                                        color = FullWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        } else {
                            item(key = "none") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(
                                            indication = null,
                                            interactionSource = remember { MutableInteractionSource() },
                                            onClick = {
                                                onSetSwipeAction(dir, null)
                                                pickingDirection = null
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp)
                                ) {
                                    Text(
                                        text = "None (disabled)",
                                        fontSize = 12.sp,
                                        color = DimWhite,
                                    )
                                }
                            }
                            items(allApps, key = { "${it.userHandle.hashCode()}:${it.packageName}" }) { app ->
                                val hasShortcuts = !onGetCachedShortcuts(app).isNullOrEmpty()
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable(
                                            indication = null,
                                            interactionSource = remember { MutableInteractionSource() },
                                            onClick = {
                                                if (hasShortcuts) {
                                                    pickingAppForShortcuts = app
                                                } else {
                                                    onSetSwipeAction(
                                                        dir,
                                                        SwipeAction(
                                                            packageName = app.packageName,
                                                            label = app.label,
                                                        )
                                                    )
                                                    pickingDirection = null
                                                }
                                            }
                                        )
                                        .padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        app.icon?.let { icon ->
                                            Image(
                                                bitmap = icon,
                                                contentDescription = app.label,
                                                modifier = Modifier
                                                    .size(22.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                            )
                                            Spacer(modifier = Modifier.width(10.dp))
                                        }
                                        Text(
                                            text = app.label,
                                            fontSize = 13.sp,
                                            color = FullWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (hasShortcuts) {
                                        Text(
                                            text = "›",
                                            fontSize = 14.sp,
                                            color = SubtleWhite,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Collapsible Hidden apps row (collapsed by default)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0x0DFFFFFF))
                        .clickable(
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = { showHiddenList = !showHiddenList }
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Hidden Apps (${hiddenApps.size})",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = FullWhite,
                    )
                    Text(
                        text = if (showHiddenList) "▲" else "▼",
                        fontSize = 11.sp,
                        color = DimWhite,
                    )
                }

                if (showHiddenList) {
                    if (hiddenApps.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No hidden apps (long-press any app to hide)",
                                fontSize = 12.sp,
                                color = SubtleWhite,
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 280.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(hiddenApps, key = { "${it.userHandle.hashCode()}:${it.packageName}" }) { app ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0x0DFFFFFF))
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        app.icon?.let { icon ->
                                            Image(
                                                bitmap = icon,
                                                contentDescription = app.label,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                        }
                                        Text(
                                            text = app.label,
                                            fontSize = 14.sp,
                                            color = FullWhite,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Text(
                                        text = "Show",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF4ADE80),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0x1A4ADE80))
                                            .clickable(
                                                indication = null,
                                                interactionSource = remember { MutableInteractionSource() },
                                                onClick = { onRestore(app) }
                                            )
                                            .padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Minimal manual GitHub Releases update row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x0DFFFFFF))
                    .clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = {
                            if (updateState is UpdateState.Available) {
                                onOpenUpdate(updateState.downloadUrl)
                            } else if (updateState !is UpdateState.Checking) {
                                onCheckUpdate()
                            }
                        }
                    )
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Gon v$currentVersion",
                    fontSize = 12.sp,
                    color = DimWhite,
                )
                Text(
                    text = when (updateState) {
                        is UpdateState.Idle -> "Check update"
                        is UpdateState.Checking -> "Checking..."
                        is UpdateState.UpToDate -> "Up to date"
                        is UpdateState.Available -> "Update to v${updateState.latestVersion}"
                        is UpdateState.Error -> "Retry"
                    },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = when (updateState) {
                        is UpdateState.Available -> Color(0xFF4ADE80)
                        is UpdateState.Error -> Color(0xFFF87171)
                        else -> FullWhite
                    }
                )
            }
        }
    }
}
