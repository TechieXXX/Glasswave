// Glasswave · created by nonny dev. Original work; see AUTHORS.md.
package com.glasswave.player

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * GEM Music sends no song reports anywhere in the background. If a song will not play,
 * the menu points people to GEM on WhatsApp instead.
 */
object SongReports {
    var version by mutableStateOf(0); private set

    fun isReported(url: String): Boolean = false

    fun report(t: Track): String {
        version++
        return "Message GEM on WhatsApp (${Credits.WHATSAPP}) with the song name and it will be looked at."
    }

    fun start(context: android.content.Context) = Unit
}
