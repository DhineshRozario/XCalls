package io.github.dhineshrozario.xcalls

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract.PhoneLookup

object Contacts {
    fun allowed(context: Context) =
        context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /**
     * Whether the number belongs to a saved contact, or null if the lookup failed.
     * Without Contacts access Android never passes calls from saved contacts to Solace, so the answer is no.
     */
    fun isSaved(context: Context, number: String): Boolean? {
        if (!allowed(context)) return false
        return runCatching {
            val uri = Uri.withAppendedPath(PhoneLookup.CONTENT_FILTER_URI, Uri.encode(number))
            context.contentResolver.query(uri, arrayOf(PhoneLookup._ID), null, null, null)?.use { it.count > 0 }
        }.getOrNull()
    }
}
