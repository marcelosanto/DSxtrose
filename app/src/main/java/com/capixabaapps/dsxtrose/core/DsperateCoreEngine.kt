package com.capixabaapps.dsxtrose.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.RectF
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.net.Uri
import android.util.Log
import com.capixabaapps.dsxtrose.data.db.CheatEntity
import com.capixabaapps.dsxtrose.data.db.RomEntity
import java.io.File
import java.io.FileInputStream
import com.capixabaapps.dsxtrose.data.db.saveKey
import java.util.zip.ZipInputStream

/** Bits de botão do DS, na ordem de ds::io::Io::Button do core. */
object DsButton {
    const val A = 1 shl 0
    const val B = 1 shl 1
    const val SELECT = 1 shl 2
    const val START = 1 shl 3
    const val RIGHT = 1 shl 4
    const val LEFT = 1 shl 5
    const val UP = 1 shl 6
    const val DOWN = 1 shl 7
    const val R = 1 shl 8
    const val L = 1 shl 9
    const val X = 1 shl 10
    const val Y = 1 shl 11
}

enum class CoreBackendType(val label: String) {
    NATIVE_DSPERATE("DSperate nativo (core real, JIT AArch64)"),
}

/**
 * Engine real: core DSperate via JNI (libdsxtrose.so).
 * FreeBIOS embutida — nenhum dump de BIOS/firmware é necessário.
 * Battery save fica em filesDir/battery/<saveKey>.sav com backup .bak
 * antes de qualquer sobrescrita.
 */
class DsperateNativeEngine(private val context: Context) {

    companion object {
        const val SCREEN_WIDTH = 256
        const val SCREEN_HEIGHT = 192
        private const val TAG = "DsperateNativeEngine"
        private const val AUDIO_OUT_RATE = 44100
    }

    private var handle = 0L
    private var active = false
    private var closed = false
    private var battery: File? = null
    private var romBytes: ByteArray? = null
    private var jitEnabled: Boolean = true
    private var buttonMask: Int = 0
    private var touchDown: Boolean = false
    private var touchX: Int = 0
    private var touchY: Int = 0
    private var lastBatteryWrites: Long = 0L
    private var framesSinceFlush: Int = 0

    var lastError: String? = null
        private set

    private class Screens {
        val top = Bitmap.createBitmap(SCREEN_WIDTH, SCREEN_HEIGHT, Bitmap.Config.ARGB_8888)
        val bottom = Bitmap.createBitmap(SCREEN_WIDTH, SCREEN_HEIGHT, Bitmap.Config.ARGB_8888)
        var visible = VisibleScreens.BOTH
    }
    private val screens = LatestFrame { Screens() }
    private var displayed = screens.acquire()
    val topBitmap get() = displayed.top
    val bottomBitmap get() = displayed.bottom
    private val counters = LongArray(6)
    private val previous = LongArray(6)
    private var output: AudioOutput? = null
    private var enabled = false
    private var muted = true
    @Volatile var jitStatus = "Inicializando"
        private set
    val profile = Log.isLoggable("DSxtrosePerf", Log.DEBUG)
    private var runNs = 0L
    private var audioNs = 0L
    private var copyNs = 0L
    private val presentationNs = java.util.concurrent.atomic.AtomicLong()
    internal val publications = java.util.concurrent.atomic.AtomicLong()

    fun beginProfile() {
        runNs = 0
        audioNs = 0
        copyNs = 0
        presentationNs.set(0)
        NativeDsperate.nativeReadCoreTime(handle)
        NativeDsperate.nativeCounters(handle, previous)
    }

