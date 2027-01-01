package com.capixabaapps.dsxtrose.core

/** PCM estéreo intercalado. O dono sincroniza as operações. */
internal class PcmRing(capacity: Int) {
    private val data = ShortArray(capacity)
    private var head = 0
    var size = 0
        private set
    var droppedFrames = 0L
        private set

    init { require(capacity > 0 && capacity % 2 == 0) }

    fun clear() { size = 0; head = 0 }

    fun offer(input: ShortArray, count: Int) {
        require(count in 0..input.size && count % 2 == 0)
        val excess = (size + count - data.size).coerceAtLeast(0)
        droppedFrames += excess / 2
        consume(minOf(size, excess))
        val n = minOf(data.size, count)
        val tail = (head + size) % data.size
        val first = minOf(n, data.size - tail)
        input.copyInto(data, tail, count - n, count - n + first)
        input.copyInto(data, 0, count - n + first, count)
        size += n
    }

    fun peek(out: ShortArray): Int {
        val n = minOf(size, out.size)
        val first = minOf(n, data.size - head)
        data.copyInto(out, 0, head, head + first)
        data.copyInto(out, first, 0, n - first)
        return n
    }

    fun consume(n: Int) {
        require(n in 0..size && n % 2 == 0)
        head = (head + n) % data.size
        size -= n
    }
}

/** Um produtor e um consumidor. O quadro em leitura nunca volta ao produtor. */
internal class LatestFrame<T : Any>(factory: () -> T) {
    private val free = ArrayDeque(List(3) { factory() })
    private var pending: T? = null

    @Synchronized fun acquire(): T = free.removeFirst()
    @Synchronized fun publish(frame: T) {
        pending?.let { free.addLast(it) }
        pending = frame
    }
    @Synchronized fun take(): T? = pending.also { pending = null }
    // A interface troca a posse sob o mesmo lock, sem deixar o produtor sem buffer.
    @Synchronized fun exchange(displayed: T): T? {
        val next = pending ?: return null
        pending = null
        free.addLast(displayed)
        return next
    }
    @Synchronized fun recycle(frame: T) { free.addLast(frame) }
}

// Pré-carrega até 25 ms de estéreo sem ultrapassar a capacidade do AudioTrack.
internal class AudioStartup(rate: Int, capacityFrames: Int) {
    private val target = minOf(rate / 40, capacityFrames).coerceAtLeast(1)
    private var frames = 0
    fun ready(samplesWritten: Int): Boolean {
        frames += samplesWritten / 2
        return frames >= target
    }
    fun reset() { frames = 0 }
}
