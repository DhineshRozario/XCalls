package io.github.dhineshrozario.xcalls

import android.Manifest
import android.app.role.RoleManager
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

data class UiState(
    /** Android sends calls to Solace. Separate from the user's own protection switch in [settings]. */
    val roleHeld: Boolean = false,
    val contactsAllowed: Boolean = false,
    val settings: AppSettings = AppSettings(),
    val countryCode: String = "44",
    val rules: List<Rule> = emptyList(),
    val calls: List<CallEntry> = emptyList(),
) {
    val protected get() = roleHeld && settings.protection
}

class MainActivity : ComponentActivity() {
    private lateinit var store: RuleStore
    private var state by mutableStateOf(UiState())
    private var updateAvailable by mutableStateOf(false)

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refresh()
        // Android stops showing the prompt after repeated refusals, so offer the settings screen.
        if (!state.roleHeld) openDefaultApps()
    }

    private val contactsRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) store.settings = store.settings.copy(rulesApplyToContacts = true)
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
            XCallsTheme {
                XCallsApp(
                    state = state,
                    onProtection = ::changeProtection,
                    onRules = { store.save(it); refresh() },
                    onCountryCode = { store.countryCode = it; refresh() },
                    onClearCalls = { store.saveCalls(emptyList()); refresh() },
                    onSettings = ::changeSettings,
                    onDefaultApps = ::openDefaultApps,
                    onCheckForUpdate = ::checkForUpdateNow,
                    isContact = { Contacts.isSaved(this, it) },
                )
                if (updateAvailable) UpdateDialog(::answerUpdate)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // Runs in the background; the app is usable straight away.
        if (updateReminderDue()) Updates.check(this) { if (it == true && updateReminderDue()) updateAvailable = true }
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
        val contactsAllowed = Contacts.allowed(this)
        val settings = store.settings
        state = UiState(
            roleHeld = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING),
            contactsAllowed = contactsAllowed,
            // Access can be taken away in Android's settings; then rules no longer reach contacts.
            settings = settings.copy(rulesApplyToContacts = settings.rulesApplyToContacts && contactsAllowed),
            countryCode = store.countryCode,
            rules = store.load(),
            calls = store.calls(),
        )
    }

    private fun changeProtection(on: Boolean) {
        store.settings = store.settings.copy(protection = on)
        refresh()
        if (on && !state.roleHeld) {
            val roles = getSystemService(RoleManager::class.java)
            roleRequest.launch(roles.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))
        }
    }

    private fun changeSettings(settings: AppSettings) {
        if (settings.rulesApplyToContacts && !state.contactsAllowed) {
            contactsRequest.launch(Manifest.permission.READ_CONTACTS)
            return
        }
        store.settings = settings
        refresh()
    }

    private fun openDefaultApps() = startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))

    private fun updateReminderDue() =
        UpdateReminder.isDue(store.settings, store.remindAfter, System.currentTimeMillis())

    private fun checkForUpdateNow() = Updates.check(this) { available ->
        when (available) {
            true -> updateAvailable = true
            false -> Toast.makeText(this, "Solace is up to date", Toast.LENGTH_SHORT).show()
            null -> Toast.makeText(this, "Could not check for updates", Toast.LENGTH_SHORT).show()
        }
    }

    private fun answerUpdate(answer: UpdateAnswer) {
        updateAvailable = false
        // Also after "Update", so coming back from Google Play does not ask again at once.
        store.remindAfter = System.currentTimeMillis() + UpdateReminder.DAY_MS
        when (answer) {
            UpdateAnswer.UPDATE -> Updates.openStorePage(this)
            UpdateAnswer.TOMORROW -> Unit
            UpdateAnswer.MUTE -> changeSettings(state.settings.copy(updateReminders = false))
        }
    }
}
