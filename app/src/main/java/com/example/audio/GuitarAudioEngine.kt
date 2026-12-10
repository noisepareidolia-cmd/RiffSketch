package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import com.example.model.BaseDuration
import com.example.model.GuitarTuning
import com.example.model.KnobState
import com.example.model.NoteDuration
import com.example.model.TabBar
import com.example.model.TabNote
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

data class AudioPlaybackSnapshot(
    val bpm: Int = 120,
    val clickEnabled: Boolean = true,
    val guitarKnob: KnobState = KnobState(90),
    val driveKnob: KnobState = KnobState(45),
    val toneKnob: KnobState = KnobState(72),
    val clickKnob: KnobState = KnobState(75),
    val tuning: GuitarTuning = GuitarTuning.STANDARD_E,
    val bars: List<TabBar> = emptyList()
)

private class KarplusVoice {
    var active = false
    var stringIndex = -1
    var buffer = FloatArray(1)
    var writeIdx = 0
    var basePeriod = 100f
    var decay = 0.994f
    var brightness = 0.5f
    var prevSample = 0f
    var ageSamples = 0
    var maxSamples = 44100
    var gain = 1.0f
    var hasBend = false
    var hasSlide = false
    var hasVibrato = false
    var isHarmonic = false
    var sampleRate = 44100

    fun trigger(
        stringIdx: Int,
        freqHz: Double,
        sampleRate: Int,
        note: TabNote,
        durationSeconds: Float,
        rng: Random
    ) {
        this.stringIndex = stringIdx
        this.sampleRate = sampleRate
        val effectiveFreq = if (note.harmonic) freqHz * 2.0 else freqHz
        val period = (sampleRate / effectiveFreq).toFloat().coerceIn(18f, 2200f)
        val bufLen = (period.roundToInt() + 24).coerceIn(32, 2400)
        buffer = FloatArray(bufLen)
        basePeriod = period

        var lp = 0f
        val initCount = period.roundToInt().coerceAtMost(bufLen)
        for (i in 0 until initCount) {
            val white = rng.nextFloat() * 2f - 1f
            val body = sin(2.0 * PI * i / period).toFloat() * (if (note.harmonic) 0.72f else if (note.hammerPull) 0.60f else 0.35f)
            val noiseMix = when {
                note.harmonic -> 0.20f
                note.hammerPull -> 0.28f
                else -> 0.72f
            }
            lp = lp * 0.55f + (white * noiseMix + body) * 0.45f
            buffer[i] = lp
        }
        writeIdx = 0
        prevSample = 0f
        ageSamples = 0
        hasBend = note.bend
        hasSlide = note.slide
        hasVibrato = note.vibrato
        isHarmonic = note.harmonic

        decay = when {
            note.deadNote -> 0.72f
            note.palmMute -> 0.964f
            note.letRing -> 0.9975f
            note.harmonic -> 0.9968f
            durationSeconds >= 0.7f -> 0.9965f
            else -> 0.9945f
        }
        brightness = when {
            note.deadNote -> 0.24f
            note.palmMute -> 0.28f
            note.harmonic -> 0.18f
            else -> 0.48f
        }
        maxSamples = when {
            note.deadNote -> (sampleRate * 0.07f).toInt()
            note.palmMute -> (sampleRate * 0.34f).toInt()
            note.letRing -> (sampleRate * 2.6f).toInt()
            else -> (sampleRate * maxOf(0.85f, durationSeconds * 1.45f)).toInt()
        }
        gain = when {
            note.ghostNote -> 0.45f
            note.accent -> 1.28f
            note.hammerPull -> 0.80f
            else -> 0.92f
        }
        active = true
    }

    fun nextSample(): Float {
        if (!active) return 0f

        var dynamicPeriod = basePeriod
        val timeSec = ageSamples / sampleRate.toFloat()

        if (hasBend) {
            // Smooth +2 semitone bend up over first 0.25s
            val t = (timeSec / 0.25f).coerceIn(0f, 1f)
            val semitones = 2.0f * t
            dynamicPeriod /= 2.0.pow(semitones / 12.0).toFloat()
        }
        if (hasSlide) {
            // Slide from -2 semitones up into target pitch over 0.14s
            val t = (timeSec / 0.14f).coerceIn(0f, 1f)
            val semitones = -2.0f * (1f - t)
            dynamicPeriod /= 2.0.pow(semitones / 12.0).toFloat()
        }
        if (hasVibrato) {
            val lfo = sin(2.0 * PI * 5.6 * timeSec).toFloat()
            val semitones = lfo * 0.26f
            dynamicPeriod /= 2.0.pow(semitones / 12.0).toFloat()
        }

        val clampedPeriod = dynamicPeriod.coerceIn(14f, (buffer.size - 2).toFloat())
        val readPos = (writeIdx - clampedPeriod + buffer.size) % buffer.size
        val idx0 = readPos.toInt() % buffer.size
        val idx1 = (idx0 + 1) % buffer.size
        val frac = readPos - readPos.toInt()
        val delayed = buffer[idx0] * (1f - frac) + buffer[idx1] * frac

        val filtered = (delayed * (1f - brightness) + prevSample * brightness) * decay
        prevSample = delayed
        buffer[writeIdx] = filtered
        writeIdx = (writeIdx + 1) % buffer.size
        ageSamples++
        if (ageSamples >= maxSamples) {
            active = false
        }
        return delayed * gain
    }
}

