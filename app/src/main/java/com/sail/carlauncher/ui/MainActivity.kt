package com.sail.carlauncher.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.AudioManager
import android.os.Bundle
import android.os.IBinder
import android.provider.Settings
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import com.sail.carlauncher.calls.CallStateManager
import com.sail.carlauncher.data.location.TelemetryState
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
            val callState by CallStateManager.callState.collectAsState()

            DashboardScreen(
                telemetry = telemetry,
                obdData = obd,
                callState = callState,
                onOpenWaze = { launchPackage("com.waze") },
                onOpenMaps = { launchPackage("com.google.android.apps.maps") },
                onOpenYouTube = { launchPackage("com.google.android.youtube") },
                onOpenUsbNetwork = { openUsbAndNetworkSettings() },
                onMediaPrevious = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS) },
                onMediaPlay = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY) },
                onMediaStop = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_STOP) },
                onMediaNext = { sendMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT) },
                onVolumeDown = { adjustMediaVolume(AudioManager.ADJUST_LOWER) },
                onVolumeUp = { adjustMediaVolume(AudioManager.ADJUST_RAISE) },
                onNavVolumeDown = { adjustNavigationVolume(AudioManager.ADJUST_LOWER) },
                onNavVolumeUp = { adjustNavigationVolume(AudioManager.ADJUST_RAISE) },
                onCycleBrightness = { level -> applyWindowAndSystemBrightness(level) },
                onAnswerOnCar = { CallStateManager.answerOnCar(this) },
                onAnswerOnPhone = { CallStateManager.answerOnPhone(this) },
                onRejectCall = { CallStateManager.rejectCall(this) }
            )
        }
    }

    private fun sendMediaKey(keyCode: Int) {
        try {
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        } catch (_: Exception) {
        }
    }

    private fun adjustMediaVolume(direction: Int) {
        try {
            audioManager.adjustStreamVolume(
                AudioManager.STREAM_MUSIC,
                direction,
                AudioManager.FLAG_SHOW_UI
            )
        } catch (_: Exception) {
        }
    }

    private fun adjustNavigationVolume(direction: Int) {
        val streams = listOf(AudioManager.STREAM_NOTIFICATION, AudioManager.STREAM_ALARM)
        for (stream in streams) {
            try {
                audioManager.adjustStreamVolume(
                    stream,
                    direction,
                    AudioManager.FLAG_SHOW_UI
                )
                return
            } catch (_: SecurityException) {
            } catch (_: Exception) {
            }
        }
    }

    private fun applyWindowAndSystemBrightness(level: Float) {
        try {
            val params = window.attributes
            params.screenBrightness = level.coerceIn(0.15f, 1.0f)
            window.attributes = params
        } catch (_: Exception) {
        }
        try {
            coreService?.applyDayNightBrightness(level >= 0.6f)
        } catch (_: Exception) {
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

    private fun launchPackage(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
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
