package com.example.musicplayer.data

import android.content.ContentResolver
import android.content.ContentUris
import android.provider.MediaStore
import androidx.core.net.toUri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException

class SongRepository(private val contentResolver: ContentResolver) {

    suspend fun loadSongs(): List<Song> = withContext(Dispatchers.IO) {
        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.ALBUM_ID,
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
            val duration = it.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)

            buildList {
                while (it.moveToNext()) {
                    add(
                        Song(
                            id = it.getLong(id),
                            title = it.getString(title).orEmpty(),
                            artist = it.getString(artist).knownOrNull(),
                            album = it.getString(album).knownOrNull(),
                            durationMs = it.getLong(duration),
                            artworkUri = ContentUris.withAppendedId(ALBUM_ART_URI, it.getLong(albumId)),
                        )
                    )
                }
            }
        }
    }

    private fun String?.knownOrNull(): String? =
        takeUnless { it.isNullOrBlank() || it == MediaStore.UNKNOWN_STRING }

    private companion object {
        val ALBUM_ART_URI = "content://media/external/audio/albumart".toUri()
    }
}
