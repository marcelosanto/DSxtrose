package com.capixabaapps.dsxtrose.core

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.Charset
import java.security.MessageDigest
import java.util.Locale

enum class BiosFileType(
    val fileName: String,
    val displayName: String,
    val iniKey: String,
    val description: String,
    val expectedSizes: Set<Long>,
    val expectedMd5: String?,
    val expectedSha1: String?,
    val isDsiOptional: Boolean = false,
) {
    BIOS7(
        fileName = "bios7.bin",
        displayName = "ARM7 BIOS",
        iniKey = "bios7",
        description = "BIOS principal do processador ARM7TDMI (16 KB)",
        expectedSizes = setOf(16_384L),
        expectedMd5 = "df692a80a5b1bc90728bc3dfc76cd948",
        expectedSha1 = "31b606b6a55f235b7c8611a1b71055b708882055",
    ),
    BIOS9(
        fileName = "bios9.bin",
        displayName = "ARM9 BIOS",
        iniKey = "bios9",
        description = "BIOS principal do processador ARM946E-S (4 KB)",
        expectedSizes = setOf(4_096L),
        expectedMd5 = "a392174eb3e572fed6447e956bde4b25",
        expectedSha1 = "bf0a38b7f491a774b923d41859d3464b1e7b70b0",
    ),
    FIRMWARE(
        fileName = "firmware.bin",
        displayName = "Nintendo DS Firmware",
        iniKey = "firmware",
        description = "Dump de firmware (256 KB padrão; 128 KB / 512 KB também aceitos). Hash varia por console.",
        expectedSizes = setOf(131_072L, 262_144L, 524_288L),
        expectedMd5 = null,
        expectedSha1 = null,
    ),
    BIOS_DSI7(
        fileName = "biosdsi7.bin",
        displayName = "DSi ARM7 BIOS",
        iniKey = "bios7i",
        description = "Opcional para recursos DSi e DSiWare (64 KB)",
        expectedSizes = setOf(65_536L),
        expectedMd5 = null,
        expectedSha1 = null,
        isDsiOptional = true,
    ),
    BIOS_DSI9(
        fileName = "biosdsi9.bin",
        displayName = "DSi ARM9 BIOS",
        iniKey = "bios9i",
        description = "Opcional para recursos DSi e DSiWare (64 KB)",
        expectedSizes = setOf(65_536L),
        expectedMd5 = null,
        expectedSha1 = null,
        isDsiOptional = true,
    ),
    DSI_NAND(
        fileName = "dsinand.bin",
        displayName = "DSi NAND",
        iniKey = "nand",
        description = "Opcional para inicialização do menu DSi completo (~240 MB)",
        expectedSizes = emptySet(), // Variable across regions/dumps
        expectedMd5 = null,
        expectedSha1 = null,
        isDsiOptional = true,
    ),
}

enum class BiosStatus(val label: String) {
    VERIFIED("VERIFICADO"),
    VALID_UNIQUE("VÁLIDO"),
    SIZE_WARNING("HASH DIVERGENTE"),
    INVALID_SIZE("TAMANHO INVÁLIDO"),
    MISSING("FREEBIOS"),
}

data class BiosFileState(
    val type: BiosFileType,
    val status: BiosStatus,
    val localPath: String? = null,
    val actualSizeBytes: Long = 0L,
    val md5: String? = null,
    val sha1: String? = null,
    val originalFileName: String? = null,
    val extraDetail: String? = null,
    val lastCheckedAt: Long = 0L,
) {
    val isPresent: Boolean
        get() = localPath != null && status != BiosStatus.MISSING

    val isUsable: Boolean
        get() = status == BiosStatus.VERIFIED || status == BiosStatus.VALID_UNIQUE
}

class BiosManager(private val context: Context) {

    private val biosDir: File
        get() = File(context.filesDir, "bios").apply { mkdirs() }

    private val defaultIniFile: File
        get() = File(context.filesDir, "default.ini")

    fun inspectAll(): List<BiosFileState> {
        val states = BiosFileType.entries.map { inspectSingle(it) }
        writeDefaultIniPaths(states)
        return states
    }

    fun inspectSingle(type: BiosFileType): BiosFileState {
        val file = File(biosDir, type.fileName)
        if (!file.exists() || !file.isFile) {
            return BiosFileState(
                type = type,
                status = BiosStatus.MISSING,
                lastCheckedAt = System.currentTimeMillis(),
            )
        }

        val size = file.length()
        val hashes = computeHashes(file)
        val md5 = hashes.first
        val sha1 = hashes.second

        val sizeValid = when {
            type == BiosFileType.DSI_NAND -> size >= 100L * 1024 * 1024
            type.expectedSizes.isEmpty() -> size > 0L
            else -> size in type.expectedSizes
        }

        val status = when {
            !sizeValid -> BiosStatus.INVALID_SIZE
            type.expectedMd5 != null && md5.equals(type.expectedMd5, ignoreCase = true) -> BiosStatus.VERIFIED
            type.expectedMd5 != null -> BiosStatus.SIZE_WARNING
            else -> BiosStatus.VALID_UNIQUE
        }

        val extraDetail = if (type == BiosFileType.FIRMWARE && sizeValid) {
            extractFirmwareSummary(file, size)
        } else if (type == BiosFileType.DSI_NAND && sizeValid) {
            "Imagem NAND detectada (${formatBytes(size)})"
        } else {
            null
        }

        return BiosFileState(
            type = type,
            status = status,
            localPath = file.absolutePath,
            actualSizeBytes = size,
            md5 = md5,
            sha1 = sha1,
            originalFileName = type.fileName,
            extraDetail = extraDetail,
            lastCheckedAt = System.currentTimeMillis(),
        )
    }

