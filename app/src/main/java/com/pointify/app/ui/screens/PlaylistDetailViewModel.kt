package com.pointify.app.ui.screens

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pointify.app.PointifyApplication
import com.pointify.app.data.PlaylistRepository
import com.pointify.app.data.db.Playlist
import com.pointify.app.data.db.Song
import com.pointify.app.data.m3u.M3uExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlaylistDetailViewModel(
    private val repo: PlaylistRepository,
    private val playlistId: Long
) : ViewModel() {

    val playlist: StateFlow<Playlist?> = repo.observe(playlistId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val songs: StateFlow<List<Song>> = repo.observeSongs(playlistId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun removeSong(songId: Long) {
        viewModelScope.launch {
            repo.removeSong(playlistId, songId)
            PointifyApplication.get().playerHolder.removeFromQueue(songId)
        }
    }

    fun rename(newName: String) {
        if (newName.isBlank()) return
        viewModelScope.launch { repo.rename(playlistId, newName) }
    }

    fun reorder(songIdsInOrder: List<Long>) {
        viewModelScope.launch { repo.reorder(playlistId, songIdsInOrder) }
    }

    fun exportTo(uri: Uri, onResult: (success: Boolean) -> Unit) {
        viewModelScope.launch {
            val snapshot = songs.value
            val content = M3uExporter.build(snapshot)
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val app = PointifyApplication.get()
                    app.contentResolver.openOutputStream(uri)?.use { os ->
                        os.write(content.toByteArray(Charsets.UTF_8))
                    } ?: error("openOutputStream returned null")
                }.isSuccess
            }
            onResult(ok)
        }
    }

    companion object {
        const val ARG_ID = "playlistId"

        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                val id: Long = handle[ARG_ID] ?: 0L
                PlaylistDetailViewModel(PointifyApplication.get().playlistRepository, id)
            }
        }
    }
}
