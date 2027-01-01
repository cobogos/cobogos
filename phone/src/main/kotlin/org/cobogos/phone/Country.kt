package org.cobogos.phone

import android.content.Context
import android.telephony.PhoneNumberUtils
import android.telephony.TelephonyManager

/** The country the phone is in, or the one of its SIM card, or the one of its language. */
private fun Context.country(): String = getSystemService(TelephonyManager::class.java)
    .run { networkCountryIso.ifEmpty { simCountryIso } }
    .ifEmpty { resources.configuration.locales[0].country }
    .uppercase()

/** Writes numbers as they are written in the country. Ask for it once, and use it for many. */
fun Context.numberSpeller(): (String) -> String {
    val country = country()
    return { number -> PhoneNumberUtils.formatNumber(number, country) ?: number }
}
