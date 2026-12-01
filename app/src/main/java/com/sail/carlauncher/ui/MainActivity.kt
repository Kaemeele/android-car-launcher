package com.sail.carlauncher.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.KeyEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.sail.carlauncher.calls.CallStateManager
import com.sail.carlauncher.data.location.TelemetryState
import com.sail.carlauncher.data.obd.BluetoothDeviceItem
import com.sail.carlauncher.data.obd.ObdData
import com.sail.carlauncher.service.CarCoreService
import com.sail.carlauncher.ui.dashboard.DashboardScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var coreService by mutableStateOf<CarCoreService?>(null)
    private var isServiceBound = false
    private lateinit var audioManager: AudioManager

    private val fallbackTelemetry = MutableStateFlow(TelemetryState())
    private val fallbackObd = MutableStateFlow(ObdData())
    private val fallbackMac = MutableStateFlow<String?>(null)
    private var pairedDevices by mutableStateOf<List<BluetoothDeviceItem>>(emptyList())

    private val serviceConnection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, service: IBinder?) {
            val binder = service as CarCoreService.LocalBinder
            coreService = binder.getService()
            isServiceBound = true
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            coreService = null
            isServiceBound = false
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager

        lifecycleScope.launch(Dispatchers.Default) {
            val intent = Intent(this@MainActivity, CarCoreService::class.java)
            bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }

        setContent {
            val telemetry by (coreService?.telemetry ?: fallbackTelemetry).collectAsState()
            val obd by (coreService?.obdData ?: fallbackObd).collectAsState()
            val selectedMac by (coreService?.selectedObdMac ?: fallbackMac).collectAsState()
            val callState by CallStateManager.callState.collectAsState()

            DashboardScreen(
                telemetry = telemetry,
                obdData = obd,
                pairedDevices = pairedDevices,
                selectedObdMac = selectedMac,
                callState = callState,
                onOpenWaze = { launchPackage("com.waze", "Waze") },
                onOpenMaps = { launchPackage("com.google.android.apps.maps", "Google Maps") },
                onOpenYouTube = { launchPackage("com.google.android.youtube", "YouTube") },
                onOpenUsbNetwork = { openUsbAndNetworkSettings() },
                onMediaPrevious = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
                onMediaPlayPause = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE) },
                onMediaNext = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) },
                onToggleBrightness = { isDay -> applyDayNightBrightness(isDay) },
                onOpenAppPermissions = { openAppPermissionsSettings() },
                onOpenNotificationAccess = { openNotificationAccessSettings() },
                onOpenWriteSettings = { openWriteSettingsPermission() },
                onRefreshPairedDevices = { refreshPairedDevicesAsync() },
                onSelectObdMac = { mac -> coreService?.selectObdMac(mac) },
                onRetryObd = { coreService?.refreshObdConnection() },
                onAnswerOnCar = { CallStateManager.answerOnCar(this) },
                onAnswerOnPhone = { CallStateManager.answerOnPhone(this) },
                onRejectCall = { CallStateManager.rejectCall(this) }
            )
        }
    }

    private fun refreshPairedDevicesAsync() {
        lifecycleScope.launch(Dispatchers.IO) {
            val devices = coreService?.getPairedBluetoothDevices().orEmpty()
            pairedDevices = devices
        }
    }

    private fun sendMediaKey(keyCode: Int) {
        try {
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        } catch (_: Exception) {
        }
    }

    private fun applyDayNightBrightness(isDay: Boolean) {
        try {
            val params = window.attributes
            params.screenBrightness = if (isDay) 1.0f else 0.25f
            window.attributes = params
        } catch (_: Exception) {
        }
        try {
            coreService?.applyDayNightBrightness(isDay)
        } catch (_: Exception) {
        }
    }

    private fun openAppPermissionsSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSettingsSafely(intent)
    }

    private fun openNotificationAccessSettings() {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSettingsSafely(intent)
    }

    private fun openWriteSettingsPermission() {
        val intent = Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
            data = Uri.fromParts("package", packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startSettingsSafely(intent)
    }

    private fun startSettingsSafely(intent: Intent) {
        try {
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Exception) {
            }
        }
    }

    private fun openUsbAndNetworkSettings() {
        lifecycleScope.launch(Dispatchers.Default) {
            if (!isServiceBound) {
                val serviceIntent = Intent(this@MainActivity, CarCoreService::class.java)
                bindService(serviceIntent, serviceConnection, Context.BIND_AUTO_CREATE)
            }
        }
        val candidates = listOf(
            Intent("android.settings.TETHER_SETTINGS"),
            Intent(Settings.ACTION_WIRELESS_SETTINGS),
            Intent(Settings.ACTION_SETTINGS)
        )
        for (intent in candidates) {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            try {
                startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
    }

    private fun launchPackage(packageName: String, appLabel: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName)
        if (intent == null) {
            Toast.makeText(this, "$appLabel no está instalada", Toast.LENGTH_SHORT).show()
            return
        }
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isServiceBound) {
            unbindService(serviceConnection)
            isServiceBound = false
        }
    }
}
