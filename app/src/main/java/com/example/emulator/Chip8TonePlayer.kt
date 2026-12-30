package com.example.emulator

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * Lightweight native AudioTrack square-wave synthesizer for CHIP-8 sound timer beeps.
 */
class Chip8TonePlayer {
    private val sampleRate = 22050
    private val bufferSamples = sampleRate / 10
    private val toneData = ShortArray(bufferSamples) { idx ->
        val period = sampleRate / 440
        if ((idx % period) < (period / 2)) 6000 else -6000
    }

    private var track: AudioTrack? = null
    private var isPlaying = false

    fun setBeeping(active: Boolean) {
        if (active == isPlaying) return
        if (active) {
            start()
        } else {
            stop()
        }
    }

    private fun start() {
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(minBuf, toneData.size * 2))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            audioTrack.write(toneData, 0, toneData.size)
            audioTrack.setLoopPoints(0, toneData.size, -1)
            audioTrack.play()
            track = audioTrack
            isPlaying = true
        }
    }

    private fun stop() {
        runCatching {
            track?.pause()
            track?.stop()
            track?.release()
        }
        track = null
        isPlaying = false
    }

    fun release() {
        stop()
    }
}
