package com.capixabaapps.dsxtrose.core

import android.graphics.Bitmap

/**
 * Ponte JNI para o core DSperate real (libdsxtrose.so, GPLv3).
 * Cada handle é uma sessão nativa com um ds::NDS dentro.
 */
object NativeDsperate {
    init {
        System.loadLibrary("dsxtrose")
    }

    external fun nativeCreate(): Long
    external fun nativeJitActive(handle: Long): Boolean
    external fun nativeReadCoreTime(handle: Long): Long
    external fun nativeDestroy(handle: Long)

    /** Retorna null em sucesso ou a mensagem de erro do core. */
    external fun nativeLoadRom(handle: Long, romBytes: ByteArray, jit: Boolean): String?
    external fun nativeLoadBattery(handle: Long, saveBytes: ByteArray): Boolean
    external fun nativeSetInput(handle: Long, buttons: Int, touchDown: Boolean, touchX: Int, touchY: Int)
    /** -1 pede um salto isolado, 0 desenha, 1..3 pulam blocos. Retorna se houve desenho. */
    external fun nativeRunFrame(handle: Long, frameSkip: Int): Boolean
    external fun nativeDrawScreens(handle: Long, top: Bitmap?, bottom: Bitmap?): Boolean
    external fun nativeCounters(handle: Long, counters: LongArray)

    /** Copia frames s16 estéreo intercalados; retorna quantos frames vieram. Array vazio drena sem copiar. */
    external fun nativeTakeAudio(handle: Long, out: ShortArray): Int
    external fun nativeAudioRate(handle: Long): Double

    external fun nativeSaveState(handle: Long): ByteArray?
    external fun nativeLoadState(handle: Long, stateBytes: ByteArray): Boolean
    external fun nativeBattery(handle: Long): ByteArray?
    external fun nativeBatteryWrites(handle: Long): Long
    external fun nativeSetCheats(
        handle: Long,
        names: Array<String>,
        wordsList: Array<IntArray>,
        enabledList: BooleanArray,
    )
    external fun nativeLastError(handle: Long): String
}
