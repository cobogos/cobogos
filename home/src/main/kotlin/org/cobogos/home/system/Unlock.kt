package org.cobogos.home.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.UserManager

/** Whether the user's files can be read. After the phone starts they cannot, until it is unlocked once. */
val Context.isUnlocked: Boolean get() = getSystemService(UserManager::class.java).isUserUnlocked

/** Runs [action] once: now, or when the phone is first unlocked. Call it on the main thread. */
fun Context.whenUnlocked(action: () -> Unit) {
    if (isUnlocked) return action()
    val receiver = object : BroadcastReceiver() {
        var waiting = true
        override fun onReceive(context: Context, intent: Intent?) {
            if (!waiting) return
            waiting = false
            unregisterReceiver(this)
            action()
        }
    }
    registerReceiver(receiver, IntentFilter(Intent.ACTION_USER_UNLOCKED), Context.RECEIVER_NOT_EXPORTED)
    // It may have been unlocked between the question and the registration.
    if (isUnlocked) receiver.onReceive(this, null)
}
