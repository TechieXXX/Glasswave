// GEM Music addition by GEM. Modified version; see AUTHORS.md and NOTICE.md.
package com.glasswave.player

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** GEM green, from the GEM Music logo. */
val GemGreen = Color(0xFF22E06C)

/**
 * The GEM logo, decoded defensively: if the picture ever fails to load the app still
 * opens with a plain green tile instead of crashing on launch.
 */
@Composable
fun GemLogo(size: Dp, corner: Dp = 12.dp) {
    val ctx = LocalContext.current
    val bmp = remember {
        runCatching {
            BitmapFactory.decodeResource(ctx.resources, R.drawable.gem_logo)?.asImageBitmap()
        }.getOrNull()
    }
    if (bmp != null) {
        Image(
            bmp,
            contentDescription = "GEM Music",
            modifier = Modifier.size(size).clip(RoundedCornerShape(corner)),
            contentScale = ContentScale.Fit,
        )
    } else {
        Box(Modifier.size(size).clip(RoundedCornerShape(corner)).background(GemGreen))
    }
}

/**
 * GEM Quick Play: one-tap mixes the original did not have on Home.
 * Shuffle Recent, Offline Mix, Liked Shuffle, Battery Saver and Contact GEM.
 * Inspired by the quick-action shelves in Audiomack / Spotify / YouTube Music,
 * drawn as light glass chips so scrolling stays fast. A plain scrolling row is
 * used instead of a nested lazy list, and every library read is guarded so Home
 * can never crash while opening.
 */