    fun importFile(type: BiosFileType, uri: Uri): BiosFileState {
        val dest = File(biosDir, type.fileName)
        val temp = File(biosDir, "${type.fileName}.tmp")
        var displayName: String? = null

        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && c.moveToFirst()) {
                    displayName = c.getString(idx)
                }
            }
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(temp).use { output ->
                    input.copyTo(output)
                }
            } ?: throw IllegalStateException("Não foi possível abrir o arquivo selecionado.")

            if (dest.exists()) dest.delete()
            if (!temp.renameTo(dest)) {
                temp.copyTo(dest, overwrite = true)
                temp.delete()
            }
        }.onFailure {
            temp.delete()
            throw it
        }

        val state = inspectSingle(type).copy(originalFileName = displayName ?: type.fileName)
        writeDefaultIniPaths(BiosFileType.entries.map { if (it == type) state else inspectSingle(it) })
        return state
    }

    fun removeFile(type: BiosFileType): BiosFileState {
        val file = File(biosDir, type.fileName)
        if (file.exists()) {
            file.delete()
        }
        val state = BiosFileState(
            type = type,
            status = BiosStatus.MISSING,
            lastCheckedAt = System.currentTimeMillis(),
        )
        writeDefaultIniPaths(BiosFileType.entries.map { if (it == type) state else inspectSingle(it) })
        return state
    }

    fun buildIniPathsSection(states: List<BiosFileState>): String {
        return buildString {
            appendLine("[paths]")
            states.forEach { st ->
                if (st.isPresent && st.localPath != null) {
                    appendLine("${st.type.iniKey} = ${st.localPath}")
                } else {
                    appendLine("# ${st.type.iniKey} = (usando fallback interno / opcional)")
                }
            }
        }.trimEnd()
    }

    private fun writeDefaultIniPaths(states: List<BiosFileState>) {
        runCatching {
            defaultIniFile.writeText(
                "# Gerado automaticamente pelo gerenciador de BIOS do DSperate\n" +
                    buildIniPathsSection(states) + "\n",
            )
        }
    }

    private fun computeHashes(file: File): Pair<String, String> {
        val md5Digest = MessageDigest.getInstance("MD5")
        val sha1Digest = MessageDigest.getInstance("SHA-1")
        val buffer = ByteArray(64 * 1024)
        FileInputStream(file).use { input ->
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                md5Digest.update(buffer, 0, read)
                sha1Digest.update(buffer, 0, read)
            }
        }
        return md5Digest.digest().toHex() to sha1Digest.digest().toHex()
    }

    private fun extractFirmwareSummary(file: File, size: Long): String {
        return runCatching {
            val variant = when (size) {
                131_072L -> "Firmware 128 KB (iQue / Especial)"
                262_144L -> "Firmware DS padrão (256 KB)"
                524_288L -> "Firmware DSi / estendido (512 KB)"
                else -> "Firmware (${formatBytes(size)})"
            }
            val userSettingsOffset = (size - 0x200L).coerceAtLeast(0L)
            FileInputStream(file).use { input ->
                var remaining = userSettingsOffset
                while (remaining > 0) {
                    val skipped = input.skip(remaining)
                    if (skipped <= 0) break
                    remaining -= skipped
                }
                val slot = ByteArray(0x80)
                val read = input.read(slot)
                if (read >= 0x20) {
                    val nameLen = (slot[0x1A].toInt() and 0xFF).coerceIn(0, 10)
                    if (nameLen in 1..10 && 0x06 + nameLen * 2 <= read) {
                        val nickname = String(slot, 0x06, nameLen * 2, Charset.forName("UTF-16LE"))
                            .replace(Regex("[\\u0000-\\u001F]"), "")
                            .trim()
                        if (nickname.isNotBlank()) {
                            return "$variant • Perfil: $nickname"
                        }
                    }
                }
            }
            variant
        }.getOrDefault("Firmware DS válido (${formatBytes(size)})")
    }

    private fun ByteArray.toHex(): String =
        joinToString("") { String.format(Locale.ROOT, "%02x", it.toInt() and 0xFF) }

    companion object {
        fun formatBytes(bytes: Long): String {
            return when {
                bytes <= 0L -> "—"
                bytes >= 1024L * 1024L -> String.format(Locale.ROOT, "%.1f MB", bytes / (1024.0 * 1024.0))
                bytes >= 1024L -> String.format(Locale.ROOT, "%d KB", bytes / 1024L)
                else -> "$bytes B"
            }
        }
    }
}
