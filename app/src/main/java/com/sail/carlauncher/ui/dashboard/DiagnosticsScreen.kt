package com.sail.carlauncher.ui.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sail.carlauncher.data.obd.ObdData
import com.sail.carlauncher.ui.theme.CarTheme
import com.sail.carlauncher.ui.theme.OemColors

@Composable
fun DiagnosticsScreen(
    obdData: ObdData,
    onBack: () -> Unit
) {
    CarTheme {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = OemColors.Background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "DIAGNÓSTICO DEL VEHÍCULO",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.4.sp,
                            color = OemColors.RoyalGold
                        )
                        Text(
                            text = "Telemetría OBD2 • Chevrolet Sail",
                            fontSize = 28.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }

                    Button(
                        onClick = onBack,
                        modifier = Modifier.height(64.dp),
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, OemColors.RoyalGold),
                        colors = ButtonDefaults.buttonColors(containerColor = OemColors.RoyalBlue),
                        contentPadding = PaddingValues(horizontal = 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Volver al Tablero",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(18.dp)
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
                .padding(24.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(34.dp)
                )
                Spacer(modifier = Modifier.width(12.dp))
                Text(
                    text = title,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    letterSpacing = 1.sp,
                    color = OemColors.Silver
                )
            }

            Text(
                text = value,
                fontSize = 48.sp,
                fontWeight = FontWeight.Bold,
                color = accentColor
            )

            Text(
                text = subtitle,
                fontSize = 16.sp,
                color = OemColors.TextSecondary
            )
        }
    }
}

@Preview(widthDp = 1280, heightDp = 720, showBackground = true)
@Composable
fun DiagnosticsScreenPreview() {
    DiagnosticsScreen(
        obdData = ObdData(
            isConnected = true,
            batteryVoltage = 14.1f,
            coolantTempC = 89,
            dtcCodes = emptyList()
        ),
        onBack = {}
    )
}
