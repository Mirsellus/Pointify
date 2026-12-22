package com.pointify.app.playback

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.pointify.app.data.LibraryRepository
import com.pointify.app.data.PlaylistRepository
import com.pointify.app.data.db.Song
import com.pointify.app.data.library.MediaStoreScanner
import kotlinx.coroutines.flow.first

/**
 * Browse-tree contract for MediaLibraryService (Android Auto + other media browsers).
 *
 * MediaId encoding lets us recover the parent "context" when AA picks a song:
 *   Top-level browsables: "root", "songs", "albums", "artists", "playlists"
 *   Section children:     "album:<id>", "artist:<encoded>", "playlist:<id>"
 *   Playable leaves:      "<context>/<songId>" where <context> is one of the above
 *                         (or "songs/<id>" for the flat list).
 *
 * Plain "<songId>" is also accepted as a leaf (legacy in-app calls).
 */
object MediaItemTree {

    private const val ROOT = "root"
    private const val SECTION_SONGS = "songs"
    private const val SECTION_ALBUMS = "albums"
    private const val SECTION_ARTISTS = "artists"
    private const val SECTION_PLAYLISTS = "playlists"
    private const val ALBUM_PREFIX = "album:"
    private const val ARTIST_PREFIX = "artist:"
    private const val PLAYLIST_PREFIX = "playlist:"

    fun rootId(): String = ROOT

    fun rootItem(): MediaItem = browsable(ROOT, "Pointify")

    suspend fun childrenOf(
        parentId: String,
        lib: LibraryRepository,
        pl: PlaylistRepository
    ): List<MediaItem> = when {
        parentId == ROOT -> listOf(
            browsable(SECTION_SONGS, "Songs"),
            browsable(SECTION_ALBUMS, "Albums"),
            browsable(SECTION_ARTISTS, "Artists"),
            browsable(SECTION_PLAYLISTS, "Playlists")
        )
        parentId == SECTION_SONGS -> lib.observeSongs().first()
            .map { it.toBrowseItem(context = SECTION_SONGS) }
        parentId == SECTION_ALBUMS -> lib.observeAlbums().first().map {
            browsable(
                id = "$ALBUM_PREFIX${it.id}",
                title = it.name,
                subtitle = it.artist,
                art = it.artUri
            )
        }
        parentId == SECTION_ARTISTS -> lib.observeArtists().first().map {
            browsable(id = "$ARTIST_PREFIX${Uri.encode(it.name)}", title = it.name)
        }
        parentId == SECTION_PLAYLISTS -> pl.observeAll().first().map {
            browsable(id = "$PLAYLIST_PREFIX${it.id}", title = it.name)
        }
        parentId.startsWith(ALBUM_PREFIX) -> {
            val albumId = parentId.removePrefix(ALBUM_PREFIX).toLongOrNull() ?: return emptyList()
            lib.observeSongsByAlbum(albumId).first().map { it.toBrowseItem(context = parentId) }
        }
        parentId.startsWith(ARTIST_PREFIX) -> {
            val name = Uri.decode(parentId.removePrefix(ARTIST_PREFIX))
            lib.observeSongsByArtist(name).first().map { it.toBrowseItem(context = parentId) }
        }
        parentId.startsWith(PLAYLIST_PREFIX) -> {
            val plId = parentId.removePrefix(PLAYLIST_PREFIX).toLongOrNull() ?: return emptyList()
            pl.observeSongs(plId).first().map { it.toBrowseItem(context = parentId) }
        }
        else -> emptyList()
    }

    suspend fun resolveItem(
        mediaId: String,
        lib: LibraryRepository,
        pl: PlaylistRepository
    ): MediaItem? {
        if (mediaId == ROOT) return rootItem()
        when (mediaId) {
            SECTION_SONGS -> return browsable(SECTION_SONGS, "Songs")
            SECTION_ALBUMS -> return browsable(SECTION_ALBUMS, "Albums")
            SECTION_ARTISTS -> return browsable(SECTION_ARTISTS, "Artists")
            SECTION_PLAYLISTS -> return browsable(SECTION_PLAYLISTS, "Playlists")
        }
        if (mediaId.startsWith(ALBUM_PREFIX) && '/' !in mediaId) {
            val albumId = mediaId.removePrefix(ALBUM_PREFIX).toLongOrNull() ?: return null
            val name = lib.observeSongsByAlbum(albumId).first().firstOrNull()?.album ?: "Album"
            return browsable(mediaId, name)
        }
        if (mediaId.startsWith(ARTIST_PREFIX) && '/' !in mediaId) {
            return browsable(mediaId, Uri.decode(mediaId.removePrefix(ARTIST_PREFIX)))
        }
        if (mediaId.startsWith(PLAYLIST_PREFIX) && '/' !in mediaId) {
            return browsable(mediaId, "Playlist")
        }
        val parsed = parseLeaf(mediaId) ?: return null
        val song = lib.observeSongs().first().firstOrNull { it.id == parsed.songId } ?: return null
        return song.toPlayableItem(mediaId)
    }

