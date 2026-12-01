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
import androidx.compose.material.icons.filled.Refresh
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
                                    if (obdData.isConnected && !obdData.isSimulated) OemColors.OkGreen else OemColors.RoyalGold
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
                                            .background(
                                                if (obdData.isConnected && !obdData.isSimulated) {
                                                    OemColors.OkGreen
                                                } else {
                                                    OemColors.RoyalGold
                                                }
                                            )
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = obdData.connectionStatus,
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
                        .weight(0.47f),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    DiagnosticDetailCard(
                        icon = Icons.Default.BatteryChargingFull,
                        title = "BATERÍA",
                        value = "${obdData.batteryVoltage} V",
                        subtitle = if (obdData.batteryVoltage >= 13.2f) "Alternador cargando normal" else "Voltaje en reposo",
                        accentColor = OemColors.RoyalGold,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    DiagnosticDetailCard(
                        icon = Icons.Default.Thermostat,
                        title = "REFRIGERANTE",
                        value = "${obdData.coolantTempC} °C",
                        subtitle = if (obdData.coolantTempC > 102) "Temperatura elevada" else "Rango operativo normal",
                        accentColor = if (obdData.coolantTempC > 102) OemColors.AlertRed else OemColors.OkGreen,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )

                    DiagnosticDetailCard(
                        icon = Icons.Default.DirectionsCar,
                        title = "ESTADO DEL MOTOR",
                        value = if (!obdData.isConnected) "SIN CONEXIÓN" else if (obdData.dtcCodes.isEmpty()) "ÓPTIMO" else "${obdData.dtcCodes.size} FALLAS",
                        subtitle = if (!obdData.isConnected) {
                            "OBD2 en espera"
                        } else if (obdData.dtcCodes.isEmpty()) {
                            "0 códigos DTC registrados"
                        } else {
                            obdData.dtcCodes.joinToString(", ")
                        },
                        accentColor = if (!obdData.isConnected) {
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
                        value = "${obdData.rpm}",
                        unit = "rpm",
                        accentColor = Color.White,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    CompactDiagnosticCard(
                        icon = Icons.Default.DirectionsCar,
                        title = "VELOCIDAD ECU",
                        value = "${obdData.ecuSpeedKmh}",
                        unit = "km/h",
                        accentColor = OemColors.RoyalGold,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    CompactDiagnosticCard(
                        icon = Icons.Default.Air,
                        title = "ADMISIÓN",
                        value = "${obdData.intakeTempC}",
                        unit = "°C",
                        accentColor = OemColors.Silver,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    CompactDiagnosticCard(
                        icon = Icons.Default.Tune,
                        title = "CARGA",
                        value = "${obdData.engineLoadPercent}",
                        unit = "%",
                        accentColor = if (obdData.engineLoadPercent > 85) OemColors.RoyalGold else OemColors.OkGreen,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(0.14f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SettingsShortcutButton(
                        icon = Icons.Default.LocationOn,
                        label = "Permisos GPS / BT",
                        onClick = onOpenAppPermissions,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    SettingsShortcutButton(
                        icon = Icons.Default.Notifications,
                        label = "Acceso Notificaciones",
                        onClick = onOpenNotificationAccess,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    SettingsShortcutButton(
                        icon = Icons.Default.Brightness6,
                        label = "Permiso Brillo",
                        onClick = onOpenWriteSettings,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    SettingsShortcutButton(
                        icon = Icons.Default.Bluetooth,
                        label = selectedObdMac ?: "Adaptador OBD2",
                        onClick = {
                            onRefreshPairedDevices()
                            showBtDialog = true
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    SettingsShortcutButton(
                        icon = Icons.Default.Refresh,
                        label = "Reconectar",
                        onClick = onRetryObd,
                        modifier = Modifier
                            .weight(0.8f)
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
                    onDismiss = { showBtDialog = false }
                )
            }
        }
    }
}

@Composable
private fun BluetoothObdSelectorDialog(
    pairedDevices: List<BluetoothDeviceItem>,
    selectedMac: String?,
    onSelectMac: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = OemColors.Surface,
        title = {
            Text(
                text = "Seleccionar Adaptador OBD2",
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
                            text = "No hay dispositivos Bluetooth emparejados o falta permiso BT.",
                            color = OemColors.TextSecondary,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }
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
private fun SettingsShortcutButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    OutlinedButton(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, OemColors.SilverBorder),
        colors = ButtonDefaults.outlinedButtonColors(containerColor = OemColors.Surface),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = OemColors.RoyalGold,
            modifier = Modifier.size(16.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = OemColors.Silver,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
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
