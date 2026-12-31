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

internal fun effectiveJit(global: Boolean, game: Boolean) = global && game

// O valor padrão antigo (-1) herda a preferência geral. -2 força Auto.
internal fun effectiveSkip(global: Int, game: Int): Int = when (game) {
    -2 -> -1
    in 0..3 -> game
    else -> global.coerceIn(-1, 3)
}

internal enum class VisibleScreens { BOTH, TOP, BOTTOM }

internal fun visibleScreens(single: Boolean, swapped: Boolean) = when {
    !single -> VisibleScreens.BOTH
    swapped -> VisibleScreens.BOTTOM
    else -> VisibleScreens.TOP
}

// Limita só as cópias para a interface. Não altera os ciclos, a entrada ou o áudio.
internal class PresentationGate(private val light: Boolean) {
    private var last: Long? = null
    fun accept(now: Long): Boolean {
        val previous = last
        if (light && previous != null && now - previous < 30_000_000L) return false
        last = now
        return true
    }
}
