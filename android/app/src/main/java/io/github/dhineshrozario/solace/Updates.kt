package io.github.dhineshrozario.solace

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.google.android.play.core.appupdate.AppUpdateManagerFactory
import com.google.android.play.core.install.model.UpdateAvailability

/** Asks the Play Store app whether a newer version exists. Solace itself has no internet access. */
object Updates {
    /** [onResult] gets null if Google Play could not answer, e.g. the app was not installed from it. */
    fun check(context: Context, onResult: (Boolean?) -> Unit) {
        runCatching {
            AppUpdateManagerFactory.create(context.applicationContext).appUpdateInfo
                .addOnSuccessListener { onResult(it.updateAvailability() == UpdateAvailability.UPDATE_AVAILABLE) }
                .addOnFailureListener { onResult(null) }
        }.onFailure { onResult(null) }
    }

    fun openStorePage(context: Context) {
        val page = Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
        // Fall back to any app that can open the page if the Play Store app is missing.
        runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, page).setPackage("com.android.vending")) }
            .recoverCatching { context.startActivity(Intent(Intent.ACTION_VIEW, page)) }
    }
}
