package com.sail.carlauncher.ui.dashboard

import android.annotation.SuppressLint
import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sail.carlauncher.data.location.TelemetryState
import com.sail.carlauncher.data.obd.ObdData
import com.sail.carlauncher.ui.theme.CarTheme
import com.sail.carlauncher.ui.theme.SaberColors
import com.sail.carlauncher.voice.VoiceUiState

class MediaNotificationListener : NotificationListenerService()

data class MediaUiState(
    val title: String = "Sin reproducción",
    val artist: String = "Toca para abrir Spotify",
    val isPlaying: Boolean = false
)

@SuppressLint("DiscouragedApi")
@Composable
fun DashboardScreen(
    telemetry: TelemetryState,
    obdData: ObdData,
    voiceState: VoiceUiState,
    onVoiceClick: () -> Unit,
    onOpenWaze: () -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenSpotify: () -> Unit,
    onEnableSplitScreen: () -> Unit
) {
    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    var activeController by remember { mutableStateOf<MediaController?>(null) }
    var mediaState by remember {
        mutableStateOf(
            if (isInPreview) {
                MediaUiState(
                    title = "Excalibur - Fate/Zero OST",
                    artist = "Yuki Kajiura",
                    isPlaying = true
                )
            } else {
                MediaUiState()
            }
        )
    }

    val bgDrawableId = remember(context, isInPreview) {
        if (isInPreview) 0 else context.resources.getIdentifier("saber_bg", "drawable", context.packageName)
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
            mediaState = MediaUiState(
                title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "Sin reproducción",
                artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST) ?: "Toca para abrir Spotify",
                isPlaying = playback?.state == PlaybackState.STATE_PLAYING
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
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            SaberColors.MidnightDeep,
                            SaberColors.MidnightSurface,
                            SaberColors.MidnightDeep
                        )
                    )
                )
        ) {
            if (bgDrawableId != 0) {
                Image(
                    painter = painterResource(id = bgDrawableId),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.24f,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(18.dp),
                horizontalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.43f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SaberHudCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        outerBorderColor = if (telemetry.isSpeedLimitExceeded) {
                            SaberColors.AlertRed
                        } else {
                            SaberColors.MetallicSilver.copy(alpha = 0.75f)
                        },
                        innerBorderColor = if (telemetry.isSpeedLimitExceeded) {
                            SaberColors.RoyalGoldBright
                        } else {
                            SaberColors.RoyalGold.copy(alpha = 0.7f)
                        }
                    ) {
                        SaberSpeedometerArc(
                            speedKmh = telemetry.speedKmh,
                            bearingDeg = telemetry.bearingDeg,
                            altitudeMeters = telemetry.altitudeMeters,
                            isLimitExceeded = telemetry.isSpeedLimitExceeded,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                        )
                    }

                    SaberHudCard(
                        modifier = Modifier.fillMaxWidth(),
                        cornerSize = 14.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    tint = if (obdData.isConnected) SaberColors.RoyalGoldBright else SaberColors.TextSecondary,
                                    modifier = Modifier.size(30.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = if (obdData.isConnected) "OBD2 ACTIVO" else "OBD2 EN ESPERA",
                                        color = SaberColors.MetallicSilver,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.sp
                                    )
                                    Text(
                                        text = "DTC: ${obdData.dtcCodes.size}",
                                        color = if (obdData.dtcCodes.isEmpty()) SaberColors.TextSecondary else SaberColors.RoyalGoldBright,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(18.dp)) {
                                Text(
                                    text = "${obdData.batteryVoltage}V",
                                    color = SaberColors.RoyalGoldBright,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = "${obdData.coolantTempC}°C",
                                    color = if (obdData.coolantTempC > 102) SaberColors.AlertRed else SaberColors.EmeraldOk,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(0.57f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    SaberHudCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.46f)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "REPRODUCTOR",
                                    color = SaberColors.RoyalGold,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.5.sp
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = mediaState.title,
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = mediaState.artist,
                                    color = SaberColors.MetallicSilver,
                                    fontSize = 17.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(16.dp))
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                SaberMediaButton(
                                    onClick = { activeController?.transportControls?.skipToPrevious() },
                                    containerColor = SaberColors.MidnightElevated,
                                    borderColor = SaberColors.MetallicSilver.copy(alpha = 0.6f),
                                    size = 64.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipPrevious,
                                        contentDescription = null,
                                        tint = SaberColors.MetallicSilver,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                                SaberMediaButton(
                                    onClick = {
                                        val controls = activeController?.transportControls
                                        if (controls == null) {
                                            onOpenSpotify()
                                        } else if (mediaState.isPlaying) {
                                            controls.pause()
                                        } else {
                                            controls.play()
                                        }
                                    },
                                    containerColor = SaberColors.RoyalBlue,
                                    borderColor = SaberColors.RoyalGoldBright,
                                    size = 78.dp
                                ) {
                                    Icon(
                                        imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(42.dp)
                                    )
                                }
                                SaberMediaButton(
                                    onClick = { activeController?.transportControls?.skipToNext() },
                                    containerColor = SaberColors.MidnightElevated,
                                    borderColor = SaberColors.MetallicSilver.copy(alpha = 0.6f),
                                    size = 64.dp
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.SkipNext,
                                        contentDescription = null,
                                        tint = SaberColors.MetallicSilver,
                                        modifier = Modifier.size(34.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(0.54f),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = onOpenWaze,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    shape = CutCornerShape(16.dp),
                                    border = BorderStroke(1.5.dp, SaberColors.RoyalGold),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SaberColors.RoyalBlue
                                    )
                                ) {
                                    Icon(
                                        Icons.Default.Navigation,
                                        contentDescription = null,
                                        tint = SaberColors.RoyalGoldBright,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "WAZE",
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp
                                    )
                                }
                                Button(
                                    onClick = onOpenYouTube,
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    shape = CutCornerShape(16.dp),
                                    border = BorderStroke(1.5.dp, SaberColors.MetallicSilver.copy(alpha = 0.7f)),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = SaberColors.CrimsonYouTube
                                    )
                                ) {
                                    Icon(
                                        Icons.Default.PlayCircle,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(28.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        "YOUTUBE",
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.sp
                                    )
                                }
                            }
                            Button(
                                onClick = onEnableSplitScreen,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(0.85f),
                                shape = CutCornerShape(14.dp),
                                border = BorderStroke(1.2.dp, SaberColors.MetallicSilver.copy(alpha = 0.65f)),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SaberColors.MidnightElevated
                                )
                            ) {
                                Icon(
                                    Icons.Default.Splitscreen,
                                    contentDescription = null,
                                    tint = SaberColors.RoyalGoldBright,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    "WAZE + MEDIA (SPLIT SCREEN)",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.8.sp,
                                    color = SaberColors.MetallicSilver
                                )
                            }
                        }

                        SaberVoiceButton(
                            voiceState = voiceState,
                            onClick = onVoiceClick,
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(168.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SaberHudCard(
    modifier: Modifier = Modifier,
    cornerSize: Dp = 18.dp,
    outerBorderColor: Color = SaberColors.MetallicSilver.copy(alpha = 0.65f),
    innerBorderColor: Color = SaberColors.RoyalGold.copy(alpha = 0.65f),
    content: @Composable BoxScope.() -> Unit
) {
    val shape = CutCornerShape(cornerSize)
    Surface(
        modifier = modifier.clip(shape),
        shape = shape,
        color = SaberColors.MidnightSurface.copy(alpha = 0.88f),
        border = BorderStroke(1.5.dp, outerBorderColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
                .clip(CutCornerShape((cornerSize - 3.dp).coerceAtLeast(6.dp)))
        ) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = CutCornerShape((cornerSize - 3.dp).coerceAtLeast(6.dp)),
                color = Color.Transparent,
                border = BorderStroke(1.dp, innerBorderColor)
            ) {
                Box(modifier = Modifier.fillMaxSize(), content = content)
            }
        }
    }
}

@Composable
private fun SaberMediaButton(
    onClick: () -> Unit,
    containerColor: Color,
    borderColor: Color,
    size: Dp,
    content: @Composable () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = Modifier.size(size),
        shape = CutCornerShape(14.dp),
        border = BorderStroke(1.5.dp, borderColor),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        contentPadding = PaddingValues(0.dp)
    ) {
        content()
    }
}

@Composable
private fun SaberSpeedometerArc(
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
            val strokeWidth = 18.dp.toPx()
            val glowStrokeWidth = 28.dp.toPx()
            val diameter = size.minDimension - glowStrokeWidth
            val topLeft = Offset(
                x = (size.width - diameter) / 2f,
                y = (size.height - diameter) / 2f + 12.dp.toPx()
            )
            val arcSize = Size(diameter, diameter)

            drawArc(
                color = SaberColors.MidnightElevated,
                startAngle = 150f,
                sweepAngle = 240f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            if (progress > 0f) {
                val activeBrush = if (isLimitExceeded) {
                    Brush.sweepGradient(
                        colors = listOf(SaberColors.RoyalGoldBright, SaberColors.AlertRed, SaberColors.AlertRed)
                    )
                } else {
                    Brush.sweepGradient(
                        colors = listOf(SaberColors.RoyalBlueBright, SaberColors.RoyalGold, SaberColors.RoyalGoldBright)
                    )
                }

                drawArc(
                    color = if (isLimitExceeded) {
                        SaberColors.AlertRed.copy(alpha = 0.25f)
                    } else {
                        SaberColors.RoyalBlueBright.copy(alpha = 0.28f)
                    },
                    startAngle = 150f,
                    sweepAngle = 240f * progress,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = glowStrokeWidth, cap = StrokeCap.Round)
                )

                drawArc(
                    brush = activeBrush,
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
                fontSize = 86.sp,
                fontWeight = FontWeight.Black,
                color = if (isLimitExceeded) SaberColors.AlertRed else Color.White,
                lineHeight = 86.sp
            )
            Text(
                text = "KM/H",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = SaberColors.RoyalGold
            )
            Spacer(modifier = Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                Text(
                    text = "RUMBO ${bearingDeg.toInt()}°",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaberColors.MetallicSilver
                )
                Text(
                    text = "ALT ${altitudeMeters.toInt()} M",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = SaberColors.MetallicSilver
                )
            }
        }
    }
}

