@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)

package io.github.dhineshrozario.xcalls

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * What a widget shows. The home screen opens it for one widget: on Android 10 and 11 when it is added, later from its
 * own menu. Solace's settings open it without one, for the list of all.
 */
class WidgetActivity : ComponentActivity() {
    private var widgets by mutableStateOf(emptyMap<Int, WidgetKind>())
    private var editing by mutableStateOf<Int?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val asked = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            .takeIf { it != AppWidgetManager.INVALID_APPWIDGET_ID }
        val answer = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, asked)
        // Leaving without saving. On Android 10 and 11, the home screen then does not add the widget.
        if (asked != null) setResult(RESULT_CANCELED, answer)
        widgets = StatusWidget.all(this)
        editing = asked ?: savedInstanceState?.getInt(EDITING)?.takeIf { it in widgets }
        val content = WidgetContent.read(this)
        val appearance = runCatching { RuleStore(this).settings.appearance }.getOrDefault(Appearance.PHONE)
        val manager = AppWidgetManager.getInstance(this)
        setContent {
            SolaceTheme(appearance.isDark()) {
                val id = editing
                val kind = widgets[id] ?: WidgetKind.OVERVIEW
                if (id == null) WidgetList(widgets, canAdd = manager?.isRequestPinAppWidgetSupported == true, onEdit = { editing = it }) {
                    manager?.requestPinAppWidget(ComponentName(this, StatusWidget.provider(it)), null, null)
                } else WidgetForm(kind, content, remember(id) { currentChoice(id, content) }) { choice ->
                    runCatching { RuleStore(this).run { widgets = widgets + (id to choice) } }
                        .onSuccess {
                            StatusWidget.update(this)
                            setResult(RESULT_OK, answer)
                            finish()
                        }
                        .onFailure { Toast.makeText(this, "Could not save the change", Toast.LENGTH_LONG).show() }
                }
            }
        }
    }

    /** One may have been added or removed meanwhile. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) widgets = StatusWidget.all(this)
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        editing?.let { outState.putInt(EDITING, it) }
    }

    private fun currentChoice(id: Int, content: WidgetContent) =
        (runCatching { RuleStore(this).widgets[id] }.getOrNull() ?: WidgetChoice())
            // Without the ones whose rule is gone, so that they do not count.
            .let { it.copy(buttons = WidgetButton.chosen(it.buttons, content.buttons).map(WidgetButton::key)) }

    private companion object {
        const val EDITING = "editing"
    }
}

@Composable
private fun Page(title: String, bottom: @Composable () -> Unit = {}, content: @Composable ColumnScope.() -> Unit) =
    Scaffold(topBar = { TopAppBar({ Text(title) }) }, bottomBar = bottom) { space ->
        Column(Modifier.padding(space).fillMaxWidth().verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
    }

@Composable
internal fun WidgetList(widgets: Map<Int, WidgetKind>, canAdd: Boolean, onEdit: (Int) -> Unit, onAdd: (WidgetKind) -> Unit) =
    Page("Home screen widgets") {
        Heading("Your widgets")
        if (widgets.isEmpty()) Hint("None yet.")
        else widgets.entries.forEach { (id, kind) -> Line(kind.label, "Tap to choose its buttons and look") { onEdit(id) } }
        if (canAdd) {
            Heading("Add a widget")
            WidgetKind.entries.forEach { kind -> Line(kind.label, kind.help) { onAdd(kind) } }
        } else Hint("To add one, touch and hold an empty part of your home screen, then choose Widgets.")
    }

@Composable
private fun Line(title: String, help: String, onClick: () -> Unit) = Card(Modifier.fillMaxWidth()) {
    Column(Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).padding(16.dp, 12.dp)) {
        Text(title)
        Hint(help)
    }
}

@Composable
internal fun WidgetForm(kind: WidgetKind, content: WidgetContent, start: WidgetChoice, onSave: (WidgetChoice) -> Unit) {
    var look by rememberSaveable { mutableStateOf(start.look) }
    var buttons by rememberSaveable { mutableStateOf(start.buttons) }
    val choice = WidgetChoice(buttons, look)
    Page(kind.label, bottom = {
        Button(onClick = { onSave(choice) }, Modifier.fillMaxWidth().padding(16.dp)) { Text("Save widget") }
    }) {
        val height = if (kind == WidgetKind.OVERVIEW) 200 else 80
        val width = if (kind == WidgetKind.SWITCH) 160 else 320
        // A picture of it. Its buttons do nothing here, so screen readers skip it.
        AndroidView(::FrameLayout, Modifier.widthIn(max = width.dp).fillMaxWidth().height(height.dp).align(Alignment.CenterHorizontally)
            .clearAndSetSemantics {}) { frame ->
            frame.removeAllViews()
            frame.addView(WidgetViews.of(frame.context, kind, content, choice, width, height).apply(frame.context, frame).also(::ignoreTouches))
        }
        Heading("Look")
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WidgetLook.entries.forEach { FilterChip(look == it, { look = it }, { Text(it.label) }) }
        }
        if (kind.buttons) {
            Heading("Buttons")
            Hint("Up to ${WidgetChoice.MOST}, in the order you choose them. A small widget shows the first ones.")
            Choices("Open", content.buttons.filter { it.start != null }, buttons) { buttons = it }
            Choices("Turn a schedule on or off", content.buttons.filter { it.key.startsWith("schedule:") }, buttons) { buttons = it }
            Choices("Turn a rule or exception on or off", content.buttons.filter { it.start == null && !it.key.startsWith("schedule:") }, buttons) { buttons = it }
        }
    }
}

private fun ignoreTouches(view: View) {
    view.isClickable = false
    if (view is ViewGroup) for (i in 0 until view.childCount) ignoreTouches(view.getChildAt(i))
}

@Composable
private fun Choices(title: String, offered: List<WidgetButton>, chosen: List<String>, onChange: (List<String>) -> Unit) {
    if (offered.isEmpty()) return
    Text(title, style = MaterialTheme.typography.titleSmall)
    Column {
        offered.forEach { button ->
            val on = button.key in chosen
            Row(Modifier.fillMaxWidth().toggleable(on, enabled = on || chosen.size < WidgetChoice.MOST, role = Role.Checkbox) {
                onChange(if (it) chosen + button.key else chosen - button.key)
            }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Checkbox(on, onCheckedChange = null, enabled = on || chosen.size < WidgetChoice.MOST)
                Text(button.description)
            }
        }
    }
}
