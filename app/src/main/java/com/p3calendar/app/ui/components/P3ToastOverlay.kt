// Creado: 2026-12-19 00:27
package com.p3calendar.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.p3calendar.app.data.ToastNotice
import com.p3calendar.app.ui.theme.P3Colors
import com.p3calendar.app.ui.theme.SlantShape

/** Avisos flotantes dentro de la app con redacción natural ("En 1 h", "En 30 min", "En 10 min", "Ahora"). */
@Composable
fun P3ToastOverlay(
    notices: List<ToastNotice>,
    onDismiss: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (notices.isEmpty()) return

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        notices.forEach { notice ->
            val accentColor = when (notice.accentKey) {
                "amber" -> P3Colors.Yellow
                "crimson" -> P3Colors.Crimson
                "magenta" -> P3Colors.Magenta
                else -> P3Colors.Cyan
            }
            val labelTextColor = if (notice.accentKey == "crimson" || notice.accentKey == "magenta") {
                P3Colors.White
            } else {
                P3Colors.Navy
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
                    .clip(SlantShape(8.dp))
                    .background(Color(0xF5040F3E), SlantShape(8.dp))
                    .border(1.5.dp, accentColor.copy(alpha = 0.72f), SlantShape(8.dp))
                    .clickable { onDismiss(notice.id) }
                    .padding(end = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .width(5.dp)
                        .fillMaxHeight()
                        .background(accentColor)
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .background(accentColor, SlantShape(4.dp))
                                .padding(horizontal = 8.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = notice.label,
                                color = labelTextColor,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Black,
                                fontStyle = FontStyle.Italic,
                            )
                        }
                        Text(
                            text = "✕",
                            color = P3Colors.TextMuted,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Text(
                        text = notice.title,
                        color = P3Colors.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                    )
                    if (notice.subtitle.isNotBlank()) {
                        Text(
                            text = notice.subtitle,
                            color = P3Colors.TextMuted,
                            fontSize = 11.5.sp,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}
