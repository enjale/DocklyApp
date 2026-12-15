package com.enjale.docly

import com.enjale.docly.storage.isSharedFolder
import com.enjale.docly.storage.writeUniquePdf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class PdfSaveLocationsTest {
    @get:Rule val files = TemporaryFolder()

    @Test
    fun simultaneousSavesKeepExistingFileAndCreateUniqueCopies() = runBlocking {
        val folder = files.newFolder()
        folder.resolve("Report.pdf").writeText("original")

        listOf("first", "second").map { content ->
            async(Dispatchers.IO) {
                writeUniquePdf(folder.toPath(), "Report.PDF") { it.write(content.toByteArray()) }
            }
        }.awaitAll()

        assertEquals("original", folder.resolve("Report.pdf").readText())
        assertEquals(setOf("first", "second"), (1..2).map { folder.resolve("Report ($it).pdf").readText() }.toSet())
    }

    @Test
    fun failedSaveRemovesOnlyTheIncompleteCopy() {
        val folder = files.newFolder()
        folder.resolve("Report.pdf").writeText("original")

        assertThrows(IOException::class.java) {
            runBlocking {
                writeUniquePdf(folder.toPath(), "Report") { output ->
                    output.write(1)
                    throw IOException("Could not finish saving")
                }
            }
        }

        assertEquals(listOf("Report.pdf"), folder.list()!!.toList())
        assertEquals("original", folder.resolve("Report.pdf").readText())
    }

    @Test
    fun sharedFolderCheckExcludesPrivateDirectoriesAndOtherVolumes() {
        val root = files.newFolder().toPath()
        assertTrue(isSharedFolder(root, root))
        assertTrue(isSharedFolder(root.resolve("Download"), root))
        assertTrue(isSharedFolder(root.resolve("Android/media"), root))
        assertFalse(isSharedFolder(root.resolve("Android/data/example"), root))
        assertFalse(isSharedFolder(root.resolve("Android/obb"), root))
        assertFalse(isSharedFolder(files.newFolder().toPath(), root))
    }
}
