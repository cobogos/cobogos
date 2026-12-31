package org.cobogos.home.recents

import android.app.Service
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import com.android.systemui.shared.recents.ILauncherProxy
import com.android.wm.shell.splitscreen.ISplitScreen
import org.cobogos.home.HomeActivity
import org.cobogos.home.HomeApplication
import org.cobogos.home.system.isUnlocked
import org.cobogos.home.system.whenUnlocked

/**
 * Where SystemUI connects to the launcher: the multitasking button arrives here. SystemUI looks for it
 * in the package named by the platform's config_recentsComponentName, which the image sets to Home.
 */
class RecentsService : Service() {
    private val main = Handler(Looper.getMainLooper())

    private val proxy = object : ILauncherProxy.Stub() {
        override fun onInitialize(params: Bundle) {
            val splitter = ISplitScreen.Stub.asInterface(params.getBinder(ISplitScreen.DESCRIPTOR))
            main.post { whenUnlocked { ((application as HomeApplication).recents as? PlatformTasks)?.splitter = splitter } }
        }
        override fun onOverviewToggle() { main.post { RecentsActivity.onScreen?.leave() ?: show() } }
        override fun onOverviewShown(triggeredFromAltTab: Boolean) { main.post { if (RecentsActivity.onScreen == null) show() } }
        override fun onOverviewHidden(triggeredFromAltTab: Boolean, triggeredFromHomeKey: Boolean) { main.post { RecentsActivity.onScreen?.finish() } }
    }

    private fun show() {
        if (!isUnlocked) return
        startActivity(Intent(this, RecentsActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_ANIMATION).putExtra(RecentsActivity.FROM_APP, !HomeActivity.isOnScreen))
    }

    override fun onBind(intent: Intent): IBinder = proxy
}
