@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.dhineshrozario.xcalls

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.ui.platform.LocalContext
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/** Installed apps keep these addresses, so they must go on working. If a page moves, leave a redirect there. */
internal const val HELP_URL = "https://dhineshrozario.github.io/solace/help/"
internal const val PRIVACY_POLICY_URL = "https://dhineshrozario.github.io/solace/privacy/"
internal const val LICENCES_URL = "https://dhineshrozario.github.io/solace/licences/"
internal const val CONTACT_URL = "https://dhineshrozario.github.io/solace/contact/"

/** How many recent callers the exception form offers. */
private const val RECENT = 20

private val Tabs = listOf(
    "Rules" to Icons.AutoMirrored.Filled.List,
    "Exceptions" to Icons.Filled.Star,
    "Activity" to Icons.Filled.Call,
    "Settings" to Icons.Filled.Settings,
)

@Composable
fun SolaceApp(
    state: UiState,
    onProtection: (Boolean) -> Unit,
    onRules: (List<Rule>) -> Unit,
    onRegions: (List<String>) -> Unit,
    onClearCalls: () -> Unit,
    onSettings: (AppSettings) -> Unit,
    onAccess: (Access) -> Unit,
    onCheckForUpdate: () -> Unit,
    checkContact: (String) -> ContactCheck,
    start: Start? = null,
) {
    var tab by rememberSaveable { mutableIntStateOf(start?.tab ?: 0) }
    var adding by rememberSaveable { mutableStateOf(start == Start.ADD_RULE || start == Start.ADD_EXCEPTION) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    /** Whose action is being chosen: UNKNOWN_CALLER or HIDDEN_NUMBER. */
    var choosing by rememberSaveable { mutableStateOf<Reason?>(null) }
    var choosingGroups by rememberSaveable { mutableStateOf(false) }
    var testing by rememberSaveable { mutableStateOf(start == Start.TEST_NUMBER) }
    var choosingRegions by rememberSaveable { mutableStateOf(false) }
    /** Closed without choosing: ask again at the next start. */
    var regionLater by rememberSaveable { mutableStateOf(false) }
    /** The first question. A form that a shortcut opened waits for it. */
    val askingRegion = state.askForRegion && !regionLater
    var openCaller by rememberSaveable { mutableStateOf<String?>(null) }
    val callers = remember(state.calls, state.countryCode) { CallHistory.group(state.calls, state.countryCode) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val rules by rememberUpdatedState(state.rules)

    fun delete(index: Int) {
        val removed = rules[index]
        onRules(rules.filterIndexed { i, _ -> i != index })
        scope.launch {
            val answer = snackbar.showSnackbar(if (removed.exception) "Exception deleted" else "Rule deleted", "Undo", duration = SnackbarDuration.Short)
            if (answer == SnackbarResult.ActionPerformed) onRules(rules + removed)
        }
    }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Solace", fontWeight = FontWeight.Bold) }) },
        bottomBar = {
            NavigationBar {
                Tabs.forEachIndexed { i, (label, icon) ->
                    NavigationBarItem(selected = tab == i, onClick = { tab = i },
                        icon = { Icon(icon, contentDescription = null) }, label = { Text(label) })
                }
            }
        },
        floatingActionButton = {
            if (tab <= 1) {
                val label = if (tab == 0) "Add rule" else "Add exception"
                ExtendedFloatingActionButton(
                    onClick = { adding = true },
                    // Material hides the label text from accessibility, so the icon carries the name.
                    icon = { Icon(Icons.Filled.Add, contentDescription = label) },
                    text = { Text(label) },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Each with its place in the whole list, which is what changes refer to.
            val (exceptions, ordinary) = state.rules.withIndex().partition { it.value.exception }
            fun cards(list: List<IndexedValue<Rule>>) = itemsIndexed(list) { _, (i, rule) ->
                RuleCard(rule, state.regions, works = rule.active && (!rule.exception || state.settings.useExceptions),
                    onEdit = { editing = i }, onDelete = { delete(i) },
                    onActive = { on -> onRules(rules.mapIndexed { j, r -> if (j == i) r.copy(active = on) else r }) })
            }
            fun isOpen(section: Section) = section !in state.settings.closedSections
            when (tab) {
                0 -> {
                    item { StatusCard(state, onProtection) }
                    if (state.showContactNotice) item {
                        ContactNotice(ContactNote.of(state.sdk), state.settings, onSettings, onAllow = { onAccess(Access.CONTACTS) },
                            onClose = { onSettings(state.settings.copy(contactNotice = false)) })
                    }
                    item { SectionHeading("Your rules (${ordinary.size})", Section.RULES, state.settings, onSettings) }
                    if (isOpen(Section.RULES)) {
                        if (ordinary.isEmpty()) item {
                            Empty("No rules yet", "Tap Add rule to block or silence a number, a range, or numbers that start the same way.")
                        }
                        else item {
                            Text("Tap a rule to edit it.", style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        cards(ordinary)
                    }
                    item { SectionHeading("Other callers", Section.OTHER_CALLERS, state.settings, onSettings) }
                    if (isOpen(Section.OTHER_CALLERS)) item {
                        Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
                            OtherCallersRow("Unknown callers", "Not in your contacts, and no rule matches",
                                state.settings.unknownCallers) { choosing = Reason.UNKNOWN_CALLER }
                            OtherCallersRow("Hidden numbers", "Callers who withhold their number",
                                state.settings.hiddenNumbers) { choosing = Reason.HIDDEN_NUMBER }
                        }
                    }
                }
                1 -> {
                    item {
                        if (state.settings.useExceptions) Hint("These decide first, whatever your rules and settings say.")
                        else Text("Exceptions are off, so this list is ignored. Turn on Use exceptions in Settings.",
                            color = MaterialTheme.colorScheme.error)
                    }
                    item { SectionHeading("From your contacts", Section.FROM_CONTACTS, state.settings, onSettings) }
                    if (isOpen(Section.FROM_CONTACTS)) item {
                        Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
                            Column(Modifier.padding(16.dp, 8.dp)) {
                                SwitchRow("Favourites always ring", "Contacts with a star on this phone, also those you add later." + state.needsContacts,
                                    state.settings.favouritesRing) { onSettings(state.settings.copy(favouritesRing = it)) }
                            }
                            ListItem(
                                modifier = Modifier.clickable(onClickLabel = "Choose groups") {
                                    if (state.contactsAllowed) choosingGroups = true else onAccess(Access.CONTACTS)
                                },
                                headlineContent = { Text("Contact groups") },
                                supportingContent = { Text(state.settings.ringingGroups.sorted().joinToString().ifEmpty {
                                    "Let everyone in a group or label ring, such as Family, also people you add later." + state.needsContacts }) },
                                trailingContent = { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null) },
                                // The card's own colour, like the row above.
                                colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                            )
                        }
                    }
                    item { SectionHeading("Your exceptions (${exceptions.size})", Section.EXCEPTIONS, state.settings, onSettings) }
                    if (isOpen(Section.EXCEPTIONS)) {
                        if (exceptions.isEmpty()) item {
                            Empty("No exceptions yet", "Tap Add exception to choose a contact or type a number, a range or a pattern. " +
                                "It rings even if a rule would block it.")
                        }
                        cards(exceptions)
                    }
                }
                2 -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Heading("Incoming calls checked", Modifier.weight(1f))
                            if (state.calls.isNotEmpty()) TextButton(onClick = onClearCalls) { Text("Clear history") }
                        }
                    }
                    if (state.calls.isEmpty()) item {
                        Empty("Nothing yet", "Each incoming call Android passes to Solace is listed here. " +
                            "If a test call does not appear, check protection is on and whether the caller is a saved contact.")
                    }
                    itemsIndexed(callers) { _, caller ->
                        val call = caller.latest
                        CallCard(caller, open = openCaller == caller.key,
                            onOpen = { openCaller = if (openCaller == caller.key) null else caller.key },
                            offer = Matcher.opposite(state.rules, call, state.countryCode, state.settings.useExceptions),
                        ) { onRules(Matcher.set(state.rules, call.number, it, state.countryCode, state.settings.useExceptions)) }
                    }
                }
                else -> item {
                    SettingsPanel(state, onProtection, onSettings, { choosingRegions = true }, onClearCalls, onAccess,
                        onCheckForUpdate, onTestNumber = { testing = true })
                }
            }
        }
    }

    if (choosingGroups) GroupSheet(state.settings.ringingGroups, onDismiss = { choosingGroups = false }) {
        onSettings(state.settings.copy(ringingGroups = it))
        choosingGroups = false
    }
    if (testing && !askingRegion) ModalBottomSheet(onDismissRequest = { testing = false },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) { TestPanel(state, checkContact) }
    choosing?.let { who ->
        val settings = state.settings
        val unknown = who == Reason.UNKNOWN_CALLER
        OtherCallersSheet(unknown, if (unknown) settings.unknownCallers else settings.hiddenNumbers,
            asksForContacts = unknown && state.contactsNeeded, onDismiss = { choosing = null }) {
            onSettings(if (unknown) settings.copy(unknownCallers = it) else settings.copy(hiddenNumbers = it))
            choosing = null
        }
    }
    // Only the first choice changes what saved rules mean. See RuleStore.regions.
    val rulesThatFollow = if (state.askForRegion) state.rules.count { it.region == null && it.needsRegion } else 0
    if (choosingRegions) RegionSheet(state.regions, rulesThatFollow, onDismiss = { choosingRegions = false }) {
        onRegions(it)
        choosingRegions = false
    }
    else if (askingRegion) RegionSheet(listOfNotNull(state.suggestedRegion), rulesThatFollow,
        onDismiss = { regionLater = true }) { onRegions(it) }
    if (adding && !askingRegion) RuleSheet(null, exception = tab == 1, state, onDismiss = { adding = false }) {
        onRules(state.rules + it)
        adding = false
        // Show what was just added.
        val section = if (it.exception) Section.EXCEPTIONS else Section.RULES
        val closed = state.settings.closedSections
        if (section in closed) onSettings(state.settings.copy(closedSections = closed - section))
    }
    editing?.let { i ->
        val old = state.rules.getOrNull(i) ?: return@let
        RuleSheet(old, old.exception, state, onDismiss = { editing = null }) { new ->
            onRules(state.rules.mapIndexed { j, rule -> if (j == i) new.copy(active = old.active) else rule })
            editing = null
        }
    }
}

