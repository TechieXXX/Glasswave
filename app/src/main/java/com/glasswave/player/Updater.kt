// Glasswave · created by nonny dev. Original work; see AUTHORS.md.
package com.glasswave.player

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.io.File

/**
 * GEM Music never updates itself. This stub keeps the old call sites compiling while doing
 * no network checks, no downloads and no prompts, so the installed build stays exactly as GEM
 * shipped it.
 */
object Updater {
    class Release(val version: String, val notes: String, val apkUrl: String, val size: Long)
    class WhatsNew(val version: String, val lines: List<String>)

    var available by mutableStateOf<Release?>(null); private set
    var checking by mutableStateOf(false); private set
    var progress by mutableStateOf<Float?>(null); private set
    var status by mutableStateOf<String?>(null); private set
    var lastChecked by mutableStateOf(0L); private set
    var ready by mutableStateOf<File?>(null); private set
    var installWhenReady by mutableStateOf(false); private set
    var whatsNew by mutableStateOf<WhatsNew?>(null); private set

    private var app: Context? = null

    fun init(context: Context) {
        app = context.applicationContext
        // Clean any installer files an older build may have downloaded.
        runCatching { File(context.cacheDir, "updates").deleteRecursively() }
    }

    fun highlights(notes: String, max: Int = 5): List<String> = emptyList()
    fun checkWhatsNew() = Unit
    fun dismissWhatsNew() { whatsNew = null }
    fun currentVersion(): String =
        runCatching { app?.packageManager?.getPackageInfo(app!!.packageName, 0)?.versionName ?: "1.0.0-gem" }
            .getOrDefault("1.0.0-gem")
    fun check(tell: Boolean = false) {
        checking = false
        available = null
        if (tell) status = "GEM Music ${currentVersion()} by GEM. Updates are off."
    }
    fun checkIfDue() = Unit
    fun install(activity: Context) = Unit
}
