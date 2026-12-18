package org.alertaycuidado.falciforme.sos

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Locale

data class SosAudioState(
    val isSilenced: Boolean = false,
    val isPlayingAlarmOrVoice: Boolean = false,
    val statusLabel: String = "Listo",
    /** Aviso visible cuando el teléfono no puede leer el mensaje en voz alta en español. */
    val voiceWarning: String? = null
)

/**
 * Controla la alerta SOS: tono de atención, mensaje de voz en español, vibración continua,
 * volumen de alarma al máximo (restaurado al terminar) y prioridad de audio sobre otras apps.
 */
class SosAlertController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val alarmAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
        .build()

    private var tts: TextToSpeech? = null
    private var ttsReady: Boolean = false
    private var spanishVoiceAvailable: Boolean = true
    private var pendingScript: String? = null
    private var activeSequenceJob: Job? = null
    private var toneGenerator: ToneGenerator? = null
    private var repeatCountRemaining: Int = 0
    private var currentScript: String = ""

    private var savedAlarmVolume: Int? = null
    private var focusRequest: AudioFocusRequest? = null
    private val legacyFocusListener = AudioManager.OnAudioFocusChangeListener { }

    private val _audioState = MutableStateFlow(SosAudioState())
    val audioState: StateFlow<SosAudioState> = _audioState.asStateFlow()

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    fun triggerConfirmationHaptic() {
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createOneShot(180L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(180L)
            }
        }
    }

    fun startSosSequence(voiceScript: String) {
        activeSequenceJob?.cancel()
        stopAudioOnly()
        currentScript = voiceScript
        repeatCountRemaining = 3
        _audioState.value = SosAudioState(
            isSilenced = false,
            isPlayingAlarmOrVoice = true,
            statusLabel = "Emitiendo alerta sonora de atención...",
            voiceWarning = currentVoiceWarning()
        )
        acquireLoudAudio()
        startContinuousVibration()
        ensureTtsInitialized()

        activeSequenceJob = scope.launch {
            playInitialAttentionAlarm()
            if (!_audioState.value.isSilenced) {
                _audioState.value = _audioState.value.copy(
                    statusLabel = "Reproduciendo mensaje de auxilio por voz..."
                )
                speakScriptWithLoop(voiceScript)
            }
        }
    }

    fun repeatVoiceOnce() {
        if (currentScript.isBlank()) return
        activeSequenceJob?.cancel()
        stopAudioOnly()
        repeatCountRemaining = 1
        _audioState.value = SosAudioState(
            isSilenced = false,
            isPlayingAlarmOrVoice = true,
            statusLabel = "Repitiendo mensaje de voz para auxilio...",
            voiceWarning = currentVoiceWarning()
        )
        acquireLoudAudio()
        ensureTtsInitialized()
        speakScriptWithLoop(currentScript)
    }

    fun silenceSound() {
        activeSequenceJob?.cancel()
        repeatCountRemaining = 0
        stopAudioOnly()
        stopVibration()
        releaseLoudAudio()
        _audioState.value = SosAudioState(
            isSilenced = true,
            isPlayingAlarmOrVoice = false,
            statusLabel = "Sonido silenciado · Tarjeta visible para ayuda",
            voiceWarning = currentVoiceWarning()
        )
    }

    fun stopAndRelease() {
        activeSequenceJob?.cancel()
        repeatCountRemaining = 0
        stopAudioOnly()
        stopVibration()
        releaseLoudAudio()
        runCatching { tts?.shutdown() }
        tts = null
        ttsReady = false
        _audioState.value = SosAudioState()
    }

    // ---------- Volumen y prioridad de audio ----------

    private fun acquireLoudAudio() {
        val am = audioManager ?: return
        runCatching {
            if (savedAlarmVolume == null) {
                savedAlarmVolume = am.getStreamVolume(AudioManager.STREAM_ALARM)
            }
            val max = am.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            am.setStreamVolume(AudioManager.STREAM_ALARM, max, 0)
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                if (focusRequest == null) {
                    val req = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                        .setAudioAttributes(alarmAudioAttributes)
                        .setOnAudioFocusChangeListener { }
                        .build()
                    focusRequest = req
                    am.requestAudioFocus(req)
                }
            } else {
                @Suppress("DEPRECATION")
                am.requestAudioFocus(
                    legacyFocusListener,
                    AudioManager.STREAM_ALARM,
                    AudioManager.AUDIOFOCUS_GAIN_TRANSIENT
                )
            }
        }
    }

    private fun releaseLoudAudio() {
        val am = audioManager ?: return
        runCatching {
            savedAlarmVolume?.let { am.setStreamVolume(AudioManager.STREAM_ALARM, it, 0) }
        }
        savedAlarmVolume = null
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                focusRequest?.let { am.abandonAudioFocusRequest(it) }
            } else {
                @Suppress("DEPRECATION")
                am.abandonAudioFocus(legacyFocusListener)
            }
        }
        focusRequest = null
    }

    // ---------- Vibración continua (útil con ruido o para personas sordas) ----------

    private fun startContinuousVibration() {
        runCatching {
            val v = vibrator ?: return
            if (!v.hasVibrator()) return
            val pattern = longArrayOf(0L, 700L, 500L)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                v.vibrate(VibrationEffect.createWaveform(pattern, 1))
            } else {
                @Suppress("DEPRECATION")
                v.vibrate(pattern, 1, alarmAudioAttributes)
            }
        }
    }

    private fun stopVibration() {
        runCatching { vibrator?.cancel() }
    }

    // ---------- Tono y voz ----------

    private suspend fun playInitialAttentionAlarm() {
        val tg = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, 100) }.getOrNull()
            ?: runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 100) }.getOrNull()
        toneGenerator = tg
        if (tg == null) {
            delay(600L)
            return
        }
        try {
            repeat(6) {
                if (_audioState.value.isSilenced) return
                tg.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 450)
                delay(750L)
            }
        } finally {
            runCatching {
                tg.stopTone()
                tg.release()
            }
            if (toneGenerator === tg) toneGenerator = null
        }
    }

    private fun currentVoiceWarning(): String? = when {
        !spanishVoiceAvailable && ttsReady ->
            "Este teléfono no tiene voz en español instalada, así que el mensaje hablado puede no escucharse bien. " +
                "Para instalarla: Ajustes > Sistema > Idioma > Salida de texto a voz > Instalar datos de voz > Español."
        !spanishVoiceAvailable ->
            "Este teléfono no tiene un motor de voz disponible. La alarma y la tarjeta en pantalla siguen funcionando. " +
                "Para activar la voz instala \"Servicios de voz de Google\" desde Play Store."
        else -> null
    }

    private fun publishVoiceWarning() {
        _audioState.value = _audioState.value.copy(voiceWarning = currentVoiceWarning())
    }

    private fun ensureTtsInitialized() {
        if (tts != null) return
        tts = TextToSpeech(appContext) { status ->
            if (status != TextToSpeech.SUCCESS) {
                spanishVoiceAvailable = false
                ttsReady = false
                runCatching { tts?.shutdown() }
                tts = null
                pendingScript = null
                _audioState.value = _audioState.value.copy(
                    isPlayingAlarmOrVoice = false,
                    statusLabel = "Sin voz disponible · Muestra esta pantalla a quien te ayude",
                    voiceWarning = currentVoiceWarning()
                )
                return@TextToSpeech
            }
            val engine = tts ?: return@TextToSpeech
            runCatching { engine.setAudioAttributes(alarmAudioAttributes) }
            val locales = listOf(
                Locale.forLanguageTag("es-MX"),
                Locale.forLanguageTag("es-419"),
                Locale.forLanguageTag("es-US"),
                Locale.forLanguageTag("es-ES"),
                Locale.forLanguageTag("es")
            )
            var found = false
            for (loc in locales) {
                val res = runCatching { engine.setLanguage(loc) }.getOrDefault(TextToSpeech.LANG_NOT_SUPPORTED)
                if (res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED) {
                    found = true
                    break
                }
            }
            spanishVoiceAvailable = found
            engine.setSpeechRate(0.92f)
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onUtteranceFinished()
                }

                override fun onError(utteranceId: String?, errorCode: Int) {
                    onUtteranceFinished()
                }

                override fun onDone(utteranceId: String?) {
                    onUtteranceFinished()
                }
            })
            ttsReady = true
            publishVoiceWarning()
            val pending = pendingScript
            if (pending != null && !_audioState.value.isSilenced) {
                pendingScript = null
                speakNow(pending)
            }
        }
    }

    private fun onUtteranceFinished() {
        scope.launch {
            if (!_audioState.value.isSilenced && repeatCountRemaining > 1) {
                repeatCountRemaining -= 1
                delay(4000L)
                if (!_audioState.value.isSilenced) {
                    speakNow(currentScript)
                }
            } else if (!_audioState.value.isSilenced) {
                _audioState.value = _audioState.value.copy(
                    isPlayingAlarmOrVoice = false,
                    statusLabel = "Mensaje completado · Toca 'Repetir voz' si llega ayuda nueva"
                )
            }
        }
    }

    private fun speakScriptWithLoop(script: String) {
        if (ttsReady && tts != null) {
            speakNow(script)
        } else if (spanishVoiceAvailable || tts != null) {
            pendingScript = script
        } else {
            // Sin motor de voz: la alarma y la tarjeta visual siguen activas.
            _audioState.value = _audioState.value.copy(
                isPlayingAlarmOrVoice = false,
                statusLabel = "Sin voz disponible · Muestra esta pantalla a quien te ayude"
            )
        }
    }

    private fun speakNow(script: String) {
        if (_audioState.value.isSilenced) return
        runCatching {
            val params = Bundle().apply {
                putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_ALARM)
                putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 1.0f)
            }
            tts?.speak(script, TextToSpeech.QUEUE_FLUSH, params, "sos_voice_${System.currentTimeMillis()}")
        }
    }

    private fun stopAudioOnly() {
        pendingScript = null
        runCatching {
            toneGenerator?.stopTone()
            toneGenerator?.release()
        }
        toneGenerator = null
        runCatching { tts?.stop() }
    }
}
