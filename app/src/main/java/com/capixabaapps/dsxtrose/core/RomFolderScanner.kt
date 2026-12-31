package com.capixabaapps.dsxtrose.core

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import com.capixabaapps.dsxtrose.data.db.CheatDao
import com.capixabaapps.dsxtrose.data.db.RomDao
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

data class FolderSyncSummary(
    val addedCount: Int,
    val updatedCount: Int,
    val removedCount: Int,
    val coversMatched: Int,
    val cheatsImported: Int,
    val totalRoms: Int,
)

class RomFolderScanner(
    private val context: Context,
    private val romDao: RomDao,
    private val cheatDao: CheatDao,
) {
    companion object {
        private const val TAG = "RomFolderScanner"
        private val ROM_EXTENSIONS = setOf("nds", "zip")
        private val IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "webp")
    }

    private data class DocEntry(
        val documentId: String,
        val uri: Uri,
        val name: String,
        val mimeType: String,
        val sizeBytes: Long,
        val lastModified: Long,
    )

    suspend fun syncTree(
        treeUri: Uri,
        onProgress: (current: Int, total: Int, status: String) -> Unit = { _, _, _ -> },
    ): FolderSyncSummary {
        onProgress(0, 1, "Explorando pasta de ROMs...")
        val allDocs = mutableListOf<DocEntry>()
        val rootDocId = DocumentsContract.getTreeDocumentId(treeUri)
        collectEntriesRecursively(treeUri, rootDocId, depth = 0, maxDepth = 4, out = allDocs)

        val romDocs = allDocs.filter { doc ->
            doc.mimeType != DocumentsContract.Document.MIME_TYPE_DIR &&
                doc.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in ROM_EXTENSIONS
        }
        val imageDocs = allDocs.filter { doc ->
            doc.mimeType != DocumentsContract.Document.MIME_TYPE_DIR &&
                doc.name.substringAfterLast('.', "").lowercase(Locale.ROOT) in IMAGE_EXTENSIONS
        }
        val cheatDocs = allDocs.filter { doc ->
            doc.mimeType != DocumentsContract.Document.MIME_TYPE_DIR &&
                doc.name.equals("usrcheat.dat", ignoreCase = true)
        }

        // Index cover images by lowercase base name for instant matching
        val imageMap = imageDocs.associateBy {
            it.name.substringBeforeLast('.').lowercase(Locale.ROOT)
        }

        val existingRoms = romDao.getAllRomsOnce()
        val existingByUri = existingRoms.libraryRoms().associateBy { documentKey(it.uri) }
        val discoveredUris = mutableSetOf<String>()

        var added = 0
        var updated = 0
        var coversMatched = 0
        val total = romDocs.size.coerceAtLeast(1)

        romDocs.forEachIndexed { index, doc ->
            val uriStr = documentKey(doc.uri.toString())
            if (!discoveredUris.add(uriStr)) return@forEachIndexed
            onProgress(index + 1, total, "Indexando ${doc.name}")

            val existing = existingByUri[uriStr]
            if (existing != null && existing.lastModified == doc.lastModified && existing.fileSizeBytes == doc.sizeBytes) {
                // Re-check matching cover even if ROM itself hasn't changed
                val matchedCover = findMatchingCover(doc.name, existing.gameCode, imageMap)
                if (matchedCover != null && existing.folderCoverPath == null) {
                    val cachedCover = cacheCoverFile(matchedCover.uri, existing.gameCode)
                    if (cachedCover != null) {
                        romDao.updateFolderCover(existing.id, cachedCover)
                        coversMatched++
                    }
                }
                return@forEachIndexed
            }

            val parsed = NdsRomParser.parseFromUri(
                context = context,
                uri = doc.uri,
                fileName = doc.name,
                fileSizeBytes = doc.sizeBytes,
                lastModified = doc.lastModified,
            ) ?: return@forEachIndexed

            val matchedCoverDoc = findMatchingCover(doc.name, parsed.gameCode, imageMap)
            val cachedFolderCover = matchedCoverDoc?.let { cacheCoverFile(it.uri, parsed.gameCode) }
            if (cachedFolderCover != null) coversMatched++

            if (existing == null) {
                romDao.insertRom(parsed.copy(folderCoverPath = cachedFolderCover))
                added++
            } else {
                romDao.updateRom(
                    existing.copy(
                        title = parsed.title,
                        internalTitle = parsed.internalTitle,
                        fileName = parsed.fileName,
                        gameCode = parsed.gameCode,
                        makerCode = parsed.makerCode,
                        unitCode = parsed.unitCode,
                        headerCrc16 = parsed.headerCrc16,
                        fileSizeBytes = parsed.fileSizeBytes,
                        iconPath = parsed.iconPath ?: existing.iconPath,
                        folderCoverPath = cachedFolderCover ?: existing.folderCoverPath,
                        region = parsed.region,
                        lastModified = parsed.lastModified,
                    ),
                )
                updated++
            }
        }

        // Remove stale ROMs that were synced from this same tree but deleted from disk
        val staleUris = existingRoms
            .filter { belongsToTree(it.uri, treeUri.toString()) && documentKey(it.uri) !in discoveredUris }
            .map { it.uri }
        if (staleUris.isNotEmpty()) {
            romDao.deleteByUris(staleUris)
        }

        // Auto-import usrcheat.dat if present in the synced ROM folder
        var cheatsImported = 0
        val currentCodes = romDao.getAllRomsOnce().map { it.gameCode }.toSet()
        if (cheatDocs.isNotEmpty() && currentCodes.isNotEmpty()) {
            onProgress(total, total, "Sincronizando usrcheat.dat...")
            val cheatDoc = cheatDocs.first()
            try {
                context.contentResolver.openInputStream(cheatDoc.uri)?.use { stream ->
                    val parsed = UsrCheatParser.parse(stream, currentCodes)
                    if (parsed.matchedCheats.isNotEmpty()) {
                        currentCodes.forEach { cheatDao.deleteImportedForGame(it) }
                        cheatDao.insertAll(parsed.matchedCheats)
                        cheatsImported = parsed.matchedCheats.size
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "usrcheat.dat auto-sync failed: ${e.message}")
            }
        }

        return FolderSyncSummary(
            addedCount = added,
            updatedCount = updated,
            removedCount = staleUris.size,
            coversMatched = coversMatched,
            cheatsImported = cheatsImported,
            totalRoms = romDao.getAllRomsOnce().libraryRoms().size,
        )
    }

    private fun collectEntriesRecursively(
        treeUri: Uri,
        parentDocId: String,
        depth: Int,
        maxDepth: Int,
        out: MutableList<DocEntry>,
    ) {
        if (depth > maxDepth) return
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val projection = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )
        try {
            context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_LAST_MODIFIED)

                while (cursor.moveToNext()) {
                    val docId = if (idIdx >= 0) cursor.getString(idIdx) ?: continue else continue
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx) ?: continue else continue
                    val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx) ?: "" else ""
                    val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else 0L
                    val modified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) else 0L

                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (!name.startsWith(".")) {
                            collectEntriesRecursively(treeUri, docId, depth + 1, maxDepth, out)
                        }
                    } else {
                        val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                        out.add(DocEntry(docId, docUri, name, mime, size, modified))
                    }
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "Folder query error at depth $depth: ${e.message}")
        }
    }

    private fun findMatchingCover(
        romFileName: String,
        gameCode: String,
        imageMap: Map<String, DocEntry>,
    ): DocEntry? {
        val baseName = romFileName.substringBeforeLast('.').lowercase(Locale.ROOT)
        val cleanName = baseName.replace(Regex("\\s*\\([^)]*\\)"), "").trim()
        val codeLower = gameCode.lowercase(Locale.ROOT)
        return imageMap[baseName] ?: imageMap[codeLower] ?: imageMap[cleanName]
    }

    private fun cacheCoverFile(uri: Uri, gameCode: String): String? {
        return try {
            val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
            val dest = File(coversDir, "folder_${gameCode}.img")
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(dest).use { output ->
                    input.copyTo(output)
                }
            }
            dest.absolutePath
        } catch (e: Exception) {
            Log.w(TAG, "Cover cache failed: ${e.message}")
            null
        }
    }
}
