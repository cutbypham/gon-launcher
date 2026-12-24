package com.cutbypham.gon.ui.components

import android.content.pm.ShortcutInfo
import com.cutbypham.gon.data.ShortcutItem
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cutbypham.gon.data.AppEntry
import com.cutbypham.gon.ui.theme.DimWhite
import com.cutbypham.gon.ui.theme.FullWhite
import com.cutbypham.gon.ui.theme.SubtleWhite
import com.cutbypham.gon.ui.theme.SurfaceElevated

/**
 * Instant, zero-animation app context menu shown on long-press:
 * quick actions (shortcuts), App info, Hide app, and Uninstall.
 */
@Composable
fun AppMenuSheet(
    app: AppEntry,
    shortcuts: List<ShortcutItem>,
    onLaunchShortcut: (ShortcutInfo) -> Unit,
    onAppInfo: () -> Unit,
    onHide: () -> Unit,
    onUninstall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val dismissThresholdPx = with(LocalDensity.current) { 36.dp.toPx() }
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
                interactionSource = remember { MutableInteractionSource() },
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
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // App Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp),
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
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                    }
                    Text(
                        text = app.label,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = FullWhite,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${app.launchCount} opens",
                    fontSize = 11.sp,
                    color = SubtleWhite,
                )
            }

            // Quick Actions (Android Shortcuts with icons)
            if (shortcuts.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    shortcuts.forEach { shortcut ->
                        MenuRow(
                            label = shortcut.label,
                            color = FullWhite,
                            icon = shortcut.icon,
                            onClick = { onLaunchShortcut(shortcut.info) }
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .height(1.dp)
                        .background(Color(0x14FFFFFF))
                )
            }

            // Core Actions
            MenuRow(label = "App info", color = DimWhite, onClick = onAppInfo)
            MenuRow(label = "Hide app", color = FullWhite, onClick = onHide)
            MenuRow(label = "Uninstall", color = Color(0xFFF87171), onClick = onUninstall)
        }
    }
}

@Composable
private fun MenuRow(
    label: String,
    color: Color,
    icon: androidx.compose.ui.graphics.ImageBitmap? = null,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0x0DFFFFFF))
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() },
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Image(
                bitmap = icon,
                contentDescription = label,
                modifier = Modifier
                    .size(22.dp)
                    .clip(RoundedCornerShape(6.dp))
            )
            Spacer(modifier = Modifier.width(12.dp))
        }
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = color,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
