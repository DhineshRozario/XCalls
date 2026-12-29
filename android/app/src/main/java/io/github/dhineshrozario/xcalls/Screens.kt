@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.dhineshrozario.xcalls

import android.text.format.DateUtils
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

internal const val PRIVACY_POLICY_URL = "https://github.com/DhineshRozario/XCalls/blob/main/store/PRIVACY.md"
internal const val LICENCES_URL = "https://github.com/DhineshRozario/XCalls/blob/main/THIRD_PARTY_NOTICES.md"

private val Tabs = listOf(
    "Rules" to Icons.AutoMirrored.Filled.List,
    "Activity" to Icons.Filled.Call,
    "Settings" to Icons.Filled.Settings,
)

@Composable
fun XCallsApp(
    state: UiState,
    onProtection: (Boolean) -> Unit,
    onRules: (List<Rule>) -> Unit,
    onRegions: (List<String>) -> Unit,
    onClearCalls: () -> Unit,
    onSettings: (AppSettings) -> Unit,
    onAccess: (Access) -> Unit,
    onCheckForUpdate: () -> Unit,
    checkContact: (String) -> ContactCheck,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var adding by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    /** Whose action is being chosen: UNKNOWN_CALLER or HIDDEN_NUMBER. */
    var choosing by rememberSaveable { mutableStateOf<Reason?>(null) }
    var testing by rememberSaveable { mutableStateOf(false) }
    var choosingRegions by rememberSaveable { mutableStateOf(false) }
    /** Closed without choosing: ask again at the next start. */
    var regionLater by rememberSaveable { mutableStateOf(false) }
    var openCaller by rememberSaveable { mutableStateOf<String?>(null) }
    val callers = remember(state.calls, state.countryCode) { CallHistory.group(state.calls, state.countryCode) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val rules by rememberUpdatedState(state.rules)

    fun delete(index: Int) {
        val removed = rules[index]
        onRules(rules.filterIndexed { i, _ -> i != index })
        scope.launch {
            val answer = snackbar.showSnackbar("Rule deleted", "Undo", duration = SnackbarDuration.Short)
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
            if (tab == 0) ExtendedFloatingActionButton(
                onClick = { adding = true },
                // Material hides the label text from accessibility, so the icon carries the name.
                icon = { Icon(Icons.Filled.Add, contentDescription = "Add rule") },
                text = { Text("Add rule") },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 8.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            when (tab) {
                0 -> {
                    item { StatusCard(state, onProtection) }
                    item { Heading("Your rules (${state.rules.size})") }
                    if (state.rules.isEmpty()) item {
                        Empty("No rules yet", "Tap Add rule to block, silence or always allow a number, a range, or numbers that start the same way.")
                    }
                    else item {
                        Text("Tap a rule to edit it.", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    itemsIndexed(state.rules) { i, rule ->
                        RuleCard(rule, state.regions, onEdit = { editing = i }, onDelete = { delete(i) }, onActive = { on ->
                            onRules(rules.mapIndexed { j, r -> if (j == i) r.copy(active = on) else r })
                        })
                    }
                    item { Heading("Other callers") }
                    item {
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
                            offer = Matcher.opposite(state.rules, call, state.countryCode),
                        ) { onRules(Matcher.set(state.rules, call.number, it, state.countryCode)) }
                    }
                }
                else -> item {
                    SettingsPanel(state, onProtection, onSettings, { choosingRegions = true }, onClearCalls, onAccess,
                        onCheckForUpdate, onTestNumber = { testing = true })
                }
            }
        }
    }

    if (testing) ModalBottomSheet(onDismissRequest = { testing = false },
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
    else if (state.askForRegion && !regionLater) RegionSheet(listOfNotNull(state.suggestedRegion), rulesThatFollow,
        onDismiss = { regionLater = true }) { onRegions(it) }
    if (adding) RuleSheet(null, state.regions, onDismiss = { adding = false }) {
        onRules(state.rules + it)
        adding = false
    }
    editing?.let { i ->
        val old = state.rules.getOrNull(i) ?: return@let
        RuleSheet(old, state.regions, onDismiss = { editing = null }) { new ->
            onRules(state.rules.mapIndexed { j, rule -> if (j == i) new.copy(active = old.active) else rule })
            editing = null
        }
    }
}

@Composable
private fun StatusCard(state: UiState, onProtection: (Boolean) -> Unit) {
    val colors = MaterialTheme.colorScheme
    val on = state.protected
    Card(colors = CardDefaults.cardColors(
        containerColor = if (on) colors.tertiaryContainer else colors.errorContainer,
        contentColor = if (on) colors.onTertiaryContainer else colors.onErrorContainer,
    )) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(if (on) Icons.Filled.CheckCircle else Icons.Filled.Warning, null, Modifier.size(36.dp))
                Spacer(Modifier.weight(1f))
                // Without the Android role a switch would suggest that Solace can act on calls.
                if (state.roleHeld) Switch(on, onProtection, Modifier.semantics { contentDescription = "Protection" })
            }
            Text(if (on) "Protection is on" else "Protection is off",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(when {
                on -> "Incoming calls are checked against your rules and settings. Outgoing calls are never affected."
                state.roleHeld -> "Every call rings. Your rules and settings are kept."
                else -> "Calls will ring as normal until you make Solace your caller ID and spam app."
            })
            if (!state.roleHeld) Button(onClick = { onProtection(true) }) { Text("Turn on protection") }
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

private fun title(rule: Rule) = if (rule.type == RuleType.RANGE) "${rule.value} – ${rule.end}" else rule.value

private fun name(action: CallAction) = when (action) {
    CallAction.RING -> "Ring"
    CallAction.SILENCE -> "Silence"
    CallAction.BLOCK -> "Block"
}

private fun kind(type: RuleType) = when (type) {
    RuleType.EXACT -> "Fixed number"
    RuleType.RANGE -> "Number range"
    RuleType.PREFIX -> "Starts with"
    RuleType.REGEX -> "Pattern"
}

@Composable
private fun RuleCard(rule: Rule, regions: List<String>, onEdit: () -> Unit, onDelete: () -> Unit, onActive: (Boolean) -> Unit) {
    Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
        ListItem(
            modifier = Modifier.clickable(onClickLabel = "Edit rule", onClick = onEdit),
            headlineContent = { Text(title(rule), fontWeight = FontWeight.Medium) },
            supportingContent = { Text("${kind(rule.type)} · ${if (rule.action == CallAction.RING) "Always ring" else name(rule.action)}" +
                (if (rule.active) "" else " · Off") + regionNote(rule, regions)) },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(rule.active, onActive, Modifier.semantics { contentDescription = "Use rule ${title(rule)}" })
                    IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete rule ${title(rule)}") }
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

/** The choice, and one line that says what the chosen action does. */
@Composable
private fun ActionChoice(value: CallAction, ring: String, onPick: (CallAction) -> Unit) {
    Text("When they call", style = MaterialTheme.typography.titleSmall)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        CallAction.entries.forEachIndexed { i, action ->
            SegmentedButton(value == action, { onPick(action) }, SegmentedButtonDefaults.itemShape(i, CallAction.entries.size)) {
                Text(name(action))
            }
        }
    }
    Hint(when (value) {
        CallAction.RING -> ring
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
                if (offer != null) {
                    val label = if (offer == CallAction.RING) "Always ring" else "Block"
                    // A screen reader also says which caller the button is for.
                    TextButton(onClick = { onRule(offer) }, Modifier.semantics { contentDescription = "$label ${call.number}" }) {
                        Text(label)
                    }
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
            val decision = remember(number, state) {
                Decider.decide(number, state.rules, state.countryCode, state.settings) { checkContact(number) }
            }
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                if (valid && decision.action == CallAction.BLOCK) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.surfaceContainerLow)) {
                Text(if (valid) describe(decision) else "Not a complete phone number", Modifier.padding(16.dp))
            }
            if (!state.roleHeld) Text("Calls ring for now, because protection is not turned on yet.",
                style = MaterialTheme.typography.bodySmall)
            else if (!state.contactsAllowed && !state.contactsNeeded) Text("If this is a saved contact, it will ring.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Names the step that decided, so the user knows what to change. */
internal fun describe(decision: Decision): String {
    val result = when (decision.action) {
        CallAction.RING -> "Rings"
        CallAction.SILENCE -> "Silenced"
        CallAction.BLOCK -> "Blocked"
    }
    return when (decision.reason) {
        Reason.RULE -> decision.rule!!.let {
            if (it.action == CallAction.RING) "Always rings: ${kind(it.type).lowercase()} ${title(it)}"
            else if (it.type == RuleType.PREFIX) "$result: starts with ${it.value}"
            else "$result by ${kind(it.type).lowercase()} ${title(it)}"
        }
        Reason.PROTECTION_OFF -> "$result: protection is off"
        Reason.HIDDEN_NUMBER -> "$result: hidden number"
        Reason.SAVED_CONTACT -> "$result: saved contact"
        Reason.CONTACT_CHECK_FAILED -> "$result: could not check your contacts"
        Reason.NO_CONTACTS_ACCESS -> "$result: no rule matches"
        Reason.UNKNOWN_CALLER -> if (decision.action == CallAction.RING) "$result: no rule matches" else "$result: unknown caller"
    }
}

@Composable
private fun RuleSheet(old: Rule?, regions: List<String>, onDismiss: () -> Unit, onSave: (Rule) -> Unit) {
    var type by rememberSaveable { mutableStateOf(old?.type ?: RuleType.EXACT) }
    var value by rememberSaveable { mutableStateOf(old?.value.orEmpty()) }
    var end by rememberSaveable { mutableStateOf(old?.end.orEmpty()) }
    var action by rememberSaveable { mutableStateOf(old?.action ?: CallAction.BLOCK) }
    var tried by rememberSaveable { mutableStateOf(false) }
    // An existing rule without its own region follows the main one. A new rule must say which one it means.
    var region by rememberSaveable { mutableStateOf(old?.let { it.region ?: regions.first() }) }
    val choices = (regions + listOfNotNull(old?.region)).distinct()
    val typed = Rule(type, value.trim(), if (type == RuleType.RANGE) end.trim() else "", action = action)
    val askRegion = choices.size > 1 && typed.value.isNotEmpty() && typed.needsRegion
    val rule = if (askRegion) typed.copy(region = region) else typed
    val error = if (askRegion && region == null) "Choose the region of this number" else Matcher.validate(rule, regions.first())

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(24.dp, 0.dp, 24.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (old == null) "New rule" else "Edit rule", style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Number", "Range", "Starts with", "Pattern").forEachIndexed { i, label ->
                    val choice = RuleType.entries[i]
                    FilterChip(
                        selected = type == choice,
                        onClick = { if (type != choice) { type = choice; value = ""; end = ""; tried = false } },
                        label = { Text(label) },
                    )
                }
            }
            when (type) {
                RuleType.EXACT -> NumberField(value, { value = it }, "Phone number", "07700 900123")
                RuleType.RANGE -> {
                    NumberField(value, { value = it }, "First number", "020 7946 0000")
                    NumberField(end, { end = it }, "Last number", "020 7946 0999")
                }
                RuleType.PREFIX -> {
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
            ActionChoice(action, ring = "Always rings, even if another rule or setting would stop the call.") { action = it }
            if (tried && error != null) Text(error, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error)
            Button(onClick = { if (error == null) onSave(rule) else tried = true }, Modifier.fillMaxWidth()) {
                Text("Save rule")
            }
        }
    }
}
