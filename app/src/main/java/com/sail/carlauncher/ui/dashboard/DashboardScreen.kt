package com.sail.carlauncher.ui.dashboard

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Rect
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Brightness4
import androidx.compose.material.icons.filled.Brightness7
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Pets
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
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
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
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
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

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
    val isRadioAvailable = remember(context, isInPreview) {
        if (isInPreview) true else NativeRadioLauncher.isRadioAvailable(context)
    }
    var refreshKey by remember { mutableIntStateOf(0) }
    var isDayBrightness by remember { mutableStateOf(true) }
    var isTachyonEnabled by remember { mutableStateOf(true) }
    var leftPaneBounds by remember { mutableStateOf(Rect(0, 0, 896, 720)) }
    var clockText by remember { mutableStateOf("00:32") }
    var dateText by remember { mutableStateOf("Mar, 01 Dic") }
    var mediaTitle by remember {
        mutableStateOf(if (isInPreview) "Lofi Chill Drive • YouTube" else "Sin reproducción")
    }
    var isMediaPlaying by remember { mutableStateOf(isInPreview) }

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

            fun updateMedia(controllers: List<MediaController>?) {
                val controller = controllers?.firstOrNull()
                val title = controller?.metadata
                    ?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }
                mediaTitle = title ?: "Sin reproducción"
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
                            .onGloballyPositioned { coordinates ->
                                val bounds = coordinates.boundsInWindow()
                                leftPaneBounds = Rect(
                                    bounds.left.roundToInt(),
                                    bounds.top.roundToInt(),
                                    bounds.right.roundToInt(),
                                    bounds.bottom.roundToInt()
                                )
                            }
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
                                .align(Alignment.TopEnd)
                                .padding(12.dp)
                                .clickable { isTachyonEnabled = !isTachyonEnabled },
                            shape = RoundedCornerShape(10.dp),
                            color = OemColors.Surface.copy(alpha = 0.9f),
                            border = BorderStroke(
                                1.dp,
                                if (isTachyonEnabled) OemColors.RoyalGold else OemColors.SilverBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Pets,
                                    contentDescription = null,
                                    tint = if (isTachyonEnabled) OemColors.RoyalGold else OemColors.TextSecondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (isTachyonEnabled) "Tachyon ON" else "Tachyon OFF",
                                    color = if (isTachyonEnabled) Color.White else OemColors.TextSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (isTachyonEnabled) {
                            TachyonCompanion(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(bottom = 8.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(0.30f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OemCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.29f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = clockText,
                                            fontSize = 28.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                        Text(
                                            text = dateText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = OemColors.Silver,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }

                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Button(
                                            onClick = {
                                                isDayBrightness = !isDayBrightness
                                                onToggleBrightness(isDayBrightness)
                                            },
                                            modifier = Modifier.size(42.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = OemColors.SurfaceElevated),
                                            border = BorderStroke(1.dp, OemColors.SilverBorder),
                                            contentPadding = PaddingValues(0.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isDayBrightness) Icons.Default.Brightness7 else Icons.Default.Brightness4,
                                                contentDescription = null,
                                                tint = OemColors.RoyalGold,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }

                                        Button(
                                            onClick = { showDiagnostics = true },
                                            modifier = Modifier.height(42.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = OemColors.SurfaceElevated),
                                            border = BorderStroke(1.dp, OemColors.RoyalGold),
                                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.DirectionsCar,
                                                contentDescription = null,
                                                tint = OemColors.OkGreen,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(5.dp))
                                            Text(
                                                text = "OBD2",
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = if (isDayBrightness) "MODO DÍA • CHEVROLET SAIL" else "MODO NOCHE • CHEVROLET SAIL",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    letterSpacing = 0.8.sp,
                                    color = OemColors.RoyalGold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        OemCard(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.31f)
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.SpaceEvenly
                            ) {
                                Text(
                                    text = "MULTIMEDIA",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.2.sp,
                                    color = OemColors.RoyalGold,
                                    maxLines = 1
                                )

                                Text(
                                    text = mediaTitle,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    FilledIconButton(
                                        onClick = onMediaPrevious,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = OemColors.SurfaceElevated
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipPrevious,
                                            contentDescription = null,
                                            tint = OemColors.Silver,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }

                                    FilledIconButton(
                                        onClick = onMediaPlayPause,
                                        modifier = Modifier
                                            .weight(1.2f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = OemColors.RoyalBlue
                                        )
                                    ) {
                                        Icon(
                                            imageVector = if (isMediaPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(30.dp)
                                        )
                                    }

                                    FilledIconButton(
                                        onClick = onMediaNext,
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = IconButtonDefaults.filledIconButtonColors(
                                            containerColor = OemColors.SurfaceElevated
                                        )
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.SkipNext,
                                            contentDescription = null,
                                            tint = OemColors.Silver,
                                            modifier = Modifier.size(28.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(0.40f),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OemShortcutButton(
                                    label = "Waze",
                                    icon = Icons.Default.Navigation,
                                    containerColor = OemColors.RoyalBlue,
                                    iconTint = Color.White,
                                    onClick = {
                                        if (isInPreview) {
                                            onOpenWaze()
                                        } else {
                                            launchAppInLeftPane(context, "com.waze", leftPaneBounds)
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                )
                                OemShortcutButton(
                                    label = "Maps",
                                    icon = Icons.Default.Map,
                                    containerColor = OemColors.Surface,
                                    iconTint = OemColors.RoyalGold,
                                    onClick = {
                                        if (isInPreview) {
                                            onOpenMaps()
                                        } else {
                                            launchAppInLeftPane(
                                                context,
                                                "com.google.android.apps.maps",
                                                leftPaneBounds
                                            )
                                        }
                                    },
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
                                    .weight(1f),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OemShortcutButton(
                                    label = "Radio FM",
                                    icon = Icons.Default.Radio,
                                    containerColor = OemColors.Surface,
                                    iconTint = if (isRadioAvailable) OemColors.RoyalGold else OemColors.TextSecondary,
                                    enabled = isRadioAvailable,
                                    onClick = { NativeRadioLauncher.openRadio(context) },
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
        contentPadding = PaddingValues(8.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (enabled) iconTint else OemColors.TextSecondary,
                modifier = Modifier.size(26.dp)
            )
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = label,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (enabled) Color.White else OemColors.TextSecondary,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun launchAppInLeftPane(
    context: Context,
    packageName: String,
    boundsPx: Rect
) {
    val intent = context.packageManager.getLaunchIntentForPackage(packageName)
    if (intent == null) {
        Toast.makeText(context, "Aplicación no instalada ($packageName)", Toast.LENGTH_SHORT).show()
        return
    }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    val options = ActivityOptions.makeBasic().setLaunchBounds(boundsPx)
    try {
        val setWindowingMode = options.javaClass.getMethod(
            "setLaunchWindowingMode",
            Int::class.javaPrimitiveType
        )
        setWindowingMode.invoke(options, 5)
    } catch (_: Exception) {
    }
    try {
        context.startActivity(intent, options.toBundle())
    } catch (e: Exception) {
        when (e) {
            is SecurityException,
            is IllegalArgumentException,
            is ActivityNotFoundException -> {
                try {
                    context.startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    Toast.makeText(context, "Aplicación no instalada ($packageName)", Toast.LENGTH_SHORT).show()
                } catch (_: Exception) {
                }
            }
            else -> {
                try {
                    context.startActivity(intent)
                } catch (_: Exception) {
                }
            }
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
