package io.github.dhineshrozario.solace

/**
 * What happens to calls from saved contacts while Solace has no Contacts access. It depends on the Android
 * version, and only the one for this phone is ever shown.
 */
enum class ContactNote(val title: String, val text: String) {
    ANDROID_10("A rule can block your contacts",
        "Android does not say which callers are saved contacts. So a rule can also block a contact, and unknown callers always ring. " +
            "Allow Contacts access to change that."),
    ANDROID_11("Your saved contacts still ring",
        "Android does not tell Solace about their calls, so a rule can't block them. To block a contact, allow Contacts access. " +
            "Then turn on Apply rules to saved contacts in Settings, or add the number as an exception set to Block.");

    companion object {
        fun of(sdk: Int) = if (sdk < 30) ANDROID_10 else ANDROID_11
    }
}
