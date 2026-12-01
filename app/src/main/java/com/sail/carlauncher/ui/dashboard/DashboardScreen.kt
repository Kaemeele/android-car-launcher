package com.sail.carlauncher.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.FastForward
import androidx.compose.material.icons.filled.FastRewind
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.draw.clip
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
import com.sail.carlauncher.calls.IncomingCallState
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
    callState: IncomingCallState = IncomingCallState(),
    onOpenWaze: () -> Unit,
    onOpenMaps: () -> Unit = {},
    onOpenYouTube: () -> Unit,
    onMediaPrevious: () -> Unit = {},
    onMediaPlay: () -> Unit = {},
    onMediaStop: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onVolumeDown: () -> Unit = {},
    onVolumeUp: () -> Unit = {},
    onAnswerOnCar: () -> Unit = {},
    onAnswerOnPhone: () -> Unit = {},
    onRejectCall: () -> Unit = {}
) {
    var showDiagnostics by remember { mutableStateOf(false) }

    if (showDiagnostics) {
        DiagnosticsScreen(
            obdData = obdData,
            onBack = { showDiagnostics = false }
        )
        return
    }

    val isInPreview = LocalInspectionMode.current
    var clockText by remember { mutableStateOf("00:08") }
    var dateText by remember { mutableStateOf("Mar, 01 Dic") }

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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                AnimatedVisibility(
                    visible = callState.isIncoming,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    IncomingCallCockpitBanner(
                        callState = callState,
                        onAnswerOnCar = onAnswerOnCar,
                        onAnswerOnPhone = onAnswerOnPhone,
                        onRejectCall = onRejectCall
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    OfflineVectorMap(
                        latitude = telemetry.latitude,
                        longitude = telemetry.longitude,
                        bearingDeg = telemetry.bearingDeg,
                        speedKmh = telemetry.speedKmh,
                        modifier = Modifier
                            .weight(0.50f)
                            .fillMaxHeight()
                    )

                    Column(
                        modifier = Modifier
                            .weight(0.50f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        OemCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.42f),
                            borderColor = if (telemetry.isSpeedLimitExceeded) OemColors.AlertRed else OemColors.SilverBorder
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 22.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    modifier = Modifier.weight(0.44f),
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = "CHEVROLET SAIL",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        letterSpacing = 1.4.sp,
                                        color = OemColors.RoyalGold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = clockText,
                                        fontSize = 48.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White,
                                        lineHeight = 50.sp
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = dateText,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = OemColors.Silver
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = "Rumbo ${telemetry.bearingDeg.toInt()}° • ${telemetry.altitudeMeters.toInt()} m",
                                        fontSize = 13.sp,
                                        color = OemColors.TextSecondary
                                    )
                                }

                                OemSpeedometer(
                                    speedKmh = telemetry.speedKmh,
                                    isLimitExceeded = telemetry.isSpeedLimitExceeded,
                                    modifier = Modifier
                                        .weight(0.56f)
                                        .fillMaxHeight()
                                )
                            }
                        }

                        OemCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.32f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "CONTROLES YOUTUBE / MEDIA",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.2.sp,
                                        color = OemColors.RoyalGold
                                    )
                                    Button(
                                        onClick = onOpenYouTube,
                                        modifier = Modifier.height(40.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = OemColors.SurfaceElevated),
                                        border = BorderStroke(1.dp, OemColors.SilverBorder),
                                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayCircle,
                                            contentDescription = null,
                                            tint = OemColors.AlertRed,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "Abrir YouTube",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    MediaActionIcon(
                                        icon = Icons.Default.FastRewind,
                                        containerColor = OemColors.SurfaceElevated,
                                        tint = OemColors.Silver,
                                        onClick = onMediaPrevious
                                    )
                                    MediaActionIcon(
                                        icon = Icons.Default.PlayArrow,
                                        containerColor = OemColors.RoyalBlue,
                                        tint = Color.White,
                                        onClick = onMediaPlay
                                    )
                                    MediaActionIcon(
                                        icon = Icons.Default.Stop,
                                        containerColor = OemColors.SurfaceElevated,
                                        tint = OemColors.AlertRed,
                                        onClick = onMediaStop
                                    )
                                    MediaActionIcon(
                                        icon = Icons.Default.FastForward,
                                        containerColor = OemColors.SurfaceElevated,
                                        tint = OemColors.Silver,
                                        onClick = onMediaNext
                                    )
                                    MediaActionIcon(
                                        icon = Icons.AutoMirrored.Filled.VolumeDown,
                                        containerColor = OemColors.SurfaceElevated,
                                        tint = OemColors.RoyalGold,
                                        onClick = onVolumeDown
                                    )
                                    MediaActionIcon(
                                        icon = Icons.AutoMirrored.Filled.VolumeUp,
                                        containerColor = OemColors.SurfaceElevated,
                                        tint = OemColors.RoyalGold,
                                        onClick = onVolumeUp
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.26f),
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
                                label = "OBD2 / Motor",
                                icon = Icons.Default.DirectionsCar,
                                containerColor = OemColors.Surface,
                                iconTint = OemColors.OkGreen,
                                onClick = { showDiagnostics = true },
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
}