private class ClickVoice {
    var active = false
    var phase = 0.0
    var phaseInc = 0.0
    var env = 0f

    fun trigger(isBarDownbeat: Boolean, sampleRate: Int) {
        val freq = if (isBarDownbeat) 1680.0 else 1120.0
        phase = 0.0
        phaseInc = 2.0 * PI * freq / sampleRate
        env = if (isBarDownbeat) 1.0f else 0.65f
        active = true
    }

    fun nextSample(): Float {
        if (!active) return 0f
        val out = sin(phase).toFloat() * env
        phase += phaseInc
        env *= 0.9935f
        if (env < 0.002f) {
            active = false
        }
        return out
    }
}

interface AudioPlaybackController {
    fun updateSnapshot(newSnapshot: AudioPlaybackSnapshot)
    fun previewNote(
        stringIndex: Int,
        note: TabNote,
        duration: NoteDuration = NoteDuration(BaseDuration.QUARTER)
    )
    fun start(
        startBarIndex: Int = 0,
        startEventIndex: Int = 0,
        onEventChanged: (barIndex: Int, eventIndex: Int) -> Unit
    )
    fun stop()
}

class GuitarAudioEngine : AudioPlaybackController {
    private val sampleRate = 44100
    @Volatile
    private var snapshot = AudioPlaybackSnapshot()
    @Volatile
    private var isLoopRunning = false
    @Volatile
    private var pendingSeek: Pair<Int, Int>? = null
    @Volatile
    private var eventCallback: ((Int, Int) -> Unit)? = null

    private var audioThread: Thread? = null
    private val voices = Array(16) { KarplusVoice() }
    private var voiceCursor = 0
    private val clickVoice = ClickVoice()
    private val pendingPreviewLock = Any()
    private val pendingPreviews = ArrayDeque<Pair<Int, TabNote>>()

    override fun updateSnapshot(newSnapshot: AudioPlaybackSnapshot) {
        snapshot = newSnapshot
    }

    override fun previewNote(
        stringIndex: Int,
        note: TabNote,
        duration: NoteDuration
    ) {
        if (note.tie) return
        synchronized(pendingPreviewLock) {
            pendingPreviews.addLast(stringIndex to note)
        }
        if (!isLoopRunning) {
            playSinglePreviewBurst(stringIndex, note, duration)
        }
    }

