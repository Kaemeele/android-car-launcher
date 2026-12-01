package com.sail.carlauncher.ui.dashboard

import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import com.sail.carlauncher.voice.VoiceUiState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MediaNotificationListener : NotificationListenerService()

data class MediaUiState(
    val title: String = "Sin reproducción",
    val artist: String = "YouTube / Bluetooth Audio",
    val isPlaying: Boolean = false,
    val artwork: Bitmap? = null
)

@Composable
fun DashboardScreen(
    telemetry: TelemetryState,
    obdData: ObdData,
    voiceState: VoiceUiState,
    onVoiceClick: () -> Unit,
    onOpenWaze: () -> Unit,
    onOpenMaps: () -> Unit = {},
    onOpenYouTube: () -> Unit,
    onEnableSplitScreen: () -> Unit,
    onOpenBluetoothPhone: () -> Unit = {},
    onToggleBrightness: (Boolean) -> Unit = {}
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current

    var activeController by remember { mutableStateOf<MediaController?>(null) }
    var isDayBrightness by remember { mutableStateOf(true) }
    var mediaState by remember {
        mutableStateOf(
            if (isInPreview) {
                MediaUiState(
                    title = "Midnight Drive Mix",
                    artist = "YouTube Music",
                    isPlaying = true
                )
            } else {
                MediaUiState()
            }
        )
    }

    var clockText by remember { mutableStateOf("23:35") }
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

    DisposableEffect(context, isInPreview) {
        if (isInPreview) {
            return@DisposableEffect onDispose { }
        }
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
        val listenerComponent = ComponentName(context, MediaNotificationListener::class.java)

        fun updateFromControllers(controllers: List<MediaController>?) {
            val controller = controllers?.firstOrNull()
            activeController = controller
            val meta = controller?.metadata
            val playback = controller?.playbackState
            val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
            mediaState = MediaUiState(
                title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Sin reproducción",
                artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "YouTube / Bluetooth Audio",
                isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
                artwork = art
            )
        }

        val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            updateFromControllers(controllers)
        }

        try {
            if (msm != null) {
                updateFromControllers(msm.getActiveSessions(listenerComponent))
                msm.addOnActiveSessionsChangedListener(sessionListener, listenerComponent)
            }
        } catch (_: SecurityException) {
        }

        onDispose {
            try {
                msm?.removeOnActiveSessionsChangedListener(sessionListener)
            } catch (_: Exception) {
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
                    OemCard(
                        modifier = Modifier.fillMaxWidth()
                    ) {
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
                    OemCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.42f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(18.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(92.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(OemColors.SurfaceElevated),
                                contentAlignment = Alignment.Center
                            ) {
                                val artwork = mediaState.artwork
                                if (artwork != null) {
                                    Image(
                                        bitmap = artwork.asImageBitmap(),
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Default.MusicNote,
                                        contentDescription = null,
                                        tint = OemColors.RoyalGold,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "MULTIMEDIA",
                                    color = OemColors.RoyalGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.2.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = mediaState.title,
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = mediaState.artist,
                                    color = OemColors.TextSecondary,
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FilledIconButton(
                                    onClick = { activeController?.transportControls?.skipToPrevious() },
                                    modifier = Modifier.size(58.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = OemColors.SurfaceElevated
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipPrevious,
                                        contentDescription = null,
                                        tint = OemColors.Silver,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                                FilledIconButton(
                                    onClick = {
                                        val controls = activeController?.transportControls
                                        if (controls == null) {
                                            onOpenYouTube()
                                        } else if (mediaState.isPlaying) {
                                            controls.pause()
                                        } else {
                                            controls.play()
                                        }
                                    },
                                    modifier = Modifier.size(70.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = OemColors.RoyalBlue
                                    )
                                ) {
                                    Icon(
                                        imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                                FilledIconButton(
                                    onClick = { activeController?.transportControls?.skipToNext() },
                                    modifier = Modifier.size(58.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = OemColors.SurfaceElevated
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = null,
                                        tint = OemColors.Silver,
                                        modifier = Modifier.size(32.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.38f),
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
                            label = "Maps",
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
                        OemVoiceButton(
                            voiceState = voiceState,
                            onClick = onVoiceClick,
                            modifier = Modifier
                                .weight(1.1f)
                                .fillMaxHeight()
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.20f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        OemBottomBarButton(
                            label = "Dividida (Waze + YT)",
                            icon = Icons.Default.Splitscreen,
                            onClick = onEnableSplitScreen,
                            modifier = Modifier
                                .weight(1.3f)
                                .fillMaxHeight()
                        )
                        OemBottomBarButton(
                            label = "Teléfono / BT",
                            icon = Icons.Default.Bluetooth,
                            onClick = onOpenBluetoothPhone,
                            modifier = Modifier
                                .weight(1f)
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
                                .weight(0.9f)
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(34.dp)
            )
            Spacer(modifier = Modifier.height(8.dp))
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
private fun OemVoiceButton(
    voiceState: VoiceUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = voiceState is VoiceUiState.Listening
    val isSpeaking = voiceState is VoiceUiState.Speaking

    val containerColor = when {
        isListening -> OemColors.RoyalBlue
        isSpeaking -> OemColors.SurfaceElevated
        else -> OemColors.Surface
    }
    val borderColor = if (isListening) OemColors.RoyalGold else OemColors.SilverBorder

    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(if (isListening) 1.5.dp else 1.dp, borderColor),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(if (isListening) OemColors.RoyalGold else OemColors.RoyalBlue),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Mic,
                    contentDescription = null,
                    tint = if (isListening) OemColors.Background else Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = when {
                    isListening -> "Escuchando"
                    isSpeaking -> "Hablando"
                    else -> "Asistente"
                },
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (isListening) OemColors.RoyalGold else Color.White,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun OemBottomBarButton(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, OemColors.SilverBorder),
        colors = ButtonDefaults.buttonColors(containerColor = OemColors.Surface),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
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
            speedKmh = 84,
            bearingDeg = 215f,
            altitudeMeters = 570.0,
            isSpeedLimitExceeded = false
        ),
        obdData = ObdData(
            isConnected = true,
            batteryVoltage = 14.1f,
            coolantTempC = 89,
            dtcCodes = emptyList()
        ),
        voiceState = VoiceUiState.Idle,
        onVoiceClick = {},
        onOpenWaze = {},
        onOpenMaps = {},
        onOpenYouTube = {},
        onEnableSplitScreen = {},
        onOpenBluetoothPhone = {},
        onToggleBrightness = {}
    )
}
