package com.krillion.core.common

import android.net.Uri

/**
 * Contrato offline compartilhado entre Krillion Phone e Krillion Recorder para
 * integrar gravações de chamadas em tempo real no Gravador de Voz sem rede ou telemetria.
 */
object KrillionCallRecorderContract {
    const val PHONE_PACKAGE = "com.krillion.phone"
    const val RECORDER_PACKAGE = "com.krillion.recorder"

    const val ACTION_IMPORT_CALL_RECORDING = "com.krillion.recorder.ACTION_IMPORT_CALL_RECORDING"

    const val BRIDGE_AUTHORITY = "com.krillion.phone.recordings_bridge"
    val CONTENT_URI: Uri = Uri.parse("content://$BRIDGE_AUTHORITY/recordings")

    const val COL_ID = "id"
    const val COL_TITLE = "title"
    const val COL_FILE_NAME = "file_name"
    const val COL_FORMAT = "format"
    const val COL_SAMPLE_RATE = "sample_rate"
    const val COL_CHANNELS = "channels"
    const val COL_DURATION_MS = "duration_ms"
    const val COL_SIZE_BYTES = "size_bytes"
    const val COL_CREATED_AT = "created_at"
    const val COL_CALLER_NAME = "caller_name"
    const val COL_CALLER_NUMBER = "caller_number"
    const val COL_CHAPTERS_JSON = "chapters_json"
    const val COL_WAVEFORM_CSV = "waveform_csv"

    const val EXTRA_AUDIO_URI = "audio_uri"
}