    fun metrics(frames: Int, published: Int): String {
        val coreNs = NativeDsperate.nativeReadCoreTime(handle)
        NativeDsperate.nativeCounters(handle, counters)
        fun delta(i: Int) = (counters[i] - previous[i]).coerceAtLeast(0)
        val info = "idleChecks=${delta(0)} idleHits=${delta(1)} jitBlocks=${delta(2)} " +
            "jitFallback=${delta(3)} jitInvalidated=${delta(4)} arm7Wait=${delta(5)} " +
            "coreUs=${coreNs / frames / 1000} bridgeUs=${(runNs - coreNs) / frames / 1000} " +
            "audioUs=${audioNs / frames / 1000} " +
            "copyJniUsPerFrame=${copyNs / frames / 1000} presentUs=${presentationNs.getAndSet(0) / maxOf(1, published) / 1000} " +
            (output?.stats() ?: "audio=off")
        runNs = 0
        audioNs = 0
        copyNs = 0
        counters.copyInto(previous)
        return info
    }

    private val discardAudio = ShortArray(0)
    private val audioIn = ShortArray(4096 * 2)
    private var audioOut = ShortArray(16384)
    private val resampler = StereoResampler()


    fun loadRom(rom: RomEntity, cachedRomFile: File?, globalJit: Boolean): Boolean {
        check(!closed && handle == 0L)
        lastError = null
        val bytes = readRomBytes(rom, cachedRomFile)
        if (bytes == null) {
            lastError = "Não consegui ler a ROM (${rom.fileName})"
            Log.e(TAG, lastError!!)
            return false
        }
        romBytes = bytes
        battery = File(context.filesDir, "battery/${rom.saveKey}.sav")
        handle = NativeDsperate.nativeCreate()
        check(handle != 0L)
        jitEnabled = effectiveJit(globalJit, rom.jitEnabled)
        return startCore(bytes)
    }

    private fun startCore(bytes: ByteArray): Boolean {
        active = false
        silence()
        val error = NativeDsperate.nativeLoadRom(handle, bytes, jitEnabled)
        if (error != null) {
            lastError = error
            Log.e(TAG, "nativeLoadRom: $error")
            return false
        }
        // Battery save existente entra no chip antes de jogar.
        battery?.let { file ->
            if (file.exists() && file.length() > 0) {
                val ok = NativeDsperate.nativeLoadBattery(handle, file.readBytes())
                check(ok) { "Save incompatível. Arquivo original preservado." }
            }
        }
        lastBatteryWrites = NativeDsperate.nativeBatteryWrites(handle)
        framesSinceFlush = 0
        active = true
        jitStatus = when {
            NativeDsperate.nativeJitActive(handle) -> "JIT ativo"
            jitEnabled -> "Interpretador (JIT indisponível)"
            else -> "Interpretador (JIT desligado)"
        }
        return true
    }

    private fun readRomBytes(rom: RomEntity, cachedRomFile: File?): ByteArray? {
        val raw: ByteArray? = when {
            cachedRomFile != null && cachedRomFile.exists() ->
                runCatching { cachedRomFile.readBytes() }.getOrNull()
            else -> runCatching {
                context.contentResolver.openInputStream(Uri.parse(rom.uri))?.use { it.readBytes() }
            }.getOrNull()
        }
        if (raw == null) return null
        if (!rom.isZipArchive) return raw
        // Core recebe .nds puro: extrai a entrada do zip aqui.
        return runCatching {
            ZipInputStream(raw.inputStream()).use { zip ->
                var entry = zip.nextEntry
                while (entry != null) {
                    val name = entry.name.lowercase()
                    if (!entry.isDirectory &&
                        (rom.zipEntryName == null || entry.name == rom.zipEntryName) &&
                        (name.endsWith(".nds") || name.endsWith(".dsi") || name.endsWith(".srl"))
                    ) {
                        return@runCatching zip.readBytes()
                    }
                    entry = zip.nextEntry
                }
                null
            }
        }.getOrNull()
    }

    fun reset() {
        val bytes = romBytes ?: return
        flushBattery()
        check(startCore(bytes)) { lastError ?: "Falha ao reiniciar" }
        pushInput()
    }

    fun pause() {
        silence()
        flushBattery()
    }

