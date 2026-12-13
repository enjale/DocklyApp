package com.enjale.docly.engine.office

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.IBinder
import android.os.Message
import android.os.Messenger
import android.os.RemoteException
import com.enjale.docly.engine.pdf.PdfToolError
import com.enjale.docly.engine.pdf.PdfToolException
import java.io.File

internal class LibreOfficeConversionService : Service() {
    private val requests by lazy {
        Messenger(Handler(worker.looper) { request ->
            if (request.what != CONVERT) return@Handler false
            val receiver = request.replyTo ?: return@Handler false
            val error = try {
                val input = File(request.data.getString(SOURCE).orEmpty()).canonicalFile
                val job = input.parentFile ?: conversionFailed()
                if (job.parentFile != cacheDir.canonicalFile || !job.name.startsWith(OFFICE_JOB_PREFIX) ||
                    !input.isFile || input.name !in OfficeInput.entries.map { it.sourceName }
                ) conversionFailed()
                val office = runtime ?: LibreOfficeRuntime(applicationContext).also { runtime = it }
                office.export(input, File(job, OFFICE_OUTPUT_NAME))
                null
            } catch (failure: PdfToolException) {
                failure.error
            } catch (_: LinkageError) {
                PdfToolError.OfficeEngineUnavailable
            } catch (_: Exception) {
                PdfToolError.OfficeConversionFailed
            }
            try {
                receiver.send(Message.obtain(null, COMPLETED).apply {
                    data = Bundle().apply { putString(ERROR, error?.name) }
                })
            } catch (_: RemoteException) {
                // The caller can leave while the engine is still finishing a conversion.
            }
            true
        })
    }

    override fun onBind(intent: Intent): IBinder = requests.binder

    companion object {
        private val worker by lazy { HandlerThread("Dockly LibreOffice").apply { start() } }
        private var runtime: LibreOfficeRuntime? = null
        const val CONVERT = 1
        const val COMPLETED = 2
        const val SOURCE = "source"
        const val ERROR = "error"
    }
}

internal const val OFFICE_JOB_PREFIX = "dockly-office-"
internal const val OFFICE_OUTPUT_NAME = "result.pdf"
