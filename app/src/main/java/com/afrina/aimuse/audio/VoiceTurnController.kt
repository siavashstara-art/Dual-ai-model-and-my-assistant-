package com.afrina.aimuse.audio

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.media.audiofx.AcousticEchoCanceler
import android.media.audiofx.NoiseSuppressor
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * Unified 16kHz mono PCM audio engine supporting:
 * 1) Live barge-in detection while avatar TTS is speaking (using AcousticEchoCanceler when available),
 *    preserving a pre-roll ring buffer so the interrupting first words are never clipped.
 * 2) Patient speech turn capture that waits until the user finishes speaking
 *    (configurable silence patience) so the AI never interrupts mid-thought.
 */
class VoiceTurnController {

    private var activeJob: Job? = null

    @Volatile
    private var stopRequested = false

    @Volatile
    private var captureTriggered = false

    val isRunning: Boolean
        get() = activeJob?.isActive == true

    /**
     * Monitors the mic during TTS playback for user speech (barge-in).
     * Once sustained human voice is detected (or triggerImmediateCapture() is called),
     * fires [onBargeInDetected] on Main thread and seamlessly continues recording into a WAV clip
     * until either [silencePatienceMs] of post-speech silence passes (if [autoStopOnSilence] = true)
     * or [stopCapture] is called.
     */
    @SuppressLint("MissingPermission")
    fun startSession(
        scope: CoroutineScope,
        startInBargeInMonitor: Boolean,
        autoStopOnSilence: Boolean,
        silencePatienceMs: Long,
        onBargeInDetected: () -> Unit,
        onSpeechStarted: () -> Unit,
        onAmplitude: (Float) -> Unit,
        onCapturedWav: (ByteArray) -> Unit,
        onTooShort: () -> Unit,
        onError: (String) -> Unit
    ) {
        stopAll()
        stopRequested = false
        captureTriggered = !startInBargeInMonitor

        activeJob = scope.launch(Dispatchers.IO) {
            val sampleRate = 16_000
            val channelConfig = AudioFormat.CHANNEL_IN_MONO
            val audioFormat = AudioFormat.ENCODING_PCM_16BIT
            val minBuffer = AudioRecord.getMinBufferSize(sampleRate, channelConfig, audioFormat)
                .coerceAtLeast(sampleRate / 5 * 2)
            val frameSamples = 800 // 50ms per frame at 16kHz
            val bufferSizeBytes = (minBuffer.coerceAtLeast(frameSamples * 4))

            var recorder: AudioRecord? = null
            var aec: AcousticEchoCanceler? = null
            var ns: NoiseSuppressor? = null

            try {
                recorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_COMMUNICATION,
                    sampleRate,
                    channelConfig,
                    audioFormat,
                    bufferSizeBytes
                )
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    recorder.release()
                    recorder = AudioRecord(
                        MediaRecorder.AudioSource.MIC,
                        sampleRate,
                        channelConfig,
                        audioFormat,
                        bufferSizeBytes
                    )
                }
                if (recorder.state != AudioRecord.STATE_INITIALIZED) {
                    withContext(Dispatchers.Main) {
                        onError("میکروفون آماده نشد.")
                    }
                    return@launch
                }

                if (AcousticEchoCanceler.isAvailable()) {
                    aec = AcousticEchoCanceler.create(recorder.audioSessionId)?.apply { enabled = true }
                }
                if (NoiseSuppressor.isAvailable()) {
                    ns = NoiseSuppressor.create(recorder.audioSessionId)?.apply { enabled = true }
                }

                recorder.startRecording()

                val shortBuf = ShortArray(frameSamples)
                val pcmOut = ByteArrayOutputStream(sampleRate * 2 * 6)
                // Keep 450ms (9 frames of 50ms) ring buffer during barge-in watch so the user's opening word is preserved
                val preRollFrames = ArrayDeque<ByteArray>(10)

                var elapsedMonitorMs = 0L
                var consecutiveVoiceFrames = 0
                var userHasSpoken = false
                var silenceAfterSpeechMs = 0L
                var totalCapturedMs = 0L

                val bargeInRmsThreshold = 2350.0
                val speechRmsThreshold = 900.0
                val initialEchoSettleMs = 350L

                var readErrorCode: Int? = null
                while (isActive && !stopRequested) {
                    val readCount = recorder.read(shortBuf, 0, frameSamples)
                    if (readCount < 0) {
                        readErrorCode = readCount
                        break
                    }
                    if (readCount == 0) continue

                    var sumSq = 0.0
                    for (i in 0 until readCount) {
                        val s = shortBuf[i].toDouble()
                        sumSq += s * s
                    }
                    val rms = sqrt(sumSq / readCount)
                    val normalizedAmp = (rms / 4000.0).toFloat().coerceIn(0f, 1f)
                    withContext(Dispatchers.Main) {
                        onAmplitude(normalizedAmp)
                    }

                    val frameBytes = shortsToLittleEndianBytes(shortBuf, readCount)
                    val frameDurationMs = (readCount * 1000L) / sampleRate

                    if (!captureTriggered) {
                        elapsedMonitorMs += frameDurationMs
                        if (preRollFrames.size >= 9) {
                            preRollFrames.removeFirst()
                        }
                        preRollFrames.addLast(frameBytes)

                        if (elapsedMonitorMs >= initialEchoSettleMs) {
                            if (rms > bargeInRmsThreshold) {
                                consecutiveVoiceFrames++
                            } else {
                                consecutiveVoiceFrames = (consecutiveVoiceFrames - 1).coerceAtLeast(0)
                            }
                            if (consecutiveVoiceFrames >= 4) { // ~200ms sustained speech
                                captureTriggered = true
                                userHasSpoken = true
                                preRollFrames.forEach { pcmOut.write(it) }
                                preRollFrames.clear()
                                totalCapturedMs = 450L
                                withContext(Dispatchers.Main) {
                                    onBargeInDetected()
                                }
                            }
                        }
                    } else {
                        if (preRollFrames.isNotEmpty()) {
                            preRollFrames.forEach { pcmOut.write(it) }
                            preRollFrames.clear()
                        }
                        pcmOut.write(frameBytes)
                        totalCapturedMs += frameDurationMs

                        if (rms > speechRmsThreshold) {
                            if (!userHasSpoken) {
                                userHasSpoken = true
                                withContext(Dispatchers.Main) { onSpeechStarted() }
                            }
                            silenceAfterSpeechMs = 0L
                        } else if (userHasSpoken) {
                            silenceAfterSpeechMs += frameDurationMs
                        }

                        if (autoStopOnSilence && userHasSpoken && totalCapturedMs >= 900L && silenceAfterSpeechMs >= silencePatienceMs) {
                            break
                        }
                        if (totalCapturedMs >= 45_000L) {
                            break
                        }
                    }
                }

                withContext(Dispatchers.Main) { onAmplitude(0f) }

                if (readErrorCode != null && !stopRequested) {
                    withContext(Dispatchers.Main) {
                        onError("دسترسی میکروفون قطع شد (کد $readErrorCode)")
                    }
                    return@launch
                }

                val rawPcm = pcmOut.toByteArray()
                if (captureTriggered && rawPcm.size > sampleRate) { // > 0.5 sec audio
                    val wavBytes = wrapPcmAsWav(rawPcm, sampleRate, 1, 16)
                    withContext(Dispatchers.Main) {
                        onCapturedWav(wavBytes)
                    }
                } else if (captureTriggered && stopRequested) {
                    withContext(Dispatchers.Main) {
                        onTooShort()
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                withContext(Dispatchers.Main) {
                    onError(e.localizedMessage ?: "خطا در ضبط صدا")
                }
            } finally {
                try {
                    aec?.release()
                } catch (_: Exception) {
                }
                try {
                    ns?.release()
                } catch (_: Exception) {
                }
                try {
                    recorder?.stop()
                } catch (_: Exception) {
                }
                try {
                    recorder?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    /**
     * Switches an active barge-in monitor directly into capture mode when user taps mic manually.
     */
    fun triggerManualCaptureNow() {
        captureTriggered = true
    }

    fun finishAndDeliver() {
        stopRequested = true
    }

    fun stopAll() {
        stopRequested = true
        activeJob?.cancel()
        activeJob = null
    }

    private fun shortsToLittleEndianBytes(samples: ShortArray, count: Int): ByteArray {
        val bytes = ByteArray(count * 2)
        val bb = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        for (i in 0 until count) {
            bb.putShort(samples[i])
        }
        return bytes
    }

    private fun wrapPcmAsWav(pcmData: ByteArray, sampleRate: Int, channels: Int, bitsPerSample: Int): ByteArray {
        val byteRate = sampleRate * channels * bitsPerSample / 8
        val blockAlign = (channels * bitsPerSample / 8).toShort()
        val dataSize = pcmData.size
        val chunkSize = 36 + dataSize

        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(chunkSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM subchunk size
            putShort(1.toShort()) // AudioFormat = PCM
            putShort(channels.toShort())
            putInt(sampleRate)
            putInt(byteRate)
            putShort(blockAlign)
            putShort(bitsPerSample.toShort())
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }.array()

        return header + pcmData
    }
}
