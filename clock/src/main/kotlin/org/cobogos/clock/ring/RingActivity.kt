package org.cobogos.clock.ring

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import java.time.LocalTime
import kotlinx.coroutines.delay
import org.cobogos.brise.Answer
import org.cobogos.brise.Brise
import org.cobogos.brise.PhoneTheme
import org.cobogos.brise.SystemBars
import org.cobogos.brise.TakeOver
import org.cobogos.brise.pageBottom
import org.cobogos.brise.pageTop
import org.cobogos.clock.ClockModel
import org.cobogos.clock.R
import org.cobogos.clock.Sounding
import org.cobogos.clock.clock
import org.cobogos.clock.ui.spell

/** An alarm that sounds takes the whole screen, over the lock screen too. Back does not leave it. */
class RingActivity : ComponentActivity() {
    private var what by mutableStateOf<Sounding>(Sounding.Timer)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        enableEdgeToEdge()
        window.isNavigationBarContrastEnforced = false
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) { override fun handleOnBackPressed() = Unit })
        what = intent.sounding()
        setContent {
            PhoneTheme {
                SystemBars(dark = false)
                val sounding by RingService.sounding.collectAsState()
                // Answered from the notification, or by itself.
                LaunchedEffect(sounding) { if (sounding == null) finish() }
                RingScreen(what, label(clock, what)) { action ->
                    startService(RingService.answer(this, what, action))
                    finish()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        what = intent.sounding()
    }

    private fun label(model: ClockModel, what: Sounding): String = (what as? Sounding.Alarm)?.let { model.state.value.alarm(it.id)?.label }.orEmpty()

    companion object {
        fun intent(context: Context, what: Sounding): Intent =
            Intent(context, RingActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_NO_USER_ACTION).putSounding(what)
    }
}

@Composable
fun RingScreen(what: Sounding, label: String = "", at: LocalTime? = null, onAnswer: (String) -> Unit) {
    val context = LocalContext.current
    var time by remember { mutableStateOf(at ?: LocalTime.now()) }
    if (at == null) LaunchedEffect(Unit) {
        while (true) {
            // Only the minute is shown.
            delay(60_000 - time.toNanoOfDay() / 1_000_000 % 60_000)
            time = LocalTime.now()
        }
    }
    val alarm = what is Sounding.Alarm
    TakeOver(
        title = label.ifEmpty { stringResource(if (alarm) R.string.alarm else R.string.timer) },
        line = if (alarm) context.spell(time.hour, time.minute) else "0:00",
        top = pageTop(),
        bottom = pageBottom() + Brise.tokens.space5,
    ) {
        Answer(stringResource(R.string.stop), { onAnswer(RingService.STOP) })
        Answer(stringResource(if (alarm) R.string.snooze else R.string.one_more_minute), { onAnswer(RingService.LATER) }, plain = true)
    }
}
