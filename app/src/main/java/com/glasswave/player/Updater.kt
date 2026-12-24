// Glasswave · created by nonny dev. Original work; see AUTHORS.md.
package com.glasswave.player

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject

/**
 * GEM Music updates, from GEM's own GitHub releases only (TechieXXX/Glasswave).
 *
 * Battery light by design: one small check at most every 12 hours when the app opens (or when
 * the user taps "Check for updates" in Settings), no background service, no polling loop and
 * no automatic APK download. The APK is downloaded only after the user taps Update, then
 * Android's installer asks them to confirm. Every phone with GEM Music sees the same release,
 * so publishing one release on GitHub updates everybody.
 */
object Updater {
    private const val REPO = "TechieXXX/Glasswave"
    private const val LATEST = "https://api.github.com/repos/$REPO/releases/latest"
    private const val DOWNLOAD_PREFIX = "https://github.com/$REPO/releases/download/"
    private const val CHECK_EVERY_MS = 12 * 3600_000L

    class Release(val version: String, val notes: String, val apkUrl: String, val size: Long)
    class WhatsNew(val version: String, val lines: List<String>)

    var available by mutableStateOf<Release?>(null); private set
    var checking by mutableStateOf(false); private set
    /** 0..1 while downloading, or null. */
    var progress by mutableStateOf<Float?>(null); private set
    var status by mutableStateOf<String?>(null); private set
    var lastChecked by mutableStateOf(0L); private set
    var ready by mutableStateOf<File?>(null); private set
    var installWhenReady by mutableStateOf(false); private set
    var whatsNew by mutableStateOf<WhatsNew?>(null); private set
    /** Version the user tapped "Later" on; the banner stays hidden for that version only. */
    var dismissedVersion by mutableStateOf<String?>(null); private set

    private var app: Context? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var downloading = false

    fun init(context: Context) {
        // No file or network work on the launch path.
        app = context.applicationContext
        val prefs = app!!.getSharedPreferences("gem_updater", Context.MODE_PRIVATE)
        lastChecked = prefs.getLong("last", 0L)
        dismissedVersion = prefs.getString("dismissed", null)
    }

    private fun prefs() = app?.getSharedPreferences("gem_updater", Context.MODE_PRIVATE)

    fun dismissBanner() {
        val v = available?.version ?: return
        dismissedVersion = v
        prefs()?.edit()?.putString("dismissed", v)?.apply()
    }

    val bannerVisible: Boolean
        get() = available != null && available!!.version != dismissedVersion

    private fun fileFor(r: Release): File =
        File(File(app!!.cacheDir, "updates"), "GEM-Music-${r.version}.apk")

    private fun downloaded(r: Release): File? =
        runCatching { fileFor(r).takeIf { it.exists() && it.length() > 0 && (r.size <= 0 || it.length() == r.size) } }
            .getOrNull()

    /* ---------------- What's new ---------------- */

    fun highlights(notes: String, max: Int = 5): List<String> = notes.lines()
        .map { it.trim() }
        .filter { it.startsWith("- ") || it.startsWith("* ") }
        .map { it.drop(2).trim() }
        .filter { it.isNotEmpty() }
        .take(max)

    /** Once after an update, shows that release's notes. A fresh install shows nothing. */
    fun checkWhatsNew() {
        val p = prefs() ?: return
        val now = currentVersion()
        val seen = p.getString("seen_version", null)
        if (seen == now) return
        p.edit().putString("seen_version", now).apply()
        if (seen == null) return
        scope.launch {
            val notes = withContext(Dispatchers.IO) {
                runCatching {
                    val req = Request.Builder()
                        .url("https://api.github.com/repos/$REPO/releases/tags/v$now")
                        .header("Accept", "application/vnd.github+json")
                        .header("User-Agent", "GEM-Music").build()
                    YtRepo.http.newCall(req).execute().use { r ->
                        if (r.isSuccessful) JSONObject(r.body?.string() ?: "{}").optString("body") else null
                    }
                }.getOrNull()
            } ?: return@launch
            val lines = highlights(notes)
            if (lines.isNotEmpty()) whatsNew = WhatsNew(now, lines)
        }
    }

    fun dismissWhatsNew() { whatsNew = null }

    /* ---------------- Checking ---------------- */

    fun currentVersion(): String =
        runCatching { app?.packageManager?.getPackageInfo(app!!.packageName, 0)?.versionName ?: "1.0.2-gem" }
            .getOrDefault("1.0.2-gem")

    private fun parts(v: String) =
        v.removePrefix("v").substringBefore('-').split('.')
            .map { it.filter(Char::isDigit).toIntOrNull() ?: 0 }

    private fun newer(v: String): Boolean {
        val a = parts(v); val b = parts(currentVersion())
        for (i in 0 until maxOf(a.size, b.size)) {
            val x = a.getOrElse(i) { 0 }; val y = b.getOrElse(i) { 0 }
            if (x != y) return x > y
        }
        return false
    }

    /** Quiet unless [tell] (manual check in Settings, which also reports "up to date"). */
    fun check(tell: Boolean = false) {
        if (checking || app == null) return
        checking = true
        if (tell) status = null
        scope.launch {
            try {
                val r = withContext(Dispatchers.IO) { fetchLatest() }
                lastChecked = System.currentTimeMillis()
                prefs()?.edit()?.putLong("last", lastChecked)?.apply()
                if (r != null && newer(r.version)) {
                    available = r
                    ready = downloaded(r)
                    if (tell) status = "GEM Music ${r.version} is available."
                } else {
                    available = null
                    if (tell) status = "You're on the latest GEM Music (${currentVersion()})."
                }
            } catch (e: Exception) {
                if (tell) status = "Couldn't check for updates. Check your internet."
            } finally {
                checking = false
            }
        }
    }

