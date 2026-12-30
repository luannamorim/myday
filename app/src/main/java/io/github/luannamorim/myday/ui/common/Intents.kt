package io.github.luannamorim.myday.ui.common

import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.widget.Toast
import androidx.core.net.toUri
import io.github.luannamorim.myday.R

/** Opens an activity's link in the browser or in the app that handles it. */
fun openLink(context: Context, link: String) {
    // Any failure (no app, or an app that refuses the call) gets the same answer: the link can't be opened.
    runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, link.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
        .onFailure { Toast.makeText(context, R.string.link_no_app, Toast.LENGTH_SHORT).show() }
}

/** The app's page in the system's notification settings. */
fun openNotificationSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}
