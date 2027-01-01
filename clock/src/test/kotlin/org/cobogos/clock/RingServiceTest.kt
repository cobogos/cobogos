package org.cobogos.clock

import android.app.Notification
import android.content.Intent
import org.cobogos.clock.ring.RingService
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowLooper

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class RingServiceTest {
    private val app = RuntimeEnvironment.getApplication() as ClockApplication
    private val service: ServiceController<RingService> = Robolectric.buildService(RingService::class.java).create()
    private val ring = Intent(app, RingService::class.java).setAction(RingService.RING)

    @After fun end() { service.destroy() }

    private fun timerEnds() {
        app.model.startTimer(1_000)
        ShadowLooper.idleMainLooper(1, java.util.concurrent.TimeUnit.SECONDS)
        service.withIntent(ring).startCommand(0, 1)
    }

    @Test fun `canceling the timer in the app ends the sound`() {
        timerEnds()
        assertEquals(Sounding.Timer, RingService.sounding.value)
        app.model.cancelTimer()
        ShadowLooper.idleMainLooper()
        assertNull(RingService.sounding.value)
    }

    @Test fun `a timer that ends does not silence an alarm`() {
        app.model.save(Alarm(7, 9, 0))
        service.withIntent(Intent(ring).putExtra("alarm", 7)).startCommand(0, 1)
        timerEnds()
        assertEquals(Sounding.Alarm(7), RingService.sounding.value)
        assertEquals("Alarm", shadowOf(service.get()).lastForegroundNotification.extras.getString(Notification.EXTRA_TITLE))
    }
}
