package com.sail.carlauncher.ui.dashboard

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.material.icons.filled.Usb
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.sail.carlauncher.calls.CallNotificationListener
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
    initialYouTubePanel: Boolean = false,
    onOpenWaze: () -> Unit,
    onOpenMaps: () -> Unit = {},
    onOpenYouTube: () -> Unit = {},
    onOpenUsbNetwork: () -> Unit = {},
    onMediaPrevious: () -> Unit = {},
    onMediaPlay: () -> Unit = {},
    onMediaStop: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onVolumeDown: () -> Unit = {},
    onVolumeUp: () -> Unit = {},
    onNavVolumeDown: () -> Unit = {},
    onNavVolumeUp: () -> Unit = {},
    onCycleBrightness: (Float) -> Unit = {},
    onAnswerOnCar: () -> Unit = {},
    onAnswerOnPhone: () -> Unit = {},
    onRejectCall: () -> Unit = {}
) {
    var showDiagnostics by remember { mutableStateOf(false) }
    var showYouTubePanel by remember { mutableStateOf(initialYouTubePanel) }
    var brightnessStep by remember { mutableIntStateOf(2) }

    if (showDiagnostics) {
        DiagnosticsScreen(
            obdData = obdData,
            onBack = { showDiagnostics = false }
        )
        return
    }

    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current
    var refreshKey by remember { mutableIntStateOf(0) }
    var clockText by remember { mutableStateOf("00:15") }
    var dateText by remember { mutableStateOf("Mar, 01 Dic") }
    var mediaTitle by remember {
        mutableStateOf(if (isInPreview) "Lofi Chill Drive • YouTube" else "Sin reproducción")
    }

    if (!isInPreview) {
        LaunchedEffect(refreshKey) {
            val timeFormat = SimpleDateFormat("HH:mm", Locale("es", "CL"))
            val dateFormat = SimpleDateFormat("EEE, dd MMM", Locale("es", "CL"))
            while (true) {
                val now = Date()
                clockText = timeFormat.format(now)
                dateText = dateFormat.format(now).replaceFirstChar { it.uppercase() }
                delay(15_000L)
            }
        }

        DisposableEffect(context, refreshKey) {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val listenerComponent = ComponentName(context, CallNotificationListener::class.java)

            fun updateTitle(controllers: List<MediaController>?) {
                val title = controllers?.firstOrNull()
                    ?.metadata
                    ?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }
                mediaTitle = title ?: "Sin reproducción"
            }

            val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
                updateTitle(controllers)
            }

            try {
                if (msm != null) {
                    updateTitle(msm.getActiveSessions(listenerComponent))
                    msm.addOnActiveSessionsChangedListener(listener, listenerComponent)
                }
            } catch (_: SecurityException) {
            }

            onDispose {
                try {
                    msm?.removeOnActiveSessionsChangedListener(listener)
                } catch (_: Exception) {
                }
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
                    .padding(16.dp),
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
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(0.70f)
                            .fillMaxHeight()
                    ) {
                        OfflineVectorMap(
                            latitude = telemetry.latitude,
                            longitude = telemetry.longitude,
                            bearingDeg = telemetry.bearingDeg,
                            speedKmh = telemetry.speedKmh,
                            modifier = Modifier.fillMaxSize()
                        )

                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = OemColors.Surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, OemColors.SilverBorder)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Navigation,
                                    contentDescription = null,
                                    tint = OemColors.RoyalGold,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "NAV",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OemColors.Silver
                                )
                                FilledIconButton(
                                    onClick = onNavVolumeDown,
                                    modifier = Modifier.size(36.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = OemColors.SurfaceElevated
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeDown,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                FilledIconButton(
                                    onClick = onNavVolumeUp,
                                    modifier = Modifier.size(36.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = OemColors.RoyalBlue
                                    )
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (showYouTubePanel) {
                        YouTubeWebViewPanel(
                            isInPreview = isInPreview,
                            onClose = { showYouTubePanel = false },
                            modifier = Modifier
                                .weight(0.30f)
                                .fillMaxHeight()
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .weight(0.30f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                        OemCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.30f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = clockText,
                                            fontSize = 38.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            lineHeight = 40.sp
                                        )
                                        Text(
                                            text = dateText,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = OemColors.Silver
                                        )
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = {
                                                brightnessStep = (brightnessStep + 1) % 3
                                                val level = when (brightnessStep) {
                                                    0 -> 0.25f
                                                    1 -> 0.60f
                                                    else -> 1.0f
                                                }
                                                onCycleBrightness(level)
                                            },
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = OemColors.SurfaceElevated),
                                            border = BorderStroke(1.dp, OemColors.SilverBorder),
                                            contentPadding = PaddingValues(horizontal = 10.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Brightness6,
                                                contentDescription = null,
                                                tint = OemColors.RoyalGold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Button(
                                            onClick = { showDiagnostics = true },
                                            modifier = Modifier.height(48.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = OemColors.SurfaceElevated),
                                            border = BorderStroke(1.dp, OemColors.RoyalGold),
                                            contentPadding = PaddingValues(horizontal = 12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DirectionsCar,
                                                contentDescription = null,
                                                tint = OemColors.OkGreen,
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text(
                                                text = "OBD2",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = "CHEVROLET SAIL • ${telemetry.bearingDeg.toInt()}°",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 1.sp,
                                    color = OemColors.RoyalGold
                                )
                            }
                        }

                        OemCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.48f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(14.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = "YOUTUBE / MEDIA",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = 1.1.sp,
                                        color = OemColors.RoyalGold
                                    )
                                    Button(
                                        onClick = { showYouTubePanel = true },
                                        modifier = Modifier.height(36.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = OemColors.SurfaceElevated),
                                        border = BorderStroke(1.dp, OemColors.SilverBorder),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.PlayCircle,
                                            contentDescription = null,
                                            tint = OemColors.AlertRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = "YouTube",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color.White
                                        )
                                    }
                                }

                                Text(
                                    text = mediaTitle,
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MediaActionButton(
                                            icon = Icons.Default.FastRewind,
                                            containerColor = OemColors.SurfaceElevated,
                                            tint = OemColors.Silver,
                                            onClick = onMediaPrevious,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MediaActionButton(
                                            icon = Icons.Default.PlayArrow,
                                            containerColor = OemColors.RoyalBlue,
                                            tint = Color.White,
                                            onClick = onMediaPlay,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MediaActionButton(
                                            icon = Icons.Default.FastForward,
                                            containerColor = OemColors.SurfaceElevated,
                                            tint = OemColors.Silver,
                                            onClick = onMediaNext,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        MediaActionButton(
                                            icon = Icons.AutoMirrored.Filled.VolumeDown,
                                            containerColor = OemColors.SurfaceElevated,
                                            tint = OemColors.RoyalGold,
                                            onClick = onVolumeDown,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MediaActionButton(
                                            icon = Icons.Default.Stop,
                                            containerColor = OemColors.SurfaceElevated,
                                            tint = OemColors.AlertRed,
                                            onClick = onMediaStop,
                                            modifier = Modifier.weight(1f)
                                        )
                                        MediaActionButton(
                                            icon = Icons.AutoMirrored.Filled.VolumeUp,
                                            containerColor = OemColors.SurfaceElevated,
                                            tint = OemColors.RoyalGold,
                                            onClick = onVolumeUp,
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.22f),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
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
                                label = "USB / RED",
                                icon = Icons.Default.Usb,
                                containerColor = OemColors.Surface,
                                iconTint = OemColors.Silver,
                                onClick = {
                                    refreshKey++
                                    onOpenUsbNetwork()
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
    }
}

@Composable
private fun YouTubeWebViewPanel(
    isInPreview: Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = OemColors.Surface,
        border = BorderStroke(1.dp, OemColors.RoyalGold)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(OemColors.SurfaceElevated)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.PlayCircle,
                        contentDescription = null,
                        tint = OemColors.AlertRed,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "YOUTUBE",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = OemColors.RoyalGold
                    )
                }

                Button(
                    onClick = onClose,
                    modifier = Modifier.height(40.dp),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OemColors.AlertRed),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Salir",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }

            if (isInPreview) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(OemColors.Background),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "YouTube WebView (30%)",
                        color = OemColors.Silver,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            } else {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.mediaPlaybackRequiresUserGesture = false
                            settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                            webViewClient = WebViewClient()
                            webChromeClient = WebChromeClient()
                            loadUrl("https://m.youtube.com")
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun MediaActionButton(
    icon: ImageVector,
    containerColor: Color,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    FilledIconButton(
        onClick = onClick,
        modifier = modifier.height(54.dp),
        shape = RoundedCornerShape(12.dp),
        colors = IconButtonDefaults.filledIconButtonColors(containerColor = containerColor)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(28.dp)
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
        contentPadding = PaddingValues(6.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = iconTint,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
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
fun YouTubePanelPreview() {
    DashboardScreen(
        telemetry = TelemetryState(
            speedKmh = 60,
            bearingDeg = 90f,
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
        initialYouTubePanel = true,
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