    /**
     * Resolve a leaf mediaId into the full queue that should play, with the picked song first.
     * If the mediaId has no context (just a bare id), returns a single-item list.
     */
    suspend fun resolveQueue(
        mediaId: String,
        lib: LibraryRepository,
        pl: PlaylistRepository
    ): List<MediaItem> {
        val parsed = parseLeaf(mediaId) ?: return emptyList()
        val siblings: List<Song> = when (parsed.context) {
            SECTION_SONGS -> lib.observeSongs().first()
            null -> emptyList()
            else -> when {
                parsed.context.startsWith(ALBUM_PREFIX) -> {
                    val albumId = parsed.context.removePrefix(ALBUM_PREFIX).toLongOrNull()
                    if (albumId != null) lib.observeSongsByAlbum(albumId).first() else emptyList()
                }
                parsed.context.startsWith(ARTIST_PREFIX) -> {
                    val name = Uri.decode(parsed.context.removePrefix(ARTIST_PREFIX))
                    lib.observeSongsByArtist(name).first()
                }
                parsed.context.startsWith(PLAYLIST_PREFIX) -> {
                    val plId = parsed.context.removePrefix(PLAYLIST_PREFIX).toLongOrNull()
                    if (plId != null) pl.observeSongs(plId).first() else emptyList()
                }
                else -> emptyList()
            }
        }

        if (siblings.isEmpty()) {
            val single = lib.observeSongs().first().firstOrNull { it.id == parsed.songId }
            return single?.let { listOf(it.toPlayableItem(mediaId)) } ?: emptyList()
        }

        val startIndex = siblings.indexOfFirst { it.id == parsed.songId }.coerceAtLeast(0)
        val rotated = if (startIndex == 0) siblings else siblings.drop(startIndex) + siblings.take(startIndex)
        return rotated.map { it.toPlayableItem(leafIdFor(parsed.context, it.id)) }
    }

    private data class LeafId(val context: String?, val songId: Long)

    private fun parseLeaf(mediaId: String): LeafId? {
        val slash = mediaId.lastIndexOf('/')
        return if (slash < 0) {
            val id = mediaId.toLongOrNull() ?: return null
            LeafId(context = null, songId = id)
        } else {
            val ctx = mediaId.substring(0, slash)
            val id = mediaId.substring(slash + 1).toLongOrNull() ?: return null
            LeafId(context = ctx, songId = id)
        }
    }

    private fun leafIdFor(context: String?, songId: Long): String =
        if (context == null) songId.toString() else "$context/$songId"

    private fun browsable(
        id: String,
        title: String,
        subtitle: String? = null,
        art: Uri? = null
    ): MediaItem {
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setSubtitle(subtitle)
            .setArtworkUri(art)
            .setIsPlayable(false)
            .setIsBrowsable(true)
            .setMediaType(MediaMetadata.MEDIA_TYPE_FOLDER_MIXED)
            .build()
        return MediaItem.Builder()
            .setMediaId(id)
            .setMediaMetadata(metadata)
            .build()
    }

    private fun Song.toBrowseItem(context: String): MediaItem {
        val artUri = albumId?.let { MediaStoreScanner.albumArtUri(it) }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artUri)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .build()
        return MediaItem.Builder()
            .setMediaId("$context/$id")
            .setMediaMetadata(metadata)
            .build()
    }

    private fun Song.toPlayableItem(mediaId: String): MediaItem {
        val artUri = albumId?.let { MediaStoreScanner.albumArtUri(it) }
        val metadata = MediaMetadata.Builder()
            .setTitle(title)
            .setArtist(artist)
            .setAlbumTitle(album)
            .setArtworkUri(artUri)
            .setIsPlayable(true)
            .setIsBrowsable(false)
            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
            .build()
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setUri(uri)
            .setMediaMetadata(metadata)
            .build()
    }
}
