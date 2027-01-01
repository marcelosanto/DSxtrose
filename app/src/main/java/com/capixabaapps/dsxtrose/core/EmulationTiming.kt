package com.capixabaapps.dsxtrose.core

/** Mesma referência de tempo de dsperate/src/core/frame_report.h. */
internal class FrameClock(start: Long) {
    private var deadline = start
    var late = false
        private set

    fun delayMillis(now: Long): Long {
        deadline += PERIOD_NS
        // Não tente recuperar pausas longas (por exemplo, ao salvar um estado).
        if (now - deadline > PERIOD_NS * 2) deadline = now
        late = now - deadline > PERIOD_NS / 2
        return ((deadline - now + 500_000) / 1_000_000).coerceAtLeast(0)
    }

    companion object {
        val PERIOD_NS = (1_000_000_000 / 59.8261).toLong()
    }
}

/** Mantém a amostra anterior e a fase fracionária entre lotes estéreo. */
internal class StereoResampler {
    private var phase = 0.0
    private var left = 0
    private var right = 0
    private var started = false

    fun reset() {
        phase = 0.0
        started = false
    }

    fun convert(input: ShortArray, frames: Int, step: Double, output: ShortArray): Int {
        require(step.isFinite() && step > 0 && frames in 0..input.size / 2)
        if (frames == 0) return 0
        // O primeiro par apenas inicializa o histórico. Guarde o estado uma vez por lote.
        var index = 0
        var prevLeft = left
        var prevRight = right
        var position = phase
        if (!started) {
            prevLeft = input[index++].toInt()
            prevRight = input[index++].toInt()
            started = true
        }
        var count = 0
        while (index < frames * 2) {
            val l = input[index++].toInt()
            val r = input[index++].toInt()
            val deltaLeft = l - prevLeft
            val deltaRight = r - prevRight
            while (position < 1.0) {
                output[count++] = (prevLeft + deltaLeft * position).toInt().toShort()
                output[count++] = (prevRight + deltaRight * position).toInt().toShort()
                position += step
            }
            position -= 1.0
            prevLeft = l
            prevRight = r
        }
        left = prevLeft
        right = prevRight
        phase = position
        return count
    }
}

internal fun frameHud(frames: Int, published: Long, elapsedNs: Long): String {
    require(elapsedNs > 0)
    fun rate(count: Long) = Math.round(count * 1e9 / elapsedNs)
    val speed = Math.round(frames * 100.0 * FrameClock.PERIOD_NS / elapsedNs)
    return "${rate(frames.toLong())}/${rate(published)} FPS\n$speed%"
}
