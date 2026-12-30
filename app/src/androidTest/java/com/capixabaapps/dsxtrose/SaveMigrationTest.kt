package com.capixabaapps.dsxtrose

import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.capixabaapps.dsxtrose.core.romSaveKey
import com.capixabaapps.dsxtrose.data.db.DsperateDatabase
import com.capixabaapps.dsxtrose.data.db.SaveKeyMigration
import java.io.File
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class SaveMigrationTest {
    @Test fun roomOpensPopulatedV1AndKeepsAmbiguousSlotsUnassigned() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "migration-${UUID.randomUUID()}.db"
        val dir = File(context.cacheDir, name).apply { mkdirs() }
        try {
            File(dir, "TEST.sav").writeText("battery")
            context.openOrCreateDatabase(name, 0, null).use { db ->
                createV1(db)
                for ((uri, code) in listOf("a" to "TEST", "b" to "DUPE", "c" to "DUPE")) {
                    db.execSQL("""
                        INSERT INTO roms (title, internalTitle, fileName, uri, gameCode, makerCode,
                            unitCode, headerCrc16, fileSizeBytes, isZipArchive, region, saveType,
                            isFavorite, lastPlayedAt, playTimeSeconds, lastModified, autoSaveEnabled,
                            jitEnabled, frameSkip)
                        VALUES ('test','test','test.nds',?,?,'00',0,12,42,0,'BR','auto',1,0,0,0,1,1,-1)
                    """.trimIndent(), arrayOf(uri, code))
                }
                for (code in listOf("TEST", "DUPE")) {
                    db.execSQL("""
                        INSERT INTO save_states (gameCode,slot,label,statePath,sizeBytes,isAutoSave,layoutMode,updatedAt)
                        VALUES (?,1,'slot','old.dss',12,0,'VERTICAL',0)
                    """.trimIndent(), arrayOf(code))
                }
                db.version = 1
            }
            val room = Room.databaseBuilder(context, DsperateDatabase::class.java, name)
                .addMigrations(SaveKeyMigration(dir)).build()
            try {
                val key = romSaveKey("a", null, 12)
                val db = room.openHelper.writableDatabase
                db.query("SELECT saveKey FROM save_states ORDER BY id").use {
                    check(it.moveToFirst())
                    assertEquals(key, it.getString(0))
                    check(it.moveToNext())
                    assertEquals("legacy:DUPE", it.getString(0))
                }
                assertEquals("battery", File(dir, "$key.sav").readText())
                assertEquals("battery", File(dir, "TEST.sav").readText())
            } finally {
                room.close()
            }
        } finally {
            context.deleteDatabase(name)
            dir.deleteRecursively()
        }
    }

    // DDL exportado pelo DsperateDatabase_Impl da versão 1.
    private fun createV1(db: SQLiteDatabase) {
        db.execSQL("""CREATE TABLE IF NOT EXISTS `roms` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `internalTitle` TEXT NOT NULL, `fileName` TEXT NOT NULL, `uri` TEXT NOT NULL, `gameCode` TEXT NOT NULL, `makerCode` TEXT NOT NULL, `unitCode` INTEGER NOT NULL, `headerCrc16` INTEGER NOT NULL, `fileSizeBytes` INTEGER NOT NULL, `isZipArchive` INTEGER NOT NULL, `zipEntryName` TEXT, `iconPath` TEXT, `customCoverPath` TEXT, `folderCoverPath` TEXT, `region` TEXT NOT NULL, `saveType` TEXT NOT NULL, `isFavorite` INTEGER NOT NULL, `lastPlayedAt` INTEGER NOT NULL, `playTimeSeconds` INTEGER NOT NULL, `lastModified` INTEGER NOT NULL, `preferredLayout` TEXT, `preferredSkinId` TEXT, `autoSaveEnabled` INTEGER NOT NULL, `jitEnabled` INTEGER NOT NULL, `frameSkip` INTEGER NOT NULL)""")
        db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_roms_uri` ON `roms` (`uri`)""")
        db.execSQL("""CREATE INDEX IF NOT EXISTS `index_roms_gameCode` ON `roms` (`gameCode`)""")
        db.execSQL("""CREATE TABLE IF NOT EXISTS `cheats` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `gameCode` TEXT NOT NULL, `folderName` TEXT NOT NULL, `name` TEXT NOT NULL, `description` TEXT NOT NULL, `code` TEXT NOT NULL, `enabled` INTEGER NOT NULL, `source` TEXT NOT NULL, `createdAt` INTEGER NOT NULL)""")
        db.execSQL("""CREATE INDEX IF NOT EXISTS `index_cheats_gameCode` ON `cheats` (`gameCode`)""")
        db.execSQL("""CREATE TABLE IF NOT EXISTS `save_states` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `gameCode` TEXT NOT NULL, `slot` INTEGER NOT NULL, `label` TEXT NOT NULL, `statePath` TEXT NOT NULL, `thumbnailPath` TEXT, `sizeBytes` INTEGER NOT NULL, `isAutoSave` INTEGER NOT NULL, `layoutMode` TEXT NOT NULL, `updatedAt` INTEGER NOT NULL)""")
        db.execSQL("""CREATE UNIQUE INDEX IF NOT EXISTS `index_save_states_gameCode_slot` ON `save_states` (`gameCode`, `slot`)""")
    }
}
