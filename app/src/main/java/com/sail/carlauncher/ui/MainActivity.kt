package com.sail.carlauncher.ui

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.media.session.MediaSession
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.sail.carlauncher.data.location.TelemetryState
import com.sail.carlauncher.data.obd.ObdData
import com.sail.carlauncher.service.CarCoreService
import com.sail.carlauncher.ui.dashboard.DashboardScreen
import com.sail.carlauncher.voice.VoiceAssistantManager
import com.sail.carlauncher.voice.VoiceCommandExecutor
import com.sail.carlauncher.voice.VoiceUiState
import kotlinx.coroutines.flow.MutableStateFlow

class MainActivity : ComponentActivity(), VoiceCommandExecutor {

    private var coreService by mutableStateOf<CarCoreService?>(null)
    private var isServiceBound = false
    private lateinit var voiceManager: VoiceAssistantManager
    private lateinit var steeringMediaSession: MediaSession

    private val fallbackTelemetry = MutableStateFlow(TelemetryState())
    private val fallbackObd = MutableStateFlow(ObdData())

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        startAndBindCoreService()
    }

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
        voiceManager = VoiceAssistantManager(this, this)
        setupSteeringWheelMediaSession()
        requestRuntimePermissions()
        startAndBindCoreService()

        setContent {
            val telemetry by (coreService?.telemetry ?: fallbackTelemetry).collectAsState()
            val obd by (coreService?.obdData ?: fallbackObd).collectAsState()
            val voiceState by voiceManager.state.collectAsState()

            DashboardScreen(
                telemetry = telemetry,
                obdData = obd,
                voiceState = voiceState,
                onVoiceClick = {
                    if (voiceState is VoiceUiState.Listening) {
                        voiceManager.stopListening()
                    } else {
                        voiceManager.startListening()
                    }
                },
                onOpenWaze = { openWaze() },
                onOpenMaps = { openMaps() },
                onOpenYouTube = { openYouTube() },
                onEnableSplitScreen = { enableSplitScreen() },
                onOpenBluetoothPhone = { openBluetoothSettings() },
                onToggleBrightness = { isDay ->
                    if (isDay) setDayBrightness() else setNightBrightness()
                }
            )
        }
    }

    private fun setupSteeringWheelMediaSession() {
        steeringMediaSession = MediaSession(this, "SailSteeringVoiceSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onMediaButtonEvent(mediaButtonIntent: Intent): Boolean {
                    val event = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                    } else {
                        @Suppress("DEPRECATION")
                        mediaButtonIntent.getParcelableExtra(Intent.EXTRA_KEY_EVENT)
                    }
                    if (event != null && isVoiceTriggerKey(event.keyCode)) {
                        if (event.action == KeyEvent.ACTION_DOWN && event.isLongPress) {
                            voiceManager.startListening()
                            return true
                        }
                    }
                    return super.onMediaButtonEvent(mediaButtonIntent)
                }
            })
            isActive = true
        }
    }

    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        if (isVoiceTriggerKey(keyCode)) {
            event?.startTracking()
            if (keyCode == KeyEvent.KEYCODE_VOICE_ASSIST) {
                voiceManager.startListening()
                return true
            }
            return true
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onKeyLongPress(keyCode: Int, event: KeyEvent?): Boolean {
        if (isVoiceTriggerKey(keyCode)) {
            voiceManager.startListening()
            return true
        }
        return super.onKeyLongPress(keyCode, event)
    }

    private fun isVoiceTriggerKey(keyCode: Int): Boolean {
        return keyCode == KeyEvent.KEYCODE_VOICE_ASSIST ||
            keyCode == KeyEvent.KEYCODE_HEADSETHOOK ||
            keyCode == KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE
    }

    override fun getTelemetry(): TelemetryState =
        coreService?.telemetry?.value ?: TelemetryState()

    override fun getObdData(): ObdData =
        coreService?.obdData?.value ?: ObdData()

    override fun openWaze() {
        launchPackage("com.waze")
    }

    private fun openMaps() {
        launchPackage("com.google.android.apps.maps")
    }

    override fun openSpotify() {
        launchPackage("com.spotify.music")
    }

    override fun openYouTube() {
        launchPackage("com.google.android.youtube")
    }

    private fun openBluetoothSettings() {
        val intent = Intent(android.provider.Settings.ACTION_BLUETOOTH_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    override fun enableSplitScreen() {
        val wazeIntent = packageManager.getLaunchIntentForPackage("com.waze")
        val mediaIntent = packageManager.getLaunchIntentForPackage("com.google.android.youtube")
            ?: packageManager.getLaunchIntentForPackage("com.google.android.apps.youtube.music")

        if (wazeIntent != null) {
            wazeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(wazeIntent)
        }
        if (mediaIntent != null) {
            mediaIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
            )
            startActivity(mediaIntent)
        }
    }

    override fun setDayBrightness() {
        coreService?.applyDayNightBrightness(isDay = true)
    }

    override fun setNightBrightness() {
        coreService?.applyDayNightBrightness(isDay = false)
    }

    private fun launchPackage(packageName: String) {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
    }

    private fun requestRuntimePermissions() {
        val permissions = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.RECORD_AUDIO
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissions.add(Manifest.permission.BLUETOOTH_CONNECT)
            permissions.add(Manifest.permission.BLUETOOTH_SCAN)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        permissionLauncher.launch(permissions.toTypedArray())
    }

    private fun startAndBindCoreService() {
        val intent = Intent(this, CarCoreService::class.java)
        try {
            ContextCompat.startForegroundService(this, intent)
        } catch (_: Exception) {
        }
        if (!isServiceBound) {
            bindService(intent, serviceConnection, Context.BIND_AUTO_CREATE)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        if (isServiceBound) {
            unbindService(serviceConnection)
            isServiceBound = false
        }
        steeringMediaSession.isActive = false
        steeringMediaSession.release()
        voiceManager.release()
    }
}
