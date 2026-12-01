package com.sail.carlauncher.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.core.content.ContextCompat
import com.sail.carlauncher.data.location.TelemetryState
import com.sail.carlauncher.data.obd.ObdData
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data object Listening : VoiceUiState
    data class Speaking(val text: String) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
}

interface VoiceCommandExecutor {
    fun getTelemetry(): TelemetryState
    fun getObdData(): ObdData
    fun openWaze()
    fun openSpotify()
    fun openYouTube()
    fun enableSplitScreen()
    fun setDayBrightness()
    fun setNightBrightness()
}

class VoiceAssistantManager(
    private val context: Context,
    private val executor: VoiceCommandExecutor
) : TextToSpeech.OnInitListener {

    private val mainHandler = Handler(Looper.getMainLooper())
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    private val _state = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val state: StateFlow<VoiceUiState> = _state.asStateFlow()

    private var speechRecognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private var isTtsReady = false
    private var activeFocusRequest: AudioFocusRequest? = null

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val locale = Locale("es", "CL")
            val result = tts?.setLanguage(locale)
            if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                tts?.setLanguage(Locale("es", "419"))
            }
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    abandonDuckFocus()
                    _state.value = VoiceUiState.Idle
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    abandonDuckFocus()
                    _state.value = VoiceUiState.Idle
                }
            })
            isTtsReady = true
        }
    }

    fun startListening() {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasMic) {
            _state.value = VoiceUiState.Error("Sin permiso de micrófono")
            return
        }

        mainHandler.post {
            if (!SpeechRecognizer.isRecognitionAvailable(context)) {
                _state.value = VoiceUiState.Error("Reconocimiento de voz no disponible")
                return@post
            }
            speechRecognizer?.destroy()
            speechRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
                setRecognitionListener(createRecognitionListener())
            }
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-CL")
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-419")
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 3)
            }
            _state.value = VoiceUiState.Listening
            speechRecognizer?.startListening(intent)
        }
    }

    fun stopListening() {
        mainHandler.post {
            speechRecognizer?.stopListening()
            if (_state.value is VoiceUiState.Listening) {
                _state.value = VoiceUiState.Idle
            }
        }
    }

    fun speak(text: String) {
        if (!isTtsReady) return
        requestDuckFocus()
        _state.value = VoiceUiState.Speaking(text)
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, UUID.randomUUID().toString())
    }

    private fun createRecognitionListener() = object : RecognitionListener {
        override fun onReadyForSpeech(params: Bundle?) {
            _state.value = VoiceUiState.Listening
        }

        override fun onBeginningOfSpeech() {}
        override fun onRmsChanged(rmsdB: Float) {}
        override fun onBufferReceived(buffer: ByteArray?) {}
        override fun onEndOfSpeech() {}

        override fun onError(error: Int) {
            _state.value = VoiceUiState.Idle
        }

        override fun onResults(results: Bundle?) {
            val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
            val command = matches?.firstOrNull()?.lowercase(Locale.ROOT).orEmpty()
            handleVoiceCommand(command)
        }

        override fun onPartialResults(partialResults: Bundle?) {}
        override fun onEvent(eventType: Int, params: Bundle?) {}
    }

    private fun handleVoiceCommand(command: String) {
        if (command.isBlank()) {
            _state.value = VoiceUiState.Idle
            return
        }

        when {
            command.contains("velocidad") -> {
                val speed = executor.getTelemetry().speedKmh
                speak("Tu velocidad actual es de $speed kilómetros por hora.")
            }

            command.contains("batería") || command.contains("voltaje") -> {
                val obd = executor.getObdData()
                if (obd.isConnected) {
                    speak("El voltaje de la batería es de ${obd.batteryVoltage} voltios.")
                } else {
                    speak("El escáner O B D 2 no está conectado.")
                }
            }

            command.contains("temperatura") || command.contains("motor") || command.contains("refrigerante") -> {
                val obd = executor.getObdData()
                if (obd.isConnected) {
                    speak("La temperatura del refrigerante es de ${obd.coolantTempC} grados.")
                } else {
                    speak("El escáner O B D 2 no está conectado.")
                }
            }

            command.contains("pantalla dividida") || command.contains("dividir pantalla") -> {
                executor.enableSplitScreen()
                speak("Activando pantalla dividida.")
            }

            command.contains("waze") || command.contains("mapa") || command.contains("navegar") -> {
                executor.openWaze()
                speak("Abriendo Waze.")
            }

            command.contains("spotify") || command.contains("música") -> {
                executor.openSpotify()
                speak("Abriendo Spotify.")
            }

            command.contains("youtube") || command.contains("video") -> {
                executor.openYouTube()
                speak("Abriendo YouTube.")
            }

            command.contains("brillo") && (command.contains("noche") || command.contains("bajar") || command.contains("oscuro")) -> {
                executor.setNightBrightness()
                speak("Modo noche activado.")
            }

            command.contains("brillo") && (command.contains("día") || command.contains("subir") || command.contains("máximo")) -> {
                executor.setDayBrightness()
                speak("Brillo de día activado.")
            }

            else -> {
                speak("No entendí el comando.")
            }
        }
    }

    private fun requestDuckFocus() {
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_NAVIGATION_GUIDANCE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .build()

        val focusRequest = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(attributes)
            .setAcceptsDelayedFocusGain(false)
            .setOnAudioFocusChangeListener { }
            .build()

        activeFocusRequest = focusRequest
        audioManager.requestAudioFocus(focusRequest)
    }

    private fun abandonDuckFocus() {
        activeFocusRequest?.let {
            audioManager.abandonAudioFocusRequest(it)
            activeFocusRequest = null
        }
    }

    fun release() {
        mainHandler.post {
            speechRecognizer?.destroy()
            speechRecognizer = null
        }
        tts?.stop()
        tts?.shutdown()
        tts = null
        abandonDuckFocus()
    }
}
