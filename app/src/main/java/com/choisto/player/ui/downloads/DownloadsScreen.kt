package com.choisto.player.ui.downloads

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.Downloading
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.choisto.player.download.DownloadStatus
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.EmptyBox
import com.choisto.player.ui.common.SongRow
import com.choisto.player.ui.common.clickableRow
import com.choisto.player.ui.theme.NocturneScreenBg as ScreenBg
import com.choisto.player.ui.theme.NocturneTextFaint as TextFaint
import com.choisto.player.ui.theme.NocturneTextMuted as TextMuted
import com.choisto.player.ui.theme.NocturneTextPrimary as TextPrimary
import com.choisto.player.ui.theme.NocturneViolet as Violet

@Composable
fun DownloadsScreen() {
    val container = LocalAppContainer.current
    val songs by container.downloadTracker.downloadedSongs.collectAsStateWithLifecycle(emptyList())
    val statuses by container.downloadTracker.statuses.collectAsStateWithLifecycle()

    Scaffold(
        containerColor = ScreenBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            Column(
                modifier = Modifier
                    .statusBarsPadding()
                    .padding(start = 22.dp, end = 22.dp, top = 10.dp, bottom = 12.dp),
            ) {
                Text(
                    "Téléchargements",
                    color = TextPrimary,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.5).sp,
                )
                if (songs.isNotEmpty()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        if (songs.size > 1) "${songs.size} titres disponibles hors ligne" else "1 titre disponible hors ligne",
                        color = TextFaint,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (songs.isEmpty()) {
                EmptyBox("Aucun téléchargement.")
            } else {
                LazyColumn(contentPadding = PaddingValues(bottom = 24.dp)) {
                    itemsIndexed(songs, key = { _, song -> song.id }) { index, song ->
                        val status = statuses[song.id] ?: DownloadStatus.NONE
                        SongRow(
                            title = song.title,
                            subtitle = song.artist,
                            coverArtId = song.coverArt,
                            durationSeconds = song.durationSeconds,
                            modifier = Modifier.clickableRow {
                                container.playerController.playSongs(songs, index)
                            },
                            trailing = {
                                when (status) {
                                    DownloadStatus.DOWNLOADING, DownloadStatus.QUEUED ->
                                        Icon(
                                            Icons.Filled.Downloading,
                                            contentDescription = "En cours",
                                            tint = TextMuted,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    DownloadStatus.COMPLETED ->
                                        Icon(
                                            Icons.Filled.DownloadDone,
                                            contentDescription = "Téléchargé",
                                            tint = Violet,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    else -> {}
                                }
                                IconButton(onClick = { container.downloadTracker.remove(song.id) }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Supprimer", tint = TextFaint)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
