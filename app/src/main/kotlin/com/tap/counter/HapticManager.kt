package com.tap.counter

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Process
import android.os.SystemClock
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.util.Locale
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.abs

interface HapticManager {
    fun executeFeedback(display: Long, languageCode: String, useSound: Boolean, useVibration: Boolean)
    fun speakSequence(numbers: List<Long>, languageCode: String, onFinished: () -> Unit)
    fun stopSpeaking()
    fun updateTtsLanguage(languageCode: String)
    fun shutdown()
}

class HapticManagerImpl(context: Context) : HapticManager {
    private val context: Context = context.applicationContext ?: context
    private val stateLock = Any()

    @Volatile private var tts: TextToSpeech? = null
    @Volatile private var isTtsReady = false
    @Volatile private var activeLanguage: String? = null
    private var initAttempts = 0

    @Volatile private var pendingNumber: Pair<Long, String>? = null
    @Volatile private var pendingSequence: Triple<List<Long>, String, () -> Unit>? = null
    private val sequenceRemaining = AtomicInteger(0)
    private val sequenceGeneration = AtomicInteger(0)
    @Volatile private var sequenceFinished: (() -> Unit)? = null
    private val utteranceCounter = AtomicInteger(0)

    private class Clip(val samples: ShortArray, val sampleRate: Int)

    private class Session(val id: String, val number: Int, val key: String, val text: String, val language: String) {
        val buffer = ByteArrayOutputStream()
        var sampleRate = 0
        var formatOk = false
        var skippingSilence = true
        var carry = 0
        var carryBytes = 0
    }

