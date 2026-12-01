package com.sail.carlauncher.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.IBinder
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
                onEnableSplitScreen = { enableSplitScreen() },
                onToggleBrightness = { isDay ->
                    coreService?.applyDayNightBrightness(isDay)
                },
                onAnswerOnCar = { CallStateManager.answerOnCar(this) },
                onAnswerOnPhone = { CallStateManager.answerOnPhone(this) },
                onRejectCall = { CallStateManager.rejectCall(this) },
                onSimulateCall = { CallStateManager.simulateIncomingCall() }
            )
        }
    }

    private fun enableSplitScreen() {
        val wazeIntent = packageManager.getLaunchIntentForPackage("com.waze")
        val ytIntent = packageManager.getLaunchIntentForPackage("com.google.android.youtube")

        if (wazeIntent != null) {
            wazeIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(wazeIntent)
        }
        if (ytIntent != null) {
            ytIntent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_LAUNCH_ADJACENT
            )
            startActivity(ytIntent)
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