/** One line while protection is on. A touch shows the explanation. While it is off, the explanation always shows. */
@Composable
private fun StatusCard(state: UiState, onProtection: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val on = state.protected
    var open by rememberSaveable { mutableStateOf(false) }
    Card(colors = CardDefaults.cardColors(
        containerColor = if (on) colors.tertiaryContainer else colors.errorContainer,
        contentColor = if (on) colors.onTertiaryContainer else colors.onErrorContainer,
    )) {
        Row(
            (if (on) Modifier.clickable(onClickLabel = if (open) "Collapse" else "Expand") { open = !open } else Modifier)
                .fillMaxWidth().padding(16.dp, 8.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(if (on) Icons.Filled.CheckCircle else Icons.Filled.Warning, null)
            Text(if (on) "Protection is on" else "Protection is off", Modifier.weight(1f),
                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            if (on) Arrow(open)
            // Without the Android role a switch would suggest that Solace can act on calls.
            if (state.roleHeld) Switch(on, onProtection, Modifier.semantics { contentDescription = "Protection" })
        }
        if (open || !on) Column(Modifier.padding(16.dp, 0.dp, 16.dp, 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(when {
                on -> "Incoming calls are checked against your rules and settings. Outgoing calls are never affected."
                state.roleHeld -> "Every call rings. Your rules and settings are kept."
                else -> "Calls will ring as normal until you make Solace your caller ID and spam app."
            })
            if (!state.roleHeld) Button(onClick = { onProtection(true) }) { Text("Turn on protection") }
        }
    }
}

/** A heading that collapses or opens what is below it. The choice is saved. */
@Composable
internal fun SectionHeading(text: String, section: Section, settings: AppSettings, onSettings: (AppSettings) -> Unit) {
    Row(Modifier.fillMaxWidth().sectionToggle(section, settings, onSettings).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Heading(text, Modifier.weight(1f))
        Arrow(section !in settings.closedSections)
    }
}

private fun Modifier.sectionToggle(section: Section, settings: AppSettings, onSettings: (AppSettings) -> Unit): Modifier {
    val closed = settings.closedSections
    val open = section !in closed
    return clickable(onClickLabel = if (open) "Collapse" else "Expand") {
        onSettings(settings.copy(closedSections = if (open) closed + section else closed - section))
    }.semantics { stateDescription = if (open) "Expanded" else "Collapsed" }
}

/** Points down when there is more to open. The row around it says so to a screen reader. */
@Composable
private fun Arrow(open: Boolean) =
    Icon(if (open) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown, null)

@Composable
private fun ContactNotice(note: ContactNote, settings: AppSettings, onSettings: (AppSettings) -> Unit,
                          onAllow: () -> Unit, onClose: () -> Unit) {
    val open = Section.CONTACT_NOTICE !in settings.closedSections
    Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.secondaryContainer)) {
        Column(Modifier.fillMaxWidth().padding(16.dp, 4.dp, 4.dp, 4.dp)) {
            Row(Modifier.sectionToggle(Section.CONTACT_NOTICE, settings, onSettings), verticalAlignment = Alignment.CenterVertically) {
                Text(note.title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                Arrow(open)
                IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close notice") }
            }
            if (open) {
                Text(note.text, style = MaterialTheme.typography.bodySmall)
                TextButton(onClick = onAllow) { Text("Allow Contacts access") }
            }
        }
    }
}

@Composable
internal fun Heading(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.padding(top = 4.dp).semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

@Composable
private fun Empty(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(body, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Shown only if it is not obvious how the rule reads a number without a country code. */
private fun regionNote(rule: Rule, regions: List<String>): String {
    val region = rule.region ?: regions.first()
    return if (rule.needsRegion && (regions.size > 1 || region != regions.first())) " · ${Regions.label(region)}" else ""
}

private fun title(rule: Rule) = when {
    rule.type == RuleType.RANGE -> "${rule.value} – ${rule.end}"
    else -> rule.country?.let(Regions::label) ?: rule.value
}

private fun nameOrTitle(rule: Rule) = rule.name.ifEmpty { title(rule) }

private fun name(action: CallAction) = when (action) {
    CallAction.RING -> "Ring"
    CallAction.SILENCE -> "Silence"
    CallAction.BLOCK -> "Block"
}

private fun kind(rule: Rule) = if (rule.country != null) "Whole country" else when (rule.type) {
    RuleType.EXACT -> "Fixed number"
    RuleType.RANGE -> "Number range"
    RuleType.PREFIX -> "Starts with"
    RuleType.REGEX -> "Pattern"
}

/** Crossed out if it has no effect now: it is off, or the whole exception list is. */
@Composable
private fun RuleCard(rule: Rule, regions: List<String>, works: Boolean, onEdit: () -> Unit, onDelete: () -> Unit, onActive: (Boolean) -> Unit) {
    val word = if (rule.exception) "exception" else "rule"
    Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
        ListItem(
            modifier = Modifier.clickable(onClickLabel = "Edit $word", onClick = onEdit),
            headlineContent = {
                Text(nameOrTitle(rule), fontWeight = FontWeight.Medium,
                    color = if (works) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = if (works) null else TextDecoration.LineThrough)
            },
            supportingContent = { Text("${if (rule.name.isEmpty()) kind(rule) else title(rule)} · ${if (rule.action == CallAction.RING) "Always ring" else name(rule.action)}" +
                (if (rule.hours == null) "" else " · ${hoursText(rule.hours)}") + (if (rule.active) "" else " · Off") + regionNote(rule, regions)) },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(rule.active, onActive, Modifier.semantics { contentDescription = "Use $word ${nameOrTitle(rule)}" })
                    IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete $word ${nameOrTitle(rule)}") }
                }
            },
        )
    }
}

@Composable
private fun OtherCallersRow(title: String, help: String, action: CallAction, onClick: () -> Unit) = ListItem(
    modifier = Modifier.clickable(onClickLabel = "Change", onClick = onClick),
    headlineContent = { Text(title, fontWeight = FontWeight.Medium) },
    supportingContent = { Text(help) },
    trailingContent = {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(name(action), style = MaterialTheme.typography.labelLarge)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
        }
    },
)

/** The choice, and one line that says what the chosen action does. Without a text for [ring], it is not offered. */
@Composable
private fun ActionChoice(value: CallAction, ring: String?, onPick: (CallAction) -> Unit) {
    val choices = if (ring == null) CallAction.entries - CallAction.RING else CallAction.entries
    Text("When they call", style = MaterialTheme.typography.titleSmall)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        choices.forEachIndexed { i, action ->
            SegmentedButton(value == action, { onPick(action) }, SegmentedButtonDefaults.itemShape(i, choices.size)) {
                Text(name(action))
            }
        }
    }
    Hint(when (value) {
        CallAction.RING -> ring.orEmpty()
        CallAction.SILENCE -> "Doesn't ring, but still shows on screen and in your phone's call log."
        CallAction.BLOCK -> "Rejected, and the caller can't get through."
    })
}