    private val clipCache = object : LruCache<String, Clip>(CLIP_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Clip): Int = value.samples.size * 2
    }
    @Volatile private var session: Session? = null
    private var lastTapAt = 0L
    @Volatile private var suppressed = false
    @Volatile private var released = false
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingRapid: Pair<Long, String>? = null

    private val settleRunnable = Runnable {
        synchronized(stateLock) {
            val pending = pendingRapid ?: return@synchronized
            pendingRapid = null
            suppressed = false
            playNumber(pending.first, pending.second)
        }
    }

    private val player = ClipPlayer()

    private val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
        vibratorManager.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
    }

    private val progressListener = object : UtteranceProgressListener() {
        override fun onBeginSynthesis(utteranceId: String?, sampleRateInHz: Int, audioFormat: Int, channelCount: Int): Unit = synchronized(stateLock) {
            val s = session ?: return
            if (utteranceId == null || utteranceId != s.id) return
            s.sampleRate = sampleRateInHz
            s.formatOk = audioFormat == AudioFormat.ENCODING_PCM_16BIT && channelCount == 1
            if (s.formatOk && !suppressed) player.start(s.number, sampleRateInHz)
        }

        override fun onAudioAvailable(utteranceId: String?, audio: ByteArray?): Unit = synchronized(stateLock) {
            val s = session ?: return
            if (utteranceId == null || audio == null || utteranceId != s.id || !s.formatOk) return
            synchronized(s.buffer) {
                if (s.buffer.size() < MAX_CLIP_BYTES) s.buffer.write(audio, 0, audio.size)
            }
            if (suppressed) return
            val chunk = chunkShorts(s, audio)
            if (chunk.isEmpty()) return
            val trimmed = trimLeading(s, chunk)
            if (trimmed.isNotEmpty()) player.append(s.number, trimmed)
        }

        override fun onStart(utteranceId: String?) = Unit

        override fun onDone(utteranceId: String?): Unit = synchronized(stateLock) {
            val s = session
            if (s != null && utteranceId == s.id) {
                player.end(s.number)
                finishClip(s)
                return
            }
            if (utteranceId != null && utteranceId.startsWith("seq_")) sequenceUtteranceDone(utteranceId)
        }

        override fun onStop(utteranceId: String?, interrupted: Boolean): Unit = synchronized(stateLock) {
            if (utteranceId != null && utteranceId.startsWith("seq_")) sequenceUtteranceDone(utteranceId)
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String?) {
            onError(utteranceId, TextToSpeech.ERROR)
        }

        override fun onError(utteranceId: String?, errorCode: Int): Unit = synchronized(stateLock) {
            val s = session
            if (s != null && utteranceId == s.id) {
                session = null
                player.end(s.number)
                speakDirect(s.text, s.language)
                return
            }
            if (utteranceId != null && utteranceId.startsWith("seq_")) sequenceUtteranceDone(utteranceId)
        }
    }

    private fun sequenceUtteranceDone(utteranceId: String): Unit = synchronized(stateLock) {
        if (sequenceGenerationOf(utteranceId) != sequenceGeneration.get()) return
        if (sequenceRemaining.decrementAndGet() != 0) return
        val callback = sequenceFinished
        sequenceFinished = null
        mainHandler.post { callback?.invoke() }
    }

    private fun sequenceGenerationOf(utteranceId: String): Int {
        val parts = utteranceId.split("_")
        return if (parts.size >= 3) parts[1].toIntOrNull() ?: -1 else -1
    }

    override fun updateTtsLanguage(languageCode: String): Unit = synchronized(stateLock) {
        ensureEngine(languageCode)
    }

    override fun executeFeedback(display: Long, languageCode: String, useSound: Boolean, useVibration: Boolean): Unit = synchronized(stateLock) {
        val now = SystemClock.uptimeMillis()
        val gap = now - lastTapAt
        lastTapAt = now
        if (useSound) {
            if (gap < RAPID_GAP_MS) {
                suppressed = true
                player.stop()
                pendingRapid = display to languageCode
                mainHandler.removeCallbacks(settleRunnable)
                mainHandler.postDelayed(settleRunnable, (gap + SETTLE_MARGIN_MS).coerceIn(MIN_SETTLE_MS, RAPID_GAP_MS))
            } else {
                mainHandler.removeCallbacks(settleRunnable)
                pendingRapid = null
                suppressed = false
                playNumber(display, languageCode)
            }
        } else {
            mainHandler.removeCallbacks(settleRunnable)
            pendingRapid = null
            suppressed = false
        }
        if (useVibration) vibrate()
    }

    private fun playNumber(display: Long, languageCode: String): Unit = synchronized(stateLock) {
        val text = display.toString()
        val key = languageCode + "|" + text

        val cached = clipCache.get(key)
        if (cached != null) {
            if (suppressed) return
            val id = nextUtteranceNumber()
            player.start(id, cached.sampleRate)
            player.append(id, cached.samples)
            player.end(id)
            return
        }

        if (tts == null || !isTtsReady) {
            pendingNumber = display to languageCode
            ensureEngine(languageCode)
            return
        }
        if (activeLanguage != languageCode) applyTtsSettings(languageCode)
        requestClip(text, languageCode, key)
    }

    private fun requestClip(text: String, languageCode: String, key: String): Unit = synchronized(stateLock) {
        val engine = tts ?: return
        val number = nextUtteranceNumber()
        val id = "clip_$number"
        session = Session(id, number, key, text, languageCode)
        val params = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, 0f) }
        if (engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, id) == TextToSpeech.ERROR) {
            session = null
            speakDirect(text, languageCode)
        }
    }

    private fun finishClip(s: Session): Unit = synchronized(stateLock) {
        session = null
        val bytes = synchronized(s.buffer) { s.buffer.toByteArray() }
        if (s.formatOk && s.sampleRate > 0 && bytes.size >= 4) {
            val clip = buildClip(bytes, s.sampleRate)
            if (clip.samples.isNotEmpty()) {
                clipCache.put(s.key, clip)
                return
            }
        }
        speakDirect(s.text, s.language)
    }

    private fun toShorts(bytes: ByteArray): ShortArray = ShortArray(bytes.size / 2) { i ->
        (((bytes[i * 2 + 1].toInt() shl 8) or (bytes[i * 2].toInt() and 0xFF))).toShort()
    }

    private fun chunkShorts(s: Session, bytes: ByteArray): ShortArray {
        if (bytes.isEmpty()) return ShortArray(0)
        val count = (s.carryBytes + bytes.size) / 2
        if (count == 0) {
            s.carry = bytes[0].toInt() and 0xFF
            s.carryBytes = 1
            return ShortArray(0)
        }
        val out = ShortArray(count)
        var bi = 0
        var si = 0
        if (s.carryBytes == 1) {
            out[0] = ((bytes[0].toInt() shl 8) or s.carry).toShort()
            s.carryBytes = 0
            bi = 1
            si = 1
        }
        while (si < count) {
            out[si] = (((bytes[bi + 1].toInt() shl 8) or (bytes[bi].toInt() and 0xFF))).toShort()
            bi += 2
            si += 1
        }
        if (bi < bytes.size) {
            s.carry = bytes[bi].toInt() and 0xFF
            s.carryBytes = 1
        }
        return out
    }

    private fun trimLeading(s: Session, chunk: ShortArray): ShortArray {
        if (!s.skippingSilence) return chunk
        val start = chunk.indexOfFirst { abs(it.toInt()) >= SILENCE_THRESHOLD }
        if (start < 0) return ShortArray(0)
        s.skippingSilence = false
        val from = (start - s.sampleRate * SILENCE_MARGIN_MS / 1000).coerceAtLeast(0)
        val out = chunk.copyOfRange(from, chunk.size)
        val ramp = minOf(s.sampleRate * EDGE_FADE_MS / 1000, out.size)
        for (i in 0 until ramp) out[i] = (out[i] * (i.toFloat() / ramp)).toInt().toShort()
        return out
    }

    private fun buildClip(bytes: ByteArray, sampleRate: Int): Clip =
        Clip(trimAndFade(toShorts(bytes), sampleRate), sampleRate)

    private fun trimAndFade(samples: ShortArray, sampleRate: Int): ShortArray {
        var start = 0
        while (start < samples.size && abs(samples[start].toInt()) < SILENCE_THRESHOLD) start++
        if (start >= samples.size) return ShortArray(0)
        var end = samples.size - 1
        while (end > start && abs(samples[end].toInt()) < SILENCE_THRESHOLD) end--

        val margin = sampleRate * SILENCE_MARGIN_MS / 1000
        start = (start - margin).coerceAtLeast(0)
        end = (end + margin).coerceAtMost(samples.size - 1)

        val out = samples.copyOfRange(start, end + 1)
        val ramp = minOf(sampleRate * EDGE_FADE_MS / 1000, out.size / 2)
        for (i in 0 until ramp) {
            val gain = i.toFloat() / ramp
            out[i] = (out[i] * gain).toInt().toShort()
            val tail = out.size - 1 - i
            out[tail] = (out[tail] * gain).toInt().toShort()
        }
        return out
    }

    private fun speakDirect(text: String, languageCode: String): Unit = synchronized(stateLock) {
        val engine = tts ?: return
        if (!isTtsReady) return
        if (activeLanguage != languageCode) applyTtsSettings(languageCode)
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "direct_" + nextUtteranceNumber())
    }

    override fun speakSequence(numbers: List<Long>, languageCode: String, onFinished: () -> Unit): Unit = synchronized(stateLock) {
        if (numbers.isEmpty()) {
            onFinished()
            return
        }

        if (tts == null || !isTtsReady) {
            pendingSequence?.let { (_, _, callback) -> mainHandler.post(callback) }
            pendingSequence = Triple(numbers, languageCode, onFinished)
            ensureEngine(languageCode)
            return
        }

        startSequence(numbers, languageCode, onFinished)
    }

    private fun startSequence(numbers: List<Long>, languageCode: String, onFinished: () -> Unit): Unit = synchronized(stateLock) {
        val engine = tts
        if (engine == null || !isTtsReady) {
            onFinished()
            return
        }
        if (activeLanguage != languageCode) applyTtsSettings(languageCode)
        sequenceFinished?.let { mainHandler.post(it) }
        val generation = sequenceGeneration.incrementAndGet()
        engine.stop()
        sequenceRemaining.set(numbers.size)
        sequenceFinished = onFinished
        numbers.forEach { value ->
            val id = "seq_${generation}_" + nextUtteranceNumber()
            val result = engine.speak(value.toString(), TextToSpeech.QUEUE_ADD, null, id)
            if (result == TextToSpeech.ERROR) sequenceUtteranceDone(id)
        }
    }

    override fun stopSpeaking(): Unit = synchronized(stateLock) {
        pendingNumber = null
        pendingSequence = null
        sequenceGeneration.incrementAndGet()
        sequenceRemaining.set(0)
        sequenceFinished = null
        pendingRapid = null
        mainHandler.removeCallbacks(settleRunnable)
        session = null
        player.stop()
        tts?.stop()
    }

    private fun ensureEngine(languageCode: String): Unit = synchronized(stateLock) {
        val engine = tts
        if (engine != null) {
            if (activeLanguage != languageCode) applyTtsSettings(languageCode)
            return
        }
        if (released || initAttempts >= MAX_INIT_ATTEMPTS) {
            failPending()
            return
        }
        initAttempts += 1
        activeLanguage = languageCode
        tts = TextToSpeech(context) { status ->
            synchronized(stateLock) {
                if (released) return@TextToSpeech
                if (status == TextToSpeech.SUCCESS) {
                    isTtsReady = true
                    tts?.setOnUtteranceProgressListener(progressListener)
                    applyTtsSettings(activeLanguage ?: languageCode)
                    flushPending()
                } else {
                    isTtsReady = false
                    tts = null
                    failPending()
                }
            }
        }
    }

    private fun failPending(): Unit = synchronized(stateLock) {
        pendingNumber = null
        pendingSequence?.let { (_, _, callback) -> mainHandler.post(callback) }
        pendingSequence = null
    }

    private fun flushPending(): Unit = synchronized(stateLock) {
        val number = pendingNumber
        pendingNumber = null
        number?.let { (display, language) -> playNumber(display, language) }

        val sequence = pendingSequence
        pendingSequence = null
        sequence?.let { (numbers, language, callback) -> startSequence(numbers, language, callback) }
    }

    private fun nextUtteranceNumber(): Int = utteranceCounter.incrementAndGet()

    private fun applyTtsSettings(languageCode: String): Unit = synchronized(stateLock) {
        val engine = tts ?: return
        try {
            val locale = Locale.forLanguageTag(languageCode)
            val result = engine.setLanguage(locale)
            activeLanguage = if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                engine.language = Locale.getDefault()
                Locale.getDefault().toLanguageTag()
            } else {
                languageCode
            }

            val audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build()
            engine.setAudioAttributes(audioAttributes)
            engine.setSpeechRate(SPEECH_RATE)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private val hasVibrator by lazy(LazyThreadSafetyMode.NONE) { vibrator.hasVibrator() }

    private fun vibrate() {
        if (!hasVibrator) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            vibrator.vibrate(vibrationEffect, vibrationTirAttributes)
        } else {
            @Suppress("DEPRECATION")
            vibrator.vibrate(vibrationEffect, vibrationAudioAttributes)
        }
    }

    private val vibrationTirAttributes: VibrationAttributes by lazy(LazyThreadSafetyMode.NONE) {
        VibrationAttributes.Builder().setUsage(VibrationAttributes.USAGE_MEDIA).build()
    }

    private val vibrationEffect: VibrationEffect by lazy(LazyThreadSafetyMode.NONE) {
        val amplitude = if (vibrator.hasAmplitudeControl()) VIBRATION_AMPLITUDE else VibrationEffect.DEFAULT_AMPLITUDE
        VibrationEffect.createOneShot(VIBRATION_MS, amplitude)
    }

    private val vibrationAudioAttributes: AudioAttributes by lazy(LazyThreadSafetyMode.NONE) {
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .build()
    }

    private inner class ClipPlayer {
        private val lock = Object()
        private var track: AudioTrack? = null
        private var trackRate = 0
        private var streamId = 0
        private var data = ShortArray(0)
        private var pos = 0
        private var ended = true
        private var fadeFrom: ShortArray? = null
        private var fadePos = 0
        private var fadeLeft = 0
        private var fadeSamples = 1
        private var chunkSamples = 1
        private var playing = false
        private var silentSamples = 0
        private var pendingRate = 0
        private var dead = false
        private var renderBuf = ShortArray(0)
        private var silenceBuf = ShortArray(0)
        @Volatile private var running = true

        private val thread = Thread({ loop() }, "tapClipPlayer").apply {
            isDaemon = true
            start()
        }

        fun start(id: Int, sampleRate: Int) {
            if (sampleRate <= 0) return
            synchronized(lock) {
                pendingRate = sampleRate
                if (pos < data.size) {
                    fadeFrom = data
                    fadePos = pos
                    fadeLeft = fadeSamples
                }
                streamId = id
                data = ShortArray(0)
                pos = 0
                ended = false
                silentSamples = 0
                lock.notifyAll()
            }
        }

        fun append(id: Int, samples: ShortArray) {
            if (samples.isEmpty()) return
            synchronized(lock) {
                if (id != streamId) return
                data += samples
                lock.notifyAll()
            }
        }

        fun end(id: Int) {
            synchronized(lock) {
                if (id == streamId) {
                    ended = true
                    val tail = minOf(fadeSamples, data.size - pos)
                    for (i in 0 until tail) {
                        val idx = data.size - 1 - i
                        data[idx] = (data[idx] * (i.toFloat() / tail)).toInt().toShort()
                    }
                }
                lock.notifyAll()
            }
        }

        fun stop() {
            synchronized(lock) {
                if (pos < data.size) {
                    fadeFrom = data
                    fadePos = pos
                    fadeLeft = fadeSamples
                }
                data = ShortArray(0)
                pos = 0
                ended = true
                streamId = 0
                lock.notifyAll()
            }
        }

        fun release() {
            running = false
            synchronized(lock) { lock.notifyAll() }
            thread.join(500)
        }

        private fun loop() {
            Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO)
            while (running) {
                try {
                    step()
                } catch (e: InterruptedException) {
                    break
                } catch (e: Exception) {
                    dropTrack()
                    try {
                        Thread.sleep(20)
                    } catch (ie: InterruptedException) {
                        break
                    }
                }
            }
            try { track?.pause() } catch (_: IllegalStateException) {}
            try { track?.release() } catch (_: IllegalStateException) {}
            track = null
        }

        private fun step() {
            var t: AudioTrack?
            var hasWork: Boolean
            var finished: Boolean
            synchronized(lock) {
                val rate = pendingRate
                if (rate > 0 && (track == null || trackRate != rate)) {
                    createTrack(rate)
                    pendingRate = 0
                }
                t = track
                hasWork = pos < data.size || fadeLeft > 0
                finished = ended && pos >= data.size && fadeLeft <= 0
            }

            if (t == null) {
                synchronized(lock) { lock.wait(50) }
                return
            }

            if (!hasWork) {
                if (finished) {
                    if (playing) {
                        writeAll(t, silenceBuf)
                        silentSamples += chunkSamples
                        if (silentSamples >= trackRate / 10) {
                            t.pause()
                            playing = false
                        }
                    } else {
                        synchronized(lock) { lock.wait(100) }
                    }
                } else {
                    synchronized(lock) { lock.wait(20) }
                }
                return
            }

            if (!playing) {
                t.play()
                playing = true
            }
            writeAll(t, renderChunk())
            if (dead) {
                dead = false
                dropTrack()
            }
        }

        private fun dropTrack() {
            synchronized(lock) {
                try { track?.release() } catch (_: IllegalStateException) {}
                track = null
                if (pendingRate == 0) pendingRate = trackRate
                trackRate = 0
                playing = false
            }
        }

        private fun renderChunk(): ShortArray {
            val buf = renderBuf
            synchronized(lock) {
                for (i in buf.indices) {
                    if (fadeLeft > 0) {
                        val from = fadeFrom
                        val old = if (from != null && fadePos < from.size) from[fadePos++] else 0
                        buf[i] = (old * (fadeLeft.toFloat() / fadeSamples)).toInt().toShort()
                        fadeLeft -= 1
                    } else {
                        buf[i] = if (pos < data.size) data[pos++] else 0
                    }
                }
            }
            return buf
        }

        private fun createTrack(rate: Int) {
            try { track?.release() } catch (_: IllegalStateException) {}
            track = null
            trackRate = 0
            fadeSamples = maxOf(1, rate * CROSSFADE_MS / 1000)
            chunkSamples = maxOf(1, rate * CHUNK_MS / 1000)
            renderBuf = ShortArray(chunkSamples)
            silenceBuf = ShortArray(chunkSamples)
            val minBuffer = AudioTrack.getMinBufferSize(rate, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ASSISTANCE_ACCESSIBILITY)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STREAM)
                .setBufferSizeInBytes(maxOf(minBuffer, chunkSamples * 8))
                .build()
            trackRate = rate
            playing = false
        }

        private fun writeAll(t: AudioTrack, buf: ShortArray) {
            var offset = 0
            while (offset < buf.size && running) {
                val written = t.write(buf, offset, buf.size - offset)
                if (written < 0) {
                    dead = true
                    return
                }
                if (written == 0) {
                    Thread.yield()
                    continue
                }
                offset += written
            }
        }
    }

    private companion object {
        const val VIBRATION_MS = 30L
        const val VIBRATION_AMPLITUDE = 178
        const val CLIP_CACHE_BYTES = 2 * 1024 * 1024
        const val RAPID_GAP_MS = 220L
        const val MIN_SETTLE_MS = 120L
        const val SETTLE_MARGIN_MS = 70L
        const val SPEECH_RATE = 1.1f
        const val MAX_INIT_ATTEMPTS = 3
        const val MAX_CLIP_BYTES = 96 * 1024
        const val SILENCE_THRESHOLD = 80
        const val SILENCE_MARGIN_MS = 3
        const val EDGE_FADE_MS = 8
        const val CROSSFADE_MS = 8
        const val CHUNK_MS = 10
    }

    override fun shutdown(): Unit = synchronized(stateLock) {
        released = true
        stopSpeaking()
        mainHandler.removeCallbacksAndMessages(null)
        player.release()
        tts?.shutdown()
        tts = null
        isTtsReady = false
        activeLanguage = null
    }
}
