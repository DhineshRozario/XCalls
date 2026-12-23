package io.github.dhineshrozario.noring

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class UiState(
    val enabled: Boolean = false,
    val contactsAllowed: Boolean = false,
    val countryCode: String = "44",
    val rules: List<Rule> = emptyList(),
    val calls: List<CallEntry> = emptyList(),
)

class MainActivity : ComponentActivity() {
    private lateinit var store: RuleStore
    private var state by mutableStateOf(UiState())

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refresh()
        // Android stops showing the prompt after repeated refusals, so offer the settings screen.
        if (!state.enabled) startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
    }

    private val contactsRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        refresh()
        if (!granted && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS)) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        store = RuleStore(this)
        refresh()
        setContent {
            NoRingTheme {
                NoRingApp(
                    state = state,
                    onEnable = ::requestRole,
                    onAllowContacts = { contactsRequest.launch(Manifest.permission.READ_CONTACTS) },
                    onRules = { store.save(it); refresh() },
                    onCountryCode = { store.countryCode = it; refresh() },
                    onClearCalls = { store.saveCalls(emptyList()); refresh() },
                )
            }
        }
    }

    /** Settings can change while we are in the background, so read everything again. */
    override fun onResume() {
        super.onResume()
        refresh()
    }

    // A screened call does not pause the app, so also refresh when the window regains focus.
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) refresh()
    }

    private fun refresh() {
        state = UiState(
            enabled = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING),
            contactsAllowed = checkSelfPermission(Manifest.permission.READ_CONTACTS) ==
                PackageManager.PERMISSION_GRANTED,
            countryCode = store.countryCode,
            rules = store.load(),
            calls = store.calls(),
        )
    }

    private fun requestRole() {
        val roles = getSystemService(RoleManager::class.java)
        roleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
    }
}
