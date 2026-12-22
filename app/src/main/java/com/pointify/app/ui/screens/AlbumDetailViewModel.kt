package com.pointify.app.ui.screens

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pointify.app.PointifyApplication
import com.pointify.app.data.LibraryRepository
import com.pointify.app.data.db.Song
import com.pointify.app.data.library.MediaStoreScanner
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class AlbumHeader(
    val name: String,
    val artist: String?,
    val songCount: Int,
    val artUri: android.net.Uri?
)

class AlbumDetailViewModel(
    repo: LibraryRepository,
    private val albumId: Long
) : ViewModel() {

    val songs: StateFlow<List<Song>> = repo.observeSongsByAlbum(albumId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val header: StateFlow<AlbumHeader> = repo.observeSongsByAlbum(albumId)
        .map { list ->
            val name = list.firstOrNull { !it.album.isNullOrBlank() }?.album ?: "Unknown album"
            val artist = list.mapNotNull { it.artist }.groupBy { it }.maxByOrNull { it.value.size }?.key
            AlbumHeader(name, artist, list.size, MediaStoreScanner.albumArtUri(albumId))
        }
        .stateIn(
            viewModelScope, SharingStarted.WhileSubscribed(5_000),
            AlbumHeader("", null, 0, MediaStoreScanner.albumArtUri(albumId))
        )

    companion object {
        const val ARG_ID = "albumId"
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                val id: Long = handle[ARG_ID] ?: 0L
                AlbumDetailViewModel(PointifyApplication.get().libraryRepository, id)
            }
        }
    }
}
