package org.cobogos.phone.call

import android.app.NotificationManager
import android.content.pm.ServiceInfo
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.telecom.Call as Line
import android.telecom.CallAudioState
import android.telecom.InCallService
import android.telecom.TelecomManager
import android.telecom.VideoProfile
import java.time.Instant
import org.cobogos.phone.Call
import org.cobogos.phone.Exchange
import org.cobogos.phone.Stage
import org.cobogos.phone.numberSpeller
import org.cobogos.phone.phone

/** How long the tone of a key sounds on the other side, in milliseconds. */
private const val TONE_LENGTH = 150L

/** Android binds to it while there is a call. It tells the model what Android says, and Android what the model asks. */
class CallService : InCallService(), Exchange {
    private val calls = mutableMapOf<Int, Line>()
    private val spell by lazy { numberSpeller() }
    private var next = 1
    private val main = Handler(Looper.getMainLooper())
    private val near by lazy { getSystemService(PowerManager::class.java).newWakeLock(PowerManager.PROXIMITY_SCREEN_OFF_WAKE_LOCK, "phone:near") }
    private var shown: Pair<Int, Stage>? = null

    private val changes = object : Line.Callback() {
        override fun onStateChanged(call: Line, state: Int) = tell(call)
        override fun onDetailsChanged(call: Line, details: Line.Details) = tell(call)
        override fun onParentChanged(call: Line, parent: Line?) = tell(call)
    }

    override fun onCallAdded(call: Line) {
        phone.calls.exchange = this
        calls[next++] = call
        call.registerCallback(changes)
        tell(call)
        // One that arrives is shown by its notification, which takes the screen only when the phone is not in use.
        if (call.details.state != Line.STATE_RINGING) startActivity(CallActivity.intent(this))
    }

    override fun onCallRemoved(call: Line) {
        call.unregisterCallback(changes)
        val id = calls.entries.find { it.value == call }?.key ?: return
        calls -= id
        phone.calls.remove(id)
        follow()
    }

    override fun onDestroy() {
        calls.values.forEach { it.unregisterCallback(changes) }
        calls.keys.toList().forEach(phone.calls::remove)
        calls.clear()
        if (near.isHeld) near.release()
        if (phone.calls.exchange === this) phone.calls.exchange = null
        super.onDestroy()
    }

    @Deprecated("Android 14 has another, which Android 12 does not.")
    override fun onCallAudioStateChanged(state: CallAudioState) {
        phone.calls.sound(state.isMuted, state.route == CallAudioState.ROUTE_SPEAKER)
        follow()
    }

    override fun onBringToForeground(showDialpad: Boolean) = startActivity(CallActivity.intent(this))

    private fun tell(call: Line) {
        val id = calls.entries.find { it.value == call }?.key ?: return
        // The calls of a conference are shown by the conference.
        if (call.parent != null) phone.calls.remove(id) else phone.calls.put(call.read(id))
        follow()
    }

    private fun Line.read(id: Int): Call {
        val about = details
        val stage = when (about.state) {
            Line.STATE_RINGING, Line.STATE_SIMULATED_RINGING -> Stage.Incoming
            Line.STATE_SELECT_PHONE_ACCOUNT -> Stage.Choosing
            Line.STATE_ACTIVE -> Stage.Active
            Line.STATE_HOLDING -> Stage.Held
            Line.STATE_DISCONNECTING, Line.STATE_DISCONNECTED -> Stage.Over
            else -> Stage.Dialing
        }
        val visible = about.handlePresentation == TelecomManager.PRESENTATION_ALLOWED
        return Call(
            id,
            if (visible) about.handle?.schemeSpecificPart?.let(spell).orEmpty() else "",
            if (visible) about.contactDisplayName ?: about.callerDisplayName?.takeIf(String::isNotBlank) else null,
            stage,
            about.connectTimeMillis.takeIf { it > 0 }?.let(Instant::ofEpochMilli),
            about.can(Line.Details.CAPABILITY_HOLD),
            if (stage == Stage.Choosing) lines() else emptyList(),
            about.disconnectCause?.description?.toString()?.takeIf { stage == Stage.Over && it.isNotBlank() },
        )
    }

    private fun lines() = getSystemService(TelecomManager::class.java).run {
        callCapablePhoneAccounts.map { org.cobogos.phone.Line(it.id, getPhoneAccount(it)?.label?.toString() ?: it.id) }
    }

    /** What goes with the calls: the notification, and the screen that turns off at the ear. */
    private fun follow() {
        val all = phone.calls.calls.value
        val front = all.front?.takeIf { it.stage != Stage.Over }
        val atEar = front != null && front.stage != Stage.Incoming && front.stage != Stage.Choosing && callAudioState?.route == CallAudioState.ROUTE_EARPIECE
        if (atEar && !near.isHeld) near.acquire()
        if (!atEar && near.isHeld) near.release(PowerManager.RELEASE_FLAG_WAIT_FOR_NO_PROXIMITY)
        val now = front?.let { it.id to it.stage }
        if (now == shown) return
        shown = now
        if (front == null) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            getSystemService(NotificationManager::class.java).cancel(Notices.CALL)
        } else {
            startForeground(Notices.CALL, Notices.call(this, front), ServiceInfo.FOREGROUND_SERVICE_TYPE_PHONE_CALL)
        }
    }

    override fun answer(id: Int) { calls[id]?.answer(VideoProfile.STATE_AUDIO_ONLY) }
    override fun decline(id: Int) { calls[id]?.reject(false, null) }
    override fun hangUp(id: Int) { calls[id]?.disconnect() }
    override fun hold(id: Int, on: Boolean) { calls[id]?.run { if (on) hold() else unhold() } }
    override fun mute(on: Boolean) = setMuted(on)

    override fun choose(id: Int, line: String) {
        val account = getSystemService(TelecomManager::class.java).callCapablePhoneAccounts.find { it.id == line } ?: return
        calls[id]?.phoneAccountSelected(account, false)
    }

    @Suppress("DEPRECATION")
    override fun speaker(on: Boolean) {
        val ear = if ((callAudioState?.supportedRouteMask ?: 0) and CallAudioState.ROUTE_BLUETOOTH != 0) CallAudioState.ROUTE_BLUETOOTH else CallAudioState.ROUTE_WIRED_OR_EARPIECE
        setAudioRoute(if (on) CallAudioState.ROUTE_SPEAKER else ear)
    }

    override fun tone(id: Int, key: Char) {
        val call = calls[id] ?: return
        call.playDtmfTone(key)
        main.postDelayed({ call.stopDtmfTone() }, TONE_LENGTH)
    }
}
