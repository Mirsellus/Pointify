package com.pointify.app.data.m3u

import com.pointify.app.data.db.Song

object M3uExporter {
    fun build(songs: List<Song>): String = buildString {
        appendLine("#EXTM3U")
        songs.forEach { s ->
            val durSec = (s.durationMs / 1000).toInt().coerceAtLeast(0)
            val display = listOfNotNull(
                s.artist?.takeIf { it.isNotBlank() },
                s.title.takeIf { it.isNotBlank() }
            ).joinToString(" - ").ifEmpty { "Unknown" }
            appendLine("#EXTINF:$durSec,$display")
            appendLine(s.filePath ?: s.uri)
        }
    }
}
