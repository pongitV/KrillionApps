package com.krillion.camera.data

import android.content.Context
import com.krillion.camera.model.CameraDatabase
import com.krillion.camera.model.CameraJsonCodec
import com.krillion.camera.model.CameraSettingsState
import com.krillion.camera.model.defaultCameraPresets
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repositório offline em JSON para presets de captura e preferências da câmera privada.
 */
class CameraRepository(context: Context) {
    private val file = context.filesDir.resolve("krillion_camera_db.json")
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<CameraDatabase> = _database.asStateFlow()

    fun updateSettings(transform: (CameraSettingsState) -> CameraSettingsState) {
        update { db -> db.copy(settings = transform(db.settings)) }
    }

    fun addPreset(label: String, rule: String) {
        update { db -> db.copy(presets = KrillionFilterMutations.addFilter(db.presets, label, rule)) }
    }

    fun updatePreset(id: String, label: String, rule: String) {
        update { db -> db.copy(presets = KrillionFilterMutations.updateFilter(db.presets, id, label, rule)) }
    }

    fun deletePreset(id: String) {
        update { db -> db.copy(presets = KrillionFilterMutations.deleteFilter(db.presets, id)) }
    }

    fun movePreset(id: String, delta: Int) {
        update { db -> db.copy(presets = KrillionFilterMutations.moveFilter(db.presets, id, delta)) }
    }

    fun resetPresets() {
        update { db -> db.copy(presets = defaultCameraPresets()) }
    }

    private fun update(transform: (CameraDatabase) -> CameraDatabase) {
        val next = transform(_database.value)
        _database.value = next
        AtomicFileStore.writeTextAtomic(file, CameraJsonCodec.encode(next))
    }

    private fun loadInitial(): CameraDatabase {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        return CameraJsonCodec.decode(raw) ?: CameraDatabase()
    }
}
