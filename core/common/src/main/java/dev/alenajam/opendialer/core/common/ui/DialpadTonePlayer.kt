package dev.alenajam.opendialer.core.common.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.media.ToneGenerator
import android.os.Handler
import android.os.Looper
import dev.alenajam.opendialer.core.common.SharedPreferenceHelper
import java.io.File
import java.io.RandomAccessFile
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

/** Dialpad keypress sound styles. Localized labels live in feature-settings strings. */
enum class DialpadToneStyle(val key: String) {
    STANDARD("standard"),
    PIANO("piano"),
    WATER_DROP("water_drop"),
    MECHANICAL("mechanical"),
    SCIFI("scifi");

    companion object {
        fun fromKey(key: String?): DialpadToneStyle =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: STANDARD
    }
}

/**
 * Keypress tones: "Standard" uses the real system [ToneGenerator] DTMF tones, while the other
 * styles synthesize a tiny PCM clip once per key on a background thread and cache it in a
 * [SoundPool], so every later press is just a native play call.
 */
object DialpadToneEngine {
    private const val SAMPLE_RATE = 44100

    private val ioExecutor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val soundIdCache = ConcurrentHashMap<String, Int>()
    private val inFlight = ConcurrentHashMap.newKeySet<String>()

    // Only touched on the main thread, inside load registration and onSampleLoaded.
    private val pendingLoads = HashMap<Int, String>()

    private var soundPool: SoundPool? = null
    private var toneGenerator: ToneGenerator? = null

