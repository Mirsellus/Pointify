package com.pointify.app.ui.screens

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.pointify.app.PointifyApplication
import com.pointify.app.data.LibraryRepository
import com.pointify.app.data.db.Song
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SortOption(val label: String) {
    TITLE("Title"),
    ARTIST("Artist"),
    ALBUM("Album"),
    DATE_ADDED("Date added"),
    DURATION("Duration")
}

class SongsViewModel(private val repo: LibraryRepository) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query

    private val _sort = MutableStateFlow(SortOption.TITLE)
    val sort: StateFlow<SortOption> = _sort

    val songs: StateFlow<List<Song>> = combine(repo.observeSongs(), _query, _sort) { all, q, s ->
        val filtered = if (q.isBlank()) all else {
            val needle = q.trim()
            all.filter { song ->
                song.title.contains(needle, ignoreCase = true) ||
                    song.artist?.contains(needle, ignoreCase = true) == true ||
                    song.album?.contains(needle, ignoreCase = true) == true
            }
        }
        filtered.sortedWith(comparatorFor(s))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private fun comparatorFor(s: SortOption): Comparator<Song> {
        val ciString: Comparator<String> = String.CASE_INSENSITIVE_ORDER
        val ciNullableString: Comparator<String?> = nullsLast(ciString)
        return when (s) {
            SortOption.TITLE -> compareBy(ciString, Song::title)
            SortOption.ARTIST -> compareBy(ciNullableString, Song::artist)
                .thenBy(ciNullableString, Song::album)
                .thenBy { it.trackNumber ?: Int.MAX_VALUE }
                .thenBy(ciString, Song::title)
            SortOption.ALBUM -> compareBy(ciNullableString, Song::album)
                .thenBy { it.trackNumber ?: Int.MAX_VALUE }
                .thenBy(ciString, Song::title)
            SortOption.DATE_ADDED -> compareByDescending(Song::dateAdded)
            SortOption.DURATION -> compareBy(Song::durationMs)
        }
    }

    private val _scanning = MutableStateFlow(false)
    val scanning: StateFlow<Boolean> = _scanning

    fun setQuery(value: String) { _query.value = value }
    fun setSort(value: SortOption) { _sort.value = value }
    fun clearQuery() { _query.value = "" }

    fun rescan() {
        viewModelScope.launch {
            _scanning.value = true
            try {
                repo.rescan()
            } finally {
                _scanning.value = false
            }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                SongsViewModel(PointifyApplication.get().libraryRepository)
            }
        }
    }
}
