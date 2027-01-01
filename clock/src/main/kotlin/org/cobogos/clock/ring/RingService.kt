package org.cobogos.clock.ring

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.util.Log
import java.time.LocalTime
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.cobogos.clock.R
import org.cobogos.clock.SOUNDS_FOR_MINUTES
import org.cobogos.clock.Sounding
import org.cobogos.clock.clock
import org.cobogos.clock.ui.spell

/**
 * Sounds and shakes until someone answers, or until [SOUNDS_FOR_MINUTES] have passed. When two things are
 * due, [org.cobogos.clock.ClockModel.due] says which one sounds.
 */
class RingService : Service() {
    private val later = Handler(Looper.getMainLooper())
    private var player: MediaPlayer? = null
    private var awake: PowerManager.WakeLock? = null
    private val scope = MainScope()

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        // What sounds may also be answered in the app: the timer canceled, the alarm turned off.
        scope.launch { clock.state.collect { if (now.value?.let(clock::sounds) == false) quiet() } }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val what = intent?.sounding()
        when {
            what == null -> stopSelf()
            intent.action == RING -> ring(what)
            // An answer from a notification that is no longer the one sounding changes nothing.
            what != now.value -> if (now.value == null) stopSelf()
            intent.action == LATER -> { clock.later(what); quiet() }
            else -> { clock.stop(what); quiet() }
        }
        return START_NOT_STICKY
    }

    private fun ring(due: Sounding) {
        val before = now.value
        val what = clock.due(due, before)
        val alarm = (what as? Sounding.Alarm)?.let { clock.state.value.alarm(it.id) }
        val title = if (what is Sounding.Timer) getString(R.string.timer) else alarm?.label?.ifEmpty { null } ?: getString(R.string.alarm)
        val line = if (what is Sounding.Timer) getString(R.string.time_is_up) else LocalTime.now().let { spell(alarm?.hour ?: it.hour, alarm?.minute ?: it.minute) }
        // Android gives a service a few seconds to show this, even when there is nothing to sound.
        val notice = Notices.sounding(this, what, title, line)
        if (Build.VERSION.SDK_INT >= 34) startForeground(Notices.SOUNDING, notice, ServiceInfo.FOREGROUND_SERVICE_TYPE_SYSTEM_EXEMPTED) else startForeground(Notices.SOUNDING, notice)
        if (!clock.sounds(what)) return quiet()
        // It goes on as it was, and its ten minutes are still counted from when it began.
        if (what == before) return
        now.value = what
        hush()
        awake = getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "cobogos:ring").apply { acquire(SOUNDS_FOR_MINUTES * 60_000) }
        play(alarm?.sound)
        val rhythm = VibrationEffect.createWaveform(longArrayOf(500, 500), 0)
        val vibrator = getSystemService(Vibrator::class.java)
        if (Build.VERSION.SDK_INT >= 33) vibrator.vibrate(rhythm, VibrationAttributes.createForUsage(VibrationAttributes.USAGE_ALARM))
        else @Suppress("DEPRECATION") vibrator.vibrate(rhythm, ALARM_SOUND)
        later.postDelayed({
            clock.stop(what)
            if (alarm != null) Notices.missed(this, alarm)
            quiet()
        }, SOUNDS_FOR_MINUTES * 60_000)
    }

    /** The sound of the alarm, then the one of the phone, then any the phone has: silence is never by accident. */
    private fun play(sound: String?) {
        if (sound == "") return
        val choices = listOfNotNull(sound?.let(Uri::parse)) + listOf(RingtoneManager.TYPE_ALARM, RingtoneManager.TYPE_RINGTONE, RingtoneManager.TYPE_NOTIFICATION).mapNotNull(RingtoneManager::getDefaultUri)
        player = choices.firstNotNullOfOrNull { address ->
            val player = MediaPlayer()
            try {
                player.setAudioAttributes(ALARM_SOUND)
                player.setDataSource(this, address)
                player.isLooping = true
                player.prepare()
                player.start()
                player
            } catch (problem: Exception) {
                // The file may be gone, or locked before the phone is first opened.
                Log.w("Clock", "could not play $address", problem)
                player.release()
                null
            }
        }
    }

    private fun hush() {
        later.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        getSystemService(Vibrator::class.java).cancel()
        awake?.takeIf { it.isHeld }?.release()
        awake = null
    }

    private fun quiet() {
        hush()
        now.value = null
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java).cancel(Notices.SOUNDING)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        hush()
        now.value = null
        super.onDestroy()
    }

    companion object {
        const val RING = "org.cobogos.clock.RING"
        const val STOP = "org.cobogos.clock.STOP"
        const val LATER = "org.cobogos.clock.LATER"
        private val ALARM_SOUND = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build()

        private val now = MutableStateFlow<Sounding?>(null)
        /** What is sounding, which the screen follows. */
        val sounding: StateFlow<Sounding?> = now

        fun answer(context: Context, what: Sounding, action: String): Intent = Intent(context, RingService::class.java).setAction(action).putSounding(what)
    }
}
