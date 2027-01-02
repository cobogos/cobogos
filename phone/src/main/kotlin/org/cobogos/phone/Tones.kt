package org.cobogos.phone

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.provider.Settings

private const val KEY_LENGTH = 120
private const val KEY_VOLUME = 80

/** The sounds of the keys, when the user has them on and the phone is not silent. */
class Tones(private val context: Context) {
    private var player: ToneGenerator? = null

    fun play(key: Char) {
        if (Settings.System.getInt(context.contentResolver, Settings.System.DTMF_TONE_WHEN_DIALING, 1) == 0) return
        if (context.getSystemService(AudioManager::class.java).ringerMode != AudioManager.RINGER_MODE_NORMAL) return
        // A phone with too many sounds playing has none left for it, and says so with an exception.
        val player = player ?: runCatching { ToneGenerator(AudioManager.STREAM_DTMF, KEY_VOLUME) }.getOrNull()?.also { player = it } ?: return
        player.startTone(when (key) { '*' -> ToneGenerator.TONE_DTMF_S; '#' -> ToneGenerator.TONE_DTMF_P; else -> ToneGenerator.TONE_DTMF_0 + key.digitToInt() }, KEY_LENGTH)
    }

    fun release() {
        player?.release()
        player = null
    }
}
