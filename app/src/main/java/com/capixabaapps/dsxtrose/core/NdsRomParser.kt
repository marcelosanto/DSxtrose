package com.capixabaapps.dsxtrose.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.net.Uri
import android.util.Log
import com.capixabaapps.dsxtrose.data.db.RomEntity
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.charset.Charset
import java.util.Locale
import java.util.zip.ZipInputStream

object NdsRomParser {
    private const val TAG = "NdsRomParser"
    private const val HEADER_SIZE = 0x200
    private const val BANNER_MIN_SIZE = 0x840

    data class ParsedHeader(
        val internalTitle: String,
        val displayTitle: String,
        val gameCode: String,
        val makerCode: String,
        val unitCode: Int,
        val region: String,
        val headerCrc16: Int,
        val bannerOffset: Int,
        val romSizeField: Long,
        val saveType: String,
    )

    fun parseFromUri(
        context: Context,
        uri: Uri,
        fileName: String,
        fileSizeBytes: Long,
        lastModified: Long,
        folderCoverPath: String? = null,
    ): RomEntity? {
        val isZip = fileName.lowercase(Locale.ROOT).endsWith(".zip")
        return try {
            context.contentResolver.openInputStream(uri)?.use { rawStream ->
                if (isZip) {
                    parseFromZipStream(context, rawStream, uri, fileName, fileSizeBytes, lastModified, folderCoverPath)
                } else {
                    parseFromNdsStream(context, rawStream, uri, fileName, fileSizeBytes, lastModified, isZip = false, zipEntryName = null, folderCoverPath = folderCoverPath)
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Failed to parse ROM $fileName: ${e.message}")
            null
        }
    }

    private fun parseFromZipStream(
        context: Context,
        rawStream: InputStream,
        uri: Uri,
        fileName: String,
        fileSizeBytes: Long,
        lastModified: Long,
        folderCoverPath: String?,
    ): RomEntity? {
        ZipInputStream(rawStream).use { zis ->
            var entry = zis.nextEntry
            while (entry != null) {
                if (!entry.isDirectory && entry.name.lowercase(Locale.ROOT).endsWith(".nds")) {
                    val tempFile = File.createTempFile("dsperate_hdr_", ".nds", context.cacheDir)
                    try {
                        // Extract header + up to banner (cap at 16 MB for fast header/banner indexing if small,
                        // or stream just enough bytes if banner is far inside)
                        val entryName = entry.name
                        val header = ByteArray(HEADER_SIZE)
                        val readHdr = readFully(zis, header)
                        if (readHdr < HEADER_SIZE) return null

                        val parsed = decodeHeader(header, fileName)
                        var iconPath: String? = null
                        var bannerTitle: String? = null

                        if (parsed.bannerOffset > HEADER_SIZE && parsed.bannerOffset < 256 * 1024 * 1024) {
                            val skipCount = parsed.bannerOffset.toLong() - HEADER_SIZE.toLong()
                            val skipped = skipExact(zis, skipCount)
                            if (skipped == skipCount) {
                                val banner = ByteArray(BANNER_MIN_SIZE)
                                val readBanner = readFully(zis, banner)
                                if (readBanner >= 0x240) {
                                    iconPath = saveIconBitmap(context, parsed.gameCode, parsed.headerCrc16, banner)
                                }
                                if (readBanner >= 0x540) {
                                    bannerTitle = extractBannerEnglishTitle(banner)
                                }
                            }
                        }

                        val cleanTitle = selectBestTitle(bannerTitle, parsed.internalTitle, fileName)
                        return RomEntity(
                            title = cleanTitle,
                            internalTitle = parsed.internalTitle,
                            fileName = fileName,
                            uri = uri.toString(),
                            gameCode = parsed.gameCode,
                            makerCode = parsed.makerCode,
                            unitCode = parsed.unitCode,
                            headerCrc16 = parsed.headerCrc16,
                            fileSizeBytes = if (fileSizeBytes > 0L) fileSizeBytes else entry.size.coerceAtLeast(0L),
                            isZipArchive = true,
                            zipEntryName = entryName,
                            iconPath = iconPath,
                            folderCoverPath = folderCoverPath,
                            region = parsed.region,
                            saveType = parsed.saveType,
                            lastModified = lastModified,
                        )
                    } finally {
                        tempFile.delete()
                    }
                }
                entry = zis.nextEntry
            }
        }
        return null
    }

    private fun parseFromNdsStream(
        context: Context,
        stream: InputStream,
        uri: Uri,
        fileName: String,
        fileSizeBytes: Long,
        lastModified: Long,
        isZip: Boolean,
        zipEntryName: String?,
        folderCoverPath: String?,
    ): RomEntity? {
        val header = ByteArray(HEADER_SIZE)
        if (readFully(stream, header) < 0x160) return null

        val parsed = decodeHeader(header, fileName)
        var iconPath: String? = null
        var bannerTitle: String? = null

        if (parsed.bannerOffset >= HEADER_SIZE && parsed.bannerOffset < 256 * 1024 * 1024) {
            val skipCount = parsed.bannerOffset.toLong() - HEADER_SIZE.toLong()
            val skipped = skipExact(stream, skipCount)
            if (skipped == skipCount) {
                val banner = ByteArray(BANNER_MIN_SIZE)
                val readBanner = readFully(stream, banner)
                if (readBanner >= 0x240) {
                    iconPath = saveIconBitmap(context, parsed.gameCode, parsed.headerCrc16, banner)
                }
                if (readBanner >= 0x540) {
                    bannerTitle = extractBannerEnglishTitle(banner)
                }
            }
        }

        val cleanTitle = selectBestTitle(bannerTitle, parsed.internalTitle, fileName)
        return RomEntity(
            title = cleanTitle,
            internalTitle = parsed.internalTitle,
            fileName = fileName,
            uri = uri.toString(),
            gameCode = parsed.gameCode,
            makerCode = parsed.makerCode,
            unitCode = parsed.unitCode,
            headerCrc16 = parsed.headerCrc16,
            fileSizeBytes = if (fileSizeBytes > 0L) fileSizeBytes else parsed.romSizeField,
            isZipArchive = isZip,
            zipEntryName = zipEntryName,
            iconPath = iconPath,
            folderCoverPath = folderCoverPath,
            region = parsed.region,
            saveType = parsed.saveType,
            lastModified = lastModified,
        )
    }

    fun decodeHeader(header: ByteArray, fallbackFileName: String): ParsedHeader {
        val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)

        val titleBytes = header.copyOfRange(0x00, 0x0C)
        val rawTitle = String(titleBytes, Charset.forName("US-ASCII"))
            .trim { it <= ' ' || it == '\u0000' }

        val gameCodeBytes = header.copyOfRange(0x0C, 0x10)
        val gameCode = String(gameCodeBytes, Charset.forName("US-ASCII"))
            .replace(Regex("[^A-Za-z0-9]"), "")
            .uppercase(Locale.ROOT)
            .ifEmpty { "HMBW" }

        val makerBytes = header.copyOfRange(0x10, 0x12)
        val makerCode = String(makerBytes, Charset.forName("US-ASCII"))
            .replace(Regex("[^A-Za-z0-9]"), "")
            .uppercase(Locale.ROOT)
            .ifEmpty { "00" }

        val unitCode = header[0x12].toInt() and 0xFF
        val bannerOffset = if (header.size >= 0x6C) buf.getInt(0x68) else 0
        val romSizeField = if (header.size >= 0x84) buf.getInt(0x80).toLong() and 0xFFFFFFFFL else 0L
        val headerCrc16 = if (header.size >= 0x160) buf.getShort(0x15E).toInt() and 0xFFFF else 0

        val region = detectRegion(gameCode)
        val saveType = guessSaveType(gameCode, romSizeField)

        val fallback = fallbackFileName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace(Regex("\\s*\\([^)]*\\)"), "")
            .replace(Regex("\\s*\\[[^]]*]"), "")
            .trim()

        return ParsedHeader(
            internalTitle = rawTitle.ifEmpty { fallback.ifEmpty { "NDS ROM" } },
            displayTitle = fallback.ifEmpty { rawTitle.ifEmpty { "NDS ROM" } },
            gameCode = gameCode,
            makerCode = makerCode,
            unitCode = unitCode,
            region = region,
            headerCrc16 = headerCrc16,
            bannerOffset = bannerOffset,
            romSizeField = romSizeField,
            saveType = saveType,
        )
    }

    private fun extractBannerEnglishTitle(banner: ByteArray): String? {
        return try {
            // English title is at banner + 0x340 (256 bytes UTF-16LE)
            val start = 0x340
            val length = 0x100
            if (banner.size < start + length) return null
            val raw = String(banner, start, length, Charset.forName("UTF-16LE"))
                .substringBefore('\u0000')
                .lines()
                .map { it.trim() }
                .filter { it.isNotEmpty() }
                .joinToString(" ")
            raw.ifBlank { null }
        } catch (_: Exception) {
            null
        }
    }

    private fun selectBestTitle(bannerTitle: String?, internalTitle: String, fileName: String): String {
        val cleanFile = fileName
            .substringBeforeLast('.')
            .replace('_', ' ')
            .replace(Regex("\\s*\\([^)]*\\)"), "")
            .replace(Regex("\\s*\\[[^]]*]"), "")
            .trim()

        if (cleanFile.length >= 3) return cleanFile
        if (!bannerTitle.isNullOrBlank()) return bannerTitle
        return internalTitle.ifBlank { fileName.substringBeforeLast('.') }
    }

    private fun saveIconBitmap(context: Context, gameCode: String, crc16: Int, banner: ByteArray): String? {
        return try {
            val bitmap = decodeBannerIconBitmap(banner) ?: return null
            val iconDir = File(context.filesDir, "icons").apply { mkdirs() }
            val file = File(iconDir, "${gameCode}_${crc16.toString(16)}.png")
            // Scale cleanly to 128x128 with nearest-neighbor pixel sharpness
            val scaled = Bitmap.createScaledBitmap(bitmap, 128, 128, false)
            FileOutputStream(file).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            if (scaled != bitmap) scaled.recycle()
            bitmap.recycle()
            file.absolutePath
        } catch (e: Exception) {
            Log.w(TAG, "Icon decode failed for $gameCode: ${e.message}")
            null
        }
    }

    /**
     * Decodes Nintendo DS 32x32 4bpp tiled icon bitmap (banner offset 0x020..0x21F)
     * with 16-entry BGR555 palette (banner offset 0x220..0x23F).
     */
    fun decodeBannerIconBitmap(banner: ByteArray): Bitmap? {
        if (banner.size < 0x240) return null
        val paletteOffset = 0x220
        val palette = IntArray(16)
        for (i in 0 until 16) {
            if (i == 0) {
                palette[i] = Color.TRANSPARENT
            } else {
                val lo = banner[paletteOffset + i * 2].toInt() and 0xFF
                val hi = banner[paletteOffset + i * 2 + 1].toInt() and 0xFF
                val color16 = (hi shl 8) or lo
                val r = ((color16 and 0x1F) * 255) / 31
                val g = (((color16 shr 5) and 0x1F) * 255) / 31
                val b = (((color16 shr 10) and 0x1F) * 255) / 31
                palette[i] = Color.argb(255, r, g, b)
            }
        }

        val bitmap = Bitmap.createBitmap(32, 32, Bitmap.Config.ARGB_8888)
        val pixels = IntArray(32 * 32)
        val tileDataOffset = 0x020

        // 4x4 grid of 8x8 tiles (32 bytes per tile)
        for (tileY in 0 until 4) {
            for (tileX in 0 until 4) {
                val tileIndex = tileY * 4 + tileX
                val tileStart = tileDataOffset + tileIndex * 32
                for (py in 0 until 8) {
                    for (px in 0 until 8 step 2) {
                        val b = banner[tileStart + py * 4 + (px / 2)].toInt() and 0xFF
                        val c0 = b and 0x0F
                        val c1 = (b shr 4) and 0x0F
                        val y = tileY * 8 + py
                        val x0 = tileX * 8 + px
                        pixels[y * 32 + x0] = palette[c0]
                        pixels[y * 32 + x0 + 1] = palette[c1]
                    }
                }
            }
        }
        bitmap.setPixels(pixels, 0, 32, 0, 0, 32, 32)
        return bitmap
    }

    private fun detectRegion(gameCode: String): String {
        return when (gameCode.getOrNull(3)) {
            'E' -> "USA"
            'J' -> "JPN"
            'P', 'X', 'Y', 'Z' -> "EUR"
            'K' -> "KOR"
            'D' -> "DEU"
            'F' -> "FRA"
            'I' -> "ITA"
            'S' -> "ESP"
            'C' -> "CHN"
            else -> "MULTI"
        }
    }

    private fun guessSaveType(gameCode: String, romSize: Long): String {
        return when {
            gameCode.startsWith("IPK") || gameCode.startsWith("IPG") || gameCode.startsWith("IRB") -> "FLASH 512KB"
            romSize >= 128L * 1024 * 1024 -> "FLASH 512KB"
            romSize >= 32L * 1024 * 1024 -> "EEPROM 64KB"
            else -> "EEPROM / Auto"
        }
    }

    private fun readFully(stream: InputStream, buffer: ByteArray): Int {
        var total = 0
        while (total < buffer.size) {
            val count = stream.read(buffer, total, buffer.size - total)
            if (count <= 0) break
            total += count
        }
        return total
    }

    private fun skipExact(stream: InputStream, bytesToSkip: Long): Long {
        var remaining = bytesToSkip
        val sink = ByteArray(8192)
        while (remaining > 0) {
            val skipped = stream.skip(remaining)
            if (skipped > 0) {
                remaining -= skipped
            } else {
                val read = stream.read(sink, 0, minOf(remaining, sink.size.toLong()).toInt())
                if (read <= 0) break
                remaining -= read
            }
        }
        return bytesToSkip - remaining
    }

    /**
     * Reads first 512 bytes for fast CRC/verification from a cached ROM file.
     */
    fun readHeaderBytesFromFile(file: File): ByteArray? {
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val out = ByteArray(HEADER_SIZE)
                val read = raf.read(out)
                if (read >= 0x160) out else null
            }
        } catch (_: Exception) {
            null
        }
    }
}
