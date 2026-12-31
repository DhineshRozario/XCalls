package io.github.dhineshrozario.xcalls

/** Where Solace opens from a long press on its icon, or from a button of the widget. The actions are in res/xml/shortcuts.xml. */
enum class Start(val tab: Int) {
    ADD_RULE(0), ADD_EXCEPTION(1), ACTIVITY(2), TEST_NUMBER(3),

    /** Only from a widget. Launchers show at most four shortcuts. */
    SETTINGS(3);

    val action get() = "io.github.dhineshrozario.xcalls.$name"

    companion object {
        /** Null for an ordinary start. */
        fun of(action: String?) = entries.find { it.action == action }
    }
}
