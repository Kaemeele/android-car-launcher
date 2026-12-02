package com.sail.carlauncher.ui.dashboard

import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sail.carlauncher.calls.CallNotificationListener
import com.sail.carlauncher.calls.IncomingCallState
import com.sail.carlauncher.data.location.TelemetryState
import com.sail.carlauncher.data.obd.BluetoothDeviceItem
import com.sail.carlauncher.data.obd.ObdData
import com.sail.carlauncher.radio.NativeRadioLauncher
import com.sail.carlauncher.ui.theme.CarTheme
import com.sail.carlauncher.ui.theme.OemColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class InstalledAppItem(
    val label: String,
    val packageName: String
)

@Composable
fun DashboardScreen(
    telemetry: TelemetryState,
    obdData: ObdData,
    pairedDevices: List<BluetoothDeviceItem> = emptyList(),
    selectedObdMac: String? = null,
    callState: IncomingCallState = IncomingCallState(),
    onOpenWaze: () -> Unit,
    onOpenMaps: () -> Unit = {},
    onOpenYouTube: () -> Unit,
    onOpenUsbNetwork: () -> Unit = {},
    onMediaPrevious: () -> Unit = {},
    onMediaPlayPause: () -> Unit = {},
    onMediaNext: () -> Unit = {},
    onToggleBrightness: (Boolean) -> Unit = {},
    onOpenAppPermissions: () -> Unit = {},
    onOpenNotificationAccess: () -> Unit = {},
    onOpenWriteSettings: () -> Unit = {},
    onRefreshPairedDevices: () -> Unit = {},
    onSelectObdMac: (String?) -> Unit = {},
    onRetryObd: () -> Unit = {},
    onAnswerOnCar: () -> Unit = {},
    onAnswerOnPhone: () -> Unit = {},
    onRejectCall: () -> Unit = {}
) {
    var showDiagnostics by remember { mutableStateOf(false) }

    if (showDiagnostics) {
        DiagnosticsScreen(
            obdData = obdData,
            pairedDevices = pairedDevices,
            selectedObdMac = selectedObdMac,
            onBack = { showDiagnostics = false },
            onOpenAppPermissions = onOpenAppPermissions,
            onOpenNotificationAccess = onOpenNotificationAccess,
            onOpenWriteSettings = onOpenWriteSettings,
            onRefreshPairedDevices = onRefreshPairedDevices,
            onSelectObdMac = onSelectObdMac,
            onRetryObd = onRetryObd
        )
        return
    }

    val context = LocalContext.current
    val isInPreview = LocalInspectionMode.current

    var isRadioAvailable by remember { mutableStateOf(isInPreview) }
    var isDayBrightness by remember { mutableStateOf(true) }
    var isTachyonEnabled by remember { mutableStateOf(true) }
    var isOfflineMapVisible by remember { mutableStateOf(true) }
    var showAppDrawer by remember { mutableStateOf(false) }
    var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }

    var clockText by remember { mutableStateOf("23:45") }
    var dateText by remember { mutableStateOf("Mar, 01 Dic") }
    var mediaTitle by remember {
        mutableStateOf(if (isInPreview) "Midnight Drive Mix" else "Sin reproducción")
    }
    var mediaArtist by remember {
        mutableStateOf(if (isInPreview) "YouTube Music" else "Audio del vehículo")
    }
    var isMediaPlaying by remember { mutableStateOf(isInPreview) }

    if (!isInPreview) {
        LaunchedEffect(Unit) {
            isRadioAvailable = withContext(Dispatchers.IO) {
                NativeRadioLauncher.isRadioAvailable(context)
            }
        }

        LaunchedEffect(showAppDrawer) {
            if (showAppDrawer && installedApps.isEmpty()) {
                installedApps = withContext(Dispatchers.IO) {
                    loadInstalledApps(context)
                }
            }
        }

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

        DisposableEffect(context) {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as? MediaSessionManager
            val listenerComponent = ComponentName(context, CallNotificationListener::class.java)

            fun updateMedia(controllers: List<MediaController>?) {
                val controller = controllers?.firstOrNull()
                val meta = controller?.metadata
                val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }
                val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
                    ?.takeIf { it.isNotBlank() }
                mediaTitle = title ?: "Sin reproducción"
                mediaArtist = artist ?: "Audio del vehículo"
                isMediaPlaying = controller?.playbackState?.state == PlaybackState.STATE_PLAYING
            }

            val listener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
                updateMedia(controllers)
            }

            try {
                if (msm != null) {
                    updateMedia(msm.getActiveSessions(listenerComponent))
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
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isSplitScreen = maxWidth < 820.dp

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isSplitScreen) 10.dp else 14.dp),
                    verticalArrangement = Arrangement.spacedBy(if (isSplitScreen) 8.dp else 12.dp)
                ) {
                    AnimatedVisibility(
                        visible = callState.isIncoming,
                        enter = expandVertically(),
                        exit = shrinkVertically()
                    ) {
                        IncomingCallCockpitBanner(
                            callState = callState,
                            isCompact = isSplitScreen,
                            onAnswerOnCar = onAnswerOnCar,
                            onAnswerOnPhone = onAnswerOnPhone,
                            onRejectCall = onRejectCall
                        )
                    }

                    TopStatusBar(
                        clockText = clockText,
                        dateText = dateText,
                        obdData = obdData,
                        isSplitScreen = isSplitScreen,
                        isDayBrightness = isDayBrightness,
                        isTachyonEnabled = isTachyonEnabled,
                        showBackToMain = !isOfflineMapVisible || showAppDrawer,
                        onBackToMain = {
                            showAppDrawer = false
                            isOfflineMapVisible = true
                        },
                        onToggleBrightness = {
                            isDayBrightness = !isDayBrightness
                            onToggleBrightness(isDayBrightness)
                        },
                        onToggleTachyon = { isTachyonEnabled = !isTachyonEnabled },
                        onOpenDiagnostics = { showDiagnostics = true },
                        onOpenSettings = onOpenUsbNetwork
                    )

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                    ) {
                        if (isSplitScreen) {
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                TelemetryMainCard(
                                    telemetry = telemetry,
                                    obdData = obdData,
                                    isCompact = true,
                                    onOpenDiagnostics = { showDiagnostics = true },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(0.50f)
                                )
                                MediaPlayerCard(
                                    title = mediaTitle,
                                    artist = mediaArtist,
                                    isPlaying = isMediaPlaying,
                                    isCompact = true,
                                    onPrevious = onMediaPrevious,
                                    onPlayPause = onMediaPlayPause,
                                    onNext = onMediaNext,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(0.50f)
                                )
                            }
                        } else if (isOfflineMapVisible) {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(0.54f)
                                        .fillMaxHeight()
                                ) {
                                    OfflineVectorMap(
                                        latitude = telemetry.latitude,
                                        longitude = telemetry.longitude,
                                        bearingDeg = telemetry.bearingDeg,
                                        speedKmh = telemetry.speedKmh,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (isTachyonEnabled) {
                                        TachyonCompanion(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(start = 6.dp, bottom = 6.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(0.46f)
                                        .fillMaxHeight(),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    TelemetryMainCard(
                                        telemetry = telemetry,
                                        obdData = obdData,
                                        isCompact = false,
                                        onOpenDiagnostics = { showDiagnostics = true },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(0.52f)
                                    )
                                    MediaPlayerCard(
                                        title = mediaTitle,
                                        artist = mediaArtist,
                                        isPlaying = isMediaPlaying,
                                        isCompact = false,
                                        onPrevious = onMediaPrevious,
                                        onPlayPause = onMediaPlayPause,
                                        onNext = onMediaNext,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(0.48f)
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxSize(),
                                horizontalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                MediaPlayerCard(
                                    title = mediaTitle,
                                    artist = mediaArtist,
                                    isPlaying = isMediaPlaying,
                                    isCompact = false,
                                    onPrevious = onMediaPrevious,
                                    onPlayPause = onMediaPlayPause,
                                    onNext = onMediaNext,
                                    modifier = Modifier
                                        .weight(0.54f)
                                        .fillMaxHeight()
                                )
                                TelemetryMainCard(
                                    telemetry = telemetry,
                                    obdData = obdData,
                                    isCompact = false,
                                    onOpenDiagnostics = { showDiagnostics = true },
                                    modifier = Modifier
                                        .weight(0.46f)
                                        .fillMaxHeight()
                                )
                            }
                            if (isTachyonEnabled) {
                                TachyonCompanion(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(start = 6.dp, bottom = 6.dp)
                                )
                            }
                        }
                    }

                    BottomDockBar(
                        isSplitScreen = isSplitScreen,
                        isRadioAvailable = isRadioAvailable,
                        onOpenWaze = {
                            isOfflineMapVisible = false
                            if (isInPreview) onOpenWaze() else launchAppCleanly(context, "com.waze")
                        },
                        onOpenMaps = {
                            isOfflineMapVisible = false
                            if (isInPreview) onOpenMaps() else launchAppCleanly(context, "com.google.android.apps.maps")
                        },
                        onOpenRadio = {
                            if (!isInPreview) NativeRadioLauncher.openRadio(context)
                        },
                        onOpenYouTube = onOpenYouTube,
                        onOpenAppDrawer = { showAppDrawer = true }
                    )
                }

                if (showAppDrawer) {
                    AppDrawerDialog(
                        apps = installedApps,
                        onLaunchApp = { pkg ->
                            showAppDrawer = false
                            launchAppCleanly(context, pkg)
                        },
                        onDismiss = { showAppDrawer = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun TopStatusBar(
    clockText: String,
    dateText: String,
    obdData: ObdData,
    isSplitScreen: Boolean,
    isDayBrightness: Boolean,
    isTachyonEnabled: Boolean,
    showBackToMain: Boolean,
    onBackToMain: () -> Unit,
    onToggleBrightness: () -> Unit,
    onToggleTachyon: () -> Unit,
    onOpenDiagnostics: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val connected = obdData.isConnected && !obdData.isSimulated
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = OemColors.Surface,
        border = BorderStroke(1.dp, OemColors.SilverBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (showBackToMain) {
                    Button(
                        onClick = onBackToMain,
                        modifier = Modifier.height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = OemColors.RoyalBlue),
                        border = BorderStroke(1.dp, OemColors.RoyalGold),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Volver",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Text(
                    text = clockText,
                    fontSize = if (isSplitScreen) 28.sp else 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    maxLines = 1,
                    softWrap = false
                )
                Column {
                    Text(
                        text = dateText,
                        fontSize = if (isSplitScreen) 12.sp else 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = OemColors.Silver,
                        maxLines = 1,
                        softWrap = false
                    )
                    if (!isSplitScreen) {
                        Text(
                            text = "CHEVROLET SAIL 2024",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.sp,
                            color = OemColors.RoyalGold,
                            maxLines = 1
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    modifier = Modifier.clickable(onClick = onOpenDiagnostics),
                    shape = RoundedCornerShape(12.dp),
                    color = OemColors.SurfaceElevated,
                    border = BorderStroke(1.dp, if (connected) OemColors.OkGreen else OemColors.RoyalGold)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.DirectionsCar,
                            contentDescription = null,
                            tint = if (connected) OemColors.OkGreen else OemColors.RoyalGold,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (connected) {
                                "${obdData.batteryVoltage}V • ${obdData.coolantTempC}°C"
                            } else {
                                "OBD2"
                            },
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                if (!isSplitScreen) {
                    Surface(
                        modifier = Modifier.clickable(onClick = onToggleTachyon),
                        shape = RoundedCornerShape(12.dp),
                        color = OemColors.SurfaceElevated,
                        border = BorderStroke(
                            1.dp,
                            if (isTachyonEnabled) OemColors.RoyalGold else OemColors.SilverBorder
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Pets,
                                contentDescription = null,
                                tint = if (isTachyonEnabled) OemColors.RoyalGold else OemColors.TextSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isTachyonEnabled) "Tachyon ON" else "Tachyon OFF",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isTachyonEnabled) Color.White else OemColors.TextSecondary,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                FilledIconButton(
                    onClick = onToggleBrightness,
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = OemColors.SurfaceElevated)
                ) {
                    Icon(
                        imageVector = if (isDayBrightness) Icons.Default.Brightness7 else Icons.Default.Brightness4,
                        contentDescription = null,
                        tint = OemColors.RoyalGold,
                        modifier = Modifier.size(20.dp)
                    )
                }

                FilledIconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(40.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = IconButtonDefaults.filledIconButtonColors(containerColor = OemColors.SurfaceElevated)
                ) {
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = null,
                        tint = OemColors.Silver,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MediaPlayerCard(
    title: String,
    artist: String,
    isPlaying: Boolean,
    isCompact: Boolean,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = OemColors.Surface,
        border = BorderStroke(1.dp, OemColors.SilverBorder)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            OemColors.SurfaceElevated.copy(alpha = 0.45f),
                            OemColors.Surface
                        )
                    )
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(
                        horizontal = if (isCompact) 14.dp else 20.dp,
                        vertical = if (isCompact) 10.dp else 16.dp
                    ),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 14.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(if (isCompact) 42.dp else 56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(OemColors.SurfaceElevated),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = OemColors.RoyalGold,
                            modifier = Modifier.size(if (isCompact) 22.dp else 30.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "MULTIMEDIA",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.2.sp,
                            color = OemColors.RoyalGold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = title,
                            fontSize = if (isCompact) 16.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = artist,
                            fontSize = if (isCompact) 12.sp else 14.sp,
                            color = OemColors.Silver,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledIconButton(
                        onClick = onPrevious,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isCompact) 46.dp else 58.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = OemColors.SurfaceElevated)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipPrevious,
                            contentDescription = null,
                            tint = OemColors.Silver,
                            modifier = Modifier.size(if (isCompact) 28.dp else 32.dp)
                        )
                    }

                    FilledIconButton(
                        onClick = onPlayPause,
                        modifier = Modifier
                            .weight(1.3f)
                            .height(if (isCompact) 46.dp else 58.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = OemColors.RoyalBlue)
                    ) {
                        Icon(
                            imageVector = if (isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(if (isCompact) 30.dp else 36.dp)
                        )
                    }

                    FilledIconButton(
                        onClick = onNext,
                        modifier = Modifier
                            .weight(1f)
                            .height(if (isCompact) 46.dp else 58.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = IconButtonDefaults.filledIconButtonColors(containerColor = OemColors.SurfaceElevated)
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = null,
                            tint = OemColors.Silver,
                            modifier = Modifier.size(if (isCompact) 28.dp else 32.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryMainCard(
    telemetry: TelemetryState,
    obdData: ObdData,
    isCompact: Boolean,
    onOpenDiagnostics: () -> Unit,
    modifier: Modifier = Modifier
) {
    val connected = obdData.isConnected && !obdData.isSimulated
    val speedProgress = (telemetry.speedKmh / 160f).coerceIn(0f, 1f)
    Surface(
        modifier = modifier.clickable(onClick = onOpenDiagnostics),
        shape = RoundedCornerShape(16.dp),
        color = OemColors.Surface,
        border = BorderStroke(
            1.dp,
            if (telemetry.isSpeedLimitExceeded) OemColors.AlertRed else OemColors.SilverBorder
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    horizontal = if (isCompact) 14.dp else 20.dp,
                    vertical = if (isCompact) 10.dp else 16.dp
                ),
            verticalArrangement = Arrangement.SpaceEvenly
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Speed,
                        contentDescription = null,
                        tint = OemColors.RoyalGold,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "TELEMETRÍA EN VIVO",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.2.sp,
                        color = OemColors.RoyalGold
                    )
                }
                Text(
                    text = "Rumbo ${telemetry.bearingDeg.toInt()}°",
                    fontSize = 12.sp,
                    color = OemColors.TextSecondary
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = "${telemetry.speedKmh}",
                        fontSize = if (isCompact) 42.sp else 58.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (telemetry.isSpeedLimitExceeded) OemColors.AlertRed else Color.White,
                        maxLines = 1,
                        modifier = Modifier.alignByBaseline()
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "km/h",
                        fontSize = if (isCompact) 16.sp else 20.sp,
                        fontWeight = FontWeight.Medium,
                        color = OemColors.RoyalGold,
                        modifier = Modifier.alignByBaseline()
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { speedProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (telemetry.isSpeedLimitExceeded) OemColors.AlertRed else OemColors.RoyalBlue,
                    trackColor = OemColors.SurfaceElevated
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniTelemetryPill(
                    icon = Icons.Default.BatteryChargingFull,
                    label = "Batería",
                    value = if (connected) "${obdData.batteryVoltage}V" else "--",
                    valueColor = if (connected) OemColors.RoyalGold else OemColors.TextSecondary,
                    isCompact = isCompact,
                    modifier = Modifier.weight(1f)
                )
                MiniTelemetryPill(
                    icon = Icons.Default.Thermostat,
                    label = "Refrigerante",
                    value = if (connected) "${obdData.coolantTempC}°C" else "--",
                    valueColor = if (!connected) OemColors.TextSecondary else if (obdData.coolantTempC > 102) OemColors.AlertRed else OemColors.OkGreen,
                    isCompact = isCompact,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun MiniTelemetryPill(
    icon: ImageVector,
    label: String,
    value: String,
    valueColor: Color,
    isCompact: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = OemColors.SurfaceElevated,
        border = BorderStroke(1.dp, OemColors.SilverBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = if (isCompact) 10.dp else 12.dp,
                    vertical = if (isCompact) 7.dp else 9.dp
                ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = OemColors.Silver,
                    modifier = Modifier.size(if (isCompact) 15.dp else 17.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = label,
                    fontSize = if (isCompact) 11.sp else 12.sp,
                    color = OemColors.TextSecondary,
                    maxLines = 1
                )
            }
            Text(
                text = value,
                fontSize = if (isCompact) 14.sp else 15.sp,
                fontWeight = FontWeight.Bold,
                color = valueColor,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BottomDockBar(
    isSplitScreen: Boolean,
    isRadioAvailable: Boolean,
    onOpenWaze: () -> Unit,
    onOpenMaps: () -> Unit,
    onOpenRadio: () -> Unit,
    onOpenYouTube: () -> Unit,
    onOpenAppDrawer: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (isSplitScreen) 64.dp else 82.dp),
        horizontalArrangement = Arrangement.spacedBy(if (isSplitScreen) 8.dp else 10.dp)
    ) {
        DockAppButton(
            label = "Waze",
            icon = Icons.Default.Navigation,
            containerColor = OemColors.RoyalBlue,
            iconTint = Color.White,
            onClick = onOpenWaze,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        DockAppButton(
            label = "Maps",
            icon = Icons.Default.Map,
            containerColor = OemColors.Surface,
            iconTint = OemColors.RoyalGold,
            onClick = onOpenMaps,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        DockAppButton(
            label = "Radio FM",
            icon = Icons.Default.Radio,
            containerColor = OemColors.Surface,
            iconTint = if (isRadioAvailable) OemColors.RoyalGold else OemColors.TextSecondary,
            enabled = isRadioAvailable,
            onClick = onOpenRadio,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        DockAppButton(
            label = "YouTube",
            icon = Icons.Default.PlayCircle,
            containerColor = OemColors.Surface,
            iconTint = OemColors.AlertRed,
            onClick = onOpenYouTube,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
        DockAppButton(
            label = "Apps",
            icon = Icons.Default.Apps,
            containerColor = OemColors.SurfaceElevated,
            iconTint = OemColors.Silver,
            onClick = onOpenAppDrawer,
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
        )
    }
}

@Composable
private fun DockAppButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    iconTint: Color,
    enabled: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (enabled) OemColors.SilverBorder else OemColors.SurfaceElevated),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            disabledContainerColor = OemColors.Background,
            disabledContentColor = OemColors.TextSecondary
        ),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) iconTint else OemColors.TextSecondary,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) Color.White else OemColors.TextSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AppDrawerDialog(
    apps: List<InstalledAppItem>,
    onLaunchApp: (String) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OemColors.Surface,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Aplicaciones",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp
                )
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OemColors.RoyalBlue),
                    border = BorderStroke(1.dp, OemColors.RoyalGold),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Volver",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        text = {
            if (apps.isEmpty()) {
                Text(
                    text = "Cargando aplicaciones...",
                    color = OemColors.TextSecondary,
                    fontSize = 14.sp
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 140.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 360.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(apps) { app ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunchApp(app.packageName) },
                            shape = RoundedCornerShape(12.dp),
                            color = OemColors.Background,
                            border = BorderStroke(1.dp, OemColors.SilverBorder)
                        ) {
                            Text(
                                text = app.label,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 14.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun IncomingCallCockpitBanner(
    callState: IncomingCallState,
    isCompact: Boolean,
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
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(OemColors.RoyalBlue),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneInTalk,
                        contentDescription = null,
                        tint = OemColors.RoyalGold,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = "LLAMADA ENTRANTE • ${callState.sourceApp.uppercase()}",
                        color = OemColors.RoyalGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                    Text(
                        text = callState.callerName,
                        color = Color.White,
                        fontSize = if (isCompact) 17.sp else 20.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onAnswerOnCar,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OemColors.RoyalBlue),
                    border = BorderStroke(1.dp, OemColors.OkGreen),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Call,
                        contentDescription = null,
                        tint = OemColors.OkGreen,
                        modifier = Modifier.size(20.dp)
                    )
                    if (!isCompact) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Auto", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }

                Button(
                    onClick = onAnswerOnPhone,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OemColors.SurfaceElevated),
                    border = BorderStroke(1.dp, OemColors.Silver),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhoneAndroid,
                        contentDescription = null,
                        tint = OemColors.Silver,
                        modifier = Modifier.size(20.dp)
                    )
                    if (!isCompact) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Teléfono", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color.White)
                    }
                }

                Button(
                    onClick = onRejectCall,
                    modifier = Modifier.height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = OemColors.AlertRed),
                    contentPadding = PaddingValues(horizontal = 12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.CallEnd,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                    if (!isCompact) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Colgar", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }
        }
    }
}

private fun launchAppCleanly(
    context: Context,
    packageName: String
) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName)
    if (intent == null) {
        Toast.makeText(context, "Aplicación no instalada ($packageName)", Toast.LENGTH_SHORT).show()
        return
    }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        Toast.makeText(context, "Aplicación no instalada ($packageName)", Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        Toast.makeText(context, "Sin permiso para abrir ($packageName)", Toast.LENGTH_SHORT).show()
    } catch (_: IllegalArgumentException) {
        Toast.makeText(context, "No se pudo abrir ($packageName)", Toast.LENGTH_SHORT).show()
    }
}

private fun loadInstalledApps(context: Context): List<InstalledAppItem> {
    val pm = context.packageManager
    val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(queryIntent, PackageManager.ResolveInfoFlags.of(0L))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(queryIntent, 0)
    }
    return activities
        .mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == context.packageName) return@mapNotNull null
            InstalledAppItem(
                label = info.loadLabel(pm).toString(),
                packageName = pkg
            )
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase(Locale.ROOT) }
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

@Preview(widthDp = 640, heightDp = 720, showBackground = true)
@Composable
fun DashboardSplitScreenPreview() {
    DashboardScreen(
        telemetry = TelemetryState(
            speedKmh = 72,
            bearingDeg = 180f,
            altitudeMeters = 570.0,
            isSpeedLimitExceeded = false
        ),
        obdData = ObdData(
            isConnected = true,
            batteryVoltage = 14.2f,
            coolantTempC = 90,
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
