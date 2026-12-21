package org.alertaycuidado.falciforme.sos

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh

data class SosAudioState(
    val isSilenced: Boolean = false,
    val isPlayingAlarm: Boolean = false
)

/**
 * Controla la alerta SOS: sirena sonora fuerte inmediata de alta penetración acústica
 * (2,300–3,400 Hz en bucle continuo), vibración continua, volumen de alarma al máximo
 * (restaurado al terminar) y prioridad de audio sobre otras apps. Sin síntesis de voz.
 */
class SosAlertController(context: Context) {

    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    private val alarmAudioAttributes: AudioAttributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_ALARM)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    private val sirenPcm: ShortArray by lazy { buildLoudSirenPcm() }

    private var audioTrack: AudioTrack? = null
    private var toneGenerator: ToneGenerator? = null
    private var fallbackAlarmJob: Job? = null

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

    fun startSosAlarm() {
        fallbackAlarmJob?.cancel()
        fallbackAlarmJob = null
        stopAudioOnly()

        _audioState.value = SosAudioState(
            isSilenced = false,
            isPlayingAlarm = true
        )
        acquireLoudAudio()
        startContinuousVibration()

        if (!startLoudSirenLoop()) {
            startFallbackToneLoop()
        }
    }

    fun silenceSound() {
        fallbackAlarmJob?.cancel()
        fallbackAlarmJob = null
        stopAudioOnly()
        stopVibration()
        releaseLoudAudio()
        _audioState.value = SosAudioState(
            isSilenced = true,
            isPlayingAlarm = false
        )
    }

    fun stopAndRelease() {
        fallbackAlarmJob?.cancel()
        fallbackAlarmJob = null
        stopAudioOnly()
        stopVibration()
        releaseLoudAudio()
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

    // ---------- Sirena sonora fuerte inmediata (AudioTrack PCM + respaldo ToneGenerator) ----------

    private fun startLoudSirenLoop(): Boolean {
        val pcm = runCatching { sirenPcm }.getOrNull() ?: return false
        var track: AudioTrack? = null
        return runCatching {
            val format = AudioFormat.Builder()
                .setSampleRate(SAMPLE_RATE_HZ)
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()
            val built = AudioTrack.Builder()
                .setAudioAttributes(alarmAudioAttributes)
                .setAudioFormat(format)
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track = built
            if (built.state != AudioTrack.STATE_INITIALIZED) {
                runCatching { built.release() }
                return@runCatching false
            }
            val written = built.write(pcm, 0, pcm.size)
            if (written <= 0) {
                runCatching { built.release() }
                return@runCatching false
            }
            built.setLoopPoints(0, pcm.size, -1)
            built.setVolume(AudioTrack.getMaxVolume())
            built.play()
            audioTrack = built
            true
        }.getOrElse {
            runCatching { track?.release() }
            false
        }
    }

    private fun startFallbackToneLoop() {
        fallbackAlarmJob = scope.launch {
            val tg = runCatching { ToneGenerator(AudioManager.STREAM_ALARM, ToneGenerator.MAX_VOLUME) }.getOrNull()
                ?: runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, ToneGenerator.MAX_VOLUME) }.getOrNull()
            toneGenerator = tg
            if (tg == null) return@launch
            try {
                while (!_audioState.value.isSilenced) {
                    tg.startTone(ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK, 450)
                    delay(600L)
                }
            } finally {
                runCatching {
                    tg.stopTone()
                    tg.release()
                }
                if (toneGenerator === tg) toneGenerator = null
            }
        }
    }

    private fun stopAudioOnly() {
        audioTrack?.let { track ->
            runCatching { track.pause() }
            runCatching { track.flush() }
            runCatching { track.stop() }
            runCatching { track.release() }
        }
        audioTrack = null
        toneGenerator?.let { tg ->
            runCatching {
                tg.stopTone()
                tg.release()
            }
        }
        toneGenerator = null
    }

    private fun buildLoudSirenPcm(): ShortArray {
        val totalSamples = SAMPLE_RATE_HZ
        val fadeSamples = (0.004 * SAMPLE_RATE_HZ).toInt()
        val endSoundSample = (0.88 * SAMPLE_RATE_HZ).toInt()
        val buffer = ShortArray(totalSamples)
        var phase = 0.0

        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE_HZ.toDouble()
            if (i >= endSoundSample) {
                buffer[i] = 0
                continue
            }

            val freq = when {
                t < 0.35 -> {
                    val frac = t / 0.35
                    2300.0 + (3400.0 - 2300.0) * frac
                }
                t < 0.70 -> {
                    val frac = (t - 0.35) / 0.35
                    3400.0 - (3400.0 - 2300.0) * frac
                }
                else -> {
                    val frac = (t - 0.70) / 0.18
                    2300.0 + (3400.0 - 2300.0) * frac
                }
            }

            val envelope = when {
                i < fadeSamples -> i.toDouble() / fadeSamples.toDouble()
                i > endSoundSample - fadeSamples -> (endSoundSample - i).toDouble() / fadeSamples.toDouble()
                else -> 1.0
            }.coerceIn(0.0, 1.0)

            phase += 2.0 * PI * freq / SAMPLE_RATE_HZ.toDouble()
            val raw = sin(phase) + 0.35 * sin(3.0 * phase) + 0.15 * sin(5.0 * phase)
            val shaped = tanh(raw * 1.45) * envelope * 32_000.0
            buffer[i] = shaped.toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return buffer
    }

    companion object {
        private const val SAMPLE_RATE_HZ = 44_100
    }
}
