// Glasswave · created by nonny dev. Original work; see AUTHORS.md.
package com.glasswave.player

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * GEM Music has no remote service switch: it always runs, checks nothing on launch and
 * makes no periodic network calls for this. Kept API-compatible with the original.
 */
object ServiceStatus {
    const val DEFAULT_MESSAGE = "GEM Music"
    var available by mutableStateOf(true); private set
    var message by mutableStateOf(DEFAULT_MESSAGE); private set
    fun init(context: Context, device: String, skip: Boolean = false) {
        available = true
        message = DEFAULT_MESSAGE
        runCatching { context.getSharedPreferences("service", 0).edit().clear().apply() }
    }
    fun recheck(device: String) = Unit
}

@Composable
fun ServiceOff(device: String, onInstall: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black).padding(32.dp), contentAlignment = Alignment.Center) {
        BasicText("GEM Music", style = TextStyle(color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center))
    }
}
