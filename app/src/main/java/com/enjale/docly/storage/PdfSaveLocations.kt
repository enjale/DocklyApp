package com.enjale.docly.storage

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Environment
import android.os.storage.StorageManager
import androidx.core.content.ContextCompat
import com.enjale.docly.engine.pdf.pdfDocumentBaseName
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.file.FileAlreadyExistsException
import java.nio.file.Files
import java.nio.file.LinkOption
import java.nio.file.Path
import java.nio.file.StandardOpenOption

internal data class PdfSaveFolder(val path: String, val name: String)

internal data class PdfSaveFolderListing(
    val current: PdfSaveFolder?,
    val folders: List<PdfSaveFolder>,
    val volumes: List<PdfSaveFolder>,
    val canCreate: Boolean = false
)

internal class PdfSaveLocations(private val context: Context) {
    fun hasAccess(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        Environment.isExternalStorageManager()
    } else {
        legacyPermissions.all { ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED }
    }

    suspend fun list(location: String?): PdfSaveFolderListing {
        checkAccess()
        val volumes = mountedVolumes()
        if (volumes.isEmpty()) return PdfSaveFolderListing(null, emptyList(), emptyList())

        val path = location ?: volumes.first().path
        val volume = volumes.firstOrNull { File(path).toPath().startsWith(File(it.path).toPath()) }
            ?: throw IOException("Storage volume is unavailable")
        val root = File(volume.path)
        val folder = checkFolder(path, root)
        val current = if (folder == root) volume else folder.toSaveFolder()
        val children = folder.listFiles() ?: throw IOException("Cannot list this folder")
        val rootPath = root.toPath()
        val folders = children.mapNotNull { child ->
            currentCoroutineContext().ensureActive()
            val childPath = child.toPath()
            if (isSharedFolder(childPath, rootPath) && Files.isDirectory(childPath, LinkOption.NOFOLLOW_LINKS) && child.canRead()) {
                child.toSaveFolder()
            } else null
        }.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
        return PdfSaveFolderListing(current, folders, volumes, canCreate = folder.canWrite())
    }

    suspend fun writeNewPdf(folder: String, name: String, write: suspend (OutputStream) -> Unit) {
        checkAccess()
        val path = File(folder).toPath()
        val volume = mountedVolumes().firstOrNull { path.startsWith(File(it.path).toPath()) }
            ?: throw IOException("Storage volume is unavailable")
        val destination = checkFolder(folder, File(volume.path))
        writeUniquePdf(destination.toPath(), name, write)
    }

    private fun checkAccess() {
        if (!hasAccess()) throw SecurityException("Shared storage access is required")
    }

    private fun checkFolder(path: String, root: File): File {
        val folder = File(path).canonicalFile
        if (folder.path != path || !isSharedFolder(folder.toPath(), root.toPath()) || !folder.isDirectory || !folder.canRead()) {
            throw IOException("Folder is unavailable")
        }
        return folder
    }

    private fun mountedVolumes(): List<PdfSaveFolder> {
        val storage = context.getSystemService(StorageManager::class.java)
            ?: throw IOException("Storage service is unavailable")
        val directories = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            storage.storageVolumes.filter { it.state in mountedStates }.mapNotNull { it.directory }
        } else {
            legacyVolumeDirectories().filter { Environment.getExternalStorageState(it) in mountedStates }
        }
        return directories.mapNotNull { directory ->
            val root = directory.canonicalOrNull() ?: return@mapNotNull null
            if (!root.isDirectory || !root.canRead()) return@mapNotNull null
            val volume = storage.getStorageVolume(directory)
            root.toSaveFolder(volume?.getDescription(context) ?: root.name)
        }.distinctBy { it.path }
    }

    @Suppress("DEPRECATION")
    private fun legacyVolumeDirectories(): List<File> = buildList {
        add(Environment.getExternalStorageDirectory())
        for (directory in context.getExternalFilesDirs(null).filterNotNull()) {
            // App-specific external files live at <volume>/Android/data/<package>/files.
            val data = directory.parentFile?.parentFile
            val android = data?.parentFile
            if (data?.name == "data" && android?.name == "Android") android.parentFile?.let(::add)
        }
    }

    private fun File.toSaveFolder(displayName: String = name): PdfSaveFolder =
        PdfSaveFolder(path, displayName)

    private fun File.canonicalOrNull(): File? = try {
        canonicalFile
    } catch (_: IOException) {
        null
    }

    companion object {
        val legacyPermissions = arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.WRITE_EXTERNAL_STORAGE)
        private val mountedStates = setOf(Environment.MEDIA_MOUNTED, Environment.MEDIA_MOUNTED_READ_ONLY)
    }
}

internal fun isSharedFolder(folder: Path, root: Path): Boolean {
    if (!folder.startsWith(root)) return false
    val androidFolder = root.resolve("Android")
    return !folder.startsWith(androidFolder.resolve("data")) &&
        !folder.startsWith(androidFolder.resolve("obb")) &&
        !folder.startsWith(androidFolder.resolve("sandbox"))
}

internal suspend fun writeUniquePdf(folder: Path, name: String, write: suspend (OutputStream) -> Unit) {
    val baseName = pdfDocumentBaseName(name) ?: throw IOException("A PDF file name is required")
    var version = 0
    while (true) {
        currentCoroutineContext().ensureActive()
        val suffix = if (version == 0) "" else " ($version)"
        val destination = folder.resolve("$baseName$suffix.pdf")
        val output = try {
            Files.newOutputStream(destination, StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE)
        } catch (_: FileAlreadyExistsException) {
            version++
            continue
        }
        try {
            output.use { write(it) }
            return
        } catch (error: Exception) {
            try {
                Files.deleteIfExists(destination)
            } catch (cleanupError: Exception) {
                error.addSuppressed(cleanupError)
            }
            throw error
        }
    }
}
