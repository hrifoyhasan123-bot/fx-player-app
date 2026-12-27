package com.example.playback

import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import androidx.media3.common.C
import com.example.data.preferences.UserPreferences

class AudioEffectsEngine {
    private var currentSessionId: Int = C.AUDIO_SESSION_ID_UNSET
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null

    fun attachToSession(audioSessionId: Int, prefs: UserPreferences) {
        if (audioSessionId == C.AUDIO_SESSION_ID_UNSET || audioSessionId == 0) return
        if (audioSessionId == currentSessionId && equalizer != null) {
            applyPreferences(prefs)
            return
        }
        release()
        currentSessionId = audioSessionId
        runCatching {
            equalizer = Equalizer(0, audioSessionId).apply { enabled = true }
        }
        runCatching {
            bassBoost = BassBoost(0, audioSessionId).apply { enabled = true }
        }
        applyPreferences(prefs)
    }

    fun applyPreferences(prefs: UserPreferences) {
        equalizer?.let { eq ->
            runCatching {
                val bandCount = eq.numberOfBands.toInt()
                val range = eq.bandLevelRange
                val minLevel = range[0].toInt()
                val maxLevel = range[1].toInt()
                for (band in 0 until bandCount) {
                    val userDb = prefs.eqBandsDb.getOrElse(band.coerceAtMost(4)) { 0 }
                    // Map -6..+6 dB proportionally into device Equalizer millibel range
                    val level = ((userDb / 6f) * maxLevel.coerceAtLeast(100))
                        .toInt()
                        .coerceIn(minLevel, maxLevel)
                        .toShort()
                    eq.setBandLevel(band.toShort(), level)
                }
            }
        }
        bassBoost?.let { bass ->
            runCatching {
                if (bass.strengthSupported) {
                    val strength = prefs.bassBoostStrength.coerceIn(0, 1000).toShort()
                    bass.enabled = strength > 0
                    if (strength > 0) {
                        bass.setStrength(strength)
                    }
                }
            }
        }
    }

    fun release() {
        runCatching { equalizer?.release() }
        runCatching { bassBoost?.release() }
        equalizer = null
        bassBoost = null
        currentSessionId = C.AUDIO_SESSION_ID_UNSET
    }
}