@Composable
fun GemQuickBar(c: ScreenCtx) {
    val ctx = LocalContext.current
    val recent = runCatching { History.tracks.toList() }.getOrDefault(emptyList())
    val offline = runCatching { Downloads.tracks.toList() }.getOrDefault(emptyList())
    val likedCount = runCatching { Library.liked.size }.getOrDefault(0)
    Column(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 4.dp)) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(GemGreen))
            Spacer(Modifier.width(8.dp))
            GText("GEM QUICK PLAY", 12, GemGreen, FontWeight.Bold, 1)
            Spacer(Modifier.width(8.dp))
            Ico(Icons.Rounded.Shuffle, Faint, 14.dp)
        }
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            QuickCard("Shuffle recent", "${recent.size} songs", Icons.Rounded.History, recent.isNotEmpty()) {
                runCatching { c.ps.playList(recent.shuffled(), 0) }
            }
            QuickCard("Offline mix", "${offline.size} downloaded", Icons.Rounded.DownloadDone, offline.isNotEmpty()) {
                runCatching { c.ps.playList(offline.shuffled(), 0) }
            }
            QuickCard("Liked shuffle", "Your favourites", Icons.Rounded.Favorite, likedCount > 0) {
                runCatching {
                    c.vm.open(Route.Saved(PlaylistInfo(Library.LIKED_ID, "Liked songs", Source.LOCAL, null, 0)))
                }
            }
            QuickCard(
                if (Settings.batterySaver) "Battery saver on" else "Battery saver",
                if (Settings.batterySaver) "Tap to turn off" else "Less motion, less drain",
                Icons.Rounded.BatterySaver, true,
            ) { runCatching { Settings.updateBatterySaver(!Settings.batterySaver) } }
            QuickCard("Chat GEM", "WhatsApp", Icons.Rounded.Chat, true) {
                runCatching {
                    ctx.startActivity(
                        Intent(Intent.ACTION_VIEW, Uri.parse(Credits.WHATSAPP_LINK))
                            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickCard(label: String, sub: String, icon: ImageVector, enabled: Boolean, act: () -> Unit) {
    Column(
        Modifier.width(132.dp).height(92.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    listOf(
                        Color.White.copy(alpha = if (enabled) 0.13f else 0.05f),
                        GemGreen.copy(alpha = if (enabled) 0.14f else 0.03f),
                    ),
                ),
            )
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
            .pressable(0.96f, enabled = enabled) { act() }
            .padding(14.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape)
                .background(if (enabled) GemGreen else Color.White.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) { Ico(icon, if (enabled) Color.Black else Faint, 19.dp) }
        Column {
            GText(label, 14, if (enabled) Color.White else Faint, FontWeight.SemiBold, 1)
            GText(sub, 11, Dim, maxLines = 1)
        }
    }
}

/**
 * GEM update banner: shows on every phone when GEM publishes a newer release on
 * GitHub (TechieXXX/Glasswave). Tapping Update downloads the APK with progress,
 * then Android's installer asks the user to confirm. "Later" hides this version.
 */
@Composable
fun GemUpdateBanner(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val rel = Updater.available
    if (rel == null || !Updater.bannerVisible) return
    val pct = Updater.progress?.let { (it * 100).toInt() }
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(0xFF0B2417).copy(alpha = 0.92f), Color.Black.copy(alpha = 0.88f)),
                ),
            )
            .border(1.dp, GemGreen.copy(alpha = 0.45f), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GemLogo(42.dp, 12.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                GText("GEM Music ${rel.version} is out", 16, Color.White, FontWeight.Bold, 1)
                GText(
                    when {
                        pct != null -> "Downloading update… $pct%"
                        Updater.ready != null -> "Downloaded. Tap Install to finish."
                        else -> "New update by GEM. Your songs and settings stay."
                    },
                    13, Dim, maxLines = 2,
                )
            }
        }
        Updater.highlights(rel.notes, 3).forEach { line ->
            Spacer(Modifier.height(6.dp))
            GText("•  $line", 13, Color.White.copy(alpha = 0.85f), maxLines = 2)
        }
        if (pct != null) {
            Spacer(Modifier.height(12.dp))
            Box(
                Modifier.fillMaxWidth().height(6.dp).clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.15f)),
            ) {
                Box(
                    Modifier.fillMaxWidth((Updater.progress ?: 0f).coerceIn(0f, 1f))
                        .height(6.dp).clip(CircleShape).background(GemGreen),
                )
            }
        }
        Updater.status?.let {
            Spacer(Modifier.height(8.dp))
            GText(it, 13, GemGreen, maxLines = 2)
        }
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Box(
                Modifier.weight(1f).height(46.dp).clip(CircleShape).background(GemGreen)
                    .pressable(0.97f, enabled = pct == null) { Updater.install(ctx) },
                contentAlignment = Alignment.Center,
            ) {
                GText(
                    when {
                        pct != null -> "Downloading $pct%"
                        Updater.ready != null -> "Install update"
                        else -> "Update now"
                    },
                    15, Color.Black, FontWeight.Bold, 1,
                )
            }
            Box(
                Modifier.height(46.dp).clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.10f))
                    .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                    .pressable(0.97f) { Updater.dismissBanner() }
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.Center,
            ) { GText("Later", 15, Color.White, FontWeight.SemiBold, 1) }
        }
    }
}

/** Shown once after updating: what GEM changed in this version. */
@Composable
fun GemWhatsNewCard(modifier: Modifier = Modifier) {
    val wn = Updater.whatsNew ?: return
    Column(
        modifier.fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.88f))
            .border(1.dp, GemGreen.copy(alpha = 0.40f), RoundedCornerShape(22.dp))
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GemLogo(38.dp, 11.dp)
            Spacer(Modifier.width(12.dp))
            GText("What's new in GEM Music ${wn.version}", 16, Color.White, FontWeight.Bold, 1)
        }
        wn.lines.forEach { line ->
            Spacer(Modifier.height(6.dp))
            GText("•  $line", 13, Color.White.copy(alpha = 0.88f), maxLines = 2)
        }
        Spacer(Modifier.height(12.dp))
        Box(
            Modifier.fillMaxWidth().height(44.dp).clip(CircleShape).background(GemGreen)
                .pressable(0.97f) { Updater.dismissWhatsNew() },
            contentAlignment = Alignment.Center,
        ) { GText("Nice", 15, Color.Black, FontWeight.Bold, 1) }
    }
}
