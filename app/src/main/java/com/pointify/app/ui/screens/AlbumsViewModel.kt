package com.pointify.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pointify.app.PointifyApplication
import com.pointify.app.data.AlbumSummary
import com.pointify.app.data.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class AlbumsViewModel(repo: LibraryRepository) : ViewModel() {
    val albums: StateFlow<List<AlbumSummary>> = repo.observeAlbums()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { AlbumsViewModel(PointifyApplication.get().libraryRepository) }
        }
    }
}
