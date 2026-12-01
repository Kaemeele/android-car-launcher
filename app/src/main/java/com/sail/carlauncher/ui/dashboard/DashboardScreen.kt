package com.sail.carlauncher.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sail.carlauncher.data.location.TelemetryState
import com.sail.carlauncher.data.obd.ObdData
import com.sail.carlauncher.ui.theme.CarTheme
import com.sail.carlauncher.ui.theme.OemColors
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    telemetry: TelemetryState,
    obdData: ObdData,
    onOpenWaze: () -> Unit,
    onOpenMaps: () -> Unit = {},
    onOpenYouTube: () -> Unit,
    onEnableSplitScreen: () -> Unit,
    onToggleBrightness: (Boolean) -> Unit = {}
) {
    val isInPreview = LocalInspectionMode.current
    var isDayBrightness by remember { mutableStateOf(true) }
    var clockText by remember { mutableStateOf("23:50") }
    var dateText by remember { mutableStateOf("Lun, 30 Nov") }

    if (!isInPreview) {
        LaunchedEffect(Unit) {
            val timeFormat = SimpleDateFormat("HH:mm", Locale("es", "CL"))
            val dateFormat = SimpleDateFormat("EEE, dd MMM", Locale("es", "CL"))
            while (true) {
                val now = Date()
                clockText = timeFormat.format(now)
                dateText = dateFormat.format(now).replaceFirstChar { it.uppercase() }
                delay(15_000L)
            }
        }
    }

    CarTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = OemColors.Background
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.42f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OemCard(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = clockText,
                                fontSize = 44.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = dateText,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = OemColors.Silver
                                )
                                Text(
                                    text = "CHEVROLET SAIL",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.2.sp,
                                    color = OemColors.RoyalGold
                                )
                            }
                        }
                    }

                    OemCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        borderColor = if (telemetry.isSpeedLimitExceeded) OemColors.AlertRed else OemColors.SilverBorder
                    ) {
                        OemSpeedometer(
                            speedKmh = telemetry.speedKmh,
                            bearingDeg = telemetry.bearingDeg,
                            altitudeMeters = telemetry.altitudeMeters,
                            isLimitExceeded = telemetry.isSpeedLimitExceeded,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OemTelemetryTile(
                            icon = Icons.Default.BatteryChargingFull,
                            label = "BATERÍA",
                            value = "${obdData.batteryVoltage}V",
                            valueColor = OemColors.RoyalGold,
                            modifier = Modifier.weight(1f)
                        )
                        OemTelemetryTile(
                            icon = Icons.Default.Thermostat,
                            label = "REFRIGERANTE",
                            value = "${obdData.coolantTempC}°C",
                            valueColor = if (obdData.coolantTempC > 102) OemColors.AlertRed else OemColors.OkGreen,
                            modifier = Modifier.weight(1f)
                        )
                        OemTelemetryTile(
                            icon = Icons.Default.DirectionsCar,
                            label = "MOTOR",
                            value = if (!obdData.isConnected) "OFF" else if (obdData.dtcCodes.isEmpty()) "OK" else "${obdData.dtcCodes.size} DTC",
                            valueColor = if (!obdData.isConnected) OemColors.TextSecondary else if (obdData.dtcCodes.isEmpty()) OemColors.OkGreen else OemColors.RoyalGold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.58f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    OfflineVectorMap(
                        latitude = telemetry.latitude,
                        longitude = telemetry.longitude,
                        bearingDeg = telemetry.bearingDeg,
                        speedKmh = telemetry.speedKmh,
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.60f)
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.24f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OemShortcutButton(
                            label = "Waze",
                            icon = Icons.Default.Navigation,
                            containerColor = OemColors.RoyalBlue,
                            iconTint = Color.White,
                            onClick = onOpenWaze,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        OemShortcutButton(
                            label = "Google Maps",
                            icon = Icons.Default.Map,
                            containerColor = OemColors.Surface,
                            iconTint = OemColors.RoyalGold,
                            onClick = onOpenMaps,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                        OemShortcutButton(
                            label = "YouTube",
                            icon = Icons.Default.PlayCircle,
                            containerColor = OemColors.Surface,
                            iconTint = OemColors.AlertRed,
                            onClick = onOpenYouTube,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.16f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OemBottomBarButton(
                            label = "Pantalla Dividida (Waze + YouTube)",
                            icon = Icons.Default.Splitscreen,
                            onClick = onEnableSplitScreen,
                            modifier = Modifier
                                .weight(1.4f)
                                .fillMaxHeight()
                        )
                        OemBottomBarButton(
                            label = if (isDayBrightness) "Brillo Día" else "Brillo Noche",
                            icon = if (isDayBrightness) Icons.Default.Brightness7 else Icons.Default.Brightness4,
                            onClick = {
                                isDayBrightness = !isDayBrightness
                                onToggleBrightness(isDayBrightness)
                            },
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OemCard(
    modifier: Modifier = Modifier,
    borderColor: Color = OemColors.SilverBorder,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = OemColors.Surface,
        border = BorderStroke(1.dp, borderColor),
        content = content
    )
}

@Composable
private fun OemTelemetryTile(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    OemCard(modifier = modifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = OemColors.Silver,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OemColors.TextSecondary,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OemSpeedometer(
    speedKmh: Int,
    bearingDeg: Float,
    altitudeMeters: Double,
    isLimitExceeded: Boolean,
    modifier: Modifier = Modifier
) {
    val maxSpeed = 180f
    val progress = (speedKmh / maxSpeed).coerceIn(0f, 1f)

    Box(modifier = modifier, contentAlignment = Alignment.Center) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val diameter = size.minDimension - strokeWidth
            val topLeft = Offset(
                x = (size.width - diameter) / 2f,
                y = (size.height - diameter) / 2f + 10.dp.toPx()
            )
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = OemColors.SurfaceElevated,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            if (progress > 0f) {
                drawArc(
                    color = if (isLimitExceeded) OemColors.AlertRed else OemColors.RoyalBlue,
                    startAngle = 150f,
                    sweepAngle = 240f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "$speedKmh",
                fontSize = 84.sp,
                fontWeight = FontWeight.Bold,
                color = if (isLimitExceeded) OemColors.AlertRed else Color.White,
                lineHeight = 84.sp
            )
            Text(
                text = "km/h",
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = OemColors.RoyalGold
            )
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                Text(
                    text = "Rumbo ${bearingDeg.toInt()}°",
                    fontSize = 14.sp,
                    color = OemColors.Silver
                )
                Text(
                    text = "Alt ${altitudeMeters.toInt()} m",
                    fontSize = 14.sp,
                    color = OemColors.Silver
                )
            }
        }
    }
}

@Composable
private fun OemShortcutButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OemColors.SilverBorder),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        contentPadding = PaddingValues(12.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = label,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OemBottomBarButton(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OemColors.SilverBorder),
        colors = ButtonDefaults.buttonColors(containerColor = OemColors.Surface),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OemColors.RoyalGold,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            fontSize = 14.sp,
            fontWeight = FontWeight.Medium,
            color = OemColors.Silver,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Preview(widthDp = 1280, heightDp = 720, showBackground = true)
@Composable
fun DashboardScreenPreview() {
    DashboardScreen(
        telemetry = TelemetryState(
            speedKmh = 68,
            bearingDeg = 142f,
            altitudeMeters = 570.0,
            latitude = -33.4489,
            longitude = -70.6693,
            isSpeedLimitExceeded = false
        ),
        obdData = ObdData(
            isConnected = true,
            batteryVoltage = 14.1f,
            coolantTempC = 89,
            dtcCodes = emptyList()
        ),
        onOpenWaze = {},
        onOpenMaps = {},
        onOpenYouTube = {},
        onEnableSplitScreen = {},
        onToggleBrightness = {}
    )
}
