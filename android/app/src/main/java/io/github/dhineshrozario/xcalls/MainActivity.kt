package io.github.dhineshrozario.xcalls

import android.Manifest
import android.app.PendingIntent
import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.telephony.TelephonyManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale

data class UiState(
    /** Android sends calls to Solace. Separate from the user's own protection switch in [settings]. */
    val roleHeld: Boolean = false,
    val contactsAllowed: Boolean = false,
    /** Android 10 without Contacts access: Solace cannot recognise saved contacts. */
    val contactsNeeded: Boolean = false,
    val notificationsAllowed: Boolean = false,
    /** The saved data cannot be opened, so nothing else here is known. */
    val locked: Boolean = false,
    val settings: AppSettings = AppSettings(),
    /** Calling codes, the main region first. */
    val regions: List<String> = listOf(Regions.DEFAULT),
    /** The user has not chosen a region yet. */
    val askForRegion: Boolean = false,
    /** Offered on first start. The user confirms or changes it. */
    val suggestedRegion: String? = null,
    val rules: List<Rule> = emptyList(),
    val calls: List<CallEntry> = emptyList(),
    val sdk: Int = Build.VERSION.SDK_INT,
) {
    /** Only once something should be silenced or blocked. Before that, it makes no difference. */
    val showContactNotice get() = settings.contactNotice && !contactsAllowed &&
        rules.any { it.active && it.action != CallAction.RING }

    /** The end of a help text, only while the access is missing. */
    val needsContacts get() = if (contactsAllowed) "" else " Needs Contacts access."
    val protected get() = roleHeld && settings.protection
    val countryCode get() = regions.first()
}

/** The kinds of access listed in Settings. */
enum class Access { CALLS, CONTACTS, NOTIFICATIONS }

class MainActivity : ComponentActivity() {
    private lateinit var store: RuleStore
    private var state by mutableStateOf(UiState())
    private var updateAvailable by mutableStateOf(false)
    private var explainContacts by mutableStateOf(false)

