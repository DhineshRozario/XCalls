@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.dhineshrozario.xcalls

import android.text.format.DateUtils
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

internal const val PRIVACY_POLICY_URL = "https://github.com/DhineshRozario/XCalls/blob/main/store/PRIVACY.md"

private val Tabs = listOf(
    "Rules" to Icons.AutoMirrored.Filled.List,
    "Activity" to Icons.Filled.Call,
    "Test" to Icons.Filled.Search,
)

@Composable
fun XCallsApp(
    state: UiState,
    onEnable: () -> Unit,
    onAllowContacts: () -> Unit,
    onRules: (List<Rule>) -> Unit,
    onCountryCode: (String) -> Unit,
    onClearCalls: () -> Unit,
) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var adding by rememberSaveable { mutableStateOf(false) }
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
                    item { StatusCard(state, onEnable) }
                    if (!state.contactsAllowed) item { ContactsCard(onAllowContacts) }
                    item { Heading("Blocking rules (${state.rules.size})") }
                    if (state.rules.isEmpty()) item {
                        Empty("No rules yet", "Tap Add rule to block a number, a range or a pattern.")
                    }
                    itemsIndexed(state.rules) { i, rule -> RuleCard(rule) { delete(i) } }
                }
                1 -> {
                    item {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Heading("Incoming calls checked", Modifier.weight(1f))
                            if (state.calls.isNotEmpty()) TextButton(onClick = onClearCalls) { Text("Clear") }
                        }
                    }
                    if (state.calls.isEmpty()) item {
                        Empty("Nothing yet", "Each incoming call Android passes to Solace is listed here. " +
                            "If a test call does not appear, check protection is on and whether the caller is a saved contact.")
                    }
                    itemsIndexed(state.calls) { _, call ->
                        CallCard(call, canBlock = !call.blocked &&
                            Numbers.normalise(call.number, state.countryCode) != null &&
                            !Matcher.isBlocked(state.rules, call.number, state.countryCode),
                        ) { onRules(state.rules + Rule(RuleType.EXACT, call.number)) }
                    }
                }
                else -> item { TestPanel(state, onCountryCode) }
            }
        }
    }

    if (adding) AddRuleSheet(state.countryCode, onDismiss = { adding = false }) {
        onRules(state.rules + it)
        adding = false
    }
}

@Composable
private fun StatusCard(state: UiState, onEnable: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    Card(colors = CardDefaults.cardColors(
        containerColor = if (state.enabled) colors.tertiaryContainer else colors.errorContainer,
        contentColor = if (state.enabled) colors.onTertiaryContainer else colors.onErrorContainer,
    )) {
        Column(Modifier.fillMaxWidth().padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Icon(if (state.enabled) Icons.Filled.CheckCircle else Icons.Filled.Warning, null, Modifier.size(36.dp))
            Text(if (state.enabled) "Protection is on" else "Protection is off",
                style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            Text(if (state.enabled) "Incoming calls that match your rules will be rejected. Outgoing calls are never affected."
                else "Calls will ring as normal until you make Solace your caller ID and spam app.")
            if (!state.enabled) Button(onClick = onEnable) { Text("Turn on protection") }
        }
    }
}

@Composable
private fun ContactsCard(onAllow: () -> Unit) {
    Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
        Column(Modifier.fillMaxWidth().padding(16.dp)) {
            Text("Saved contacts always ring", fontWeight = FontWeight.SemiBold)
            Text("Allow Contacts access if your rules should apply to them too. Solace never uploads your contacts.",
                style = MaterialTheme.typography.bodyMedium)
            TextButton(onClick = onAllow, modifier = Modifier.align(Alignment.End)) { Text("Allow") }
        }
    }
}

@Composable
private fun Heading(text: String, modifier: Modifier = Modifier) =
    Text(text, modifier.padding(top = 4.dp), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)

@Composable
private fun Empty(title: String, body: String) {
    Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(4.dp))
        Text(body, textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun title(rule: Rule) = if (rule.type == RuleType.RANGE) "${rule.value} – ${rule.end}" else rule.value

private fun kind(type: RuleType) = when (type) {
    RuleType.EXACT -> "Fixed number"
    RuleType.RANGE -> "Number range"
    RuleType.REGEX -> "Pattern"
}

@Composable
private fun RuleCard(rule: Rule, onDelete: () -> Unit) {
    Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
        ListItem(
            headlineContent = { Text(title(rule), fontWeight = FontWeight.Medium) },
            supportingContent = { Text(kind(rule.type)) },
            trailingContent = {
                IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete rule ${title(rule)}") }
            },
        )
    }
}

