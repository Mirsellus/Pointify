package com.pointify.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pointify.app.PointifyApplication
import com.pointify.app.data.ArtistSummary
import com.pointify.app.data.LibraryRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

class ArtistsViewModel(repo: LibraryRepository) : ViewModel() {
    val artists: StateFlow<List<ArtistSummary>> = repo.observeArtists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer { ArtistsViewModel(PointifyApplication.get().libraryRepository) }
        }
    }
}
