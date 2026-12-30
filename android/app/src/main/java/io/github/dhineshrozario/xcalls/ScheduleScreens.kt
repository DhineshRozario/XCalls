@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.dhineshrozario.xcalls

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private val WORK_DAYS = DayOfWeek.entries.take(5).toSet()

/** Offered in the form of a new schedule. All of it can be changed there. */
private val IDEAS = listOf(
    Schedule(0, "Night", DayOfWeek.entries.toSet(), Hours(22 * 60, 9 * 60)),
    Schedule(0, "Work", WORK_DAYS, Hours(9 * 60, 17 * 60)),
    Schedule(0, "Weekend", setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)),
)

internal fun name(day: DayOfWeek, style: TextStyle = TextStyle.SHORT) = day.getDisplayName(style, Locale.getDefault())

private fun daysText(days: Set<DayOfWeek>, weekStart: DayOfWeek) = when (days) {
    DayOfWeek.entries.toSet() -> "Every day"
    WORK_DAYS -> "${name(DayOfWeek.MONDAY)}–${name(DayOfWeek.FRIDAY)}"
    else -> Week.days(weekStart).filter { it in days }.joinToString { name(it) }
}

@Composable
private fun scheduleText(schedule: Schedule, weekStart: DayOfWeek) =
    "${daysText(schedule.days, weekStart)} · ${schedule.hours?.let { hoursText(it) } ?: "All day"}"

/** The names of these schedules. One that is off says so. */
internal fun scheduleNames(ids: Set<Int>, schedules: List<Schedule>) =
    schedules.filter { it.id in ids }.joinToString { it.name + if (it.active) "" else " (off)" }.ifEmpty { "Schedule deleted" }

/** Whether any of these schedules can still start. */
internal fun canWork(ids: Set<Int>, schedules: List<Schedule>) = ids.isEmpty() || schedules.any { it.id in ids && it.active }

@Composable
internal fun ScheduleCard(schedule: Schedule, weekStart: DayOfWeek, onEdit: () -> Unit, onDelete: () -> Unit,
                          onActive: (Boolean) -> Unit) =
    Card(colors = CardDefaults.cardColors(MaterialTheme.colorScheme.surfaceContainerLow)) {
        ListItem(
            modifier = Modifier.clickable(onClickLabel = "Edit schedule", onClick = onEdit),
            headlineContent = {
                Text(schedule.name, fontWeight = FontWeight.Medium,
                    color = if (schedule.active) Color.Unspecified else MaterialTheme.colorScheme.onSurfaceVariant,
                    textDecoration = if (schedule.active) null else TextDecoration.LineThrough)
            },
            supportingContent = { Text(scheduleText(schedule, weekStart) + if (schedule.active) "" else " · Off") },
            trailingContent = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(schedule.active, onActive, Modifier.semantics { contentDescription = "Use schedule ${schedule.name}" })
                    IconButton(onClick = onDelete) { Icon(Icons.Filled.Delete, "Delete schedule ${schedule.name}") }
                }
            },
        )
    }

/** Picks days, one or several. */
@Composable
internal fun DayChips(chosen: Collection<DayOfWeek>, weekStart: DayOfWeek, onPick: (DayOfWeek) -> Unit) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Week.days(weekStart).forEach { day ->
            FilterChip(day in chosen, { onPick(day) }, { Text(name(day)) },
                Modifier.semantics { contentDescription = name(day, TextStyle.FULL) })
        }
    }