@Composable
private fun CallCard(call: CallEntry, canBlock: Boolean, onBlock: () -> Unit) {
    Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
        ListItem(
            headlineContent = { Text(call.number, fontWeight = FontWeight.Medium) },
            supportingContent = {
                val whenText = DateUtils.getRelativeTimeSpanString(call.time).toString()
                Text((if (call.blocked) "Blocked · " else "Allowed · ") + whenText)
            },
            leadingContent = {
                Icon(if (call.blocked) Icons.Filled.Warning else Icons.Filled.Call, null,
                    tint = if (call.blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary)
            },
            trailingContent = { if (canBlock) TextButton(onClick = onBlock) { Text("Block") } },
        )
    }
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String, example: String) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(label) }, placeholder = { Text(example) },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone))
}

@Composable
private fun TestPanel(state: UiState, onCountryCode: (String) -> Unit) {
    var number by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf(state.countryCode) }
    val links = LocalUriHandler.current
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Heading("Would this number be blocked?")
        NumberField(number, { number = it }, "Phone number", "07700 900123")
        if (number.isNotBlank()) {
            val valid = Numbers.normalise(number, state.countryCode) != null
            val match = Matcher.firstMatch(state.rules, number, state.countryCode)
            Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(
                if (match != null) MaterialTheme.colorScheme.errorContainer
                else MaterialTheme.colorScheme.surfaceContainerLow)) {
                Text(when {
                    !valid -> "Not a complete phone number"
                    match != null -> "Blocked by ${kind(match.type).lowercase()} ${title(match)}"
                    else -> "Allowed: no rule matches"
                }, Modifier.padding(16.dp))
            }
        }
        Spacer(Modifier.height(12.dp))
        Heading("Settings")
        NumberField(code, { typed ->
            code = typed.filter(Char::isDigit).take(3)
            if (code.isNotEmpty()) onCountryCode(code)
        }, "Default country code", "44")
        Text("Used for numbers that start with 0.", style = MaterialTheme.typography.bodySmall)
        // Opening a link throws if the phone has no browser; that must not crash the app.
        TextButton(onClick = { runCatching { links.openUri(PRIVACY_POLICY_URL) } }) { Text("Privacy policy") }
    }
}

@Composable
private fun AddRuleSheet(countryCode: String, onDismiss: () -> Unit, onAdd: (Rule) -> Unit) {
    var type by rememberSaveable { mutableStateOf(RuleType.EXACT) }
    var value by rememberSaveable { mutableStateOf("") }
    var end by rememberSaveable { mutableStateOf("") }
    var tried by rememberSaveable { mutableStateOf(false) }
    val rule = Rule(type, value.trim(), if (type == RuleType.RANGE) end.trim() else "")
    val error = Matcher.validate(rule, countryCode)

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(24.dp, 0.dp, 24.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("New blocking rule", style = MaterialTheme.typography.titleLarge)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("Number", "Range", "Pattern").forEachIndexed { i, label ->
                    SegmentedButton(
                        selected = type.ordinal == i,
                        onClick = { type = RuleType.entries[i]; value = ""; end = ""; tried = false },
                        shape = SegmentedButtonDefaults.itemShape(i, 3),
                    ) { Text(label) }
                }
            }
            when (type) {
                RuleType.EXACT -> NumberField(value, { value = it }, "Phone number", "07700 900123")
                RuleType.RANGE -> {
                    NumberField(value, { value = it }, "First number", "020 7946 0000")
                    NumberField(end, { end = it }, "Last number", "020 7946 0999")
                }
                RuleType.REGEX -> {
                    OutlinedTextField(value, { value = it }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text("Regular expression") }, placeholder = { Text("0845.*") },
                        keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri))
                    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Starts 0845" to "0845.*", "Ends 999" to ".*999", "Any +1 number" to "\\+1.*")
                            .forEach { (label, pattern) -> AssistChip({ value = pattern }, { Text(label) }) }
                    }
                    Text("Must match the whole number, written as 07… or +44…", style = MaterialTheme.typography.bodySmall)
                }
            }
            if (tried && error != null) Text(error, color = MaterialTheme.colorScheme.error)
            Button(onClick = { if (error == null) onAdd(rule) else tried = true }, Modifier.fillMaxWidth()) {
                Text("Save rule")
            }
        }
    }
}
