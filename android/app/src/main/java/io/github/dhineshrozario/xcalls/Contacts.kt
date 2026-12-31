package io.github.dhineshrozario.xcalls

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract.CommonDataKinds.GroupMembership
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.Data
import android.provider.ContactsContract.Groups
import android.provider.ContactsContract.PhoneLookup
import androidx.activity.result.contract.ActivityResultContract

object Contacts {
    fun allowed(context: Context) =
        context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /**
     * Without Contacts access, Android 11 and newer never pass calls from saved contacts to Solace. Android 10
     * passes them like any other call, so there Solace needs access to recognise them.
     */
    fun needed(context: Context) = Build.VERSION.SDK_INT < Build.VERSION_CODES.R && !allowed(context)

    /** [groups] are the titles of the groups that matter. */
    fun check(context: Context, number: String, groups: Set<String>): ContactCheck {
        if (needed(context)) return ContactCheck.NO_ACCESS
        if (!allowed(context)) return ContactCheck.NOT_SAVED
        return runCatching {
            val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(uri, arrayOf(PhoneLookup._ID, PhoneLookup.STARRED), null, null, null)!!.use {
                // Several contacts can share a number. One in a group, or one with a star, is enough.
                val contacts = generateSequence { if (it.moveToNext()) it.getLong(0) to (it.getInt(1) != 0) else null }.toList()
                when {
                    contacts.isEmpty() -> ContactCheck.NOT_SAVED
                    groups.isNotEmpty() && contacts.any { (id, _) -> isInGroup(context, id, groups) } -> ContactCheck.IN_GROUP
                    contacts.any { (_, star) -> star } -> ContactCheck.FAVOURITE
                    else -> ContactCheck.SAVED
                }
            }
        }.getOrDefault(ContactCheck.FAILED)
    }

    /** The name of the saved contact with this number, or null. */
    fun name(context: Context, number: String): String? {
        if (!allowed(context) || number.none(Char::isDigit)) return null
        return runCatching {
            val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(uri, arrayOf(PhoneLookup.DISPLAY_NAME), null, null, null)!!.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull()
    }

    private fun isInGroup(context: Context, contact: Long, titles: Set<String>): Boolean {
        val groups = groupTitles(context)
        return context.contentResolver.query(Data.CONTENT_URI, arrayOf(GroupMembership.GROUP_ROW_ID),
            "${Data.CONTACT_ID} = ? AND ${Data.MIMETYPE} = ?", arrayOf(contact.toString(), GroupMembership.CONTENT_ITEM_TYPE), null)!!.use {
            generateSequence { if (it.moveToNext()) it.getLong(0) else null }.any { id -> groups[id] in titles }
        }
    }

    /** Row and title of each group. Without the ones Android fills by itself: everyone, and contacts with a star. */
    private fun groupTitles(context: Context): Map<Long, String> = context.contentResolver.query(Groups.CONTENT_URI,
        arrayOf(Groups._ID, Groups.TITLE), "${Groups.DELETED} = 0 AND ${Groups.AUTO_ADD} = 0 AND ${Groups.FAVORITES} = 0", null, null)!!.use {
        generateSequence { if (it.moveToNext()) it.getLong(0) to it.getString(1).orEmpty() else null }
            .filter { (_, title) -> title.isNotBlank() }.toMap()
    }

    /** What contact apps call groups or labels. The same title in two accounts counts as one. */
    fun groups(context: Context): List<String> =
        runCatching { groupTitles(context).values.distinct().sorted() }.getOrDefault(emptyList())

    /** Opens the phone's own contact list to choose one phone number. Solace sees only the chosen one. */
    object PickNumber : ActivityResultContract<Unit, Uri?>() {
        override fun createIntent(context: Context, input: Unit) = Intent(Intent.ACTION_PICK).setType(Phone.CONTENT_TYPE)
        override fun parseResult(resultCode: Int, intent: Intent?) = intent?.data.takeIf { resultCode == Activity.RESULT_OK }
    }

    /** The name and number behind the answer of [PickNumber], or null if Android does not let Solace read it. */
    fun picked(context: Context, uri: Uri): Pair<String, String>? = runCatching {
        context.contentResolver.query(uri, arrayOf(Phone.DISPLAY_NAME, Phone.NUMBER), null, null, null)!!.use {
            if (it.moveToFirst()) it.getString(0).orEmpty() to it.getString(1) else null
        }
    }.getOrNull()
}