@Composable
private fun SaberVoiceButton(
    voiceState: VoiceUiState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isListening = voiceState is VoiceUiState.Listening
    val isSpeaking = voiceState is VoiceUiState.Speaking

    val infiniteTransition = rememberInfiniteTransition(label = "saberGlow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse
        ),
        label = "saberGlowAlpha"
    )

    val borderColor = when {
        isListening -> SaberColors.RoyalGoldBright
        isSpeaking -> SaberColors.EmeraldOk
        else -> SaberColors.RoyalGold
    }

    val containerColor = when {
        isListening -> SaberColors.RoyalBlueBright
        isSpeaking -> SaberColors.MidnightElevated
        else -> SaberColors.MidnightSurface
    }

    Button(
        onClick = onClick,
        modifier = modifier,
        shape = CutCornerShape(22.dp),
        border = BorderStroke(
            width = if (isListening) 2.5.dp else 1.8.dp,
            color = borderColor.copy(alpha = if (isListening) glowAlpha else 0.9f)
        ),
        colors = ButtonDefaults.buttonColors(containerColor = containerColor),
        contentPadding = PaddingValues(12.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Box(
                modifier = Modifier.size(74.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    if (isListening) {
                        drawCircle(
                            color = SaberColors.RoyalGoldBright.copy(alpha = glowAlpha * 0.35f),
                            radius = size.minDimension * 0.5f
                        )
                    }
                    val cx = size.width / 2f
                    val cy = size.height / 2f
                    val swordPath = Path().apply {
                        moveTo(cx, cy - size.height * 0.42f)
                        lineTo(cx + size.width * 0.08f, cy + size.height * 0.14f)
                        lineTo(cx + size.width * 0.24f, cy + size.height * 0.14f)
                        lineTo(cx + size.width * 0.24f, cy + size.height * 0.22f)
                        lineTo(cx + size.width * 0.06f, cy + size.height * 0.22f)
                        lineTo(cx + size.width * 0.05f, cy + size.height * 0.42f)
                        lineTo(cx - size.width * 0.05f, cy + size.height * 0.42f)
                        lineTo(cx - size.width * 0.06f, cy + size.height * 0.22f)
                        lineTo(cx - size.width * 0.24f, cy + size.height * 0.22f)
                        lineTo(cx - size.width * 0.24f, cy + size.height * 0.14f)
                        lineTo(cx - size.width * 0.08f, cy + size.height * 0.14f)
                        close()
                    }
                    drawPath(
                        path = swordPath,
                        color = if (isListening) SaberColors.RoyalGoldBright else SaberColors.MetallicSilver
                    )
                    drawPath(
                        path = swordPath,
                        color = SaberColors.RoyalGold,
                        style = Stroke(width = 2.dp.toPx())
                    )
                    val leftWing = Path().apply {
                        moveTo(cx - size.width * 0.12f, cy - size.height * 0.08f)
                        lineTo(cx - size.width * 0.42f, cy - size.height * 0.24f)
                        lineTo(cx - size.width * 0.28f, cy + size.height * 0.06f)
                        close()
                    }
                    val rightWing = Path().apply {
                        moveTo(cx + size.width * 0.12f, cy - size.height * 0.08f)
                        lineTo(cx + size.width * 0.42f, cy - size.height * 0.24f)
                        lineTo(cx + size.width * 0.28f, cy + size.height * 0.06f)
                        close()
                    }
                    drawPath(path = leftWing, color = SaberColors.RoyalGold)
                    drawPath(path = rightWing, color = SaberColors.RoyalGold)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = when {
                    isListening -> "ESCUCHANDO"
                    isSpeaking -> "RESPONDIENDO"
                    else -> "SABER VOZ"
                },
                fontSize = 14.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.2.sp,
                color = if (isListening) SaberColors.RoyalGoldBright else SaberColors.MetallicSilver
            )
        }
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
        onOpenYouTube = {},
        onOpenSpotify = {},
        onEnableSplitScreen = {}
    )
}
