package com.capixabaapps.dsxtrose.data.db

import android.content.Context
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.capixabaapps.dsxtrose.core.migrateBattery
import com.capixabaapps.dsxtrose.core.romSaveKey
import java.io.File
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [RomEntity::class, CheatEntity::class, SaveStateEntity::class],
    version = 2,
    exportSchema = true,
)
abstract class DsperateDatabase : RoomDatabase() {
    abstract fun romDao(): RomDao
    abstract fun cheatDao(): CheatDao
    abstract fun saveStateDao(): SaveStateDao

    companion object {
        @Volatile
        private var instance: DsperateDatabase? = null

        fun getInstance(context: Context): DsperateDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DsperateDatabase::class.java,
                    "dsperate_library.db",
                )
                    .addMigrations(SaveKeyMigration(File(context.filesDir, "battery")))
                    .build().also { instance = it }
            }
        }
    }
}

internal class SaveKeyMigration(private val batteryDir: File) : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE save_states ADD COLUMN saveKey TEXT NOT NULL DEFAULT ''")
        db.execSQL("UPDATE save_states SET saveKey = 'legacy:' || gameCode")
        // Uma colisão antiga não contém informação suficiente para escolher a ROM.
        db.query("""
            SELECT gameCode, uri, zipEntryName, headerCrc16 FROM roms
            GROUP BY gameCode HAVING COUNT(*) = 1
        """.trimIndent()).use { rows ->
            while (rows.moveToNext()) {
                val code = rows.getString(0)
                val key = romSaveKey(rows.getString(1), rows.getString(2), rows.getInt(3))
                migrateBattery(batteryDir, code, key)
                db.execSQL("UPDATE save_states SET saveKey = ? WHERE gameCode = ?", arrayOf(key, code))
            }
        }
        db.execSQL("DROP INDEX index_save_states_gameCode_slot")
        db.execSQL("CREATE UNIQUE INDEX index_save_states_saveKey_slot ON save_states(saveKey, slot)")
    }
}
