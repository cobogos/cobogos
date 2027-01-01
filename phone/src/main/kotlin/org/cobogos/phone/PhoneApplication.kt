package org.cobogos.phone

import android.app.Application
import android.content.Context
import kotlinx.coroutines.MainScope
import org.cobogos.phone.call.Notices

/** Makes everything once. The calls are here because the screen, the notification, and Android all speak of the same ones. */
class PhoneApplication : Application() {
    val calls = CallModel()
    val scope = MainScope()
    val book: Book by lazy { Book(this) }

    override fun onCreate() {
        super.onCreate()
        Notices.prepare(this)
    }
}

val Context.phone: PhoneApplication get() = applicationContext as PhoneApplication