    /** Must be called on the main thread before any load is queued. */
    private fun soundPoolFor(context: Context): SoundPool {
        soundPool?.let { return it }
        val attributes = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val pool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attributes)
            .build()
        pool.setOnLoadCompleteListener { _, sampleId, status ->
            // Always hop to mainHandler so the pendingLoads[sampleId] entry written after
            // pool.load(...) returns has run even if SoundPool fires the callback synchronously.
            mainHandler.post { onSampleLoaded(sampleId, status) }
        }
        soundPool = pool
        return pool
    }

    private fun onSampleLoaded(sampleId: Int, status: Int) {
        val cacheKey = pendingLoads.remove(sampleId) ?: return
        inFlight.remove(cacheKey)
        if (status == 0) {
            soundIdCache[cacheKey] = sampleId
            soundPool?.play(sampleId, 1f, 1f, 1, 0, 1f)
        }
    }

    private fun toneGeneratorFor(): ToneGenerator? {
        toneGenerator?.let { return it }
        return try {
            ToneGenerator(AudioManager.STREAM_DTMF, 80).also { toneGenerator = it }
        } catch (_: Exception) {
            null
        }
    }

    fun play(context: Context, digit: String, style: DialpadToneStyle) {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            mainHandler.post { play(context, digit, style) }
            return
        }

        if (style == DialpadToneStyle.STANDARD) {
            val toneType = toneTypeFor(digit) ?: return
            try {
                toneGeneratorFor()?.startTone(toneType, 160)
            } catch (_: Exception) {
            }
            return
        }

        val cacheKey = "${style.key}:$digit"
        val cachedId = soundIdCache[cacheKey]
        if (cachedId != null) {
            soundPool?.play(cachedId, 1f, 1f, 1, 0, 1f)
            return
        }

        if (!inFlight.add(cacheKey)) return
        val appContext = context.applicationContext
        val pool = soundPoolFor(appContext)

        ioExecutor.execute {
            try {
                val pcm = synthesize(style, digit)
                if (pcm.isEmpty()) {
                    inFlight.remove(cacheKey)
                    return@execute
                }
                val wavFile = File(appContext.cacheDir, "dtmf_${style.key}_${digit.hashCode()}.wav")
                writeWav(wavFile, pcm)
                mainHandler.post {
                    val soundId = try {
                        pool.load(wavFile.absolutePath, 1)
                    } catch (_: Exception) {
                        0
                    }
                    if (soundId != 0) {
                        pendingLoads[soundId] = cacheKey
                    } else {
                        inFlight.remove(cacheKey)
                    }
                }
            } catch (_: Exception) {
                inFlight.remove(cacheKey)
            }
        }
    }

    fun stop() {
        try {
            toneGenerator?.stopTone()
        } catch (_: Exception) {
        }
    }

    private fun toneTypeFor(digit: String): Int? = when (digit) {
        "0" -> ToneGenerator.TONE_DTMF_0
        "1" -> ToneGenerator.TONE_DTMF_1
        "2" -> ToneGenerator.TONE_DTMF_2
        "3" -> ToneGenerator.TONE_DTMF_3
        "4" -> ToneGenerator.TONE_DTMF_4
        "5" -> ToneGenerator.TONE_DTMF_5
        "6" -> ToneGenerator.TONE_DTMF_6
        "7" -> ToneGenerator.TONE_DTMF_7
        "8" -> ToneGenerator.TONE_DTMF_8
        "9" -> ToneGenerator.TONE_DTMF_9
        "*" -> ToneGenerator.TONE_DTMF_S
        "#" -> ToneGenerator.TONE_DTMF_P
        else -> null
    }

    private fun writeWav(file: File, pcm: ShortArray) {
        val dataSize = pcm.size * 2
        val byteRate = SAMPLE_RATE * 2
        RandomAccessFile(file, "rw").use { raf ->
            raf.setLength(0)
            raf.writeBytes("RIFF")
            raf.write(intLE(36 + dataSize))
            raf.writeBytes("WAVE")
            raf.writeBytes("fmt ")
            raf.write(intLE(16))
            raf.write(shortLE(1))
            raf.write(shortLE(1))
            raf.write(intLE(SAMPLE_RATE))
            raf.write(intLE(byteRate))
            raf.write(shortLE(2))
            raf.write(shortLE(16))
            raf.writeBytes("data")
            raf.write(intLE(dataSize))
            val bytes = ByteArray(dataSize)
            for (i in pcm.indices) {
                val v = pcm[i].toInt()
                bytes[i * 2] = (v and 0xFF).toByte()
                bytes[i * 2 + 1] = ((v shr 8) and 0xFF).toByte()
            }
            raf.write(bytes)
        }
    }

    private fun intLE(v: Int) = byteArrayOf(
        (v and 0xFF).toByte(),
        ((v shr 8) and 0xFF).toByte(),
        ((v shr 16) and 0xFF).toByte(),
        ((v shr 24) and 0xFF).toByte()
    )

    private fun shortLE(v: Int) = byteArrayOf(
        (v and 0xFF).toByte(),
        ((v shr 8) and 0xFF).toByte()
    )

    private fun synthesize(style: DialpadToneStyle, digit: String): ShortArray = when (style) {
        DialpadToneStyle.PIANO -> synthesizePiano(digit)
        DialpadToneStyle.WATER_DROP -> synthesizeWaterDrop(digit)
        DialpadToneStyle.MECHANICAL -> synthesizeMechanical(digit)
        DialpadToneStyle.SCIFI -> synthesizeSciFi(digit)
        DialpadToneStyle.STANDARD -> ShortArray(0)
    }

    private fun digitIndex(digit: String): Int = when (digit) {
        "1", "2", "3", "4", "5", "6", "7", "8", "9" -> digit.toInt()
        "0" -> 0
        "*" -> 10
        "#" -> 11
        else -> 5
    }

    /** 1-9 map to a C-major run (C4..D5), with 0 / * / # as lower & upper bookend notes. */
    private fun noteFrequency(digit: String): Double = when (digit) {
        "1" -> 261.63
        "2" -> 293.66
        "3" -> 329.63
        "4" -> 349.23
        "5" -> 392.00
        "6" -> 440.00
        "7" -> 493.88
        "8" -> 523.25
        "9" -> 587.33
        "0" -> 130.81
        "*" -> 659.25
        "#" -> 783.99
        else -> 440.0
    }

    private fun toShort(value: Double): Short =
        (value * Short.MAX_VALUE * 0.85)
            .toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()

    private fun synthesizePiano(digit: String): ShortArray {
        val freq = noteFrequency(digit)
        val samples = (SAMPLE_RATE * 0.42).toInt()
        val attackSamples = (SAMPLE_RATE * 0.004).toInt().coerceAtLeast(1)
        return ShortArray(samples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val attack = if (i < attackSamples) i.toDouble() / attackSamples else 1.0
            val env = attack * exp(-3.6 * t)
            val wave = 0.55 * sin(2 * PI * freq * t) +
                0.24 * sin(2 * PI * freq * 2 * t) +
                0.12 * sin(2 * PI * freq * 3 * t) +
                0.06 * sin(2 * PI * freq * 4 * t)
            toShort(env * wave)
        }
    }

    private fun synthesizeWaterDrop(digit: String): ShortArray {
        val baseFreq = 650.0 + digitIndex(digit) * 45.0
        val samples = (SAMPLE_RATE * 0.26).toInt()
        val random = Random(digit.hashCode())
        var phase = 0.0
        return ShortArray(samples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val freq = baseFreq * exp(-14.0 * t) + 220.0
            phase += 2 * PI * freq / SAMPLE_RATE
            val splash = if (t < 0.012) random.nextDouble(-1.0, 1.0) * exp(-300.0 * t) * 0.25 else 0.0
            toShort((sin(phase) * exp(-9.0 * t) + splash) * 0.94)
        }
    }

    private fun synthesizeMechanical(digit: String): ShortArray {
        val samples = (SAMPLE_RATE * 0.07).toInt()
        val random = Random(digit.hashCode() * 31 + 17)
        val thockFreq = 130.0 + digitIndex(digit) * 6.0
        return ShortArray(samples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val click = random.nextDouble(-1.0, 1.0) * exp(-420.0 * t)
            val thock = sin(2 * PI * thockFreq * t) * exp(-55.0 * t)
            toShort((click * 0.55 + thock * 0.55) * 0.94)
        }
    }

    private fun synthesizeSciFi(digit: String): ShortArray {
        val startFreq = 280.0 + digitIndex(digit) * 60.0
        val endFreq = startFreq * 2.4
        val durationSec = 0.16
        val samples = (SAMPLE_RATE * durationSec).toInt()
        var phase = 0.0
        return ShortArray(samples) { i ->
            val t = i.toDouble() / SAMPLE_RATE
            val progress = (t / durationSec).coerceIn(0.0, 1.0)
            val freq = startFreq + (endFreq - startFreq) * progress
            phase += 2 * PI * freq / SAMPLE_RATE
            toShort(sign(sin(phase)) * exp(-9.0 * t) * 0.59)
        }
    }
}

/** Per-screen dialpad tone player; keeps the existing start/stop/release API used by the dialer. */
class DialpadTonePlayer(private val context: Context) {
    fun start(digit: Char) {
        if (!SharedPreferenceHelper.isDialpadSoundEnabled(context)) return
        val style = DialpadToneStyle.fromKey(SharedPreferenceHelper.getDialpadToneStyle(context))
        DialpadToneEngine.play(context, digit.toString(), style)
    }

    fun stop() = DialpadToneEngine.stop()

    fun release() = DialpadToneEngine.stop()

    companion object {
        /** Plays a sample of [style] for the Settings tone picker, ignoring the sound toggle. */
        fun preview(context: Context, style: DialpadToneStyle) {
            DialpadToneEngine.stop()
            DialpadToneEngine.play(context, "5", style)
        }
    }
}
