package com.capixabaapps.dsxtrose.core

import com.capixabaapps.dsxtrose.data.db.CheatEntity
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.util.Locale

/**
 * Real binary parser for R4 / Action Replay DS `usrcheat.dat` databases
 * used by DSperate and other Nintendo DS emulators.
 */
object UsrCheatParser {

    data class ParseResult(
        val gamesScanned: Int,
        val matchedCheats: List<CheatEntity>,
    )

    private val AR_LINE_REGEX = Regex("^[0-9A-Fa-f]{8}\\s+[0-9A-Fa-f]{8}$")

    fun normalizeActionReplayCode(raw: String): String {
        val hexOnly = raw.uppercase(Locale.ROOT).filter { it in '0'..'9' || it in 'A'..'F' }
        val lines = mutableListOf<String>()
        var i = 0
        while (i + 16 <= hexOnly.length) {
            val left = hexOnly.substring(i, i + 8)
            val right = hexOnly.substring(i + 8, i + 16)
            lines.add("$left $right")
            i += 16
        }
        return lines.joinToString("\n")
    }

    fun isValidActionReplayCode(raw: String): Boolean {
        val lines = raw.trim().lines().map { it.trim() }.filter { it.isNotEmpty() }
        if (lines.isEmpty()) return false
        return lines.all { AR_LINE_REGEX.matches(it) }
    }

    /**
     * Parses a `usrcheat.dat` stream and extracts cheats for all matching `targetGameCodes`.
     * If `targetGameCodes` is empty, parses up to 200 cheats across initial games for verification.
     */
    fun parse(stream: InputStream, targetGameCodes: Set<String>): ParseResult {
        val bytes = stream.readBytes()
        if (bytes.size < 0x100) return ParseResult(0, emptyList())

        val magic = String(bytes, 0, 12, Charset.forName("US-ASCII"))
        if (!magic.startsWith("R4 CheatCode")) {
            // Fall back to text-based AR code list import if user picked a plain .txt/.cht file
            return parsePlainTextFallback(bytes, targetGameCodes)
        }

        val buf = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN)
        val tableStart = 0x100
        val entries = mutableListOf<Pair<String, Int>>()
        var pos = tableStart
        while (pos + 16 <= bytes.size) {
            val codeRaw = String(bytes, pos, 4, Charset.forName("US-ASCII"))
            if (codeRaw.all { it == '\u0000' }) break
            val gameCode = codeRaw.replace(Regex("[^A-Za-z0-9]"), "").uppercase(Locale.ROOT)
            val offset = buf.getInt(pos + 8)
            if (offset > 0 && offset < bytes.size) {
                entries.add(gameCode to offset)
            }
            pos += 16
        }

        val normalizedTargets = targetGameCodes.map { it.uppercase(Locale.ROOT) }.toSet()
        val matchedCheats = mutableListOf<CheatEntity>()

        for ((gameCode, offset) in entries) {
            if (normalizedTargets.isNotEmpty() && gameCode !in normalizedTargets) continue
            if (matchedCheats.size >= 500) break
            matchedCheats.addAll(parseGameBlock(bytes, buf, gameCode, offset))
        }