    private fun playSinglePreviewBurst(stringIndex: Int, note: TabNote, duration: NoteDuration) {
        Thread {
            val snap = snapshot
            val midi = (snap.tuning.openMidiNotes.getOrElse(stringIndex) { 40 } + note.fret).coerceIn(24, 96)
            val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)
            val sec = (duration.quarterMultiplier * (60.0 / snap.bpm.coerceIn(50, 300))).toFloat()
            val voice = KarplusVoice().apply {
                trigger(stringIndex, freq, sampleRate, note, sec, Random.Default)
            }
            val durationSamples = (sampleRate * 0.55f).toInt()
            val minBuf = runCatching {
                AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
            }.getOrDefault(2048).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull() ?: return@Thread

            try {
                track.play()
                val pcm = ShortArray(1024)
                var lpState = 0f
                var written = 0
                while (written < durationSamples && !isLoopRunning) {
                    val count = minOf(pcm.size, durationSamples - written)
                    for (i in 0 until count) {
                        val raw = voice.nextSample()
                        val processed = processGuitarBus(raw, snap, lpState).also { lpState = it.second }.first
                        pcm[i] = (processed.coerceIn(-1f, 1f) * 32767f).toInt().toShort()
                    }
                    track.write(pcm, 0, count)
                    written += count
                }
                track.stop()
            } catch (_: Throwable) {
            } finally {
                runCatching { track.release() }
            }
        }.start()
    }

    override fun start(
        startBarIndex: Int,
        startEventIndex: Int,
        onEventChanged: (barIndex: Int, eventIndex: Int) -> Unit
    ) {
        eventCallback = onEventChanged
        if (isLoopRunning) {
            pendingSeek = startBarIndex.coerceAtLeast(0) to startEventIndex.coerceAtLeast(0)
            return
        }
        val previousThread = audioThread
        pendingSeek = null
        isLoopRunning = true

        audioThread = Thread {
            runCatching { previousThread?.join(250) }
            if (!isLoopRunning) return@Thread

            runCatching { Process.setThreadPriority(Process.THREAD_PRIORITY_AUDIO) }
            val minBuf = runCatching {
                AudioTrack.getMinBufferSize(
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                )
            }.getOrDefault(2048).coerceAtLeast(2048)

            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            }.getOrNull()

            if (track == null) {
                isLoopRunning = false
                eventCallback?.invoke(-1, -1)
                return@Thread
            }

            try {
                track.play()
                val chunkSize = 512
                val pcm = ShortArray(chunkSize)
                var barIdx = startBarIndex.coerceAtLeast(0)
                var eventIdx = startEventIndex.coerceAtLeast(0)
                var samplesUntilNextEvent = 0
                var samplesUntilNextClick = 0
                var clickBeatIdx = 0
                var isFirstStartEvent = true
                var toneLp = 0f
                val rng = Random.Default

                while (isLoopRunning) {
                    val snap = snapshot
                    val bars = snap.bars
                    if (bars.isEmpty()) {
                        Thread.sleep(20)
                        continue
                    }

                    val jump = pendingSeek
                    if (jump != null) {
                        pendingSeek = null
                        val safeBar = jump.first.coerceIn(0, bars.lastIndex)
                        val evSize = bars[safeBar].events.size
                        val safeEv = if (evSize > 0) jump.second.coerceIn(0, evSize - 1) else 0
                        barIdx = safeBar
                        eventIdx = safeEv
                        samplesUntilNextEvent = 0
                        samplesUntilNextClick = 0
                        clickBeatIdx = 0
                        isFirstStartEvent = true
                        voices.forEach { it.active = false }
                    }

                    synchronized(pendingPreviewLock) {
                        while (pendingPreviews.isNotEmpty()) {
                            val (strIdx, note) = pendingPreviews.removeFirst()
                            triggerStringNote(strIdx, note, snap.tuning, 0.4f, rng)
                        }
                    }

                    for (i in 0 until chunkSize) {
                        if (samplesUntilNextEvent <= 0) {
                            if (barIdx >= bars.size) barIdx = 0
                            val curBar = bars[barIdx]
                            if (curBar.events.isNotEmpty()) {
                                if (eventIdx >= curBar.events.size) {
                                    eventIdx = 0
                                }
                                val event = curBar.events[eventIdx]
                                eventCallback?.invoke(barIdx, eventIdx)

                                val eventSec = (event.duration.quarterMultiplier * (60.0 / snap.bpm.coerceIn(50, 300))).toFloat()
                                event.notes.forEach { (stringIdx, tabNote) ->
                                    if (stringIdx in 0 until snap.tuning.stringCount && !tabNote.tie) {
                                        // Damp any existing note on the same physical string (except tie)
                                        voices.forEach { v ->
                                            if (v.active && v.stringIndex == stringIdx) {
                                                v.active = false
                                            }
                                        }
                                        triggerStringNote(stringIdx, tabNote, snap.tuning, eventSec, rng)
                                    }
                                }

                                if (isFirstStartEvent) {
                                    isFirstStartEvent = false
                                    if (eventIdx == 0) {
                                        samplesUntilNextClick = 0
                                        clickBeatIdx = 0
                                    } else {
                                        val startTicksOffset = curBar.events.take(eventIdx).sumOf { it.duration.ticks }
                                        val beatTicks = curBar.timeSignature.ticksPerBeat.coerceAtLeast(1)
                                        val numBeats = curBar.timeSignature.numerator.coerceAtLeast(1)
                                        val ticksIntoBeat = startTicksOffset % beatTicks
                                        val currentBeatIndex = (startTicksOffset / beatTicks) % numBeats
                                        if (ticksIntoBeat == 0) {
                                            samplesUntilNextClick = 0
                                            clickBeatIdx = currentBeatIndex
                                        } else {
                                            val ticksUntilNextBeat = beatTicks - ticksIntoBeat
                                            val secUntilNextBeat = (ticksUntilNextBeat / 24.0) * (60.0 / snap.bpm.coerceIn(50, 300))
                                            samplesUntilNextClick = (sampleRate * secUntilNextBeat).roundToInt().coerceAtLeast(1)
                                            clickBeatIdx = (currentBeatIndex + 1) % numBeats
                                        }
                                    }
                                } else if (eventIdx == 0) {
                                    samplesUntilNextClick = 0
                                    clickBeatIdx = 0
                                }

                                samplesUntilNextEvent = (sampleRate * eventSec).roundToInt().coerceAtLeast(256)
                                eventIdx++
                                if (eventIdx >= curBar.events.size) {
                                    eventIdx = 0
                                    barIdx = (barIdx + 1) % bars.size
                                }
                            } else {
                                samplesUntilNextEvent = 4096
                            }
                        }

                        if (samplesUntilNextClick <= 0) {
                            val activeBar = bars.getOrNull(barIdx) ?: bars.first()
                            val beatQuarters = activeBar.timeSignature.ticksPerBeat / 24.0
                            val beatSamples = (sampleRate * beatQuarters * (60.0 / snap.bpm.coerceIn(50, 300)))
                                .roundToInt()
                                .coerceAtLeast(512)
                            if (snap.clickEnabled) {
                                clickVoice.trigger(clickBeatIdx == 0, sampleRate)
                            }
                            clickBeatIdx = (clickBeatIdx + 1) % activeBar.timeSignature.numerator.coerceAtLeast(1)
                            samplesUntilNextClick = beatSamples
                        }

                        var rawGuitar = 0f
                        for (v in voices) {
                            if (v.active) {
                                rawGuitar += v.nextSample()
                            }
                        }

                        val (guitarOut, newLp) = processGuitarBus(rawGuitar, snap, toneLp)
                        toneLp = newLp

                        val clickVol = if (snap.clickEnabled) 0.34f else 0f
                        val clickOut = clickVoice.nextSample() * clickVol

                        val mixed = (guitarOut + clickOut).coerceIn(-0.98f, 0.98f)
                        pcm[i] = (mixed * 32767f).toInt().toShort()
                        samplesUntilNextEvent--
                        samplesUntilNextClick--
                    }

                    track.write(pcm, 0, chunkSize)
                }
            } catch (_: Throwable) {
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
                voices.forEach { it.active = false }
                if (!isLoopRunning) {
                    eventCallback?.invoke(-1, -1)
                }
            }
        }.also { it.start() }
    }

    override fun stop() {
        isLoopRunning = false
        pendingSeek = null
    }

    private fun triggerStringNote(
        stringIdx: Int,
        note: TabNote,
        tuning: GuitarTuning,
        durationSeconds: Float,
        rng: Random
    ) {
        val openMidi = tuning.openMidiNotes.getOrElse(stringIdx) { 40 }
        val midi = (openMidi + note.fret).coerceIn(24, 96)
        val freq = 440.0 * 2.0.pow((midi - 69) / 12.0)

        val voice = voices.firstOrNull { !it.active } ?: voices[voiceCursor].also {
            voiceCursor = (voiceCursor + 1) % voices.size
        }
        voice.trigger(stringIdx, freq, sampleRate, note, durationSeconds, rng)
    }

    private fun processGuitarBus(
        rawSample: Float,
        snap: AudioPlaybackSnapshot,
        prevLp: Float
    ): Pair<Float, Float> {
        if (snap.guitarKnob.isMuted || snap.guitarKnob.value <= 0) {
            return 0f to prevLp
        }

        val driveAmt = if (snap.driveKnob.isMuted) 0f else snap.driveKnob.value / 100f
        val toneAmt = 0.72f
        val masterVol = (snap.guitarKnob.value / 100f) * 0.72f

        val preGain = 1.1f + driveAmt * driveAmt * 16.0f
        val driven = if (driveAmt < 0.04f) {
            rawSample * 0.85f
        } else {
            val x = rawSample * preGain
            val asym = if (x >= 0f) tanh(x.toDouble()).toFloat() else tanh((x * 0.88f).toDouble()).toFloat()
            val comp = 1f / (1f + driveAmt * 0.35f)
            asym * comp
        }

        val alpha = (0.10f + toneAmt * 0.58f).coerceIn(0.08f, 0.72f)
        val lp = prevLp + alpha * (driven - prevLp)

        val out = (lp * masterVol).let { if (abs(it) > 0.95f) tanh(it.toDouble()).toFloat() else it }
        return out to lp
    }
}
