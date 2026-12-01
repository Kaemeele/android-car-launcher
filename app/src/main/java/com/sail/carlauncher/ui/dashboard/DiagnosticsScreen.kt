package com.sail.carlauncher.ui.dashboard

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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Air
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sail.carlauncher.data.obd.BluetoothDeviceItem
import com.sail.carlauncher.data.obd.ObdData
import com.sail.carlauncher.ui.theme.CarTheme
import com.sail.carlauncher.ui.theme.OemColors

@Composable
fun DiagnosticsScreen(
    obdData: ObdData,
    pairedDevices: List<BluetoothDeviceItem> = emptyList(),
    selectedObdMac: String? = null,
    onBack: () -> Unit,
    onOpenAppPermissions: () -> Unit = {},
    onOpenNotificationAccess: () -> Unit = {},
    onOpenWriteSettings: () -> Unit = {},
    onRefreshPairedDevices: () -> Unit = {},
    onSelectObdMac: (String?) -> Unit = {},
    onRetryObd: () -> Unit = {}
) {
    var showBtDialog by remember { mutableStateOf(false) }
    var showPermissionsDialog by remember { mutableStateOf(false) }

    val connected = obdData.isConnected && !obdData.isSimulated
    val statusText = if (connected) "OBD2 Conectado" else "Sin adaptador OBD2"

    CarTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = OemColors.Background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "DIAGNÓSTICO DEL VEHÍCULO",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp,
                            color = OemColors.RoyalGold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Telemetría OBD2 • Chevrolet Sail",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = OemColors.Surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (connected) OemColors.OkGreen else OemColors.SilverBorder
                                )
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(if (connected) OemColors.OkGreen else OemColors.TextSecondary)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = statusText,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = OemColors.Silver,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    Button(
                        onClick = onBack,
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, OemColors.RoyalGold),
                        colors = ButtonDefaults.buttonColors(containerColor = OemColors.RoyalBlue),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Volver al Tablero",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.46f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DiagnosticDetailCard(
                        icon = Icons.Default.BatteryChargingFull,
                        title = "BATERÍA",
                        value = if (connected) "${obdData.batteryVoltage} V" else "--",
                        subtitle = if (!connected) {
                            "Sin adaptador OBD2"
                        } else if (obdData.batteryVoltage >= 13.2f) {
                            "Alternador cargando normal"
                        } else {
                            "Voltaje en reposo"
                        },
                        accentColor = if (connected) OemColors.RoyalGold else OemColors.TextSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    DiagnosticDetailCard(
                        icon = Icons.Default.Thermostat,
                        title = "REFRIGERANTE",
                        value = if (connected) "${obdData.coolantTempC} °C" else "--",
                        subtitle = if (!connected) {
                            "Sin adaptador OBD2"
                        } else if (obdData.coolantTempC > 102) {
                            "Temperatura elevada"
                        } else {
                            "Rango operativo normal"
                        },
                        accentColor = if (!connected) {
                            OemColors.TextSecondary
                        } else if (obdData.coolantTempC > 102) {
                            OemColors.AlertRed
                        } else {
                            OemColors.OkGreen
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    DiagnosticDetailCard(
                        icon = Icons.Default.DirectionsCar,
                        title = "ESTADO DEL MOTOR",
                        value = if (!connected) "EN ESPERA" else if (obdData.dtcCodes.isEmpty()) "ÓPTIMO" else "${obdData.dtcCodes.size} FALLAS",
                        subtitle = if (!connected) {
                            "Conecta un adaptador ELM327"
                        } else if (obdData.dtcCodes.isEmpty()) {
                            "0 códigos DTC registrados"
                        } else {
                            obdData.dtcCodes.joinToString(", ")
                        },
                        accentColor = if (!connected) {
                            OemColors.TextSecondary
                        } else if (obdData.dtcCodes.isEmpty()) {
                            OemColors.OkGreen
                        } else {
                            OemColors.AlertRed
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.39f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactDiagnosticCard(
                        icon = Icons.Default.Speed,
                        title = "RPM",
                        value = if (connected) "${obdData.rpm}" else "--",
                        unit = if (connected) "rpm" else "",
                        accentColor = if (connected) Color.White else OemColors.TextSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    CompactDiagnosticCard(
                        icon = Icons.Default.DirectionsCar,
                        title = "VELOCIDAD ECU",
                        value = if (connected) "${obdData.ecuSpeedKmh}" else "--",
                        unit = if (connected) "km/h" else "",
                        accentColor = if (connected) OemColors.RoyalGold else OemColors.TextSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    CompactDiagnosticCard(
                        icon = Icons.Default.Air,
                        title = "ADMISIÓN",
                        value = if (connected) "${obdData.intakeTempC}" else "--",
                        unit = if (connected) "°C" else "",
                        accentColor = if (connected) OemColors.Silver else OemColors.TextSecondary,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    CompactDiagnosticCard(
                        icon = Icons.Default.Tune,
                        title = "CARGA",
                        value = if (connected) "${obdData.engineLoadPercent}" else "--",
                        unit = if (connected) "%" else "",
                        accentColor = if (!connected) {
                            OemColors.TextSecondary
                        } else if (obdData.engineLoadPercent > 85) {
                            OemColors.RoyalGold
                        } else {
                            OemColors.OkGreen
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.15f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BottomActionButton(
                        icon = Icons.Default.Bluetooth,
                        label = if (selectedObdMac.isNullOrBlank()) "Adaptador OBD2" else "Adaptador OBD2 ($selectedObdMac)",
                        onClick = {
                            onRefreshPairedDevices()
                            showBtDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    BottomActionButton(
                        icon = Icons.Default.Security,
                        label = "Permisos",
                        onClick = { showPermissionsDialog = true },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }
            }

            if (showBtDialog) {
                BluetoothObdSelectorDialog(
                    pairedDevices = pairedDevices,
                    selectedMac = selectedObdMac,
                    onSelectMac = { mac ->
                        onSelectObdMac(mac)
                        showBtDialog = false
                    },
                    onReconnect = {
                        onRetryObd()
                        showBtDialog = false
                    },
                    onDismiss = { showBtDialog = false }
                )
            }

            if (showPermissionsDialog) {
                PermissionsDialog(
                    onOpenAppPermissions = {
                        showPermissionsDialog = false
                        onOpenAppPermissions()
                    },
                    onOpenNotificationAccess = {
                        showPermissionsDialog = false
                        onOpenNotificationAccess()
                    },
                    onOpenWriteSettings = {
                        showPermissionsDialog = false
                        onOpenWriteSettings()
                    },
                    onDismiss = { showPermissionsDialog = false }
                )
            }
        }
    }
}

@Composable
private fun BottomActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, OemColors.SilverBorder),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = OemColors.Surface),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OemColors.RoyalGold,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun BluetoothObdSelectorDialog(
    pairedDevices: List<BluetoothDeviceItem>,
    selectedMac: String?,
    onSelectMac: (String?) -> Unit,
    onReconnect: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OemColors.Surface,
        title = {
            Text(
                text = "Adaptador OBD2 Bluetooth",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item {
                    BluetoothDeviceRow(
                        name = "Automático (OBD / ELM / VLINK)",
                        mac = "Búsqueda automática",
                        isSelected = selectedMac.isNullOrBlank(),
                        onClick = { onSelectMac(null) }
                    )
                }
                items(pairedDevices) { device ->
                    BluetoothDeviceRow(
                        name = device.name,
                        mac = device.address,
                        isSelected = selectedMac == device.address,
                        onClick = { onSelectMac(device.address) }
                    )
                }
                if (pairedDevices.isEmpty()) {
                    item {
                        Text(
                            text = "No hay dispositivos Bluetooth emparejados o falta permiso Bluetooth.",
                            color = OemColors.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onReconnect) {
                Text("Reconectar", color = OemColors.Silver, fontWeight = FontWeight.SemiBold)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = OemColors.RoyalGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun PermissionsDialog(
    onOpenAppPermissions: () -> Unit,
    onOpenNotificationAccess: () -> Unit,
    onOpenWriteSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OemColors.Surface,
        title = {
            Text(
                text = "Permisos del Sistema",
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PermissionOptionRow(
                    icon = Icons.Default.LocationOn,
                    title = "Ubicación y Bluetooth",
                    subtitle = "GPS en vivo y conexión ELM327",
                    onClick = onOpenAppPermissions
                )
                PermissionOptionRow(
                    icon = Icons.Default.Notifications,
                    title = "Acceso a Notificaciones",
                    subtitle = "Título de canción y llamadas entrantes",
                    onClick = onOpenNotificationAccess
                )
                PermissionOptionRow(
                    icon = Icons.Default.Brightness6,
                    title = "Modificar Brillo del Sistema",
                    subtitle = "Control Día / Noche de pantalla",
                    onClick = onOpenWriteSettings
                )
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar", color = OemColors.RoyalGold, fontWeight = FontWeight.Bold)
            }
        }
    )
}

@Composable
private fun PermissionOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = OemColors.Background,
        border = BorderStroke(1.dp, OemColors.SilverBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = OemColors.RoyalGold,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = OemColors.TextSecondary,
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
private fun BluetoothDeviceRow(
    name: String,
    mac: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) OemColors.SurfaceElevated else OemColors.Background,
        border = BorderStroke(1.dp, if (isSelected) OemColors.RoyalGold else OemColors.SilverBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = name,
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = mac,
                    color = OemColors.TextSecondary,
                    fontSize = 12.sp,
                    maxLines = 1
                )
            }
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = null,
                    tint = OemColors.RoyalGold,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun DiagnosticDetailCard(
    icon: ImageVector,
    title: String,
    value: String,
    subtitle: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = OemColors.Surface,
        border = BorderStroke(1.dp, OemColors.SilverBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = title,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.8.sp,
                    color = OemColors.Silver,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = value,
                fontSize = 30.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = subtitle,
                fontSize = 13.sp,
                color = OemColors.TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CompactDiagnosticCard(
    icon: ImageVector,
    title: String,
    value: String,
    unit: String,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = OemColors.Surface,
        border = BorderStroke(1.dp, OemColors.SilverBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = OemColors.RoyalGold,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 0.6.sp,
                    color = OemColors.TextSecondary,
                    maxLines = 1,
                    softWrap = false,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = value,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Bold,
                    color = accentColor,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.alignByBaseline()
                )
                if (unit.isNotEmpty()) {
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = unit,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = OemColors.Silver,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.alignByBaseline()
                    )
                }
            }
        }
    }
}

@Preview(widthDp = 1280, heightDp = 720, showBackground = true)
@Composable
fun DiagnosticsScreenPreview() {
    DiagnosticsScreen(
        obdData = ObdData(
            isConnected = true,
            isSimulated = false,
            connectionStatus = "OBD2 Conectado",
            batteryVoltage = 14.1f,
            coolantTempC = 89,
            rpm = 850,
            ecuSpeedKmh = 64,
            intakeTempC = 29,
            engineLoadPercent = 24,
            dtcCodes = emptyList()
        ),
        onBack = {}
    )
}

@Preview(widthDp = 1280, heightDp = 720, showBackground = true)
@Composable
fun DiagnosticsDisconnectedPreview() {
    DiagnosticsScreen(
        obdData = ObdData(
            isConnected = false,
            isSimulated = false,
            connectionStatus = "Sin adaptador OBD2"
        ),
        onBack = {}
    )
}
