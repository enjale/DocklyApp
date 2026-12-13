package com.enjale.docly.engine.office

import android.content.Context
import android.net.Uri
import android.system.Os
import com.enjale.docly.engine.pdf.PdfToolError
import com.enjale.docly.engine.pdf.PdfToolException
import org.libreoffice.kit.LibreOfficeKit
import org.libreoffice.kit.Office
import java.io.DataInputStream
import java.io.File
import java.io.IOException

/** Used only on the conversion process's single worker thread. */
internal class LibreOfficeRuntime(private val context: Context) {
    private val office by lazy { initialize() }

    fun export(source: File, output: File) {
        val document = office.open(Uri.fromFile(source).toString())
            ?: throw PdfToolException(PdfToolError.InvalidOffice)
        document.use {
            if (it.saveAs(Uri.fromFile(output).toString(), "pdf", "") == 0) conversionFailed()
        }
        if (output.length() > MAX_OFFICE_OUTPUT_BYTES) officeTooLarge()
        if (output.length() < 5) conversionFailed()
        val header = ByteArray(5)
        DataInputStream(output.inputStream()).use { it.readFully(header) }
        if (header.decodeToString() != "%PDF-") {
            conversionFailed()
        }
    }

    private fun initialize(): Office {
        val info = context.applicationInfo
        val assets = context.assets
        val version = assets.open("dockly-lok/version").bufferedReader().use { it.readLine() }
        require(version.matches(Regex("[0-9.]+")))
        val root = File(context.noBackupFilesDir, "libreoffice-$version")
        val ready = File(root, "assets-ready")
        val privateCache = File(root, "cache")
        if (!ready.isFile) {
            copyUnpackedAssets("unpack", root)
            val fontCache = File(root, "fontconfig").apply { mkdirs() }
            val fonts = File(root, "etc/fonts/fonts.conf")
            fonts.writeText(fonts.readText().replace(
                Regex("<cachedir>[^<]+</cachedir>"),
                "<cachedir>${fontCache.absolutePath}</cachedir>"
            ))
            ready.writeText(version)
        }
        if (!privateCache.isDirectory && !privateCache.mkdirs()) throw IOException("Office cache unavailable")
        val libraries = File(root, "lib")
        if (!libraries.isDirectory) Os.symlink(info.nativeLibraryDir, libraries.absolutePath)
        LibreOfficeKit.load()
        if (!LibreOfficeKit.initializeNative(root.absolutePath, privateCache.absolutePath, info.sourceDir, assets)) {
            throw PdfToolException(PdfToolError.OfficeEngineUnavailable)
        }
        val handle = LibreOfficeKit.getLibreOfficeKitHandle()
            ?: throw PdfToolException(PdfToolError.OfficeEngineUnavailable)
        if (handle.capacity() == 0) throw PdfToolException(PdfToolError.OfficeEngineUnavailable)
        return Office(handle)
    }

    private fun copyUnpackedAssets(path: String, destination: File) {
        val entries = context.assets.list(path).orEmpty()
        if (entries.isEmpty()) {
            destination.parentFile?.mkdirs()
            context.assets.open(path).use { input ->
                destination.outputStream().use { input.copyTo(it) }
            }
            return
        }
        entries.forEach { copyUnpackedAssets("$path/$it", File(destination, it)) }
    }
}

internal fun conversionFailed(): Nothing = throw PdfToolException(PdfToolError.OfficeConversionFailed)

private const val MAX_OFFICE_OUTPUT_BYTES = 128L * 1024 * 1024