    fun close() {
        if (closed) return
        closed = true
        try {
            flushBattery()
        } finally {
            active = false
            stopAudio()
            romBytes = null
            val old = handle
            handle = 0
            if (old != 0L) NativeDsperate.nativeDestroy(old)
        }
    }

    fun setButtons(mask: Int) {
        buttonMask = mask
        pushInput()
    }

    fun setTouch(pressed: Boolean, x: Int, y: Int) {
        touchDown = pressed
        touchX = x.coerceIn(0, SCREEN_WIDTH - 1)
        touchY = y.coerceIn(0, SCREEN_HEIGHT - 1)
        pushInput()
    }

    private fun pushInput() {
        if (!active) return
        NativeDsperate.nativeSetInput(handle, buttonMask, touchDown, touchX, touchY)
    }

    fun setCheats(cheats: List<CheatEntity>, masterEnabled: Boolean) {
        if (!active) return
        val names = Array(cheats.size) { cheats[it].name }
        val words = Array(cheats.size) { i -> parseCheatWords(cheats[i].code) }
        val enabled = BooleanArray(cheats.size) { masterEnabled && cheats[it].enabled }
        NativeDsperate.nativeSetCheats(handle, names, words, enabled)
    }

    private fun parseCheatWords(code: String): IntArray {
        val tokens = code.split(Regex("[^0-9A-Fa-f]+")).filter { it.isNotEmpty() }
        return tokens.mapNotNull { it.toLongOrNull(16)?.toInt() }.toIntArray()
    }

    fun runFrame(frameSkip: Int, turbo: Boolean): Boolean {
        if (!active) return false
        val start = if (profile) System.nanoTime() else 0L
        val drawn = NativeDsperate.nativeRunFrame(handle, frameSkip)
        val afterRun = if (profile) System.nanoTime() else 0L
        pumpAudio(turbo)
        if (profile) {
            runNs += afterRun - start
            audioNs += System.nanoTime() - afterRun
        }
        if (++framesSinceFlush >= 180) {
            framesSinceFlush = 0
            runCatching { flushBattery() }.onFailure { Log.e(TAG, "Save pendente", it) }
        }
        return drawn
    }

    internal fun captureScreens(visible: VisibleScreens = VisibleScreens.BOTH) {
        check(active)
        val pair = screens.acquire()
        val start = if (profile) System.nanoTime() else 0L
        try {
            pair.visible = visible
            check(NativeDsperate.nativeDrawScreens(
                handle,
                if (visible == VisibleScreens.BOTTOM) null else pair.top,
                if (visible == VisibleScreens.TOP) null else pair.bottom,
            ))
        } catch (error: Throwable) {
            screens.recycle(pair)
            throw error
        }
        if (profile) copyNs += System.nanoTime() - start
        screens.publish(pair)
    }

    // A UI lê displayed apenas no draw. A fila para durante a geração da miniatura.
    fun publishScreens(): Boolean {
        val start = if (profile) System.nanoTime() else 0L
        displayed = screens.exchange(displayed) ?: return false
        if (profile) {
            presentationNs.addAndGet(System.nanoTime() - start)
            publications.incrementAndGet()
        }
        return true
    }

    fun bitmapForDraw(bottom: Boolean): Bitmap? = when {
        bottom && displayed.visible == VisibleScreens.TOP -> null
        !bottom && displayed.visible == VisibleScreens.BOTTOM -> null
        bottom -> displayed.bottom
        else -> displayed.top
    }

    fun serializeState(): ByteArray {
        check(active)
        flushBattery()
        return checkNotNull(NativeDsperate.nativeSaveState(handle)) { NativeDsperate.nativeLastError(handle) }
    }

    fun deserializeState(data: ByteArray): Boolean {
        if (!active || data.isEmpty()) return false
        flushBattery()
        silence()
        val ok = NativeDsperate.nativeLoadState(handle, data)
        if (!ok) lastError = NativeDsperate.nativeLastError(handle)
        if (ok) lastBatteryWrites = NativeDsperate.nativeBatteryWrites(handle)
        return ok
    }

