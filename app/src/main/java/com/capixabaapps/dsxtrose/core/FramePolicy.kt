package com.capixabaapps.dsxtrose.core

/** A GPU do DSperate decide durante o quadro atual se pode omitir o próximo. */
internal class FramePolicy(private val setting: Int, private val steps: Int) {
    private var requested = false

    fun next(index: Int, late: Boolean): Int {
        if (steps > 1) {
            // No turbo, o último quadro do lote é o que chega à tela.
            return if (index == steps - 2) 0 else -1
        }
        if (setting >= 0) return setting.coerceAtMost(3)
        requested = late && !requested
        return if (requested) -1 else 0
    }
}
