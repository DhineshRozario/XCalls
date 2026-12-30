@file:OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)

package io.github.dhineshrozario.solace

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/** For example "22:00–09:00", or "10:00 PM–9:00 AM" if the phone shows times that way. */
@Composable
internal fun hoursText(hours: Hours) = "${timeText(hours.from)}–\u2060${timeText(hours.to)}" // no line break after the dash

@Composable
private fun timeText(minute: Int): String {
    val pattern = if (DateFormat.is24HourFormat(LocalContext.current)) "HH:mm" else "h:mm\u00A0a" // no line break before AM
    return LocalTime.of(minute / 60, minute % 60).format(DateTimeFormatter.ofPattern(pattern))
}

/** Whether a rule works all day or only between two times. */
@Composable
internal fun HoursChoice(timed: Boolean, from: Int, to: Int, onTimed: (Boolean) -> Unit, onFrom: (Int) -> Unit, onTo: (Int) -> Unit) {
    /** Which time is being changed: true for the first one. */
    var changing by rememberSaveable { mutableStateOf<Boolean?>(null) }
    Text("When it works", style = MaterialTheme.typography.titleSmall)
    SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
        listOf("All day", "Certain hours").forEachIndexed { i, label ->
            SegmentedButton(timed == (i == 1), { onTimed(i == 1) }, SegmentedButtonDefaults.itemShape(i, 2)) { Text(label) }
        }
    }
    if (timed) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ changing = true }, Modifier.weight(1f)) { Text("From ${timeText(from)}") }
            OutlinedButton({ changing = false }, Modifier.weight(1f)) { Text("To ${timeText(to)}") }
        }
        Hint((if (to < from) "Ends the next day. " else "") + "Uses this phone's clock, also when you travel. Outside these hours the rule does nothing.")
    }
    changing?.let { first ->
        TimeDialog(if (first) "From" else "To", if (first) from else to, onDismiss = { changing = null }) {
            if (first) onFrom(it) else onTo(it)
            changing = null
        }
    }
}

@Composable
private fun TimeDialog(title: String, minute: Int, onDismiss: () -> Unit, onSave: (Int) -> Unit) {
    val time = rememberTimePickerState(minute / 60, minute % 60, DateFormat.is24HourFormat(LocalContext.current))
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        // Not TimeInput: typing another hour there turns PM into AM.
        text = { TimePicker(time, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { TextButton({ onSave(time.hour * 60 + time.minute) }) { Text("OK") } },
        dismissButton = { TextButton(onDismiss) { Text("Cancel") } },
    )
}

/** Chooses the country of a rule. The user's own regions are one tap away. */
@Composable
internal fun CountryChoice(chosen: String, regions: List<String>, onPick: (String) -> Unit) {
    if (chosen.isEmpty()) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        regions.forEach { AssistChip({ onPick(it) }, { Text(Regions.label(it)) }) }
    }
    else {
        Text(Regions.label(chosen), style = MaterialTheme.typography.titleMedium)
        Hint("Every number that begins with +$chosen." + if (chosen == regions.first())
            " This is your main region, so calls that arrive without a country code are included." else "")
    }
    CountrySearch(if (chosen.isEmpty()) "Find a country" else "Choose another country", without = listOf(chosen), onPick)
}
