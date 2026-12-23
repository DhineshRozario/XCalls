package com.example.callblocker

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.role.RoleManager
import android.os.Bundle
import android.view.View
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {
    private lateinit var store: RuleStore
    private lateinit var adapter: ArrayAdapter<String>
    private val rules = mutableListOf<Rule>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = RuleStore(this)
        rules += store.load()

        val cc = field("Default country code").apply { setText(store.countryCode) }
        val type = Spinner(this).apply {
            adapter = ArrayAdapter(context, android.R.layout.simple_spinner_dropdown_item,
                listOf("Fixed number", "Range", "Regex"))
        }
        val value = field("Number")
        val end = field("End of range").apply { visibility = View.GONE }
        type.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
            override fun onItemSelected(p: AdapterView<*>?, v: View?, pos: Int, id: Long) {
                value.hint = listOf("Number", "Start of range", "Regex, e.g. \\+44845\\d+")[pos]
                end.visibility = if (pos == 1) View.VISIBLE else View.GONE
            }
            override fun onNothingSelected(p: AdapterView<*>?) {}
        }

        val test = field("Test a number")
        val result = TextView(this)
        adapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf<String>())
        val list = ListView(this).apply {
            adapter = this@MainActivity.adapter
            setOnItemLongClickListener { _, _, pos, _ -> confirmDelete(pos); true }
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            fitsSystemWindows = true
            setPadding(32, 32, 32, 32)
            addView(button("Enable call blocking") { requestRole() })
            addView(cc); addView(type); addView(value); addView(end)
            addView(button("Add rule") {
                store.countryCode = cc.text.toString().filter { it.isDigit() }.ifEmpty { "44" }
                val rule = Rule(RuleType.entries[type.selectedItemPosition],
                    value.text.toString().trim(), end.text.toString().trim())
                val error = Matcher.validate(rule, store.countryCode)
                if (error != null) toast(error) else {
                    rules += rule; persist(); value.text.clear(); end.text.clear()
                }
            })
            addView(test)
            addView(button("Test") {
                result.text = if (Matcher.isBlocked(rules, test.text.toString(), store.countryCode))
                    "Blocked" else "Allowed"
            })
            addView(result)
            addView(TextView(context).apply { text = "Rules (long press to delete)" })
            addView(list, LinearLayout.LayoutParams(-1, 0, 1f))
        }
        setContentView(root)
        refresh()
    }

    private fun field(label: String) = EditText(this).apply { hint = label; setSingleLine() }

    private fun button(label: String, action: () -> Unit) =
        Button(this).apply { text = label; setOnClickListener { action() } }

    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_LONG).show()

    private fun persist() { store.save(rules); refresh() }

    private fun refresh() {
        adapter.clear()
        adapter.addAll(rules.map {
            if (it.type == RuleType.RANGE) "Range: ${it.value} to ${it.end}"
            else "${it.type.name.lowercase().replaceFirstChar(Char::uppercase)}: ${it.value}"
        })
    }

    private fun confirmDelete(pos: Int) {
        AlertDialog.Builder(this).setMessage("Delete this rule?")
            .setPositiveButton("Delete") { _, _ -> rules.removeAt(pos); persist() }
            .setNegativeButton("Cancel", null).show()
    }

    private fun requestRole() {
        val roles = getSystemService(RoleManager::class.java)
        if (roles.isRoleHeld(RoleManager.ROLE_CALL_SCREENING)) {
            requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), 2)
            toast("Call blocking is enabled")
        } else {
            @Suppress("DEPRECATION")
            startActivityForResult(roles.createRequestRoleIntent(RoleManager.ROLE_CALL_SCREENING), 1)
        }
    }

    @Deprecated("Framework Activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: android.content.Intent?) {
        if (requestCode == 1 && resultCode == RESULT_OK) {
            requestPermissions(arrayOf(Manifest.permission.READ_CONTACTS), 2)
        }
    }
}
