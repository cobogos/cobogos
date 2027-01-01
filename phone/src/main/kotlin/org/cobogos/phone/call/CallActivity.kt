package org.cobogos.phone.call

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import org.cobogos.brise.PhoneTheme
import org.cobogos.brise.SystemBars
import org.cobogos.phone.Calls
import org.cobogos.phone.PhoneActivity
import org.cobogos.phone.Stage
import org.cobogos.phone.phone
import org.cobogos.phone.ui.CallScreen

/** How long the end of a call stays in sight, in milliseconds, and how long when Android says why it ended. */
private const val ENDED = 1000L
private const val ENDED_WITH_REASON = 3000L

/** The screen of a call, over the lock screen too. Leaving it does not end the call. */
class CallActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        answerIfAsked(intent)
        setContent {
            PhoneTheme {
                SystemBars(dark = false)
                val calls by phone.calls.calls.collectAsState()
                var last by remember { mutableStateOf(calls) }
                LaunchedEffect(calls) {
                    if (calls.front != null) { last = calls; return@LaunchedEffect }
                    last = Calls(listOfNotNull(last.front?.copy(stage = Stage.Over)))
                    if (last.front != null) delay(if (last.front?.why == null) ENDED else ENDED_WITH_REASON)
                    finishAndRemoveTask()
                }
                CallScreen(if (calls.front != null) calls else last, phone.calls) { startActivity(Intent(this, PhoneActivity::class.java).setAction(Intent.ACTION_DIAL)) }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        phone.calls.inSight = true
    }

    override fun onStop() {
        super.onStop()
        phone.calls.inSight = false
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        answerIfAsked(intent)
    }

    private fun answerIfAsked(intent: Intent) {
        if (!intent.getBooleanExtra(ANSWER, false)) return
        intent.removeExtra(ANSWER)
        phone.calls.answer()
    }

    companion object {
        private const val ANSWER = "answer"
        fun intent(context: Context, answer: Boolean = false): Intent =
            Intent(context, CallActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION).putExtra(ANSWER, answer)
    }
}
