package com.choisto.player.ui.playlist

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.choisto.player.data.model.Playlist
import com.choisto.player.ui.LocalAppContainer
import com.choisto.player.ui.common.LoadState
import com.choisto.player.ui.common.toLoadState
import kotlinx.coroutines.launch

/**
 * Lets the user add [songIds] to an existing playlist or create a new one. Talks straight to
 * the [com.choisto.player.data.repository.PlaylistRepository]; results surface as a toast.
 */
@Composable
fun AddToPlaylistDialog(
    songIds: List<String>,
    onDismiss: () -> Unit,
) {
    val container = LocalAppContainer.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var playlists by remember { mutableStateOf<LoadState<List<Playlist>>>(LoadState.Loading) }
    var showCreate by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        playlists = container.playlistRepository.getPlaylists().toLoadState()
    }

    fun addTo(playlistId: String) {
        scope.launch {
            val result = container.playlistRepository.addToPlaylist(playlistId, songIds)
            Toast.makeText(
                context,
                if (result.isSuccess) "Ajouté à la playlist" else "Échec de l'ajout",
                Toast.LENGTH_SHORT,
            ).show()
            onDismiss()
        }
    }

    if (showCreate) {
        CreatePlaylistDialog(
            onDismiss = { showCreate = false },
            onCreate = { name ->
                scope.launch {
                    val result = container.playlistRepository.createPlaylist(name, songIds)
                    Toast.makeText(
                        context,
                        if (result.isSuccess) "Playlist créée" else "Échec de la création",
                        Toast.LENGTH_SHORT,
                    ).show()
                    showCreate = false
                    onDismiss()
                }
            },
        )
        return
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Ajouter à une playlist") },
        text = {
            when (val p = playlists) {
                is LoadState.Loading -> CircularProgressIndicator()
                is LoadState.Error -> Text(p.message)
                is LoadState.Success -> {
                    if (p.data.isEmpty()) {
                        Text("Aucune playlist. Crée-en une nouvelle.")
                    } else {
                        LazyColumn(modifier = Modifier.heightIn(max = 320.dp)) {
                            items(p.data, key = { it.id }) { playlist ->
                                Text(
                                    text = playlist.name,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { addTo(playlist.id) }
                                        .padding(vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { showCreate = true }) { Text("Nouvelle playlist") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        },
    )
}
