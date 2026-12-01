package com.sail.carlauncher.ui.dashboard

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.service.notification.NotificationListenerService
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Splitscreen
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sail.carlauncher.data.location.TelemetryState
import com.sail.carlauncher.data.obd.ObdData
import com.sail.carlauncher.voice.VoiceUiState

class MediaNotificationListener : NotificationListenerService()

data class MediaUiState(
    val title: String = "Sin reproducción",
    val artist: String = "Toca para abrir Spotify",
    val isPlaying: Boolean = false
)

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
    var activeController by remember { mutableStateOf<MediaController?>(null) }
    var mediaState by remember { mutableStateOf(MediaUiState()) }

    DisposableEffect(context) {
        val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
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
            updateFromControllers(msm.getActiveSessions(listenerComponent))
            msm.addOnActiveSessionsChangedListener(sessionListener, listenerComponent)
        } catch (_: SecurityException) {
        }

        onDispose {
            try {
                msm.removeOnActiveSessionsChangedListener(sessionListener)
            } catch (_: Exception) {
            }
        }
    }

    val backgroundColor = Color(0xFF0E1117)
    val cardColor = Color(0xFF181D26)
    val accentBlue = Color(0xFF3B82F6)
    val speedColor = if (telemetry.isSpeedLimitExceeded) Color(0xFFEF4444) else Color(0xFFF8FAFC)

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .background(backgroundColor),
        color = backgroundColor
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(20.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .weight(0.42f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = "${telemetry.speedKmh}",
                            fontSize = 96.sp,
                            fontWeight = FontWeight.Black,
                            color = speedColor,
                            lineHeight = 96.sp
                        )
                        Text(
                            text = "km/h",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFF94A3B8)
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            Text(
                                text = "Rumbo: ${telemetry.bearingDeg.toInt()}°",
                                fontSize = 18.sp,
                                color = Color(0xFFCBD5E1)
                            )
                            Text(
                                text = "Alt: ${telemetry.altitudeMeters.toInt()} m",
                                fontSize = 18.sp,
                                color = Color(0xFFCBD5E1)
                            )
                        }
                    }
                }

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = if (obdData.isConnected) Color(0xFF22C55E) else Color(0xFF64748B),
                                modifier = Modifier.size(32.dp)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = if (obdData.isConnected) "OBD2 Conectado" else "OBD2 Desconectado",
                                    color = Color.White,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "DTC: ${obdData.dtcCodes.size}",
                                    color = if (obdData.dtcCodes.isEmpty()) Color(0xFF94A3B8) else Color(0xFFF59E0B),
                                    fontSize = 14.sp
                                )
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(
                                text = "${obdData.batteryVoltage}V",
                                color = Color(0xFF38BDF8),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${obdData.coolantTempC}°C",
                                color = if (obdData.coolantTempC > 102) Color(0xFFEF4444) else Color(0xFF4ADE80),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .weight(0.58f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.5f),
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = cardColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = mediaState.title,
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = mediaState.artist,
                                color = Color(0xFF94A3B8),
                                fontSize = 18.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledIconButton(
                                onClick = { activeController?.transportControls?.skipToPrevious() },
                                modifier = Modifier.size(64.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = Color(0xFF283040)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                            FilledIconButton(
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
                                modifier = Modifier.size(76.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = accentBlue
                                )
                            ) {
                                Icon(
                                    imageVector = if (mediaState.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(42.dp)
                                )
                            }
                            FilledIconButton(
                                onClick = { activeController?.transportControls?.skipToNext() },
                                modifier = Modifier.size(64.dp),
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = Color(0xFF283040)
                                )
                            ) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(34.dp)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.5f),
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
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0EA5E9))
                            ) {
                                Icon(Icons.Default.Navigation, contentDescription = null, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Waze", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = onOpenYouTube,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(),
                                shape = RoundedCornerShape(20.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                            ) {
                                Icon(Icons.Default.PlayCircle, contentDescription = null, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("YouTube", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Button(
                            onClick = onEnableSplitScreen,
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.85f),
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155))
                        ) {
                            Icon(Icons.Default.Splitscreen, contentDescription = null, modifier = Modifier.size(26.dp))
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("Waze + Media (Split Screen)", fontSize = 18.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    val micColor = when (voiceState) {
                        is VoiceUiState.Listening -> Color(0xFFEF4444)
                        is VoiceUiState.Speaking -> Color(0xFF22C55E)
                        else -> accentBlue
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(150.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Button(
                            onClick = onVoiceClick,
                            modifier = Modifier.size(136.dp),
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(containerColor = micColor)
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(
                                    imageVector = Icons.Default.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(48.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = if (voiceState is VoiceUiState.Listening) "Escuchando" else "Voz",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