@Composable
internal fun ScheduleSheet(old: Schedule?, settings: AppSettings, onDismiss: () -> Unit, onSave: (Schedule) -> Unit) {
    val schedules = settings.schedules
    val start = old ?: IDEAS.first()
    var name by rememberSaveable { mutableStateOf(old?.name.orEmpty()) }
    var days by rememberSaveable { mutableStateOf(start.days.toList()) }
    var timed by rememberSaveable { mutableStateOf(start.hours != null) }
    var from by rememberSaveable { mutableIntStateOf((start.hours ?: IDEAS.first().hours!!).from) }
    var to by rememberSaveable { mutableIntStateOf((start.hours ?: IDEAS.first().hours!!).to) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val schedule = Schedule(old?.id ?: 0, name.trim(), days.toSet(), if (timed) Hours(from, to) else null, old?.active ?: true)
    val error = Schedule.validate(schedule, schedules.filter { it.id != old?.id })

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).imePadding().padding(24.dp, 0.dp, 24.dp, 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(if (old == null) "New schedule" else "Edit schedule", style = MaterialTheme.typography.titleLarge)
            val ideas = IDEAS.filter { idea -> schedules.none { it.name.equals(idea.name, ignoreCase = true) } }
            if (old == null && ideas.isNotEmpty()) {
                Hint("Start with one of these, or make your own:")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ideas.forEach { idea ->
                        AssistChip({
                            name = idea.name
                            days = idea.days.toList()
                            timed = idea.hours != null
                            idea.hours?.let { from = it.from; to = it.to }
                        }, { Text(idea.name) })
                    }
                }
            }
            OutlinedTextField(name, { name = it.take(30) }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Name") })
            Text("Days", style = MaterialTheme.typography.titleSmall)
            DayChips(days, Week.start(settings.weekStart)) { days = if (it in days) days - it else days + it }
            Text("Hours", style = MaterialTheme.typography.titleSmall)
            HoursChoice(timed, from, to, onTimed = { timed = it }, onFrom = { from = it }, onTo = { to = it })
            Hint((if (timed && to < from) "Ends the next morning. The night belongs to the day it starts. " else "") +
                "Uses this phone's clock, also when you travel.")
            if (tried && error != null) Text(error, Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                color = MaterialTheme.colorScheme.error)
            Button(onClick = {
                // Any number that is not used yet. A deleted schedule can come back with Undo, so never count up from the others.
                if (error == null) onSave(if (old == null) schedule.copy(id = (1..Int.MAX_VALUE).random()) else schedule) else tried = true
            }, Modifier.fillMaxWidth()) { Text("Save schedule") }
        }
    }
}

/** When something works. */
internal enum class Times(val label: String) { ALWAYS("All day"), SCHEDULE("Schedule"), HOURS("Certain hours") }

/** Not a row of equal buttons: three of these texts do not fit on a small phone. */
@Composable
internal fun TimesChoice(value: Times, choices: List<Times>, onPick: (Times) -> Unit) {
    Text("When it works", style = MaterialTheme.typography.titleSmall)
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        choices.forEach { FilterChip(value == it, { onPick(it) }, { Text(it.label) }) }
    }
}

/** Picks one or more schedules, or makes a new one, which is then picked too. */
@Composable
internal fun SchedulePicker(chosen: List<Int>, settings: AppSettings, onSettings: (AppSettings) -> Unit, otherwise: String,
                            onChosen: (List<Int>) -> Unit) {
    var adding by rememberSaveable { mutableStateOf(false) }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        settings.schedules.forEach { schedule ->
            FilterChip(schedule.id in chosen, { onChosen(if (schedule.id in chosen) chosen - schedule.id else chosen + schedule.id) },
                { Text(schedule.name) })
        }
        AssistChip({ adding = true }, { Text("New schedule") }, leadingIcon = { Icon(Icons.Filled.Add, null) })
    }
    settings.schedules.filter { it.id in chosen }.forEach {
        Hint("${it.name}: ${scheduleText(it, Week.start(settings.weekStart))}" + if (it.active) "" else ". It is off, so it does nothing now.")
    }
    Hint(otherwise)
    if (adding) ScheduleSheet(null, settings, onDismiss = { adding = false }) {
        onSettings(settings.copy(schedules = settings.schedules + it))
        onChosen(chosen + it.id)
        adding = false
    }
}
