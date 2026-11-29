package com.example.musicplayer.data

import android.content.ContentResolver
import android.provider.MediaStore
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class SongRepository(private val contentResolver: ContentResolver) {

    suspend fun loadSongs(): List<Song> = withContext(Dispatchers.IO) {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.TRACK,
            MediaStore.Audio.Media.DURATION,
        )
        val cursor = contentResolver.query(
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
            projection,
            "${MediaStore.Audio.Media.IS_MUSIC} != 0",
            null,
            "${MediaStore.Audio.Media.TITLE} COLLATE NOCASE ASC",
        ) ?: throw IOException("MediaStore query returned no cursor")

        cursor.use {
            val id = it.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val title = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artist = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val album = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val albumId = it.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val track = it.getColumnIndexOrThrow(MediaStore.Audio.Media.TRACK)
            val duration = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            buildList {
                while (it.moveToNext()) {
                    add(
                        Song(
                            id = it.getLong(id),
                            title = it.getString(title).orEmpty(),
                            artist = it.getString(artist).knownOrNull(),
                            album = it.getString(album).knownOrNull(),
                            albumId = it.getLong(albumId),
                            trackNumber = it.getInt(track),
                            durationMs = it.getLong(duration),
                        )
                    )
                }
            }
        }
    }

    private fun String?.knownOrNull(): String? =
        takeUnless { it.isNullOrBlank() || it == MediaStore.UNKNOWN_STRING }
}
