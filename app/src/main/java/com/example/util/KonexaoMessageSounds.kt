package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.SystemClock
import java.util.Collections
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Efeitos sonoros leves e exclusivos da Konexão para envio e receção de mensagens.
 * Sintetizados em tempo real via AudioTrack (sem ficheiros externos pesados),
 * respeitando o modo silencioso/vibração do sistema.
 */
object KonexaoMessageSounds {
    private const val SAMPLE_RATE = 44100
    private const val SENT_COOLDOWN_MS = 120L
    private const val RECEIVED_COOLDOWN_MS = 350L
    private const val MAX_SEEN_IDS = 200

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "konexao-msg-sounds").apply { isDaemon = true }
    }

    @Volatile
    private var lastSentAtMs: Long = 0L

    @Volatile
    private var lastReceivedAtMs: Long = 0L

    private val playedReceivedIds: MutableSet<String> = Collections.synchronizedSet(
        LinkedHashSet<String>(),
    )

    private val sentSamples: ShortArray by lazy { synthesizeSentTone() }
    private val receivedSamples: ShortArray by lazy { synthesizeReceivedTone() }

    /**
     * Som curto e nítido de envio (~115 ms): toque ascendente moderno.
     */
    fun playSent(context: Context) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastSentAtMs < SENT_COOLDOWN_MS) return
        lastSentAtMs = now
        playAsync(context.applicationContext, sentSamples, gain = 0.42f)
    }

    /**
     * Som suave e distintivo de receção (~210 ms): duas notas harmónicas Konexão.
     */
    fun playReceived(context: Context, messageId: String? = null) {
        if (!messageId.isNullOrBlank()) {
            synchronized(playedReceivedIds) {
                if (!playedReceivedIds.add(messageId)) return
                while (playedReceivedIds.size > MAX_SEEN_IDS) {
                    val iterator = playedReceivedIds.iterator()
                    if (iterator.hasNext()) {
                        iterator.next()
                        iterator.remove()
                    } else {
                        break
                    }
                }
            }
        }
        val now = SystemClock.elapsedRealtime()
        if (now - lastReceivedAtMs < RECEIVED_COOLDOWN_MS) return
        lastReceivedAtMs = now
        playAsync(context.applicationContext, receivedSamples, gain = 0.50f)
    }

    private fun playAsync(appContext: Context, samples: ShortArray, gain: Float) {
        if (!canPlaySound(appContext)) return
        executor.execute {
            runCatching {
                val byteCount = samples.size * 2
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(byteCount)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                try {
                    track.setVolume(gain)
                    track.write(samples, 0, samples.size)
                    track.play()
                    val durationMs = ((samples.size.toLong() * 1000L) / SAMPLE_RATE) + 40L
                    Thread.sleep(durationMs)
                } finally {
                    runCatching { track.stop() }
                    runCatching { track.release() }
                }
            }
        }
    }

    private fun canPlaySound(context: Context): Boolean = runCatching {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
        audioManager == null || audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL
    }.getOrDefault(false)

    private fun synthesizeSentTone(): ShortArray {
        val durationMs = 115
        val totalSamples = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(totalSamples)
        var phase = 0.0
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            val progress = i.toDouble() / totalSamples
            // Deslize suave de C5 (523 Hz) para G5 (784 Hz)
            val freq = 523.25 + (783.99 - 523.25) * smoothStep(progress)
            phase += 2.0 * PI * freq / SAMPLE_RATE
            val attack = (i / (SAMPLE_RATE * 0.008)).coerceIn(0.0, 1.0)
            val decay = exp(-t * 24.0)
            val endFade = ((totalSamples - i) / (SAMPLE_RATE * 0.012)).coerceIn(0.0, 1.0)
            val wave = sin(phase) * 0.82 + sin(phase * 2.0) * 0.18
            val value = (wave * attack * decay * endFade * Short.MAX_VALUE * 0.72)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = value.toShort()
        }
        return out
    }

    private fun synthesizeReceivedTone(): ShortArray {
        val durationMs = 215
        val totalSamples = (SAMPLE_RATE * durationMs) / 1000
        val out = ShortArray(totalSamples)
        val secondNoteStart = (SAMPLE_RATE * 0.075).toInt()
        for (i in 0 until totalSamples) {
            val t = i.toDouble() / SAMPLE_RATE
            // 1.ª nota: E5 (659.25 Hz)
            val env1 = noteEnvelope(t, attackSec = 0.008, decayRate = 18.0)
            val s1 = (sin(2.0 * PI * 659.25 * t) * 0.82 + sin(2.0 * PI * 1318.5 * t) * 0.18) * env1

            // 2.ª nota: B5 (987.77 Hz)
            val s2 = if (i >= secondNoteStart) {
                val t2 = (i - secondNoteStart).toDouble() / SAMPLE_RATE
                val env2 = noteEnvelope(t2, attackSec = 0.008, decayRate = 15.0)
                (sin(2.0 * PI * 987.77 * t2) * 0.80 + sin(2.0 * PI * 1975.54 * t2) * 0.20) * env2
            } else {
                0.0
            }

            val endFade = ((totalSamples - i) / (SAMPLE_RATE * 0.018)).coerceIn(0.0, 1.0)
            val combined = (s1 * 0.65 + s2 * 0.78) * endFade
            val value = (combined * Short.MAX_VALUE * 0.62)
                .toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            out[i] = value.toShort()
        }
        return out
    }

    private fun noteEnvelope(t: Double, attackSec: Double, decayRate: Double): Double {
        if (t < 0.0) return 0.0
        val attack = (t / attackSec).coerceIn(0.0, 1.0)
        return attack * exp(-t * decayRate)
    }

    private fun smoothStep(x: Double): Double {
        val c = x.coerceIn(0.0, 1.0)
        return c * c * (3.0 - 2.0 * c)
    }
}
