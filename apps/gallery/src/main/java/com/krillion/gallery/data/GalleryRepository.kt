package com.krillion.gallery.data

import android.content.Context
import com.krillion.core.common.AtomicFileStore
import com.krillion.core.common.KrillionFilterMutations
import com.krillion.gallery.model.GalleryDatabase
import com.krillion.gallery.model.GalleryJsonCodec
import com.krillion.gallery.model.GalleryVaultCrypto
import com.krillion.gallery.model.MediaAnnotation
import com.krillion.gallery.model.VaultMediaEntry
import com.krillion.gallery.model.defaultGalleryFilters
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Repositório offline em JSON para filtros editáveis, tags/avaliações e Cofre Privado com PIN.
 */
class GalleryRepository(context: Context) {
    private val file = context.filesDir.resolve("krillion_gallery_db.json")
    private val _database = MutableStateFlow(loadInitial())
    val database: StateFlow<GalleryDatabase> = _database.asStateFlow()

    fun addFilter(label: String, rule: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.addFilter(db.filters, label, rule)) }
    }

    fun updateFilter(id: String, label: String, rule: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.updateFilter(db.filters, id, label, rule)) }
    }

    fun deleteFilter(id: String) {
        update { db -> db.copy(filters = KrillionFilterMutations.deleteFilter(db.filters, id)) }
    }

    fun moveFilter(id: String, delta: Int) {
        update { db -> db.copy(filters = KrillionFilterMutations.moveFilter(db.filters, id, delta)) }
    }

    fun resetFilters() {
        update { db -> db.copy(filters = defaultGalleryFilters()) }
    }

    fun setRating(uriString: String, rating: Int) {
        updateAnnotation(uriString) { current -> current.copy(rating = rating.coerceIn(0, 5)) }
    }

    fun setTags(uriString: String, tags: List<String>) {
        updateAnnotation(uriString) { current -> current.copy(tags = tags.distinct()) }
    }

    fun toggleFavorite(uriString: String) {
        updateAnnotation(uriString) { current ->
            val hasFav = current.tags.any { it.equals("fav", ignoreCase = true) }
            val nextTags = if (hasFav) current.tags.filterNot { it.equals("fav", ignoreCase = true) } else current.tags + "fav"
            current.copy(tags = nextTags)
        }
    }

    private fun updateAnnotation(uriString: String, transform: (MediaAnnotation) -> MediaAnnotation) {
        update { db ->
            val next = transform(db.annotations[uriString] ?: MediaAnnotation())
            val map = db.annotations.toMutableMap()
            if (next.rating == 0 && next.tags.isEmpty()) map.remove(uriString) else map[uriString] = next
            db.copy(annotations = map)
        }
    }

    fun setVaultPin(pin: String) {
        val salt = GalleryVaultCrypto.generateSaltHex()
        val hash = GalleryVaultCrypto.hashPin(pin, salt)
        update { db -> db.copy(vaultPinHash = hash, vaultPinSalt = salt) }
    }

    fun verifyVaultPin(pin: String): Boolean {
        val db = _database.value
        val valid = GalleryVaultCrypto.verifyPin(pin, db.vaultPinSalt, db.vaultPinHash)
        if (valid && GalleryVaultCrypto.needsRehash(db.vaultPinHash)) {
            setVaultPin(pin)
        }
        return valid
    }

    fun addVaultEntry(entry: VaultMediaEntry) {
        update { db -> db.copy(vaultItems = listOf(entry) + db.vaultItems) }
    }

    fun removeVaultEntry(id: String) {
        update { db -> db.copy(vaultItems = db.vaultItems.filterNot { it.id == id }) }
    }

    private fun update(transform: (GalleryDatabase) -> GalleryDatabase) {
        val next = transform(_database.value)
        _database.value = next
        AtomicFileStore.writeTextAtomic(file, GalleryJsonCodec.encode(next))
    }

    private fun loadInitial(): GalleryDatabase {
        val raw = AtomicFileStore.readTextOrNull(file).orEmpty()
        return GalleryJsonCodec.decode(raw) ?: GalleryDatabase()
    }
}
