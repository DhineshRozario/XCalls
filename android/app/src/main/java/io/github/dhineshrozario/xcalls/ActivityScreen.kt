@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class, ExperimentalFoundationApi::class)

package io.github.dhineshrozario.xcalls

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telephony.PhoneNumberUtils
import android.text.format.DateUtils
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.ZoneId

/** With spaces, as people in that country write it. Anything that is not a phone number stays as it is. */
internal fun readable(number: String, countryCode: String): String =
    if (Numbers.normalise(number, countryCode) == null) number
    else PhoneNumberUtils.formatNumber(number, Regions.country(countryCode)) ?: number

internal fun ago(time: Long): String =
    if (System.currentTimeMillis() - time in 0 until DateUtils.MINUTE_IN_MILLIS) "Just now"
    else DateUtils.getRelativeTimeSpanString(time).toString()

/** The Activity tab: who called, by day. */
internal fun LazyListScope.activity(callers: List<CallGroup>, state: UiState, names: Map<String, String>, shown: CallAction?,
                                    onShow: (CallAction?) -> Unit, onOpen: (CallGroup) -> Unit, onClear: () -> Unit) {
    item { ActivityHeading(anyCalls = state.calls.isNotEmpty(), onClear) }
    if (callers.isEmpty()) {
        item {
            Empty("Nothing yet", "Each incoming call Android passes to Solace is listed here. " +
                "If a test call does not appear, check protection is on and whether the caller is a saved contact.")
        }
        return
    }
    item {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(null, CallAction.BLOCK, CallAction.SILENCE, CallAction.RING).forEach { action ->
                FilterChip(shown == action, { onShow(action) }, { Text(if (action == null) "All" else result(action)) })
            }
        }
    }
    // A caller with several results is listed with the calls that fit.
    val fitting = if (shown == null) callers else callers.mapNotNull { caller ->
        caller.calls.filter { it.action == shown }.takeIf { it.isNotEmpty() }?.let { CallGroup(caller.key, it) }
    }.sortedByDescending { it.latest.time }
    if (fitting.isEmpty()) item { Hint("No calls like this in the list.") }
    CallHistory.byDay(fitting).forEach { (day, group) ->
        item { DayHeading(day) }
        items(group) { caller -> CallerCard(caller, names[caller.key], state.countryCode) { onOpen(caller) } }
    }
}

@Composable
private fun ActivityHeading(anyCalls: Boolean, onClear: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    var asking by rememberSaveable { mutableStateOf(false) }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Heading("Incoming calls checked", Modifier.weight(1f))
        if (anyCalls) Column {
            IconButton(onClick = { menu = true }) { Icon(Icons.Filled.MoreVert, "More options") }
            DropdownMenu(menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem({ Text("Clear history") }, onClick = { menu = false; asking = true })
            }
        }
    }
    if (asking) AlertDialog(
        onDismissRequest = { asking = false },
        title = { Text("Clear the call history?") },
        text = { Text("All calls in this list are deleted. Your rules and exceptions stay.") },
        confirmButton = { TextButton(onClick = { asking = false; onClear() }) { Text("Clear") } },
        dismissButton = { TextButton(onClick = { asking = false }) { Text("Keep") } },
    )
}

@Composable
private fun DayHeading(day: LocalDate) {
    val start = day.atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
    val today = LocalDate.now()
    Text(when (day) {
        today -> "Today"
        today.minusDays(1) -> "Yesterday"
        else -> DateUtils.formatDateTime(LocalContext.current, start, DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_WEEKDAY)
    }, Modifier.padding(top = 8.dp).semantics { heading() }, style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}

@Composable
private fun time(call: CallEntry) = DateUtils.formatDateTime(LocalContext.current, call.time, DateUtils.FORMAT_SHOW_TIME)

/** The number has the whole width: nothing is beside it, so that it also fits with large text. */
@Composable
private fun CallerCard(caller: CallGroup, name: String?, countryCode: String, onOpen: () -> Unit) {
    val call = caller.latest
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth()
            .combinedClickable(onClickLabel = "Show what you can do", onLongClickLabel = "Show what you can do", onLongClick = onOpen, onClick = onOpen)
            .padding(16.dp, 12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            val number = readable(call.number, countryCode)
            Text(name ?: number, style = MaterialTheme.typography.titleMedium)
            if (name != null) Text(number, style = MaterialTheme.typography.bodyMedium, color = soft)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                val (icon, colour) = when (call.action) {
                    CallAction.BLOCK -> Icons.Filled.Warning to MaterialTheme.colorScheme.error
                    CallAction.SILENCE -> Icons.Filled.Call to MaterialTheme.colorScheme.primary
                    CallAction.RING -> Icons.Filled.CheckCircle to soft
                }
                Icon(icon, null, Modifier.padding(top = 2.dp), tint = colour)
                val count = if (caller.calls.size > 1) " · ${CallHistory.count(caller.calls.size)}" else ""
                Text("${result(call.action)} · ${time(call)}$count", style = MaterialTheme.typography.bodyMedium)
            }
            if (call.why.isNotEmpty()) Text(call.why, style = MaterialTheme.typography.bodySmall, color = soft)
        }
    }
}

