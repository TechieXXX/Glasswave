// Glasswave · created by nonny dev. Original work; see AUTHORS.md.
package com.glasswave.player

import android.content.Context

/** GEM Music sends no usage or live-user reports. API-compatible no-op. */
object Active {
    fun init(context: Context) = Unit
    fun checkIn() = Unit
    fun live(on: Boolean, playing: Boolean) = Unit
    fun liveBye() = Unit
}
