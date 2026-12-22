package com.krillion.contacts

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.krillion.contacts.data.AndroidContactsImporter
import com.krillion.contacts.data.ContactsRepository
import com.krillion.contacts.model.ContactItem
import com.krillion.contacts.model.ContactsEngine
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import kotlinx.coroutines.launch

/**
 * Activity principal do Krillion Contacts com agenda local, favoritos, grupos e vCard (.vcf).
 */
class MainActivity : KrillionActivity() {
    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { ContactsRepository(applicationContext) }
        val database by repository.database.collectAsStateWithLifecycle()
        val coroutineScope = rememberCoroutineScope()

        var selectedTab by rememberSaveable { mutableStateOf(ContactsTab.CONTACTS) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }
        var searchQuery by rememberSaveable { mutableStateOf("") }
        var selectedGroup by rememberSaveable { mutableStateOf<String?>(null) }
        var prefillContact by remember { mutableStateOf<ContactItem?>(null) }

        val sharedPayload = appState.incomingSharedPayload
        LaunchedEffect(sharedPayload) {
            val shared = sharedPayload ?: return@LaunchedEffect
            val sharedTitle = shared.title.orEmpty()
            val combined = listOf(sharedTitle, shared.body)
                .filter { it.isNotBlank() }
                .joinToString("\n")
            val parsed = ContactsEngine.parseSharedText(combined)
            prefillContact = if (parsed.displayName.isBlank() && sharedTitle.isNotBlank()) {
                parsed.copy(displayName = sharedTitle)
            } else {
                parsed
            }
            appState.onConsumeSharedPayload()
        }

        hostContent {
            ContactsApp(
                appState = appState,
                database = database,
                selectedTab = selectedTab,
                onSelectTab = { selectedTab = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                searchQuery = searchQuery,
                onSearchQueryChange = { searchQuery = it },
                selectedGroup = selectedGroup,
                onSelectGroup = { selectedGroup = it },
                prefillContact = prefillContact,
                onConsumePrefill = { prefillContact = null },
                onUpsertContact = { contact -> coroutineScope.launch { repository.upsertContact(contact) } },
                onToggleFavorite = { id -> coroutineScope.launch { repository.toggleFavorite(id) } },
                onDeleteContact = { id -> coroutineScope.launch { repository.deleteContact(id) } },
                onCreateGroup = { name -> coroutineScope.launch { repository.createGroup(name) } },
                onRenameGroup = { old, new ->
                    if (selectedGroup == old) selectedGroup = new.trim()
                    coroutineScope.launch { repository.renameGroup(old, new) }
                },
                onDeleteGroup = { name ->
                    if (selectedGroup == name) selectedGroup = null
                    coroutineScope.launch { repository.deleteGroup(name) }
                },
                onMoveGroup = { name, delta -> coroutineScope.launch { repository.moveGroup(name, delta) } },
                onResetDefaultGroups = { coroutineScope.launch { repository.resetDefaultGroups() } },
                onMergeCluster = { cluster ->
                    coroutineScope.launch { repository.mergeDuplicateCluster(cluster) }
                },
                onImportDeviceContacts = {
                    val items = AndroidContactsImporter.readDeviceContacts(applicationContext)
                    repository.importContacts(items)
                },
                onExportVCard = { repository.exportVCard() },
                onImportVCard = { raw -> repository.importVCard(raw) },
                onExportBackupJson = { repository.exportBackupJson() },
                onImportBackupJson = { raw -> repository.importBackupJson(raw) },
            )
        }
    }
}