@Composable
private fun OtherCallersSheet(unknown: Boolean, current: CallAction, asksForContacts: Boolean, onDismiss: () -> Unit,
                              onSave: (CallAction) -> Unit) {
    var action by rememberSaveable { mutableStateOf(current) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp, 0.dp, 24.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(if (unknown) "Unknown callers" else "Hidden numbers", style = MaterialTheme.typography.titleLarge)
            ActionChoice(action, ring = "Rings as normal.") { action = it }
            if (action != CallAction.RING) {
                Text("You could miss calls you want, such as deliveries, doctors or your bank.")
                if (asksForContacts) Hint("Android will ask for Contacts access, so that your contacts still ring.")
            }
            Button(onClick = { onSave(action) }, Modifier.fillMaxWidth()) { Text("Save") }
        }
    }
}

@Composable
private fun CallCard(caller: CallGroup, open: Boolean, onOpen: () -> Unit, offer: CallAction?, onRule: (CallAction) -> Unit) {
    val call = caller.latest
    val repeated = caller.calls.size > 1
    Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
        ListItem(
            modifier = if (repeated) Modifier.clickable(
                onClickLabel = if (open) "Hide calls" else "Show all calls", onClick = onOpen) else Modifier,
            headlineContent = { Text(call.number, fontWeight = FontWeight.Medium) },
            supportingContent = {
                val whenText = DateUtils.getRelativeTimeSpanString(call.time).toString()
                val count = if (repeated) " · ${CallHistory.count(caller.calls.size)}" else ""
                Text("${result(call.action)} · $whenText$count")
            },
            leadingContent = {
                val blocked = call.action == CallAction.BLOCK
                Icon(if (blocked) Icons.Filled.Warning else Icons.Filled.Call, null,
                    tint = if (blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (offer != null) {
                        val label = if (offer == CallAction.RING) "Always ring" else "Block"
                        // A screen reader also says which caller the button is for.
                        TextButton(onClick = { onRule(offer) }, Modifier.semantics { contentDescription = "$label ${call.number}" }) {
                            Text(label)
                        }
                    }
                    if (repeated) Arrow(open)
                }
            },
        )
        if (repeated && open) Column(Modifier.padding(start = 56.dp, end = 16.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)) {
            val context = LocalContext.current
            caller.calls.forEach {
                val time = DateUtils.formatDateTime(context, it.time,
                    DateUtils.FORMAT_SHOW_DATE or DateUtils.FORMAT_SHOW_TIME or DateUtils.FORMAT_ABBREV_MONTH)
                Text("$time, ${result(it.action).lowercase()}", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun result(action: CallAction) = when (action) {
    CallAction.BLOCK -> "Blocked"
    CallAction.SILENCE -> "Silenced"
    CallAction.RING -> "Allowed"
}

@Composable
internal fun NumberField(value: String, onChange: (String) -> Unit, label: String, example: String) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(label) }, placeholder = { Text(example) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
}

@Composable
private fun TestPanel(state: UiState, checkContact: (String) -> ContactCheck) {
    var number by rememberSaveable { mutableStateOf("") }
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(24.dp, 0.dp, 24.dp, 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Heading("What would happen to this call?")
        NumberField(number, { number = it }, "Phone number", "07700 900123")
        if (state.regions.size > 1) Hint("Without a country code, it is read as ${Regions.label(state.countryCode)}, like a real call.")
        if (number.isNotBlank()) {
            val valid = Numbers.normalise(number, state.countryCode) != null
            val now = Hours.now()
            fun decide(minute: Int) = Decider.decide(number, state.rules, state.countryCode, state.settings, minute) { checkContact(number) }
            val decision = remember(number, state, now) { decide(now) }
            // What rules for certain hours do when it is their time.
            val later = remember(number, state, now) {
                state.rules.mapNotNull { it.hours }.filter { now !in it }.distinct()
                    .map { decide(it.from) }.filter { d -> d.rule?.hours?.let { now !in it } == true }.distinct()
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                if (valid && decision.action == CallAction.BLOCK) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.surfaceContainerLow)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(if (valid) describe(decision) + timeOf(decision) else "Not a complete phone number")
                    if (valid) later.forEach { Text("At another time: " + describe(it).replaceFirstChar(Char::lowercase) + timeOf(it)) }
                }
            }
            if (!state.roleHeld) Text("Calls ring for now, because protection is not turned on yet.",
                style = MaterialTheme.typography.bodySmall)
            else if (!state.contactsAllowed && !state.contactsNeeded) Text("If this is a saved contact, it will ring.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
private fun timeOf(decision: Decision) = decision.rule?.hours?.let { ", ${hoursText(it)}" }.orEmpty()

/** Names the step that decided, so the user knows what to change. */
internal fun describe(decision: Decision): String {
    val result = when (decision.action) {
        CallAction.RING -> "Rings"
        CallAction.SILENCE -> "Silenced"
        CallAction.BLOCK -> "Blocked"
    }
    return when (decision.reason) {
        Reason.RULE -> decision.rule!!.let {
            if (it.country != null) "$result: number from ${title(it)}"
            else if (it.type == RuleType.PREFIX) "$result: starts with ${it.value}"
            else "$result by ${kind(it).lowercase()} ${title(it)}"
        }
        Reason.EXCEPTION -> "$result: exception for ${nameOrTitle(decision.rule!!)}"
        Reason.CONTACT_GROUP -> "$result: in a contact group you chose"
        Reason.FAVOURITE -> "$result: favourite contact"
        Reason.PROTECTION_OFF -> "$result: protection is off"
        Reason.HIDDEN_NUMBER -> "$result: hidden number"
        Reason.SAVED_CONTACT -> "$result: saved contact"
        Reason.CONTACT_CHECK_FAILED -> "$result: could not check your contacts"
        Reason.NO_CONTACTS_ACCESS -> "$result: no rule matches"
        Reason.UNKNOWN_CALLER -> if (decision.action == CallAction.RING) "$result: no rule matches" else "$result: unknown caller"
    }
}

@Composable
private fun GroupSheet(current: Set<String>, onDismiss: () -> Unit, onSave: (Set<String>) -> Unit) {
    val context = LocalContext.current
    // A chosen group that no longer exists stays visible, so that it can be removed.
    val groups = remember { (Contacts.groups(context) + current).distinct().sorted() }
    var chosen by rememberSaveable { mutableStateOf(current.toList()) }
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(24.dp, 0.dp, 24.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Groups that always ring", style = MaterialTheme.typography.titleLarge)
            if (groups.isEmpty()) Text("No groups found. Make a group or label in your phone's contacts app first.")
            else {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    groups.forEach { group ->
                        FilterChip(selected = group in chosen, label = { Text(group) },
                            onClick = { chosen = if (group in chosen) chosen - group else chosen + group })
                    }
                }
                Hint("People you add to a group later ring too.")
                Button(onClick = { onSave(chosen.toSet()) }, Modifier.fillMaxWidth()) { Text("Save groups") }
            }
        }
    }
}

@Composable
private fun RuleSheet(old: Rule?, exception: Boolean, state: UiState, onDismiss: () -> Unit, onSave: (Rule) -> Unit) {
    val regions = state.regions
    val word = if (exception) "exception" else "rule"
    var type by rememberSaveable { mutableStateOf(old?.type ?: RuleType.EXACT) }
    var value by rememberSaveable { mutableStateOf(old?.value.orEmpty()) }
    var end by rememberSaveable { mutableStateOf(old?.end.orEmpty()) }
    var action by rememberSaveable { mutableStateOf(old?.action ?: if (exception) CallAction.RING else CallAction.BLOCK) }
    /** A country is a "Starts with" rule that is easier to fill in. */
    var byCountry by rememberSaveable { mutableStateOf(old?.country != null) }
    var timed by rememberSaveable { mutableStateOf(old?.hours != null) }
    var from by rememberSaveable { mutableIntStateOf(old?.hours?.from ?: (22 * 60)) }
    var to by rememberSaveable { mutableIntStateOf(old?.hours?.to ?: (9 * 60)) }
    var contactName by rememberSaveable { mutableStateOf(old?.name.orEmpty()) }
    var showRecent by rememberSaveable { mutableStateOf(false) }
    var pickFailed by rememberSaveable { mutableStateOf(false) }
    var tried by rememberSaveable { mutableStateOf(false) }
    // An existing rule without its own region follows the main one. A new rule must say which one it means.
    var region by rememberSaveable { mutableStateOf(old?.let { it.region ?: regions.first() }) }
    val choices = (regions + listOfNotNull(old?.region)).distinct()
    val typed = Rule(type, value.trim(), if (type == RuleType.RANGE) end.trim() else "", action = action,
        exception = exception, name = contactName, hours = if (timed) Hours(from, to) else null)
    val askRegion = choices.size > 1 && typed.value.isNotEmpty() && typed.needsRegion
    val rule = if (askRegion) typed.copy(region = region) else typed
    val error = if (byCountry && value.isEmpty()) "Choose a country"
        else if (askRegion && region == null) "Choose the region of this number"
        else Matcher.validate(rule, regions.first())
            ?: "This number is already an exception".takeIf { exception && Matcher.isListed(state.rules.filter { it !== old }, rule, regions.first()) }

    val recent = remember(state.calls) {
        CallHistory.group(state.calls, state.countryCode).map { it.latest }
            .filter { Numbers.normalise(it.number, state.countryCode) != null }.take(RECENT)
    }
    val context = LocalContext.current
    val picker = rememberLauncherForActivityResult(Contacts.PickNumber) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val contact = Contacts.picked(context, uri)
        pickFailed = contact == null
        if (contact != null) {
            contactName = contact.first
            value = contact.second
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(24.dp, 0.dp, 24.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (old == null) "New $word" else "Edit $word", style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Number" to RuleType.EXACT, "Range" to RuleType.RANGE, "Starts with" to RuleType.PREFIX,
                    "Country" to RuleType.PREFIX, "Pattern" to RuleType.REGEX).forEach { (label, choice) ->
                    val country = label == "Country"
                    val selected = type == choice && byCountry == country
                    FilterChip(
                        selected = selected,
                        onClick = { if (!selected) { type = choice; byCountry = country; value = ""; end = ""; contactName = ""; tried = false } },
                        label = { Text(label) },
                    )
                }
            }
            when (type) {
                RuleType.EXACT -> {
                    if (exception) OutlinedButton(onClick = {
                        // Before launching, because the answer can already arrive during it.
                        pickFailed = false
                        // Throws if the phone has no contacts app.
                        runCatching { picker.launch(Unit) }.onFailure { pickFailed = true }
                    }, Modifier.fillMaxWidth()) { Text("Choose from contacts") }
                    if (exception && recent.isNotEmpty()) OutlinedButton({ showRecent = !showRecent }, Modifier.fillMaxWidth()) {
                        Text("Choose from recent calls")
                    }
                    if (showRecent) Hint("These are incoming calls that Solace checked. It can't see your phone's own call log, so calls you " +
                        "made are not here. For another number, copy it from your phone app and paste it below.")
                    if (showRecent) recent.forEach { call ->
                        ListItem(
                            modifier = Modifier.clickable { value = call.number; contactName = ""; showRecent = false },
                            headlineContent = { Text(call.number) },
                            supportingContent = { Text("${result(call.action)} · ${DateUtils.getRelativeTimeSpanString(call.time)}") },
                        )
                    }
                    // Another number is no longer this contact's.
                    NumberField(value, { value = it; contactName = "" }, "Phone number", "07700 900123")
                    if (contactName.isNotEmpty()) Hint("From your contacts: $contactName")
                    if (pickFailed) Text("Could not read the contact. Type the number instead.",
                        color = MaterialTheme.colorScheme.error)
                }
                RuleType.RANGE -> {
                    NumberField(value, { value = it }, "First number", "020 7946 0000")
                    NumberField(end, { end = it }, "Last number", "020 7946 0999")
                }
                RuleType.PREFIX -> if (byCountry) CountryChoice(value.removePrefix("+"), regions) { value = "+$it" } else {
                    NumberField(value, { value = it }, "First digits", "0845")
                    Text("Matches every number that begins this way. Start with 0 or +.",
                        style = MaterialTheme.typography.bodySmall)
                }
                RuleType.REGEX -> {
                    OutlinedTextField(value, { value = it }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Regular expression") }, placeholder = { Text("0845.*") },
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Ends 999" to ".*999", "Any +1 number" to "\\+1.*")
                            .forEach { (label, pattern) -> AssistChip({ value = pattern }, { Text(label) }) }
                    }
                    Text("Must match the whole number, written as 07… or +44…", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (askRegion) {
                Text("Region", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    choices.forEach { code ->
                        FilterChip(selected = region == code, onClick = { region = code }, label = { Text(Regions.label(code)) })
                    }
                }
            }
            ActionChoice(action, ring = if (exception) "Always rings, even if a rule or setting would stop the call." else null) { action = it }
            // An exception works at any time, so that "always ring" means always.
            if (!exception) HoursChoice(timed, from, to, onTimed = { timed = it }, onFrom = { from = it }, onTo = { to = it })
            // On Android 10 without access, neither is true: it passes these calls to Solace anyway.
            if (action != CallAction.RING && !state.contactsNeeded) {
                if (!state.contactsAllowed) Hint("A saved contact still rings, because Android does not ask Solace about " +
                    "contacts without Contacts access." + if (exception) "" else " A rule also needs Apply rules to saved contacts in Settings.")
                else if (!exception && !state.settings.rulesApplyToContacts) Hint(
                    "A saved contact still rings, unless you turn on Apply rules to saved contacts in Settings.")
                else if (!exception && byCountry) Hint("This includes your saved contacts there, because Apply rules to saved " +
                    "contacts is on. To let someone ring, add an exception.")
            }
            if (tried && error != null) Text(error, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error)
            Button(onClick = { if (error == null) onSave(rule) else tried = true }, Modifier.fillMaxWidth()) {
                Text("Save $word")
            }
        }
    }
}
