package io.github.dhineshrozario.xcalls

/** Where Solace opens from a long press on its icon. The actions are in res/xml/shortcuts.xml. */
enum class Start(val tab: Int) {
    ADD_RULE(0), ADD_EXCEPTION(1), ACTIVITY(2), TEST_NUMBER(3);

    companion object {
        /** Null for an ordinary start. */
        fun of(action: String?) = entries.find { "io.github.dhineshrozario.xcalls.${it.name}" == action }
    }
}
