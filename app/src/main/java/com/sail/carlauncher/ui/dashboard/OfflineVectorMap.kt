package com.sail.carlauncher.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sail.carlauncher.ui.theme.OemColors

@Composable
fun OfflineVectorMap(
    latitude: Double,
    longitude: Double,
    bearingDeg: Float,
    speedKmh: Int,
    modifier: Modifier = Modifier
) {
    var zoom by remember { mutableFloatStateOf(1.2f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val displayLat = if (latitude != 0.0) latitude else -33.4489
    val displayLon = if (longitude != 0.0) longitude else -70.6693

    val baseLat = -33.4489
    val baseLon = -70.6693
    val deltaLatMeters = (displayLat - baseLat) * 111132.0
    val deltaLonMeters = (displayLon - baseLon) * 92700.0

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = OemColors.Surface,
        border = BorderStroke(1.dp, OemColors.SilverBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp))
                .background(OemColors.Background)
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, gestureZoom, _ ->
                        zoom = (zoom * gestureZoom).coerceIn(0.6f, 3.2f)
                        panOffset = Offset(
                            x = (panOffset.x + pan.x).coerceIn(-600f, 600f),
                            y = (panOffset.y + pan.y).coerceIn(-400f, 400f)
                        )
                    }
                }
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val step = 72.dp.toPx()
                val metersPerCell = 150.0
                val periodX = step * 3f
                val periodY = step * 2f
                val rawShiftX = -((deltaLonMeters / metersPerCell) * step).toFloat()
                val rawShiftY = ((deltaLatMeters / metersPerCell) * step).toFloat()
                val gpsShiftX = ((rawShiftX % periodX) + periodX) % periodX
                val gpsShiftY = ((rawShiftY % periodY) + periodY) % periodY

                withTransform({
                    translate(panOffset.x, panOffset.y)
                    scale(zoom, zoom, pivot = center)
                }) {
                    val cols = 16
                    val rows = 12
                    val startX = center.x - (cols / 2f) * step + gpsShiftX - periodX
                    val startY = center.y - (rows / 2f) * step + gpsShiftY - periodY

                    for (c in 0 until cols) {
                        for (r in 0 until rows) {
                            val blockColor = if ((c + r) % 5 == 0) {
                                Color(0xFF0F242B)
                            } else {
                                OemColors.Surface
                            }
                            drawRoundRect(
                                color = blockColor,
                                topLeft = Offset(startX + c * step + 6f, startY + r * step + 6f),
                                size = Size(step - 12f, step - 12f),
                                cornerRadius = CornerRadius(8f, 8f)
                            )
                        }
                    }

                    val riverPath = Path().apply {
                        moveTo(startX - 100f, startY + step * 3.6f)
                        cubicTo(
                            startX + cols * step * 0.35f,
                            startY + step * 2.9f,
                            startX + cols * step * 0.65f,
                            startY + step * 4.4f,
                            startX + cols * step + 100f,
                            startY + step * 3.8f
                        )
                    }
                    drawPath(
                        path = riverPath,
                        color = Color(0xFF102A4C),
                        style = Stroke(width = 22.dp.toPx(), cap = StrokeCap.Round)
                    )

                    for (c in 0..cols) {
                        val x = startX + c * step
                        val isAvenue = c % 3 == 0
                        drawLine(
                            color = if (isAvenue) OemColors.RoyalBlue.copy(alpha = 0.7f) else OemColors.Silver.copy(alpha = 0.16f),
                            start = Offset(x, startY - 120f),
                            end = Offset(x, startY + rows * step + 120f),
                            strokeWidth = if (isAvenue) 5.dp.toPx() else 1.5.dp.toPx()
                        )
                    }

                    for (r in 0..rows) {
                        val y = startY + r * step
                        val isAvenue = r % 2 == 0
                        drawLine(
                            color = if (isAvenue) OemColors.RoyalBlue.copy(alpha = 0.7f) else OemColors.Silver.copy(alpha = 0.16f),
                            start = Offset(startX - 120f, y),
                            end = Offset(startX + cols * step + 120f, y),
                            strokeWidth = if (isAvenue) 5.dp.toPx() else 1.5.dp.toPx()
                        )
                    }

                    val routePath = Path().apply {
                        moveTo(center.x, center.y + step * 2f)
                        lineTo(center.x, center.y)
                        lineTo(center.x + step * 3f, center.y)
                        lineTo(center.x + step * 3f, center.y - step * 2f)
                    }
                    drawPath(
                        path = routePath,
                        color = OemColors.RoyalGold,
                        style = Stroke(
                            width = 6.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.cornerPathEffect(18f)
                        )
                    )

                    drawCircle(
                        color = OemColors.RoyalBlue.copy(alpha = 0.25f),
                        radius = 28.dp.toPx(),
                        center = center
                    )

                    rotate(degrees = bearingDeg, pivot = center) {
                        val arrow = Path().apply {
                            moveTo(center.x, center.y - 16.dp.toPx())
                            lineTo(center.x + 12.dp.toPx(), center.y + 12.dp.toPx())
                            lineTo(center.x, center.y + 5.dp.toPx())
                            lineTo(center.x - 12.dp.toPx(), center.y + 12.dp.toPx())
                            close()
                        }
                        drawPath(path = arrow, color = OemColors.RoyalGold)
                        drawPath(
                            path = arrow,
                            color = Color.White,
                            style = Stroke(width = 2.dp.toPx(), join = StrokeJoin.Round)
                        )
                    }
                }
            }

            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp),
                shape = RoundedCornerShape(10.dp),
                color = OemColors.Surface.copy(alpha = 0.9f),
                border = BorderStroke(1.dp, OemColors.SilverBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "MAPA OFFLINE",
                        color = OemColors.RoyalGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = String.format("%.4f, %.4f  •  %d km/h", displayLat, displayLon, speedKmh),
                        color = OemColors.Silver,
                        fontSize = 11.sp
                    )
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.End
            ) {
                FilledIconButton(
                    onClick = { zoom = (zoom + 0.25f).coerceAtMost(3.2f) },
                    modifier = Modifier.size(44.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = OemColors.Surface)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = Color.White)
                }
                FilledIconButton(
                    onClick = { zoom = (zoom - 0.25f).coerceAtLeast(0.6f) },
                    modifier = Modifier.size(44.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = OemColors.Surface)
                ) {
                    Icon(Icons.Default.Remove, contentDescription = null, tint = Color.White)
                }
                OutlinedButton(
                    onClick = {
                        panOffset = Offset.Zero
                        zoom = 1.2f
                    },
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, OemColors.RoyalGold),
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = OemColors.Surface),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                ) {
                    Icon(
                        Icons.Default.MyLocation,
                        contentDescription = null,
                        tint = OemColors.RoyalGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Centrar", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
