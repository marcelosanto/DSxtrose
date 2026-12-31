package com.capixabaapps.dsxtrose.data.db

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "roms",
    indices = [
        Index(value = ["uri"], unique = true),
        Index(value = ["gameCode"]),
    ],
)
data class RomEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val internalTitle: String,
    val fileName: String,
    val uri: String,
    val gameCode: String,
    val makerCode: String,
    val unitCode: Int, // 0 = NDS, 2 = NDS+DSi, 3 = DSi
    val headerCrc16: Int,
    val fileSizeBytes: Long,
    val isZipArchive: Boolean,
    val zipEntryName: String? = null,
    val iconPath: String? = null,
    val customCoverPath: String? = null,
    val folderCoverPath: String? = null,
    val region: String,
    val saveType: String = "EEPROM / Flash Auto",
    val isFavorite: Boolean = false,
    val lastPlayedAt: Long = 0L,
    val playTimeSeconds: Long = 0L,
    val lastModified: Long = 0L,
    val preferredLayout: String? = null,
    val preferredSkinId: String? = null,
    val autoSaveEnabled: Boolean = true,
    val jitEnabled: Boolean = true,
    val frameSkip: Int = -1, // -1 = global, -2 = Auto
) {
    val displayCoverPath: String?
        get() = customCoverPath ?: folderCoverPath ?: iconPath

    val isDsiEnhanced: Boolean
        get() = unitCode >= 2

    val platformBadge: String
        get() = when (unitCode) {
            3 -> "DSi"
            2 -> "NDS·DSi"
            else -> "NDS"
        }
}

@Entity(
    tableName = "cheats",
    indices = [Index(value = ["gameCode"])],
)
data class CheatEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val gameCode: String,
    val folderName: String = "Geral",
    val name: String,
    val description: String = "",
    val code: String, // Action Replay DS hex lines "XXXXXXXX YYYYYYYY"
    val enabled: Boolean = false,
    val source: String = "manual", // "manual" or "usrcheat.dat"
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "save_states",
    indices = [
        Index(value = ["saveKey", "slot"], unique = true),
    ],
)
data class SaveStateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val gameCode: String,
    @androidx.room.ColumnInfo(defaultValue = "''") val saveKey: String,
    val slot: Int, // 0 = Auto-Save, 1..5 = Manual slots
    val label: String,
    val statePath: String,
    val thumbnailPath: String?,
    val sizeBytes: Long,
    val isAutoSave: Boolean = false,
    val layoutMode: String = "VERTICAL",
    val updatedAt: Long = System.currentTimeMillis(),
)

val RomEntity.saveKey: String
    get() = com.capixabaapps.dsxtrose.core.romSaveKey(uri, zipEntryName, headerCrc16)
