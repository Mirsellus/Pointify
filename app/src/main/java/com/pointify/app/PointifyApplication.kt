package com.pointify.app

import android.app.Application
import com.pointify.app.data.LibraryRepository
import com.pointify.app.data.PlaylistRepository
import com.pointify.app.playback.PlayerHolder

class PointifyApplication : Application() {
    val libraryRepository: LibraryRepository by lazy { LibraryRepository(this) }
    val playlistRepository: PlaylistRepository by lazy { PlaylistRepository(this) }
    val playerHolder: PlayerHolder by lazy { PlayerHolder(this) }

    override fun onCreate() {
        super.onCreate()
        instance = this
        playerHolder.init()
    }

    override fun onTerminate() {
        playerHolder.release()
        super.onTerminate()
    }

    companion object {
        private lateinit var instance: PointifyApplication
        fun get(): PointifyApplication = instance
    }
}
