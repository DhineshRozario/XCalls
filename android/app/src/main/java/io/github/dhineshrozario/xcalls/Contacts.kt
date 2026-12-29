package io.github.dhineshrozario.xcalls

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract.CommonDataKinds.Phone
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

    fun check(context: Context, number: String): ContactCheck {
        if (needed(context)) return ContactCheck.NO_ACCESS
        if (!allowed(context)) return ContactCheck.NOT_SAVED
        return runCatching {
            val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(uri, arrayOf(PhoneLookup.STARRED), null, null, null)!!.use {
                var found = ContactCheck.NOT_SAVED
                // Several contacts can share a number. One star is enough.
                while (it.moveToNext()) {
                    if (it.getInt(0) != 0) return ContactCheck.FAVOURITE
                    found = ContactCheck.SAVED
                }
                found
            }
        }.getOrDefault(ContactCheck.FAILED)
    }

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
