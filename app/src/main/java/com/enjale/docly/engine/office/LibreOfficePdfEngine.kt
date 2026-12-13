package com.enjale.docly.engine.office

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import android.provider.OpenableColumns
import com.enjale.docly.BuildConfig
import com.enjale.docly.engine.office.LibreOfficeConversionService.Companion.COMPLETED
import com.enjale.docly.engine.office.LibreOfficeConversionService.Companion.CONVERT
import com.enjale.docly.engine.office.LibreOfficeConversionService.Companion.ERROR
import com.enjale.docly.engine.office.LibreOfficeConversionService.Companion.SOURCE
import com.enjale.docly.engine.pdf.PdfToolError
import com.enjale.docly.engine.pdf.PdfToolException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.nio.file.Files
import kotlin.coroutines.resume

internal class LibreOfficePdfEngine(private val context: Context) : OfficePdfEngine {
    override suspend fun convert(source: Uri, output: File): String {
        if (!BuildConfig.LIBREOFFICE_KIT_INCLUDED) {
            throw PdfToolException(PdfToolError.OfficeEngineUnavailable)
        }
        val resolver = context.contentResolver
        val name = resolver.query(source, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { if (it.moveToFirst()) it.getString(0) else null }
        val job = Files.createTempDirectory(context.cacheDir.toPath(), OFFICE_JOB_PREFIX).toFile()
        try {
            val staged = File(job, "source")
            val input = resolver.openInputStream(source) ?: invalidOffice()
            input.use {
                staged.outputStream().use { destination ->
                    var size = 0L
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        currentCoroutineContext().ensureActive()
                        val read = input.read(buffer)
                        if (read == -1) break
                        size += read
                        if (size > MAX_OFFICE_INPUT_BYTES) officeTooLarge()
                        destination.write(buffer, 0, read)
                    }
                }
            }
            val kind = inspectOfficeInput(staged)
            val document = File(job, kind.sourceName)
            if (!staged.renameTo(document)) conversionFailed()
            requestConversion(document)
            val pdf = File(job, OFFICE_OUTPUT_NAME)
            if (!pdf.isFile || !pdf.renameTo(output)) conversionFailed()
            return name?.substringBeforeLast('.')?.replace(Regex("[\\\\/:\\p{Cntrl}]"), "_")
                ?.take(100)?.takeIf(String::isNotBlank) ?: "Converted document"
        } finally {
            job.deleteRecursively()
        }
    }

    private suspend fun requestConversion(source: File) = withContext(Dispatchers.Main) {
        var bound = false
        lateinit var connection: ServiceConnection
        try {
            val result = withTimeoutOrNull(120_000) {
                suspendCancellableCoroutine<WorkerResult> { continuation ->
                    fun finish(result: WorkerResult) {
                        if (continuation.isActive) continuation.resume(result)
                    }
                    val reply = Messenger(Handler(Looper.getMainLooper()) { message ->
                        if (message.what != COMPLETED) return@Handler false
                        val errorName = message.data.getString(ERROR)
                        val error = errorName?.let { name ->
                            PdfToolError.entries.firstOrNull { it.name == name } ?: PdfToolError.OfficeConversionFailed
                        }
                        finish(WorkerResult(error))
                        true
                    })
                    connection = object : ServiceConnection {
                        override fun onServiceConnected(name: ComponentName, binder: IBinder) {
                            if (!continuation.isActive) return
                            try {
                                Messenger(binder).send(Message.obtain(null, CONVERT).apply {
                                    replyTo = reply
                                    data = Bundle().apply { putString(SOURCE, source.absolutePath) }
                                })
                            } catch (_: RemoteException) {
                                finish(WorkerResult(PdfToolError.OfficeConversionFailed))
                            }
                        }

                        override fun onServiceDisconnected(name: ComponentName) {
                            finish(WorkerResult(PdfToolError.OfficeConversionFailed))
                        }

                        override fun onBindingDied(name: ComponentName) = onServiceDisconnected(name)

                        override fun onNullBinding(name: ComponentName) {
                            finish(WorkerResult(PdfToolError.OfficeEngineUnavailable))
                        }
                    }
                    val intent = Intent(context, LibreOfficeConversionService::class.java)
                    bound = context.bindService(intent, connection, Context.BIND_AUTO_CREATE)
                    if (!bound) finish(WorkerResult(PdfToolError.OfficeEngineUnavailable))
                }
            } ?: conversionFailed()
            result.error?.let { throw PdfToolException(it) }
        } finally {
            if (bound) context.unbindService(connection)
        }
    }

    private data class WorkerResult(val error: PdfToolError?)
}

private const val MAX_OFFICE_INPUT_BYTES = 48L * 1024 * 1024