        return ParseResult(gamesScanned = entries.size, matchedCheats = matchedCheats)
    }

    private fun parseGameBlock(
        bytes: ByteArray,
        buf: ByteBuffer,
        gameCode: String,
        offset: Int,
    ): List<CheatEntity> {
        val result = mutableListOf<CheatEntity>()
        var cursor = offset

        // Game title (null-terminated, 4-byte aligned)
        val titleEnd = readNullTerminatedEnd(bytes, cursor)
        if (titleEnd < 0) return result
        cursor = align4(titleEnd + 1)
        if (cursor + 36 > bytes.size) return result

        val itemCount = buf.getShort(cursor).toInt() and 0xFFFF
        cursor += 36 // Skip game header metadata (36 bytes)

        var currentFolder = "Geral"
        var parsedItems = 0
        while (parsedItems < itemCount && cursor + 8 <= bytes.size) {
            val itemType = buf.getShort(cursor + 2).toInt() and 0xFFFF
            cursor += 4

            if ((itemType and 0x1000) != 0) {
                // Folder header
                val folderEnd = readNullTerminatedEnd(bytes, cursor)
                if (folderEnd < 0) break
                currentFolder = String(bytes, cursor, folderEnd - cursor, Charsets.UTF_8)
                    .ifBlank { "Geral" }
                cursor = align4(folderEnd + 1)
                val noteEnd = readNullTerminatedEnd(bytes, cursor)
                if (noteEnd >= 0) {
                    cursor = align4(noteEnd + 1)
                }
            } else {
                // Cheat item
                val nameEnd = readNullTerminatedEnd(bytes, cursor)
                if (nameEnd < 0) break
                val name = String(bytes, cursor, nameEnd - cursor, Charsets.UTF_8).ifBlank { "Cheat" }
                cursor = align4(nameEnd + 1)

                val descEnd = readNullTerminatedEnd(bytes, cursor)
                if (descEnd < 0) break
                val desc = String(bytes, cursor, descEnd - cursor, Charsets.UTF_8)
                cursor = align4(descEnd + 1)

                if (cursor + 4 > bytes.size) break
                val wordCount = buf.getInt(cursor)
                cursor += 4
                if (wordCount <= 0 || wordCount > 512 || cursor + wordCount * 4 > bytes.size) {
                    break
                }

                val codeLines = mutableListOf<String>()
                var w = 0
                while (w + 1 < wordCount) {
                    val left = buf.getInt(cursor + w * 4)
                    val right = buf.getInt(cursor + (w + 1) * 4)
                    codeLines.add(String.format(Locale.ROOT, "%08X %08X", left, right))
                    w += 2
                }
                cursor += wordCount * 4

                if (codeLines.isNotEmpty()) {
                    result.add(
                        CheatEntity(
                            gameCode = gameCode,
                            folderName = currentFolder,
                            name = name,
                            description = desc,
                            code = codeLines.joinToString("\n"),
                            enabled = false,
                            source = "usrcheat.dat",
                        ),
                    )
                }
            }
            parsedItems++
        }
        return result
    }

    private fun parsePlainTextFallback(bytes: ByteArray, targetGameCodes: Set<String>): ParseResult {
        val text = String(bytes, Charsets.UTF_8)
        val fallbackCode = targetGameCodes.firstOrNull()?.uppercase(Locale.ROOT) ?: "HMBW"
        val cheats = mutableListOf<CheatEntity>()
        var currentName = "Cheat Importado"
        val codeBuffer = mutableListOf<String>()

        fun flush() {
            if (codeBuffer.isNotEmpty()) {
                cheats.add(
                    CheatEntity(
                        gameCode = fallbackCode,
                        folderName = "Importados",
                        name = currentName,
                        code = codeBuffer.joinToString("\n"),
                        source = "usrcheat.dat",
                    ),
                )
                codeBuffer.clear()
            }
        }

        text.lines().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.isEmpty() -> Unit
                line.startsWith("[") && line.endsWith("]") -> {
                    flush()
                    currentName = line.removePrefix("[").removeSuffix("]").trim()
                }
                AR_LINE_REGEX.matches(line) -> codeBuffer.add(line.uppercase(Locale.ROOT))
                line.startsWith("#") || line.startsWith("//") -> Unit
                else -> {
                    flush()
                    currentName = line
                }
            }
        }
        flush()
        return ParseResult(gamesScanned = if (cheats.isNotEmpty()) 1 else 0, matchedCheats = cheats)
    }

    private fun readNullTerminatedEnd(bytes: ByteArray, start: Int): Int {
        var i = start
        val max = minOf(bytes.size, start + 512)
        while (i < max) {
            if (bytes[i] == 0.toByte()) return i
            i++
        }
        return -1
    }

    private fun align4(pos: Int): Int = (pos + 3) and 3.inv()
}
