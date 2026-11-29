package com.example.musicplayer.data

import android.content.ContentUris
import android.net.Uri
import androidx.core.net.toUri

data class Song(
    val id: Long,
    val title: String,
    val artist: String?,
    val album: String?,
    val albumId: Long,
    /** As MediaStore reports it: disc * 1000 + track, or 0 when unknown. */
    val trackNumber: Int,
    val durationMs: Long,
) {
    // Computed, so unit tests can create songs without Android's Uri.
    val artworkUri: Uri
        get() = ContentUris.withAppendedId("content://media/external/audio/albumart".toUri(), albumId)
}