    fun flushBattery() {
        if (!active) return
        val file = checkNotNull(battery)
        val writes = NativeDsperate.nativeBatteryWrites(handle)
        if (writes == lastBatteryWrites) return
        val data = checkNotNull(NativeDsperate.nativeBattery(handle)) { "Bateria indisponível" }
        writeBattery(file, data)
        lastBatteryWrites = writes
    }

    fun configureAudio(on: Boolean, volume: Float) {
        if (on != enabled) {
            enabled = on
            if (on) startAudio() else stopAudio()
        }
        output?.volume(volume)
    }

    private fun startAudio() {
        resampler.reset()
        val minBuffer = AudioTrack.getMinBufferSize(
            AUDIO_OUT_RATE,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT,
        )
        output = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(AUDIO_OUT_RATE)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build(),
                )
                .setBufferSizeInBytes(maxOf(minBuffer, AUDIO_OUT_RATE / 15 * 4))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build().let { AudioOutput(it, AUDIO_OUT_RATE) }
        }.getOrElse {
            Log.e(TAG, "AudioTrack: ${it.message}")
            null
        }
    }

    private fun silence() {
        output?.clear()
        muted = true
        resampler.reset()
    }

    private fun stopAudio() {
        val old = output
        output = null
        muted = true
        resampler.reset()
        old?.close()
    }

    private fun pumpAudio(turbo: Boolean) {
        val sink = output
        if (turbo || sink == null) {
            NativeDsperate.nativeTakeAudio(handle, discardAudio)
            if (!muted) silence()
            return
        }
        muted = false
        val frames = NativeDsperate.nativeTakeAudio(handle, audioIn)
        if (frames <= 0) return
        // SNDEXCNT pode alternar a frequência no DSi durante a própria sessão.
        val step = NativeDsperate.nativeAudioRate(handle) / AUDIO_OUT_RATE
        if (!step.isFinite() || step !in 0.1..8.0) return
        // O buffer inicial comporta até 4096 pares na razão mínima de 0,5.
        if (step < 0.5) {
            val needed = (kotlin.math.ceil(frames / step).toInt() + 2) * 2
            if (audioOut.size < needed) audioOut = ShortArray(needed)
        }
        val count = resampler.convert(audioIn, frames, step, audioOut)
        sink.offer(audioOut, count)
    }
}

/** Arquivos de savestate (bytes reais do core, formato DSST) + miniatura. */
object SaveStateFiles {
    fun saveDir(context: Context, saveKey: String): File {
        return File(context.filesDir, "saves/$saveKey").apply { mkdirs() }
    }

    fun writeState(context: Context, saveKey: String, slot: Int, bytes: ByteArray, topScreen: Bitmap, bottomScreen: Bitmap): Pair<File, File?> {
        val dir = saveDir(context, saveKey)
        val stateFile = File(dir, if (slot == 0) "autosave.dss" else "slot_$slot.dss")
        writeSnapshot(stateFile, bytes)

        val thumbFile = File(dir, if (slot == 0) "autosave.png" else "slot_$slot.png")
        val thumbOk = runCatching {
            val combined = Bitmap.createBitmap(256, 192, Bitmap.Config.ARGB_8888)
            val c = Canvas(combined)
            c.drawBitmap(topScreen, null, RectF(0f, 0f, 256f, 96f), null)
            c.drawBitmap(bottomScreen, null, RectF(0f, 96f, 256f, 192f), null)
            atomicWrite(thumbFile) { out ->
                check(combined.compress(Bitmap.CompressFormat.PNG, 90, out))
            }
            combined.recycle()
        }.isSuccess

        return stateFile to (if (thumbOk) thumbFile else null)
    }

    fun readState(path: String): ByteArray? {
        return runCatching {
            val f = File(path)
            if (!f.exists()) return null
            FileInputStream(f).use { it.readBytes() }
        }.getOrNull()
    }
}
