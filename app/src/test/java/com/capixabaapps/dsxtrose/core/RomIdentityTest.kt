package com.capixabaapps.dsxtrose.core

import com.capixabaapps.dsxtrose.data.db.RomEntity
import com.capixabaapps.dsxtrose.data.db.saveKey
import org.junit.Assert.*
import org.junit.Test

class RomIdentityTest {
    private val root = "content://com.android.externalstorage.documents"
    private val tree = "$root/tree/primary%3AROMs%2FNDS"
    private val suffix = "/document/primary%3AROMs%2FNDS%2FFarolEstelar.nds"
    private val direct = RomEntity(1,"Farol","Farol","FarolEstelar.nds",root+suffix,
        "CFEE","CA",0,42,262144,false,region="USA")
    private val folder = direct.copy(id=2,uri=tree+suffix)

    @Test fun sameDocumentEitherOrder() {
        assertEquals(documentKey(folder.uri), documentKey(direct.uri))
        assertEquals(listOf(direct), listOf(folder,direct).libraryRoms())
        assertEquals(listOf(direct), listOf(direct,folder).libraryRoms())
        assertEquals(documentKey("$root/document/A+B"),documentKey("$root/document/A%2BB"))
        assertNotEquals(documentKey("$root/document/A+B"),documentKey("$root/document/A%20B"))
    }

    @Test fun preservePlayedRecordAndOriginalSaveKeys() {
        val played = folder.copy(lastPlayedAt=15,frameSkip=2,isFavorite=true)
        assertEquals(played, listOf(direct,played).libraryRoms().single())
        assertEquals(folder.saveKey,played.saveKey)
        assertNotEquals(direct.saveKey,played.saveKey)
    }

    @Test fun distinctFilesWithSameCodeAndName() {
        val other = direct.copy(uri=direct.uri.replace("NDS","Backup"))
        val provider = direct.copy(uri="content://different$suffix")
        assertEquals(3,listOf(direct,folder,other,provider).libraryRoms().size)
        assertEquals("content://files/1",documentKey("content://files/1"))
    }

    @Test fun limitRemovalToSelectedFolder() {
        assertTrue(belongsToTree(folder.uri,tree))
        assertFalse(belongsToTree(direct.uri,tree))
        assertFalse(belongsToTree(tree+"2"+suffix,tree))
    }
}
