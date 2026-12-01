package com.sail.carlauncher.calls

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import android.telecom.TelecomManager
import android.view.KeyEvent
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class IncomingCallState(
    val isIncoming: Boolean = false,
    val callerName: String = "",
    val callerDetail: String = "",
    val sourceApp: String = "",
    val isSimulated: Boolean = false
)

object CallStateManager {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _callState = MutableStateFlow(IncomingCallState())
    val callState: StateFlow<IncomingCallState> = _callState.asStateFlow()

    @Volatile
    private var answerPendingIntent: PendingIntent? = null

    @Volatile
    private var declinePendingIntent: PendingIntent? = null

    fun onCallNotificationPosted(
        callerName: String,
        callerDetail: String,
        sourceApp: String,
        answerAction: PendingIntent?,
        declineAction: PendingIntent?
    ) {
        answerPendingIntent = answerAction
        declinePendingIntent = declineAction
        _callState.value = IncomingCallState(
            isIncoming = true,
            callerName = callerName.ifBlank { "Llamada entrante" },
            callerDetail = callerDetail,
            sourceApp = sourceApp,
            isSimulated = false
        )
    }

    fun onCallNotificationRemoved() {
        if (!_callState.value.isSimulated) {
            clearCall()
        }
    }

    fun simulateIncomingCall() {
        answerPendingIntent = null
        declinePendingIntent = null
        _callState.value = IncomingCallState(
            isIncoming = true,
            callerName = "Artoria Pendragon",
            callerDetail = "+56 9 8421 0912",
            sourceApp = "WhatsApp / HFP",
            isSimulated = true
        )
    }

    fun answerOnCar(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            routeAudioToCarBluetooth(appContext)
            triggerAnswer(appContext)
            clearCall()
        }
    }

    fun answerOnPhone(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            routeAudioToPhone(appContext)
            triggerAnswer(appContext)
            clearCall()
        }
    }

    fun rejectCall(context: Context) {
        val appContext = context.applicationContext
        scope.launch {
            triggerDecline(appContext)
            clearCall()
        }
    }

    fun clearCall() {
        answerPendingIntent = null
        declinePendingIntent = null
        _callState.value = IncomingCallState(isIncoming = false)
    }

    private fun routeAudioToCarBluetooth(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val btDevice = audioManager.availableCommunicationDevices.firstOrNull { device ->
                    device.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                        device.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                }
                if (btDevice != null) {
                    audioManager.setCommunicationDevice(btDevice)
                }
            } else {
                @Suppress("DEPRECATION")
                audioManager.startBluetoothSco()
                @Suppress("DEPRECATION")
                audioManager.isBluetoothScoOn = true
            }
        } catch (_: Exception) {
        }
    }

    private fun routeAudioToPhone(context: Context) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                audioManager.clearCommunicationDevice()
            } else {
                @Suppress("DEPRECATION")
                audioManager.stopBluetoothSco()
                @Suppress("DEPRECATION")
                audioManager.isBluetoothScoOn = false
            }
            audioManager.mode = AudioManager.MODE_NORMAL
        } catch (_: Exception) {
        }
    }

    @SuppressLint("MissingPermission")
    private fun triggerAnswer(context: Context) {
        val pending = answerPendingIntent
        if (pending != null) {
            try {
                pending.send()
                return
            } catch (_: Exception) {
            }
        }

        val hasAnswerPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ANSWER_PHONE_CALLS
        ) == PackageManager.PERMISSION_GRANTED

        if (hasAnswerPerm) {
            try {
                val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                @Suppress("DEPRECATION")
                telecom?.acceptRingingCall()
                return
            } catch (_: Exception) {
            }
        }

        dispatchMediaKey(context, KeyEvent.KEYCODE_HEADSETHOOK)
    }

    @SuppressLint("MissingPermission")
    private fun triggerDecline(context: Context) {
        val pending = declinePendingIntent
        if (pending != null) {
            try {
                pending.send()
                return
            } catch (_: Exception) {
            }
        }

        val hasAnswerPerm = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ANSWER_PHONE_CALLS
        ) == PackageManager.PERMISSION_GRANTED

        if (hasAnswerPerm) {
            try {
                val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                @Suppress("DEPRECATION")
                telecom?.endCall()
                return
            } catch (_: Exception) {
            }
        }

        dispatchMediaKey(context, KeyEvent.KEYCODE_ENDCALL)
    }

    private fun dispatchMediaKey(context: Context, keyCode: Int) {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        try {
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
        } catch (_: Exception) {
        }
    }
}

class CallNotificationListener : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        val isCallCategory = notification.category == Notification.CATEGORY_CALL
        val isWhatsAppCall = sbn.packageName == "com.whatsapp" &&
            notification.flags and Notification.FLAG_ONGOING_EVENT != 0

        if (!isCallCategory && !isWhatsAppCall) return

        val extras = notification.extras
        val title = extras?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val text = extras?.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty()

        val actions = notification.actions.orEmpty()
        val answerAction = actions.firstOrNull { action ->
            val label = action.title?.toString()?.lowercase().orEmpty()
            label.contains("contestar") || label.contains("responder") ||
                label.contains("aceptar") || label.contains("answer") || label.contains("accept")
        }?.actionIntent

        val declineAction = actions.firstOrNull { action ->
            val label = action.title?.toString()?.lowercase().orEmpty()
            label.contains("rechazar") || label.contains("colgar") ||
                label.contains("ignorar") || label.contains("decline") || label.contains("reject")
        }?.actionIntent

        val sourceLabel = when (sbn.packageName) {
            "com.whatsapp" -> "WhatsApp"
            else -> "Teléfono"
        }

        CallStateManager.onCallNotificationPosted(
            callerName = title,
            callerDetail = text,
            sourceApp = sourceLabel,
            answerAction = answerAction,
            declineAction = declineAction
        )
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        if (notification.category == Notification.CATEGORY_CALL || sbn.packageName == "com.whatsapp") {
            CallStateManager.onCallNotificationRemoved()
        }
    }
}
