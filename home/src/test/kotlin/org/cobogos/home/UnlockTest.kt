package org.cobogos.home

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.os.Looper
import android.os.UserManager
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.cobogos.home.system.whenUnlocked
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.util.ReflectionHelpers
import org.robolectric.util.ReflectionHelpers.ClassParameter

@RunWith(RobolectricTestRunner::class)
class UnlockTest {
    private val context = RuntimeEnvironment.getApplication()
    private var ran = 0

    private fun setUnlocked(unlocked: Boolean) = shadowOf(context.getSystemService(UserManager::class.java)).setUserUnlocked(unlocked)

    private fun announce() {
        context.sendBroadcast(Intent(Intent.ACTION_USER_UNLOCKED))
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `an unlocked phone does not wait`() {
        setUnlocked(true)
        context.whenUnlocked { ran++ }
        assertEquals(1, ran)
    }

    @Test
    fun `a locked phone waits, and it runs once`() {
        setUnlocked(false)
        context.whenUnlocked { ran++ }
        assertEquals(0, ran)
        setUnlocked(true)
        announce()
        announce()
        assertEquals(1, ran)
    }

    /** SystemUI connects to Home before the first unlock, and Android ends an app that reads its files then. */
    @Test
    fun `home starts on a locked phone without reading the user's files`() {
        setUnlocked(false)
        val read = CountDownLatch(1)
        val locked = object : ContextWrapper(context) {
            override fun checkSelfPermission(permission: String) = PackageManager.PERMISSION_GRANTED
            override fun getSharedPreferences(name: String, mode: Int): SharedPreferences {
                read.countDown()
                return super.getSharedPreferences(name, mode)
            }
        }
        val home = HomeApplication()
        ReflectionHelpers.callInstanceMethod<Unit>(home, "attachBaseContext", ClassParameter.from(Context::class.java, locked))
        home.onCreate()
        assertFalse(read.await(1, TimeUnit.SECONDS))
    }
}
