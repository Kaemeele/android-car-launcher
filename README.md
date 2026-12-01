# SailCarLauncher

Launcher automotriz personalizado en Kotlin + Jetpack Compose (Material 3) para pantalla Android de 9 pulgadas (1280x720 landscape) en Chevrolet Sail 2024.

## Características
- Activación por botón físico del volante (`KEYCODE_VOICE_ASSIST`, `KEYCODE_HEADSETHOOK`, `KEYCODE_MEDIA_PLAY_PAUSE`) y botón táctil grande de voz (`SpeechRecognizer` en `es-CL` / `es-419`).
- Respuestas habladas (`TextToSpeech`) con `AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK`.
- Telemetría GPS en vivo con `LocationManager`, brújula en movimiento y alertas sonoras por límite de velocidad.
- Geocercas configurables para rutinas de ahorro de energía y silencio.
- Cliente OBD2 Bluetooth (`ELM327`) con fallback RFCOMM y `MockObdSource` para pruebas sin hardware.
- Controles multimedia vía `MediaSessionManager` y accesos rápidos a Waze, YouTube, Spotify y Split-Screen.
