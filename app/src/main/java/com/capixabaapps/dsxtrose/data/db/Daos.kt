package com.capixabaapps.dsxtrose.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RomDao {
    @Query("SELECT * FROM roms ORDER BY lastPlayedAt DESC, title COLLATE NOCASE ASC")
    fun observeAllRoms(): Flow<List<RomEntity>>

    @Query("SELECT * FROM roms WHERE id = :id LIMIT 1")
    suspend fun getRomById(id: Long): RomEntity?

    @Query("SELECT * FROM roms WHERE uri = :uri LIMIT 1")
    suspend fun getRomByUri(uri: String): RomEntity?

    @Query("SELECT * FROM roms")
    suspend fun getAllRomsOnce(): List<RomEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRom(rom: RomEntity): Long

    @Update
    suspend fun updateRom(rom: RomEntity)

    @Query("UPDATE roms SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean)

    @Query("UPDATE roms SET lastPlayedAt = :timestamp, playTimeSeconds = playTimeSeconds + :deltaSeconds WHERE id = :id")
    suspend fun recordPlaySession(id: Long, timestamp: Long, deltaSeconds: Long)

    @Query("UPDATE roms SET customCoverPath = :coverPath WHERE id = :id")
    suspend fun updateCustomCover(id: Long, coverPath: String?)

    @Query("UPDATE roms SET folderCoverPath = :coverPath WHERE id = :id")
    suspend fun updateFolderCover(id: Long, coverPath: String?)

    @Query("UPDATE roms SET preferredLayout = :layout, preferredSkinId = :skinId, autoSaveEnabled = :autoSave, jitEnabled = :jit, frameSkip = :frameSkip WHERE id = :id")
    suspend fun updatePerGameSettings(
        id: Long,
        layout: String?,
        skinId: String?,
        autoSave: Boolean,
        jit: Boolean,
        frameSkip: Int,
    )

    @Query("DELETE FROM roms WHERE id = :id")
    suspend fun deleteRomById(id: Long)

    @Query("DELETE FROM roms WHERE uri IN (:uris)")
    suspend fun deleteByUris(uris: List<String>)
}

@Dao
interface CheatDao {
    @Query("SELECT * FROM cheats ORDER BY gameCode ASC, folderName ASC, name COLLATE NOCASE ASC")
    fun observeAllCheats(): Flow<List<CheatEntity>>

    @Query("SELECT * FROM cheats WHERE gameCode = :gameCode ORDER BY folderName ASC, name COLLATE NOCASE ASC")
    fun observeCheatsForGame(gameCode: String): Flow<List<CheatEntity>>

    @Query("SELECT * FROM cheats WHERE gameCode = :gameCode")
    suspend fun getCheatsForGameOnce(gameCode: String): List<CheatEntity>

    @Query("SELECT COUNT(*) FROM cheats WHERE gameCode = :gameCode AND enabled = 1")
    fun observeEnabledCount(gameCode: String): Flow<Int>

    @Query("SELECT COUNT(*) FROM cheats")
    fun observeTotalCheatCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCheat(cheat: CheatEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(cheats: List<CheatEntity>)

    @Update
    suspend fun updateCheat(cheat: CheatEntity)

    @Query("UPDATE cheats SET enabled = :enabled WHERE id = :id")
    suspend fun setCheatEnabled(id: Long, enabled: Boolean)

    @Query("UPDATE cheats SET enabled = 0 WHERE gameCode = :gameCode")
    suspend fun disableAllForGame(gameCode: String)

    @Query("DELETE FROM cheats WHERE id = :id")
    suspend fun deleteCheatById(id: Long)

    @Query("DELETE FROM cheats WHERE gameCode = :gameCode AND source = 'usrcheat.dat'")
    suspend fun deleteImportedForGame(gameCode: String)
}

@Dao
interface SaveStateDao {
    @Query("SELECT * FROM save_states ORDER BY updatedAt DESC")
    fun observeAllStates(): Flow<List<SaveStateEntity>>

    @Query("SELECT * FROM save_states WHERE saveKey = :saveKey ORDER BY slot ASC")
    fun observeStatesForGame(saveKey: String): Flow<List<SaveStateEntity>>

    @Query("SELECT * FROM save_states WHERE saveKey = :saveKey AND slot = :slot LIMIT 1")
    suspend fun getState(saveKey: String, slot: Int): SaveStateEntity?

    @Query("SELECT * FROM save_states ORDER BY updatedAt DESC LIMIT 12")
    fun observeRecentStates(): Flow<List<SaveStateEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertState(state: SaveStateEntity): Long

    @Query("DELETE FROM save_states WHERE id = :id")
    suspend fun deleteStateById(id: Long)
}
