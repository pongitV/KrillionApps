package com.krillion.phone.telecom

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.krillion.core.common.KrillionCallRecorderContract
import com.krillion.phone.data.PhoneRepository
import com.krillion.phone.model.PhoneJsonCodec
import java.io.FileNotFoundException

/**
 * Provider offline somente-leitura para o Krillion Recorder sincronizar gravações de chamadas pendentes.
 * Restrito exclusivamente ao pacote com a mesma assinatura digital (`SIGNATURE_MATCH`).
 */
class CallRecordingsBridgeProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    private fun ensureAuthorizedCaller(ctx: Context) {
        val caller = callingPackage ?: throw SecurityException("Unknown caller package")
        if (caller == ctx.packageName) return
        if (caller != KrillionCallRecorderContract.RECORDER_PACKAGE) {
            throw SecurityException("Caller not allowed: $caller")
        }
        val sigMatch = ctx.packageManager.checkSignatures(caller, ctx.packageName)
        if (sigMatch != PackageManager.SIGNATURE_MATCH) {
            throw SecurityException("Signature mismatch for caller: $caller")
        }
    }

    override fun query(
        uri: Uri,
        projection: Array<out String>?,
        selection: String?,
        selectionArgs: Array<out String>?,
        sortOrder: String?,
    ): Cursor {
        val cols = arrayOf(
            KrillionCallRecorderContract.COL_ID,
            KrillionCallRecorderContract.COL_TITLE,
            KrillionCallRecorderContract.COL_FILE_NAME,
            KrillionCallRecorderContract.COL_FORMAT,
            KrillionCallRecorderContract.COL_SAMPLE_RATE,
            KrillionCallRecorderContract.COL_CHANNELS,
            KrillionCallRecorderContract.COL_DURATION_MS,
            KrillionCallRecorderContract.COL_SIZE_BYTES,
            KrillionCallRecorderContract.COL_CREATED_AT,
            KrillionCallRecorderContract.COL_CALLER_NAME,
            KrillionCallRecorderContract.COL_CALLER_NUMBER,
            KrillionCallRecorderContract.COL_CHAPTERS_JSON,
            KrillionCallRecorderContract.COL_WAVEFORM_CSV,
        )
        val cursor = MatrixCursor(cols)
        val ctx = context ?: return cursor
        ensureAuthorizedCaller(ctx)
        val repo = PhoneRepository.getInstance(ctx)
        repo.reloadFromDisk()
        repo.database.value.callRecordings.forEach { meta ->
            cursor.addRow(
                arrayOf<Any?>(
                    meta.id,
                    meta.title,
                    meta.fileName,
                    meta.format.name,
                    meta.sampleRateHz,
                    meta.channels,
                    meta.durationMs,
                    meta.sizeBytes,
                    meta.createdAtMillis,
                    meta.callerName,
                    meta.callerNumber,
                    PhoneJsonCodec.encodeChaptersJson(meta.chapters),
                    meta.waveformPreview.joinToString(","),
                ),
            )
        }
        return cursor
    }

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val ctx = context ?: throw FileNotFoundException("Context unavailable")
        ensureAuthorizedCaller(ctx)
        val id = uri.lastPathSegment?.takeIf { it.isNotBlank() } ?: throw FileNotFoundException("Missing recording id")
        val repo = PhoneRepository.getInstance(ctx)
        repo.reloadFromDisk()
        val meta = repo.database.value.callRecordings.firstOrNull { it.id == id }
            ?: throw FileNotFoundException("Recording not found")
        val file = repo.fileForCallRecording(meta.fileName)
        if (!file.exists()) throw FileNotFoundException("Audio file missing")
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri): String = "audio/*"

    override fun insert(uri: Uri, values: ContentValues?): Uri? = null

    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0

    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
