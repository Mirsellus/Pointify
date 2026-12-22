package com.pointify.app.data

import android.content.Context
import android.net.Uri
import com.pointify.app.data.db.PointifyDatabase
import com.pointify.app.data.db.Song
import com.pointify.app.data.library.MediaStoreScanner
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

data class AlbumSummary(
    val id: Long,
    val name: String,
    val artist: String?,
    val songCount: Int,
    val artUri: Uri?
)

data class ArtistSummary(
    val name: String,
    val songCount: Int,
    val albumCount: Int
)

class LibraryRepository(context: Context) {

    private val appContext = context.applicationContext
    private val db = PointifyDatabase.get(appContext)
    private val scanner = MediaStoreScanner(appContext)

    fun observeSongs(): Flow<List<Song>> = db.songDao().observeAll()

    fun observeAlbums(): Flow<List<AlbumSummary>> = observeSongs().map { songs ->
        songs
            .filter { it.albumId != null }
            .groupBy { it.albumId!! }
            .map { (albumId, items) ->
                val name = items.firstOrNull { !it.album.isNullOrBlank() }?.album ?: "Unknown album"
                val dominantArtist = items
                    .mapNotNull { it.artist }
                    .groupBy { it }
                    .maxByOrNull { it.value.size }
                    ?.key
                AlbumSummary(
                    id = albumId,
                    name = name,
                    artist = dominantArtist,
                    songCount = items.size,
                    artUri = MediaStoreScanner.albumArtUri(albumId)
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun observeArtists(): Flow<List<ArtistSummary>> = observeSongs().map { songs ->
        songs
            .groupBy { it.artist?.takeIf { a -> a.isNotBlank() } ?: "Unknown artist" }
            .map { (name, list) ->
                ArtistSummary(
                    name = name,
                    songCount = list.size,
                    albumCount = list.mapNotNull { it.albumId }.distinct().size
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun observeSongsByAlbum(albumId: Long): Flow<List<Song>> = observeSongs().map { all ->
        val ciString: Comparator<String> = String.CASE_INSENSITIVE_ORDER
        all.filter { it.albumId == albumId }
            .sortedWith(
                compareBy<Song> { it.trackNumber ?: Int.MAX_VALUE }
                    .thenBy(ciString, Song::title)
            )
    }

    fun observeSongsByArtist(artistName: String): Flow<List<Song>> = observeSongs().map { all ->
        val ciString: Comparator<String> = String.CASE_INSENSITIVE_ORDER
        val ciNullableString: Comparator<String?> = nullsLast(ciString)
        val unknown = artistName == "Unknown artist"
        all.filter {
            if (unknown) it.artist.isNullOrBlank() else it.artist == artistName
        }.sortedWith(
            compareBy(ciNullableString, Song::album)
                .thenBy { it.trackNumber ?: Int.MAX_VALUE }
                .thenBy(ciString, Song::title)
        )
    }

    suspend fun rescan() {
        val scanned = scanner.scan()
        db.songDao().upsertAll(scanned)
        db.songDao().deleteMissing(scanned.map { it.id })
    }
}
