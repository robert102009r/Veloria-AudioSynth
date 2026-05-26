package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin

class VeloriaSynthesizer(
    private val onRowPlaying: (rowIndex: Int) -> Unit,
    private val onBufferSynthesized: (FloatArray) -> Unit
) {
    private var audioTrack: AudioTrack? = null
    private var playbackJob: Job? = null
    private val scope = CoroutineScope(Dispatchers.Default)

    @Volatile
    var isPlaying: Boolean = false
        private set

    // Synthesizer parameters (can be updated dynamically)
    @Volatile var baseFreq: Float = 110f
    @Volatile var maxFreq: Float = 660f
    @Volatile var durationPerRow: Float = 0.15f
    @Volatile var waveType: String = "SINE" // SINE, TRIANGLE, SQUARE, SAWTOOTH

    fun startPlayback(matrix: Array<FloatArray>, startRowIndex: Int = 0) {
        if (isPlaying) return
        isPlaying = true

        playbackJob = scope.launch {
            val sampleRate = 44100
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_FLOAT
            )

            // Let's create an AudioTrack configuration in stereo PCM float streaming mode
            val track = try {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_FLOAT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBufferSize.coerceAtLeast(16384))
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (e: Exception) {
                Log.e("VeloriaSynthesizer", "Failed to initialize AudioTrack: ${e.message}")
                isPlaying = false
                return@launch
            }

            audioTrack = track
            track.play()

            var currentRow = startRowIndex
            val numRows = matrix.size
            val numCols = if (numRows > 0) matrix[0].size else 0

            while (isPlaying && numRows > 0 && numCols > 0) {
                val rowSamples = (sampleRate * durationPerRow).toInt().coerceAtLeast(512)
                val audioBuffer = FloatArray(rowSamples * 2) // Stereo (L, R, L, R...)

                // Notify UI of active scanning row
                onRowPlaying(currentRow)

                // Precompute active column indices in this row to optimize loop performance
                val rowData = matrix[currentRow]
                val activeCols = mutableListOf<Pair<Int, Float>>()
                for (c in 0 until numCols) {
                    val density = rowData[c]
                    if (density > 0.1f) {
                        activeCols.add(c to density)
                    }
                }

                // Envelope boundaries: 5ms fade-in/fade-out
                val fadeSamples = ((sampleRate * 0.005f).toInt()).coerceAtMost(rowSamples / 2)

                // Populate samples
                for (i in 0 until rowSamples) {
                    val t = i.toDouble() / sampleRate
                    
                    // Linear envelope fade curve to eliminate transition pops
                    val envelope = if (i < fadeSamples) {
                        i.toFloat() / fadeSamples
                    } else if (i > rowSamples - fadeSamples) {
                        (rowSamples - i).toFloat() / fadeSamples
                    } else {
                        1.0f
                    }

                    var leftAcc = 0.0f
                    var rightAcc = 0.0f

                    for (item in activeCols) {
                        val colIndex = item.first
                        val density = item.second

                        // Map density to target frequency
                        val freq = baseFreq + (maxFreq - baseFreq) * density
                        val wave = generateWaveform(freq, t, waveType) * (density * 0.1f)

                        // Split amplitude via panning coefficients (Left to Right)
                        val panRight = colIndex.toFloat() / (numCols - 1).coerceAtLeast(1)
                        val panLeft = 1.0f - panRight

                        leftAcc += wave * panLeft
                        rightAcc += wave * panRight
                    }

                    // Apply pop-prevention envelope
                    audioBuffer[i * 2] = leftAcc * envelope
                    audioBuffer[i * 2 + 1] = rightAcc * envelope
                }

                // Normalize audio block if we exceed maximum headroom
                val maxAbs = audioBuffer.maxOfOrNull { abs(it) } ?: 0f
                if (maxAbs > 1.0f) {
                    for (idx in audioBuffer.indices) {
                        audioBuffer[idx] /= maxAbs
                    }
                }

                // Push buffer segment to visualizer
                val visualSamples = FloatArray(512)
                for (v in 0 until 512) {
                    // Match visual sample sizing, picking L channel
                    val targetIdx = (v * (rowSamples / 256)).coerceIn(0, rowSamples - 1)
                    visualSamples[v] = audioBuffer[targetIdx * 2]
                }
                onBufferSynthesized(visualSamples)

                // Blockingly write to stream
                if (isPlaying) {
                    track.write(audioBuffer, 0, audioBuffer.size, AudioTrack.WRITE_BLOCKING)
                }

                // Advance row index (looping continuously)
                currentRow = (currentRow + 1) % numRows
            }

            try {
                track.stop()
                track.release()
            } catch (e: Exception) {
                // Ignore transient cleanup errors
            }
        }
    }

    fun stopPlayback() {
        isPlaying = false
        playbackJob?.cancel()
        playbackJob = null
        try {
            audioTrack?.stop()
            audioTrack?.release()
        } catch (e: Exception) {
            // Ignore
        }
        audioTrack = null
    }

    private fun generateWaveform(freq: Float, t: Double, type: String): Float {
        return when (type) {
            "SINE" -> sin(2.0 * java.lang.Math.PI * freq * t).toFloat()
            "TRIANGLE" -> {
                val cyclePos = (t * freq) % 1.0
                (if (cyclePos < 0.5) {
                    cyclePos * 4.0 - 1.0
                } else {
                    3.0 - cyclePos * 4.0
                }).toFloat()
            }
            "SQUARE" -> {
                if (((t * freq) % 1.0) < 0.5) 0.8f else -0.8f
            }
            "SAWTOOTH" -> {
                (2.0 * ((t * freq) % 1.0) - 1.0).toFloat()
            }
            else -> sin(2.0 * java.lang.Math.PI * freq * t).toFloat()
        }
    }
}
