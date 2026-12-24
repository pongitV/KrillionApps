package com.krillion.phone

import android.Manifest
import android.content.pm.PackageManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import com.krillion.core.common.KrillionViewPrefsRepository
import com.krillion.core.designsystem.app.KrillionActivity
import com.krillion.core.designsystem.app.KrillionAppState
import com.krillion.phone.data.PhoneRepository
import com.krillion.phone.data.PhoneSystemBridge
import com.krillion.phone.data.RichContactEntry
import com.krillion.phone.data.SimSlotInfo
import com.krillion.phone.model.CallLogEntry
import com.krillion.phone.model.DialContactEntry

/**
 * Activity principal do Krillion Phone com discador T9, discagem rápida, Dual SIM e bloqueador por regex.
 */
class MainActivity : KrillionActivity() {
    override fun onDestroy() {
        PhoneSystemBridge.release()
        super.onDestroy()
    }

    @Composable
    override fun KrillionContent(
        appState: KrillionAppState,
        hostContent: @Composable (@Composable () -> Unit) -> Unit,
    ) {
        val repository = remember { PhoneRepository(applicationContext) }
        val viewPrefsRepo = remember { KrillionViewPrefsRepository(applicationContext, "phone") }
        val initialPrefs = remember { viewPrefsRepo.load() }
        val db by repository.database.collectAsStateWithLifecycle()

        var selectedTab by rememberSaveable {
            mutableStateOf(
                runCatching { PhoneTab.valueOf(initialPrefs.selectedTabName.orEmpty()) }
                    .getOrDefault(PhoneTab.KEYPAD),
            )
        }
        var dialInput by rememberSaveable { mutableStateOf("") }
        var selectedFilterId by rememberSaveable { mutableStateOf(initialPrefs.selectedFilterId) }
        var selectedSimSlot by rememberSaveable { mutableStateOf<Int?>(null) }
        var showSettingsScreen by rememberSaveable { mutableStateOf(false) }

        var callLogs by remember { mutableStateOf<List<CallLogEntry>>(emptyList()) }
        var contacts by remember { mutableStateOf<List<DialContactEntry>>(emptyList()) }
        var richContacts by remember { mutableStateOf<List<RichContactEntry>>(emptyList()) }
        var sims by remember { mutableStateOf<List<SimSlotInfo>>(emptyList()) }
        var refreshNonce by remember { mutableIntStateOf(0) }

        val hasLogPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CALL_LOG) == PackageManager.PERMISSION_GRANTED
        val hasContactsPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED
        val hasCallPerm = ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED
        val hasPhoneStatePerm = ContextCompat.checkSelfPermission(this, Manifest.permission.READ_PHONE_STATE) == PackageManager.PERMISSION_GRANTED

        LaunchedEffect(refreshNonce, hasLogPerm, hasContactsPerm, hasPhoneStatePerm) {
            if (hasLogPerm) callLogs = PhoneSystemBridge.queryCallLogs(applicationContext)
            if (hasContactsPerm) {
                richContacts = PhoneSystemBridge.queryRichContacts(applicationContext)
                contacts = richContacts.flatMap { rc -> rc.phones.map { (num, _) -> DialContactEntry(rc.displayName, num) } }
            }
            if (hasPhoneStatePerm) sims = PhoneSystemBridge.queryActiveSims(applicationContext)
        }

        hostContent {
            PhoneApp(
                appState = appState,
                database = db,
                callLogs = callLogs,
                contacts = contacts,
                richContacts = richContacts,
                sims = sims,
                hasPermissions = hasLogPerm || hasContactsPerm,
                hasCallPermission = hasCallPerm,
                selectedTab = selectedTab,
                onSelectTab = {
                    selectedTab = it
                    viewPrefsRepo.saveTab(it.name)
                },
                dialInput = dialInput,
                onDialInputChange = { dialInput = it },
                selectedFilterId = selectedFilterId,
                onSelectFilter = {
                    selectedFilterId = it
                    viewPrefsRepo.saveFilterId(it)
                },
                selectedSimSlot = selectedSimSlot,
                onSelectSimSlot = { selectedSimSlot = it },
                showSettingsScreen = showSettingsScreen,
                onShowSettingsScreen = { showSettingsScreen = it },
                onRefresh = { refreshNonce++ },
                repository = repository,
                viewPrefsRepo = viewPrefsRepo,
            )
        }
    }
}
