package io.github.dhineshrozario.xcalls

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract.PhoneLookup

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
            context.contentResolver.query(uri, arrayOf(PhoneLookup._ID), null, null, null)!!.use {
                if (it.count > 0) ContactCheck.SAVED else ContactCheck.NOT_SAVED
            }
        }.getOrDefault(ContactCheck.FAILED)
    }
}
