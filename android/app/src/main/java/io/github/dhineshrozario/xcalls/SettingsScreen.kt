@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.dhineshrozario.xcalls

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Date

@Composable
internal fun SettingsPanel(
    state: UiState,
    onProtection: (Boolean) -> Unit,
    onSettings: (AppSettings) -> Unit,
    onChooseRegions: () -> Unit,
    onClearCalls: () -> Unit,
    onAccess: (Access) -> Unit,
    onCheckForUpdate: () -> Unit,
    onTestNumber: () -> Unit,
) {
    val settings = state.settings
    var offerDelete by rememberSaveable { mutableStateOf(false) }
    val links = LocalUriHandler.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SettingsSection("Calls", Section.CALLS, settings, onSettings) {
            SwitchRow("Protection", "When off, every call rings. Your rules and settings are kept.",
                state.protected, onProtection)
            SwitchRow("Use exceptions", "When off, the whole exception list is ignored, favourites included. The list is kept.",
                settings.useExceptions) { onSettings(settings.copy(useExceptions = it)) }
            SwitchRow("Apply rules to saved contacts", "When off, saved contacts always ring." + state.needsContacts,
                settings.rulesApplyToContacts) { onSettings(settings.copy(rulesApplyToContacts = it)) }
            if (!state.contactsAllowed) {
                Hint(ContactNote.of(state.sdk).text)
                TextButton(onClick = { onAccess(Access.CONTACTS) }) { Text("Allow Contacts access") }
            }
            SwitchRow("Notify me", "Show a silent notification when a call is blocked or silenced.",
                settings.notifyCalls) { onSettings(settings.copy(notifyCalls = it)) }
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onChooseRegions).padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Column(Modifier.weight(1f)) {
                    Text("Regions")
                    Hint("For numbers without a country code: " + state.regions.joinToString(", ", transform = Regions::label))
                }
                Text("Change", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            // Only for people with India among their regions. Nobody else can use it.
            if ("91" in state.regions) Column {
                TextButton(onClick = { runCatching { links.openUri(INDIA_REGISTER_URL) } }) { Text("India's Do Not Disturb register") }
                Hint("For fewer advertising calls. The website of TRAI, India's phone regulator, opens in your browser.")
            }
            TextButton(onClick = onTestNumber) { Text("Test a number") }
        }
        HorizontalDivider()
        SettingsSection("Call history", Section.HISTORY, settings, onSettings) {
            SwitchRow("Keep call history", "The last 100 checked calls, stored only on this phone.", settings.keepHistory) {
                onSettings(settings.copy(keepHistory = it))
                offerDelete = !it && state.calls.isNotEmpty()
            }
        }
        HorizontalDivider()
        SettingsSection("Permissions", Section.PERMISSIONS, settings, onSettings) {
            Hint("Tap one to change it in Android. Settings that need it turn off without it, and come back with it.")
            AccessRow("Call screening", "Needed to silence or block calls.", state.roleHeld) { onAccess(Access.CALLS) }
            AccessRow("Contacts", "Only used to recognise saved contacts, favourites and groups.", state.contactsAllowed) { onAccess(Access.CONTACTS) }
            AccessRow("Notifications", "Only used for Notify me.", state.notificationsAllowed) { onAccess(Access.NOTIFICATIONS) }
        }
        HorizontalDivider()
        SettingsSection("App", Section.APP, settings, onSettings) {
            VersionDetails()
            WeekStartChoice(settings.weekStart) { onSettings(settings.copy(weekStart = it)) }
            AppearanceChoice(settings.appearance) { onSettings(settings.copy(appearance = it)) }
            SwitchRow("Update reminders", "Ask once a day when a new version is on Google Play.",
                settings.updateReminders) { onSettings(settings.copy(updateReminders = it)) }
            Column {
                val context = LocalContext.current
                TextButton(onClick = { context.startActivity(Intent(context, WidgetActivity::class.java)) }) { Text("Home screen widgets") }
                TextButton(onClick = onCheckForUpdate) { Text("Check for updates") }
                // Opening a link throws if the phone has no browser; that must not crash the app.
                TextButton(onClick = { runCatching { links.openUri(HELP_URL) } }) { Text("Help") }
                TextButton(onClick = { runCatching { links.openUri(CONTACT_URL) } }) { Text("Contact us") }
                TextButton(onClick = { runCatching { links.openUri(PRIVACY_POLICY_URL) } }) { Text("Privacy policy") }
                TextButton(onClick = { runCatching { links.openUri(LICENCES_URL) } }) { Text("Open source licences") }
            }
        }
    }

    if (offerDelete) AlertDialog(
        onDismissRequest = { offerDelete = false },
        title = { Text("Delete existing history?") },
        text = { Text("New calls will not be saved. You can also delete the ${state.calls.size} already listed.") },
        confirmButton = { TextButton(onClick = { onClearCalls(); offerDelete = false }) { Text("Delete") } },
        dismissButton = { TextButton(onClick = { offerDelete = false }) { Text("Keep") } },
    )
}

