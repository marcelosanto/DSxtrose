package com.capixabaapps.dsxtrose.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import com.capixabaapps.dsxtrose.core.FolderSyncSummary
import com.capixabaapps.dsxtrose.core.NdsRomParser
import com.capixabaapps.dsxtrose.core.RomFolderScanner
import com.capixabaapps.dsxtrose.core.UsrCheatParser
import com.capixabaapps.dsxtrose.data.db.CheatDao
import com.capixabaapps.dsxtrose.data.db.CheatEntity
import com.capixabaapps.dsxtrose.data.db.RomDao
import com.capixabaapps.dsxtrose.data.db.RomEntity
import com.capixabaapps.dsxtrose.data.db.SaveStateDao
import com.capixabaapps.dsxtrose.data.db.SaveStateEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import com.capixabaapps.dsxtrose.core.documentKey
import com.capixabaapps.dsxtrose.core.libraryRoms
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class DsperateRepository(
    private val context: Context,
    private val romDao: RomDao,
    private val cheatDao: CheatDao,
    private val saveStateDao: SaveStateDao,
) {
    private val importLock = Mutex()
    private val folderScanner = RomFolderScanner(context, romDao, cheatDao)

    val romRecords: Flow<List<RomEntity>> = romDao.observeAllRoms()
    val allCheats: Flow<List<CheatEntity>> = cheatDao.observeAllCheats()
    val allStates: Flow<List<SaveStateEntity>> = saveStateDao.observeAllStates()
    val recentStates: Flow<List<SaveStateEntity>> = saveStateDao.observeRecentStates()
    val totalCheatCount: Flow<Int> = cheatDao.observeTotalCheatCount()

    fun observeCheatsForGame(gameCode: String): Flow<List<CheatEntity>> =
        cheatDao.observeCheatsForGame(gameCode)

    fun observeStatesForGame(saveKey: String): Flow<List<SaveStateEntity>> =
        saveStateDao.observeStatesForGame(saveKey)

    suspend fun getRomById(id: Long): RomEntity? = romDao.getRomById(id)

    suspend fun getCheatsForGameOnce(gameCode: String): List<CheatEntity> =
        cheatDao.getCheatsForGameOnce(gameCode)

    suspend fun getSaveState(saveKey: String, slot: Int): SaveStateEntity? =
        saveStateDao.getState(saveKey, slot)

    suspend fun syncRomFolder(
        treeUri: Uri,
        onProgress: (current: Int, total: Int, status: String) -> Unit = { _, _, _ -> },
    ): FolderSyncSummary = withContext(Dispatchers.IO) {
        importLock.withLock { folderScanner.syncTree(treeUri, onProgress) }
    }

    suspend fun importSingleRom(uri: Uri): RomEntity? = withContext(Dispatchers.IO) {
        val (name, size) = queryDisplayNameAndSize(uri)
        val parsed = NdsRomParser.parseFromUri(
            context = context,
            uri = uri,
            fileName = name,
            fileSizeBytes = size,
            lastModified = System.currentTimeMillis(),
        ) ?: return@withContext null

        importLock.withLock {
            val key = documentKey(parsed.uri)
            romDao.getAllRomsOnce().libraryRoms().firstOrNull { documentKey(it.uri) == key }
                ?: parsed.copy(id = romDao.insertRom(parsed))
        }
    }

    suspend fun setFavorite(romId: Long, favorite: Boolean) = romDao.setFavorite(romId, favorite)

    suspend fun recordPlaySession(romId: Long, deltaSeconds: Long) {
        romDao.recordPlaySession(romId, System.currentTimeMillis(), deltaSeconds)
    }

    suspend fun removeRomFromLibrary(romId: Long) = importLock.withLock {
        val key = romDao.getRomById(romId)?.let { documentKey(it.uri) } ?: return@withLock
        val aliases = romDao.getAllRomsOnce().filter { documentKey(it.uri) == key }
        romDao.deleteByUris(aliases.map { it.uri })
    }

    suspend fun updatePerGameSettings(
        romId: Long,
        layout: String?,
        skinId: String?,
        autoSave: Boolean,
        jit: Boolean,
        frameSkip: Int,
    ) {
        romDao.updatePerGameSettings(romId, layout, skinId, autoSave, jit, frameSkip)
    }

    suspend fun setCustomCoverFromUri(romId: Long, gameCode: String, uri: Uri): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val coversDir = File(context.filesDir, "covers").apply { mkdirs() }
                val dest = File(coversDir, "custom_${gameCode}_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(dest).use { output -> input.copyTo(output) }
                }
                romDao.updateCustomCover(romId, dest.absolutePath)
                dest.absolutePath
            }.getOrNull()
        }

    suspend fun addCheat(cheat: CheatEntity): Long = cheatDao.insertCheat(cheat)

    suspend fun updateCheat(cheat: CheatEntity) = cheatDao.updateCheat(cheat)

    suspend fun setCheatEnabled(id: Long, enabled: Boolean) = cheatDao.setCheatEnabled(id, enabled)

    suspend fun deleteCheat(id: Long) = cheatDao.deleteCheatById(id)

    suspend fun disableAllCheats(gameCode: String) = cheatDao.disableAllForGame(gameCode)

    suspend fun importUsrCheat(uri: Uri, targetGameCodes: Set<String>): UsrCheatParser.ParseResult =
        withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val result = UsrCheatParser.parse(stream, targetGameCodes)
                if (result.matchedCheats.isNotEmpty()) {
                    val codes = result.matchedCheats.map { it.gameCode }.toSet()
                    codes.forEach { cheatDao.deleteImportedForGame(it) }
                    cheatDao.insertAll(result.matchedCheats)
                }
                result
            } ?: UsrCheatParser.ParseResult(0, emptyList())
        }

    suspend fun saveStateMetadata(entity: SaveStateEntity): Long = saveStateDao.upsertState(entity)

    suspend fun deleteSaveState(state: SaveStateEntity) = withContext(Dispatchers.IO) {
        runCatching { File(state.statePath).delete() }
        state.thumbnailPath?.let { path -> runCatching { File(path).delete() } }
        saveStateDao.deleteStateById(state.id)
    }

    private fun queryDisplayNameAndSize(uri: Uri): Pair<String, Long> {
        var name = "game.nds"
        var size = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) size = cursor.getLong(sizeIdx)
                }
            }
        }
        return name to size
    }
}
