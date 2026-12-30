@file:OptIn(ExperimentalMaterial3Api::class)

package io.github.dhineshrozario.solace

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

private const val SHOWN = 5

/** Chooses the regions. The first one in the list is the main region. Nothing changes before "Save". */
@Composable
internal fun RegionSheet(
    current: List<String>,
    /** Saved rules that will follow the main region chosen here. */
    rulesThatFollow: Int,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
) {
    var chosen by rememberSaveable { mutableStateOf(current) }
    var main by rememberSaveable { mutableStateOf(current.firstOrNull()) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(24.dp, 0.dp, 24.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Your regions", style = MaterialTheme.typography.titleLarge)
            Hint("Tells Solace which country a number without a country code belongs to.")
            Column {
                chosen.forEach { code ->
                    ChosenRegion(code, isMain = code == main, only = chosen.size == 1, onMain = { main = code }) {
                        chosen = chosen - code
                        if (main == code) main = chosen.firstOrNull()
                    }
                }
            }
            main?.takeIf { rulesThatFollow > 0 }?.let {
                val rules = if (rulesThatFollow == 1) "1 saved rule has" else "$rulesThatFollow saved rules have"
                Text("$rules no country code. From now on, that means ${Regions.label(it)}.")
            }
            if (chosen.size > 1) Hint("Calls that arrive without a country code are read as the main region.")
            CountrySearch(if (chosen.isEmpty()) "Find your country" else "Add a country", without = chosen) { code ->
                chosen = chosen + code
                if (main == null) main = code
            }
            Button(onClick = { main?.let { first -> onSave(listOf(first) + (chosen - first)) } },
                Modifier.fillMaxWidth(), enabled = main != null) { Text("Save regions") }
        }
    }
}

/** Finds a country by name or calling code. */
@Composable
internal fun CountrySearch(label: String, without: List<String>, onPick: (String) -> Unit) {
    var search by rememberSaveable { mutableStateOf("") }
    OutlinedTextField(search, { search = it }, Modifier.fillMaxWidth(), singleLine = true,
        label = { Text(label) }, placeholder = { Text("Name or code") })
    Column {
        val found = Regions.search(search) - without.toSet()
        found.take(SHOWN).forEach { code ->
            Row(
                Modifier.fillMaxWidth().heightIn(min = 48.dp).clickable(role = Role.Button) {
                    onPick(code)
                    search = ""
                },
                verticalAlignment = Alignment.CenterVertically,
            ) { Text(Regions.label(code)) }
        }
        if (found.size > SHOWN) Hint("Type more to see fewer countries.")
        if (search.isNotBlank() && found.isEmpty()) Hint("No other country found.")
    }
}

@Composable
private fun ChosenRegion(code: String, isMain: Boolean, only: Boolean, onMain: () -> Unit, onRemove: () -> Unit) {
    val label = Regions.label(code)
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (only) Text(label, Modifier.weight(1f))
        else Row(
            Modifier.weight(1f).heightIn(min = 48.dp).selectable(isMain, role = Role.RadioButton, onClick = onMain),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            RadioButton(isMain, onClick = null)
            Text(if (isMain) "$label (main)" else label)
        }
        IconButton(onClick = onRemove) { Icon(Icons.Filled.Close, "Remove $label") }
    }
}