@Composable
private fun MediaActionIcon(
    icon: ImageVector,
    containerColor: Color,
    tint: Color,
    onClick: () -> Unit
) {
    FilledIconButton(
        onClick = onClick,
        modifier = Modifier.size(60.dp),
        shape = RoundedCornerShape(14.dp),
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = containerColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(30.dp)
        )
    }
}

@Composable
private fun IncomingCallCockpitBanner(
    callState: IncomingCallState,
    onAnswerOnCar: () -> Unit,
    onAnswerOnPhone: () -> Unit,
    onRejectCall: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = OemColors.Surface,
        border = BorderStroke(1.5.dp, OemColors.RoyalGold)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(CircleShape)
                        .background(OemColors.RoyalBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneInTalk,
                        contentDescription = null,
                        tint = OemColors.RoyalGold,
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column {
                    Text(
                        text = "LLAMADA ENTRANTE • ${callState.sourceApp.uppercase()}",
                        color = OemColors.RoyalGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp
                    )
                    Text(
                        text = callState.callerName,
                        color = Color.White,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (callState.callerDetail.isNotBlank()) {
                        Text(
                            text = callState.callerDetail,
                            color = OemColors.Silver,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAnswerOnCar,
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OemColors.RoyalBlue),
                    border = BorderStroke(1.dp, OemColors.OkGreen),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = null,
                        tint = OemColors.OkGreen,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Auto (Manos Libres)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }

                Button(
                    onClick = onAnswerOnPhone,
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OemColors.SurfaceElevated),
                    border = BorderStroke(1.dp, OemColors.Silver),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = OemColors.Silver,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Teléfono",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White
                    )
                }

                Button(
                    onClick = onRejectCall,
                    modifier = Modifier.height(54.dp),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OemColors.AlertRed),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Colgar",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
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
private fun OemSpeedometer(
    speedKmh: Int,
    isLimitExceeded: Boolean,
    modifier: Modifier = Modifier
) {
    val maxSpeed = 180f
    val progress = (speedKmh / maxSpeed).coerceIn(0f, 1f)

    Box(
        modifier = modifier.padding(4.dp),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 11.dp.toPx()
            val diameter = (size.minDimension - strokeWidth * 2f).coerceAtLeast(40f)
            val topLeft = Offset(
                x = (size.width - diameter) / 2f,
                y = (size.height - diameter) / 2f + 6.dp.toPx()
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
                fontSize = 60.sp,
                fontWeight = FontWeight.Bold,
                color = if (isLimitExceeded) OemColors.AlertRed else Color.White,
                lineHeight = 62.sp
            )
            Text(
                text = "km/h",
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium,
                color = OemColors.RoyalGold
            )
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
        contentPadding = PaddingValues(10.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(30.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1
            )
        }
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
        onOpenYouTube = {}
    )
}

@Preview(widthDp = 1280, heightDp = 720, showBackground = true)
@Composable
fun IncomingCallPreview() {
    DashboardScreen(
        telemetry = TelemetryState(
            speedKmh = 72,
            bearingDeg = 180f,
            altitudeMeters = 570.0,
            latitude = -33.4489,
            longitude = -70.6693,
            isSpeedLimitExceeded = false
        ),
        obdData = ObdData(
            isConnected = true,
            batteryVoltage = 14.2f,
            coolantTempC = 90,
            dtcCodes = emptyList()
        ),
        callState = IncomingCallState(
            isIncoming = true,
            callerName = "Artoria Pendragon",
            callerDetail = "+56 9 8421 0912",
            sourceApp = "WhatsApp / HFP",
            isSimulated = true
        ),
        onOpenWaze = {},
        onOpenMaps = {},
        onOpenYouTube = {}
    )
}
