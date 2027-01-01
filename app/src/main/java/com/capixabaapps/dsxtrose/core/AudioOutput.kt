package com.capixabaapps.dsxtrose.core

import android.media.AudioTrack
import android.util.Log

internal class AudioOutput(private val track: AudioTrack, rate: Int) {
    private val lock = java.lang.Object()
    // 40 ms de fila além do buffer do dispositivo. Prioriza áudio recente.
    private val ring = PcmRing(rate / 25 * 2)
    private var closed = false
    private var playing = false
    private val startup = AudioStartup(rate, track.bufferSizeInFrames)
    private val writer = Thread({
        try {
            val chunk = ShortArray(1024)
            synchronized(lock) {
                while (!closed) {
                    if (ring.size == 0) {
                        lock.wait()
                        continue
                    }
                    val n = ring.peek(chunk)
                    val written = track.write(chunk, 0, n, AudioTrack.WRITE_NON_BLOCKING)
                    check(written >= 0) { "AudioTrack.write: $written" }
                    if (written == 0) {
                        lock.wait(2)
                    } else {
                        ring.consume(written)
                        if (!playing && startup.ready(written)) {
                            track.play()
                            playing = true
                        }
                    }
                }
            }
        } catch (e: RuntimeException) {
            synchronized(lock) { closed = true }
            Log.e("DSxtroseAudio", "Falha na saída", e)
        }
    }, "DSxtroseAudio").apply { start() }

    fun offer(input: ShortArray, n: Int) = synchronized(lock) {
        if (!closed) {
            ring.offer(input, n)
            lock.notifyAll()
        }
    }

    fun volume(value: Float) = synchronized(lock) { track.setVolume(value.coerceIn(0f, 1f)) }

    fun stats() = synchronized(lock) {
        "audioQueuedFrames=${ring.size / 2} audioDroppedFrames=${ring.droppedFrames} underruns=${track.underrunCount}"
    }

    fun clear() = synchronized(lock) {
        ring.clear()
        startup.reset()
        if (playing) {
            track.pause()
            playing = false
        }
        track.flush()
    }

    fun close() {
        synchronized(lock) {
            closed = true
            lock.notifyAll()
        }
        writer.join()
        track.release()
    }
}
