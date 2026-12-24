// GEM Music addition by GEM. Modified version; see AUTHORS.md and NOTICE.md.
package com.glasswave.player

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/** GEM green, from the GEM Music logo. */
val GemGreen = Color(0xFF22E06C)

/**
 * GEM Quick Play: one-tap mixes the original did not have on Home.
 * Shuffle Recent, Offline Mix, Liked Shuffle, Battery Saver and Contact GEM.
 * Inspired by the quick-action shelves in Audiomack / Spotify / YouTube Music,
 * drawn as light glass chips so scrolling stays fast.
 */
@Composable
fun GemQuickBar(c: ScreenCtx) {
    val ctx = LocalContext.current
    val recent = History.tracks.toList()
    val offline = Downloads.tracks.toList()
    data class Quick(val label: String, val sub: String, val icon: ImageVector, val enabled: Boolean, val act: () -> Unit)
    val items = listOf(
        Quick("Shuffle recent", "${recent.size} songs", Icons.Rounded.History, recent.isNotEmpty()) {
            c.ps.playList(recent.shuffled(), 0)
        },
        Quick("Offline mix", "${offline.size} downloaded", Icons.Rounded.DownloadDone, offline.isNotEmpty()) {
            c.ps.playList(offline.shuffled(), 0)
        },
        Quick("Liked shuffle", "Your favourites", Icons.Rounded.Favorite, Library.liked.isNotEmpty()) {
            c.vm.open(Route.Saved(PlaylistInfo(Library.LIKED_ID, "Liked songs", Source.LOCAL, null, 0)))
        },
        Quick(
            if (Settings.batterySaver) "Battery saver on" else "Battery saver",
            if (Settings.batterySaver) "Tap to turn off" else "Less motion, less drain",
            Icons.Rounded.BatterySaver, true,
        ) { Settings.updateBatterySaver(!Settings.batterySaver) },
        Quick("Chat GEM", "WhatsApp", Icons.Rounded.Chat, true) {
            runCatching {
                ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(Credits.WHATSAPP_LINK)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        },
    )
    Column(Modifier.padding(top = 10.dp, bottom = 4.dp)) {
        Row(Modifier.padding(horizontal = 20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(8.dp).clip(CircleShape).background(GemGreen))
            Spacer(Modifier.width(8.dp))
            GText("GEM QUICK PLAY", 12, GemGreen, FontWeight.Bold, 1)
            Spacer(Modifier.width(8.dp))
            Ico(Icons.Rounded.Shuffle, Faint, 14.dp)
        }
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(items, key = { it.label }) { q ->
                Column(
                    Modifier.width(132.dp).height(86.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color.White.copy(alpha = if (q.enabled) 0.13f else 0.05f),
                                    GemGreen.copy(alpha = if (q.enabled) 0.14f else 0.03f),
                                ),
                            ),
                        )
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(20.dp))
                        .pressable(0.96f, enabled = q.enabled) { q.act() }
                        .padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween,
                ) {
                    Box(
                        Modifier.size(34.dp).clip(CircleShape)
                            .background(if (q.enabled) GemGreen else Color.White.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center,
                    ) { Ico(q.icon, if (q.enabled) Color.Black else Faint, 19.dp) }
                    Column {
                        GText(q.label, 14, if (q.enabled) Color.White else Faint, FontWeight.SemiBold, 1)
                        GText(q.sub, 11, Dim, maxLines = 1)
                    }
                }
            }
        }
    }
}