    private val roleRequest = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        refresh()
        // Android stops showing the prompt after repeated refusals, so offer the settings screen.
        if (!state.roleHeld) openDefaultApps()
    }

    /** The SIM card's country, or else the phone's language setting. Neither needs a permission. */
    private val suggestedRegion by lazy {
        val sim = runCatching { getSystemService(TelephonyManager::class.java).simCountryIso }.getOrNull().orEmpty()
        Regions.codeOf(sim) ?: Regions.codeOf(Locale.getDefault().country)
    }

    /** Settings that wait for Contacts access. */
    private var afterContacts: AppSettings? = null

    private val contactsRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        val wanted = afterContacts
        afterContacts = null
        if (granted && wanted != null) save { settings = wanted } else refresh()
        if (!granted && !shouldShowRequestPermissionRationale(Manifest.permission.READ_CONTACTS)) {
            openAppInfo()
        }
    }

    private val notificationsRequest = registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) save { settings = settings.copy(notifyCalls = true) } else refresh()
        if (!granted && !shouldShowRequestPermissionRationale(NOTIFICATIONS)) openNotificationSettings()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        store = RuleStore(this)
        refresh()
        // Android starts Solace anew for a shortcut. Turning the phone, or coming back from the recent apps, repeats the
        // old intent, and must not open the form again.
        val again = savedInstanceState != null || intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        val start = if (again) null else Start.of(intent.action)
        setContent {
            val dark = state.settings.appearance.isDark()
            LaunchedEffect(dark) { matchSystemBars(dark) }
            SolaceTheme(dark) {
                if (state.locked) LockedScreen(onRetry = ::refresh, onReset = { store.reset(); refresh() })
                else SolaceApp(
                    state = state,
                    onProtection = ::changeProtection,
                    onRules = { save { save(it) } },
                    onRegions = { save { regions = it } },
                    onCalls = { change -> save { saveCalls(change(calls())) } },
                    onSettings = ::changeSettings,
                    onAccess = ::changeAccess,
                    onCheckForUpdate = ::checkForUpdateNow,
                    checkContact = { Contacts.check(this, it, state.settings.ringingGroups) },
                    contactName = { Contacts.name(this, it) },
                    start = start,
                )
                if (updateAvailable) UpdateDialog(::answerUpdate)
                if (explainContacts) ContactsDialog { yes ->
                    explainContacts = false
                    if (yes) contactsRequest.launch(Manifest.permission.READ_CONTACTS) else afterContacts = null
                }
            }
        }
    }

    /** Keeps the clock and navigation buttons readable when Solace and the phone differ. The colours are Android's own. */
    private fun matchSystemBars(dark: Boolean) = enableEdgeToEdge(
        statusBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark },
        navigationBarStyle = SystemBarStyle.auto(Color.argb(0xE6, 0xFF, 0xFF, 0xFF), Color.argb(0x80, 0x1B, 0x1B, 0x1B)) { dark },
    )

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

    /** Makes a change to the saved data and shows the result. */
    private fun save(change: RuleStore.() -> Unit) {
        runCatching { store.change() }
            .onFailure { Toast.makeText(this, "Could not save the change", Toast.LENGTH_LONG).show() }
        refresh()
    }

    private fun refresh() {
        state = runCatching { readState() }.getOrElse { UiState(locked = true) }
        StatusWidget.update(this)
    }

    private fun readState(): UiState {
        val contactsAllowed = Contacts.allowed(this)
        val contactsNeeded = Contacts.needed(this)
        val notificationsAllowed = CallNotifier.allowed(this)
        return UiState(
            roleHeld = getSystemService(RoleManager::class.java).isRoleHeld(RoleManager.ROLE_CALL_SCREENING),
            contactsAllowed = contactsAllowed,
            contactsNeeded = contactsNeeded,
            notificationsAllowed = notificationsAllowed,
            // Access can be taken away in Android's settings at any time.
            settings = store.settings.limitedTo(contactsAllowed, contactsNeeded, notificationsAllowed),
            regions = store.regions,
            askForRegion = !store.regionChosen,
            suggestedRegion = suggestedRegion,
            rules = store.load(),
            calls = store.calls(),
        )
    }

    private fun changeProtection(on: Boolean) {
        save { settings = settings.copy(protection = on) }
        if (on && !state.roleHeld) askForRole()
    }

    private fun askForRole() = roleRequest.launch(
        getSystemService(RoleManager::class.java).createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING))

    /** Asks for access that is missing. Only Android can take access away, so otherwise open its screen for that. */
    private fun changeAccess(access: Access) = when (access) {
        Access.CALLS -> if (state.roleHeld) openDefaultApps() else askForRole()
        Access.CONTACTS -> if (state.contactsAllowed) openAppInfo() else askForContacts(null)
        Access.NOTIFICATIONS -> openNotificationSettings()
    }

    private fun changeSettings(shown: AppSettings) {
        val settings = runCatching { shown.changedFrom(state.settings, store.settings) }.getOrElse { return refresh() }
        if ((shown.rulesApplyToContacts || shown.favouritesRing) && !state.contactsAllowed ||
            shown.unknownCallers != CallAction.RING && state.contactsNeeded) {
            askForContacts(settings)
            return
        }
        if (shown.notifyCalls && !state.notificationsAllowed) {
            if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                notificationsRequest.launch(NOTIFICATIONS)
                return
            }
            // There is no prompt for this case. The setting shows as on once the user has allowed it there.
            openNotificationSettings()
        }
        save { this.settings = settings }
    }

    private fun askForContacts(then: AppSettings?) {
        afterContacts = then
        explainContacts = true
    }

    private fun openNotificationSettings() = startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
        .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))

    private fun openAppInfo() =
        startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))

    private fun openDefaultApps() = startActivity(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))

    private fun updateReminderDue() = runCatching {
        UpdateReminder.isDue(store.settings, store.remindAfter, System.currentTimeMillis())
    }.getOrDefault(false)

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
        save { remindAfter = System.currentTimeMillis() + UpdateReminder.DAY_MS }
        when (answer) {
            UpdateAnswer.UPDATE -> Updates.openStorePage(this)
            UpdateAnswer.TOMORROW -> Unit
            UpdateAnswer.MUTE -> changeSettings(state.settings.copy(updateReminders = false))
        }
    }

    companion object {
        private const val NOTIFICATIONS = "android.permission.POST_NOTIFICATIONS"

        /**
         * Opens Solace from outside. Without [start], an open Solace comes back as it was, and there is never a second
         * one behind it. With [start], it begins anew, as Android does for the shortcuts on the icon.
         */
        fun open(context: Context, start: Start? = null): PendingIntent = PendingIntent.getActivity(context, 0,
            Intent(context, MainActivity::class.java).setAction(start?.action).setFlags(Intent.FLAG_ACTIVITY_NEW_TASK or
                if (start != null) Intent.FLAG_ACTIVITY_CLEAR_TASK
                else Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE)
    }
}
