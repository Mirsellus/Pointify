package com.pointify.app.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.RemoveCircleOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.pointify.app.PointifyApplication
import com.pointify.app.data.db.Song
import com.pointify.app.data.library.MediaStoreScanner
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistDetailScreen(
    onBack: () -> Unit,
    vm: PlaylistDetailViewModel = viewModel(factory = PlaylistDetailViewModel.Factory)
) {
    val playlist by vm.playlist.collectAsState()
    val songs by vm.songs.collectAsState()
    val player = PointifyApplication.get().playerHolder

    var showRename by remember { mutableStateOf(false) }
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val createDocumentLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri ->
        if (uri != null) {
            vm.exportTo(uri) { success ->
                scope.launch {
                    snackbar.showSnackbar(
                        if (success) "Playlist exported" else "Export failed"
                    )
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(playlist?.name ?: "Playlist") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { showRename = true }) {
                        Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Rename")
                    }
                    IconButton(
                        onClick = {
                            val fileName = (playlist?.name ?: "playlist").trim()
                                .replace(Regex("""[\\/:*?"<>|]"""), "_")
                            createDocumentLauncher.launch("$fileName.m3u")
                        },
                        enabled = songs.isNotEmpty()
                    ) {
                        Icon(Icons.Outlined.FileDownload, contentDescription = "Export .m3u")
                    }
                }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            Header(
                songCount = songs.size,
                onPlay = { player.playQueue(songs, 0) },
                enabled = songs.isNotEmpty()
            )
            if (songs.isEmpty()) {
                EmptyState()
            } else {
                ReorderableSongList(
                    songs = songs,
                    onTap = { index -> player.playQueue(songs, index) },
                    onRemove = { song -> vm.removeSong(song.id) },
                    onCommitOrder = { ordered -> vm.reorder(ordered.map { it.id }) }
                )
            }
        }
    }

    if (showRename) {
        var name by remember { mutableStateOf(playlist?.name.orEmpty()) }
        AlertDialog(
            onDismissRequest = { showRename = false },
            title = { Text("Rename playlist") },
            text = {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = name.isNotBlank() && name != playlist?.name,
                    onClick = {
                        vm.rename(name)
                        showRename = false
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showRename = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun Header(songCount: Int, onPlay: () -> Unit, enabled: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "$songCount ${if (songCount == 1) "song" else "songs"}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f)
        )
        Button(
            onClick = onPlay,
            enabled = enabled,
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("Play", fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun EmptyState() {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            "No songs yet. Add some from the Songs tab.",
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ReorderableSongList(
    songs: List<Song>,
    onTap: (Int) -> Unit,
    onRemove: (Song) -> Unit,
    onCommitOrder: (List<Song>) -> Unit
) {
    var draft by remember(songs) { mutableStateOf(songs) }
    val lazyState = rememberLazyListState()
    val reorderState = rememberReorderableLazyListState(lazyState) { from, to ->
        draft = draft.toMutableList().apply { add(to.index, removeAt(from.index)) }
    }

    LazyColumn(state = lazyState, modifier = Modifier.fillMaxSize()) {
        itemsIndexed(draft, key = { _, s -> s.id }) { index, song ->
            ReorderableItem(reorderState, key = song.id) { isDragging ->
                ReorderableSongRow(
                    song = song,
                    isDragging = isDragging,
                    onTap = { onTap(index) },
                    onRemove = { onRemove(song) },
                    dragHandleModifier = Modifier
                        .draggableHandle(
                            onDragStopped = { onCommitOrder(draft) }
                        )
                )
            }
        }
    }
}

@Composable
private fun ReorderableSongRow(
    song: Song,
    isDragging: Boolean,
    onTap: () -> Unit,
    onRemove: () -> Unit,
    dragHandleModifier: Modifier
) {
    val context = LocalContext.current
    val placeholder = rememberVectorPainter(Icons.Outlined.MusicNote)
    val bg = if (isDragging) MaterialTheme.colorScheme.surfaceVariant
             else ListItemDefaults.containerColor
    ListItem(
        modifier = Modifier.clickable(onClick = onTap),
        colors = ListItemDefaults.colors(containerColor = bg),
        leadingContent = {
            val artUri = song.albumId?.let { MediaStoreScanner.albumArtUri(it) }
            AsyncImage(
                model = ImageRequest.Builder(context).data(artUri).crossfade(true).build(),
                contentDescription = null,
                modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)),
                error = placeholder,
                fallback = placeholder
            )
        },
        headlineContent = {
            Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        supportingContent = {
            val sub = listOfNotNull(song.artist, song.album).joinToString(" • ")
            if (sub.isNotEmpty()) Text(sub, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        trailingContent = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onRemove) {
                    Icon(Icons.Outlined.RemoveCircleOutline, contentDescription = "Remove from playlist")
                }
                Icon(
                    Icons.Filled.DragHandle,
                    contentDescription = "Drag to reorder",
                    modifier = dragHandleModifier.padding(8.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    )
}