@Composable
private fun SettingsSection(title: String, section: Section, settings: AppSettings, onSettings: (AppSettings) -> Unit,
                            content: @Composable () -> Unit) {
    SectionHeading(title, section, settings, onSettings)
    if (section !in settings.closedSections) content()
}

/** Android's own record of the installed version, and of when it was installed or last updated on this phone. */
@Composable
private fun VersionDetails() {
    val context = LocalContext.current
    val app = remember { context.packageManager.getPackageInfo(context.packageName, 0) }
    Column {
        Text("Version ${app.versionName} (build ${app.longVersionCode})")
        Hint("Last updated on this phone: " + DateFormat.getDateInstance().format(Date(app.lastUpdateTime)))
    }
}

@Composable
private fun AppearanceChoice(value: Appearance, onPick: (Appearance) -> Unit) = Column {
    Text("Appearance")
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        Appearance.entries.forEachIndexed { i, choice ->
            SegmentedButton(value == choice, { onPick(choice) }, SegmentedButtonDefaults.itemShape(i, Appearance.entries.size)) {
                Text(when (choice) {
                    Appearance.PHONE -> "Phone"
                    Appearance.LIGHT -> "Light"
                    Appearance.DARK -> "Dark"
                })
            }
        }
    }
    Hint(when (value) {
        Appearance.PHONE -> "Same as your phone's light or dark mode."
        Appearance.LIGHT -> "Always light, only in Solace."
        Appearance.DARK -> "Always dark, only in Solace."
    })
}

/** The days on which weeks start somewhere in the world, or as on the phone. */
@Composable
private fun WeekStartChoice(value: DayOfWeek?, onPick: (DayOfWeek?) -> Unit) = Column {
    Text("Week starts on")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(null, DayOfWeek.MONDAY, DayOfWeek.SATURDAY, DayOfWeek.SUNDAY).forEach { day ->
            FilterChip(value == day, { onPick(day) }, { Text(if (day == null) "As on phone" else name(day, TextStyle.FULL)) })
        }
    }
    Hint((if (value == null) "Your phone uses ${name(Week.start(null), TextStyle.FULL)}. " else "") + "Only the order of the days in schedules changes.")
}

@Composable
internal fun Hint(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
internal fun SwitchRow(title: String, help: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    // The whole row is one control, for easier tapping and for screen readers.
    Row(
        Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = onChange).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Hint(help)
        }
        Switch(checked, onCheckedChange = null)
    }
}

@Composable
private fun AccessRow(title: String, help: String, allowed: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Column(Modifier.weight(1f)) {
            Text(title)
            Hint(help)
        }
        Text(if (allowed) "Allowed" else "Not allowed", style = MaterialTheme.typography.labelLarge,
            color = if (allowed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

enum class UpdateAnswer { UPDATE, TOMORROW, MUTE }

@Composable
internal fun UpdateDialog(onAnswer: (UpdateAnswer) -> Unit) = AlertDialog(
    onDismissRequest = { onAnswer(UpdateAnswer.TOMORROW) },
    title = { Text("Update available") },
    text = { Text("A new version of Solace is on Google Play. You can turn reminders back on in Settings.") },
    confirmButton = { TextButton(onClick = { onAnswer(UpdateAnswer.UPDATE) }) { Text("Update") } },
    dismissButton = {
        TextButton(onClick = { onAnswer(UpdateAnswer.MUTE) }) { Text("Don't remind me") }
        TextButton(onClick = { onAnswer(UpdateAnswer.TOMORROW) }) { Text("Remind me tomorrow") }
    },
)

/** Shown before Android's own prompt, so that the user knows what the access is for. */
@Composable
internal fun ContactsDialog(onAnswer: (Boolean) -> Unit) = AlertDialog(
    onDismissRequest = { onAnswer(false) },
    title = { Text("Let Solace check your contacts?") },
    text = {
        Text("When a call comes in, also while the app is closed, Solace checks whether the number is in your contacts, " +
            "and whether it is a favourite. It does this on your phone only. Your contacts are never uploaded or shared.")
    },
    confirmButton = { TextButton(onClick = { onAnswer(true) }) { Text("Continue") } },
    dismissButton = { TextButton(onClick = { onAnswer(false) }) { Text("Not now") } },
)

/** Shown instead of the app when the saved data cannot be decrypted. Calls ring until this is solved. */
@Composable
internal fun LockedScreen(onRetry: () -> Unit, onReset: () -> Unit) = Surface(Modifier.fillMaxSize()) {
    Column(Modifier.padding(24.dp), verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically)) {
        Text("Your saved rules can't be opened", style = MaterialTheme.typography.headlineSmall)
        Text("They are encrypted with a key that only this phone has, and Android could not use that key. " +
            "Every call rings for now. Try again, or restart your phone first.")
        Button(onClick = onRetry) { Text("Try again") }
        TextButton(onClick = onReset) { Text("Delete my rules and history, and start again") }
    }
}