/**
 * Everything about one caller. [onAction] also gets whether only an exception can stop them, because rules do not reach
 * saved contacts.
 */
@Composable
internal fun CallerSheet(caller: CallGroup, name: String?, state: UiState, contact: ContactCheck, onDismiss: () -> Unit,
                         onAction: (CallAction, Boolean) -> Unit, onMoreRules: () -> Unit, onHiddenNumbers: () -> Unit,
                         onRemove: () -> Unit, onMessage: (String) -> Unit) {
    val context = LocalContext.current
    val number = caller.latest.number
    val saved = contact in listOf(ContactCheck.SAVED, ContactCheck.IN_GROUP, ContactCheck.FAVOURITE)
    val onlyException = saved && !state.settings.rulesApplyToContacts
    val visible = Numbers.normalise(number, state.countryCode) != null
    fun open(intent: Intent) = try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        onMessage("No app on this phone can do that")
    }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp, 0.dp, 24.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(name ?: readable(number, state.countryCode), Modifier.semantics { heading() }, style = MaterialTheme.typography.titleLarge)
            if (name != null) Text(readable(number, state.countryCode), style = MaterialTheme.typography.bodyLarge)
            if (visible) {
                val now = remember(state) {
                    Decider.decide(number, state.rules, state.countryCode, state.settings) { contact }
                }
                Hint("If they call now: " + describe(now).replaceFirstChar(Char::lowercase))
                val offers = Matcher.offers(state.rules, number, state.countryCode, state.settings.useExceptions, onlyException)
                Choices {
                    offers.forEach { action ->
                        val (title, help) = when (action) {
                            CallAction.RING -> "Always ring" to "Adds an exception, which wins over every rule"
                            CallAction.SILENCE -> "Silence" to "No ringing, but the call still shows"
                            CallAction.BLOCK -> "Block" to "The call is rejected"
                        }
                        Choice(title, help) { onDismiss(); onAction(action, onlyException) }
                    }
                    Choice("More rules", "Numbers that start the same, or only at certain times") { onDismiss(); onMoreRules() }
                }
                Choices {
                    if (!saved) Choice("Save as contact", "Opens your contacts app") {
                        open(Intent(Intent.ACTION_INSERT_OR_EDIT).setType(ContactsContract.Contacts.CONTENT_ITEM_TYPE)
                            .putExtra(ContactsContract.Intents.Insert.PHONE, number))
                    }
                    Choice("Call back", "Opens your phone app. It calls only when you tap Call there") {
                        open(Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", number, null)))
                    }
                    Choice("Copy number") {
                        context.getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Phone number", number))
                        onDismiss()
                        // Android 13 and newer show this themselves.
                        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) onMessage("Number copied")
                    }
                    Choice("Remove from Activity") { onDismiss(); onRemove() }
                }
            } else Choices {
                Hint("This caller hides the number, so a rule can't recognise them.", Modifier.padding(16.dp, 8.dp))
                Choice("Change what hidden callers do") { onDismiss(); onHiddenNumbers() }
                Choice("Remove from Activity") { onDismiss(); onRemove() }
            }
            Heading(CallHistory.count(caller.calls.size))
            caller.calls.forEach {
                Text(dateAndTime(context, it.time) + ", " + result(it.action).lowercase() + if (it.why.isEmpty()) "" else ". ${it.why}",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun dateAndTime(context: Context, time: Long) = DateUtils.formatDateTime(context, time,
    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH)

@Composable
private fun Choices(content: @Composable () -> Unit) =
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerHighest)) { content() }

@Composable
private fun Choice(title: String, help: String = "", onClick: () -> Unit) =
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(16.dp, if (help.isEmpty()) 14.dp else 8.dp)) {
        Text(title, fontWeight = FontWeight.Medium)
        if (help.isNotEmpty()) Hint(help)
    }
