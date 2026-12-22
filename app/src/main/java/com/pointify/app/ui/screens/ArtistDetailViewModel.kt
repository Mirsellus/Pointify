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
import com.pointify.app.data.LibraryRepository
import com.pointify.app.data.db.Song
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class ArtistDetailViewModel(
    repo: LibraryRepository,
    val artistName: String
) : ViewModel() {

    val songs: StateFlow<List<Song>> = repo.observeSongsByArtist(artistName)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        const val ARG_NAME = "artistName"
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val handle: SavedStateHandle = createSavedStateHandle()
                val encoded: String = handle[ARG_NAME] ?: ""
                val decoded = Uri.decode(encoded)
                ArtistDetailViewModel(PointifyApplication.get().libraryRepository, decoded)
            }
        }
    }
}
