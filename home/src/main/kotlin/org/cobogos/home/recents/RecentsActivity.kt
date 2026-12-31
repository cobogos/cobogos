package org.cobogos.home.recents

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import org.cobogos.home.HomeApplication
import org.cobogos.home.HomeActivity
import org.cobogos.home.ui.HomeTheme

/** The surface of multitasking. In the system image, SystemUI asks for it through the recents service. */
class RecentsActivity : ComponentActivity() {
    private val recents get() = (application as HomeApplication).recents

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val fromApp = intent.getBooleanExtra(FROM_APP, false)
        setContent {
            HomeTheme {
                val tasks by recents.tasks.collectAsState(emptyList())
                RecentsScreen(
                    tasks,
                    fromApp,
                    recents.canSplit,
                    onOpen = { recents.open(it); finish() },
                    onClose = recents::close,
                    onCloseAll = { recents.closeAll(); goHome() },
                    onInfo = { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", it.app.id.packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) },
                    onSplit = { recents.split(it); finish() },
                    onLeave = ::goHome,
                )
            }
        }
    }

    private fun goHome() {
        startActivity(Intent(this, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        finish()
    }

    companion object {
        /** Whether an app was on screen, and not Home. */
        const val FROM_APP = "fromApp"
    }
}