    /** At most one quiet check every 12 hours, when the app opens. No loop, no service. */
    fun checkIfDue() {
        if (System.currentTimeMillis() - lastChecked > CHECK_EVERY_MS) check()
    }

    private fun fetchLatest(): Release? {
        val req = Request.Builder().url(LATEST)
            .header("Accept", "application/vnd.github+json")
            .header("User-Agent", "GEM-Music").build()
        val json = YtRepo.http.newCall(req).execute().use { r ->
            if (r.code == 404) return null // no GEM release published yet
            if (!r.isSuccessful) throw IOException("GitHub replied ${r.code}")
            JSONObject(r.body?.string() ?: return null)
        }
        if (json.optBoolean("draft") || json.optBoolean("prerelease")) return null
        val assets = json.optJSONArray("assets") ?: return null
        var apk: JSONObject? = null
        for (i in 0 until assets.length()) {
            val a = assets.optJSONObject(i) ?: continue
            val name = a.optString("name")
            val url = a.optString("browser_download_url")
            // Only an APK asset from GEM's own repository releases, nothing else.
            if (name.endsWith(".apk", ignoreCase = true) && url.startsWith(DOWNLOAD_PREFIX)) { apk = a; break }
        }
        val url = apk?.optString("browser_download_url")?.ifEmpty { null } ?: return null
        val version = json.optString("tag_name").removePrefix("v").substringBefore('-')
        if (version.isBlank()) return null
        return Release(version, json.optString("body"), url, apk.optLong("size"))
    }

    /* ---------------- Download and install ---------------- */

    private fun openInstaller(activity: Context, file: File) {
        val uri = FileProvider.getUriForFile(app!!, app!!.packageName + ".files", file)
        activity.startActivity(
            Intent(Intent.ACTION_VIEW)
                .setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }

    /**
     * User tapped Update: download the APK (with progress), then open Android's installer so
     * they confirm the install themselves. Data and settings are kept.
     */
    fun install(activity: Context) {
        val r = available ?: run { check(tell = true); return }
        if (Build.VERSION.SDK_INT >= 26 && app?.packageManager?.canRequestPackageInstalls() == false) {
            status = "Allow GEM Music to install updates, then tap Update again."
            runCatching {
                activity.startActivity(
                    Intent(AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${app!!.packageName}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
            return
        }
        status = null
        downloaded(r)?.let { f ->
            ready = f
            runCatching { openInstaller(activity, f) }
                .onFailure { status = "Couldn't open the installer. Tap Update again." }
            return
        }
        installWhenReady = true
        startDownload(r, activity)
    }

    private fun startDownload(r: Release, activity: Context) {
        if (downloading) return
        downloading = true
        progress = 0f
        scope.launch {
            try {
                val file = withContext(Dispatchers.IO) { downloadWithRetries(r) }
                ready = file
                if (installWhenReady) {
                    installWhenReady = false
                    runCatching { openInstaller(activity, file) }
                        .onFailure { status = "Downloaded. Tap Update to install." }
                }
            } catch (e: Exception) {
                installWhenReady = false
                status = "Couldn't finish downloading the update. Tap Update to carry on."
            } finally {
                downloading = false
                progress = null
            }
        }
    }

    private val downloadClient by lazy {
        YtRepo.http.newBuilder().readTimeout(60, java.util.concurrent.TimeUnit.SECONDS)
            .retryOnConnectionFailure(true).build()
    }

    private fun downloadWithRetries(r: Release): File {
        val waits = listOf(2L, 6L)
        var attempt = 0
        while (true) {
            try {
                return download(r)
            } catch (e: IOException) {
                if (attempt >= waits.size) throw e
                Thread.sleep(waits[attempt++] * 1000)
            }
        }
    }

    /** Resumable download to a .part file; only a complete, size-checked file is installed. */
    private fun download(r: Release): File {
        require(r.apkUrl.startsWith(DOWNLOAD_PREFIX)) { "Not a GEM release" }
        val final = fileFor(r)
        final.parentFile?.mkdirs()
        val out = File(final.parentFile, final.name + ".part")
        var have = if (out.exists()) out.length() else 0L
        if (r.size > 0 && have > r.size) { out.delete(); have = 0 }
        if (!(r.size > 0 && have == r.size)) {
            val req = Request.Builder().url(r.apkUrl).header("User-Agent", "GEM-Music")
                .apply { if (have > 0) header("Range", "bytes=$have-") }
                .build()
            downloadClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) throw IOException("Download failed (${resp.code})")
                val append = have > 0 && resp.code == 206
                if (!append) have = 0
                val body = resp.body ?: throw IOException("Empty download")
                val total = r.size.takeIf { it > 0 } ?: body.contentLength().takeIf { it > 0 }?.plus(have)
                var done = have
                var shown = 0L
                body.byteStream().use { input ->
                    FileOutputStream(out, append).use { output ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = input.read(buf)
                            if (n < 0) break
                            output.write(buf, 0, n)
                            done += n
                            if (total != null && done - shown > 256 * 1024) {
                                shown = done
                                val p = (done.toFloat() / total).coerceIn(0f, 1f)
                                scope.launch { progress = p }
                            }
                        }
                    }
                }
                if (total != null && done < total) throw IOException("Download cut off")
            }
        }
        if (r.size > 0 && out.length() != r.size) { out.delete(); throw IOException("Download didn't match the update") }
        final.delete()
        if (!out.renameTo(final)) throw IOException("Couldn't save the update")
        return final
    }
}
