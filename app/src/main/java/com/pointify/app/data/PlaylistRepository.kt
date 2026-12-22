package com.pointify.app.data

import android.content.Context
import com.pointify.app.data.db.Playlist
import com.pointify.app.data.db.PlaylistWithCount
import com.pointify.app.data.db.PointifyDatabase
import com.pointify.app.data.db.Song
import kotlinx.coroutines.flow.Flow

class PlaylistRepository(context: Context) {

    private val dao = PointifyDatabase.get(context.applicationContext).playlistDao()

    fun observeAll(): Flow<List<PlaylistWithCount>> = dao.observeAllWithCounts()
    fun observe(id: Long): Flow<Playlist?> = dao.observe(id)
    fun observeSongs(id: Long): Flow<List<Song>> = dao.observeSongs(id)

    suspend fun create(name: String): Long =
        dao.create(Playlist(name = name.trim(), createdAt = System.currentTimeMillis()))

    suspend fun rename(id: Long, name: String) = dao.rename(id, name.trim())
    suspend fun delete(id: Long) = dao.deleteById(id)
    suspend fun addSong(playlistId: Long, songId: Long) = dao.addSong(playlistId, songId)
    suspend fun removeSong(playlistId: Long, songId: Long) = dao.removeSong(playlistId, songId)
    suspend fun reorder(playlistId: Long, songIdsInOrder: List<Long>) =
        dao.reorder(playlistId, songIdsInOrder)
}
