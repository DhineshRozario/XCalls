@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.dhineshrozario.xcalls

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

@Composable
internal fun SettingsPanel(
    state: UiState,
    onProtection: (Boolean) -> Unit,
    onSettings: (AppSettings) -> Unit,
    onCountryCode: (String) -> Unit,
    onClearCalls: () -> Unit,
    onAccess: (Access) -> Unit,
    onCheckForUpdate: () -> Unit,
    onTestNumber: () -> Unit,
) {
    val settings = state.settings
    var code by rememberSaveable { mutableStateOf(state.countryCode) }
    var confirmUnknown by rememberSaveable { mutableStateOf<CallAction?>(null) }
    var offerDelete by rememberSaveable { mutableStateOf(false) }
    val links = LocalUriHandler.current

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading("Calls")
        SwitchRow("Protection", "When off, every call rings. Your rules and settings are kept.",
            state.protected, onProtection)
        ActionChoice("Unknown callers", "Numbers that are not in your contacts and that no rule blocks.",
            settings.unknownCallers) {
            // Going back to ringing is always safe; the other choices can hide wanted calls.
            if (it == CallAction.RING) onSettings(settings.copy(unknownCallers = it)) else confirmUnknown = it
        }
        ActionChoice("Hidden numbers", "Callers who withhold their number.", settings.hiddenNumbers) {
            onSettings(settings.copy(hiddenNumbers = it))
        }
        Hint("Silenced calls do not ring, but still appear on screen and in your phone's call log.")
        SwitchRow("Apply rules to saved contacts", "When off, saved contacts always ring. Needs Contacts access.",
            settings.rulesApplyToContacts) { onSettings(settings.copy(rulesApplyToContacts = it)) }
        if (state.contactsNeeded) {
            Hint("Android 10 does not tell Solace who your contacts are. Without Contacts access, a rule can also " +
                "block a saved contact, and unknown callers always ring.")
            TextButton(onClick = { onAccess(Access.CONTACTS) }) { Text("Allow Contacts access") }
        }
        SwitchRow("Notify me", "Show a silent notification when a call is blocked or silenced.",
            settings.notifyCalls) { onSettings(settings.copy(notifyCalls = it)) }
        NumberField(code, { typed ->
            code = typed.filter(Char::isDigit).take(3)
            if (code.isNotEmpty()) onCountryCode(code)
        }, "Default country code", "44")
        Hint("Used for numbers that start with 0.")
        TextButton(onClick = onTestNumber) { Text("Test a number") }

        HorizontalDivider()
        Heading("Call history")
        SwitchRow("Keep call history", "The last 100 checked calls, stored only on this phone.", settings.keepHistory) {
            onSettings(settings.copy(keepHistory = it))
            offerDelete = !it && state.calls.isNotEmpty()
        }

        HorizontalDivider()
        Heading("Permissions")
        Hint("Tap one to change it in Android. Settings that need it turn off without it, and come back with it.")
        AccessRow("Call screening", "Needed to silence or block calls.", state.roleHeld) { onAccess(Access.CALLS) }
        AccessRow("Contacts", "Only used to recognise saved contacts.", state.contactsAllowed) { onAccess(Access.CONTACTS) }
        AccessRow("Notifications", "Only used for Notify me.", state.notificationsAllowed) { onAccess(Access.NOTIFICATIONS) }

        HorizontalDivider()
        Heading("App")
        SwitchRow("Update reminders", "Ask once a day when a new version is on Google Play.",
            settings.updateReminders) { onSettings(settings.copy(updateReminders = it)) }
        Column {
            TextButton(onClick = onCheckForUpdate) { Text("Check for updates") }
            // Opening a link throws if the phone has no browser; that must not crash the app.
            TextButton(onClick = { runCatching { links.openUri(PRIVACY_POLICY_URL) } }) { Text("Privacy policy") }
        }
    }

    confirmUnknown?.let { action ->
        val block = action == CallAction.BLOCK
        AlertDialog(
            onDismissRequest = { confirmUnknown = null },
            title = { Text(if (block) "Block unknown callers?" else "Silence unknown callers?") },
            text = {
                Text("You could miss calls you want, such as deliveries, doctors or your bank. " +
                    if (block) "These calls will be rejected." else "These calls will not ring.")
            },
            confirmButton = {
                TextButton(onClick = {
                    onSettings(settings.copy(unknownCallers = action))
                    confirmUnknown = null
                }) { Text(if (block) "Block them" else "Silence them") }
            },
            dismissButton = { TextButton(onClick = { confirmUnknown = null }) { Text("Cancel") } },
        )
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
private fun Hint(text: String) =
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Composable
private fun SwitchRow(title: String, help: String, checked: Boolean, onChange: (Boolean) -> Unit) {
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

@Composable
private fun ActionChoice(title: String, help: String, value: CallAction, onPick: (CallAction) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(title)
        Hint(help)
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf("Ring", "Silence", "Block").forEachIndexed { i, label ->
                val action = CallAction.entries[i]
                SegmentedButton(
                    selected = value == action,
                    onClick = { if (value != action) onPick(action) },
                    shape = SegmentedButtonDefaults.itemShape(i, 3),
                ) { Text(label) }
            }
        }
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
