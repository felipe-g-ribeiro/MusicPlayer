package com.example.musicplayer

import com.example.musicplayer.data.Song
import com.example.musicplayer.data.albumGroups
import com.example.musicplayer.data.artistGroups
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SongGroupsTest {

    private fun song(
        id: Long,
        artist: String? = "Ana",
        album: String? = "Disco",
        albumId: Long = 1,
        track: Int = 0,
        title: String = "m$id",
    ) = Song(id, title, artist, album, albumId, track, durationMs = 1000)

    @Test
    fun keepsAlbumsWithTheSameNameApart() {
        val groups = albumGroups(listOf(song(1, albumId = 1), song(2, "Bia", albumId = 2)))

        assertEquals(listOf(listOf(1L), listOf(2L)), groups.map { group -> group.songs.map { it.id } })
    }

    @Test
    fun ordersAlbumByTrackAndPutsUnnumberedSongsLast() {
        val songs = listOf(song(1, track = 0), song(2, track = 2), song(3, track = 1))

        assertEquals(listOf(3L, 2L, 1L), albumGroups(songs).single().songs.map { it.id })
    }

    @Test
    fun marksAlbumWithSeveralArtists() {
        val group = albumGroups(listOf(song(1, "Ana"), song(2, "Bia"))).single()

        assertTrue(group.hasSeveralArtists)
        assertNull(group.artist)
    }

    @Test
    fun sortsArtistsIgnoringAccentsWithUnknownLast() {
        val songs = listOf(song(1, null), song(2, "Zeca"), song(3, "Álvaro"), song(4, "bia"))

        assertEquals(listOf("Álvaro", "bia", "Zeca", null), artistGroups(songs).map { it.name })
    }

    @Test
    fun artistHasOnlyOwnSongsOrderedByAlbumThenTrack() {
        val songs = listOf(
            song(1, "Ana", "B", albumId = 2, track = 1),
            song(2, "Ana", "A", albumId = 1, track = 2),
            song(3, "Bia", "A", albumId = 1, track = 1),
            song(4, "Ana", "A", albumId = 1, track = 1),
        )

        assertEquals(listOf(4L, 2L, 1L), artistGroups(songs).first().songs.map { it.id })
    }
}
