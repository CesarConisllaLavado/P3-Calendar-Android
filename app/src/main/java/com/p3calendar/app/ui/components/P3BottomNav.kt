// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Timeline
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.p3calendar.app.data.NavTab
import com.p3calendar.app.ui.theme.P3Colors
import com.p3calendar.app.ui.theme.SlantShape

/** Barra inferior P3R con icono minimalista + texto corto y doble cinta inclinada blanca + carmesí. */
@Composable
fun P3BottomNav(
    activeTab: NavTab,
    onSelect: (NavTab) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var barWidthPx by remember { mutableIntStateOf(1) }
    val currentActive by rememberUpdatedState(activeTab)
    val currentOnSelect by rememberUpdatedState(onSelect)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xF0030C30))
            .navigationBarsPadding()
            .padding(horizontal = 6.dp, vertical = 6.dp)
            .onSizeChanged { barWidthPx = it.width.coerceAtLeast(1) }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    val count = NavTab.entries.size
                    val idx = ((change.position.x / barWidthPx.toFloat()) * count)
                        .toInt()
                        .coerceIn(0, count - 1)
                    val target = NavTab.entries[idx]
                    if (target != currentActive) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        currentOnSelect(target)
                    }
                }
            },
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        NavTab.entries.forEach { tab ->
            val selected = tab == activeTab
            val icon: ImageVector = when (tab) {
                NavTab.CALENDAR -> Icons.Outlined.CalendarMonth
                NavTab.SCHEDULE -> Icons.Outlined.Schedule
                NavTab.SUBJECTS -> Icons.Outlined.Book
                NavTab.TASKS -> Icons.Outlined.CheckBox
                NavTab.SEMESTER -> Icons.Outlined.Timeline
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clickable { onSelect(tab) },
                contentAlignment = Alignment.Center,
            ) {
                if (selected) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                            .offset(x = 2.dp, y = (-3).dp)
                            .background(P3Colors.Crimson, SlantShape(6.dp))
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .padding(horizontal = 3.dp, vertical = 2.dp)
                            .background(P3Colors.White, SlantShape(6.dp))
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = tab.shortLabel,
                        tint = if (selected) P3Colors.Navy else P3Colors.CyanMenu,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = tab.shortLabel.uppercase(),
                        color = if (selected) P3Colors.Navy else P3Colors.CyanMenu,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Black,
                        fontStyle = FontStyle.Italic,
                        letterSpacing = 0.3.sp,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
