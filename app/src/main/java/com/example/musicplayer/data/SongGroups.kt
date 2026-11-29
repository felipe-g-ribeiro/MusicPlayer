package com.example.musicplayer.data

/** An album or an artist, with the songs that play when it is chosen. */
data class SongGroup(
    val key: String,
    /** Null when the files do not say. */
    val name: String?,
    /** The album's artist. Null when unknown, mixed, or when the group is an artist. */
    val artist: String?,
    val hasSeveralArtists: Boolean,
    val songs: List<Song>,
)

// Alphabetical ignoring case and accents, with the unnamed group at the end.
private val byName = compareBy<SongGroup>({ it.name == null }, { it.name?.normalized() })

// Songs without a track number go after the numbered ones.
private val byTrack = compareBy<Song>(
    { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE },
    { it.title.normalized() },
)

/** Grouped by id, because different albums can share a name. */
fun albumGroups(songs: List<Song>): List<SongGroup> =
    songs.groupBy { it.albumId }
        .map { (albumId, tracks) ->
            val artists = tracks.map { it.artist }.distinct()
            SongGroup(
                key = albumId.toString(),
                name = tracks.first().album,
                artist = artists.singleOrNull(),
                hasSeveralArtists = artists.size > 1,
                songs = tracks.sortedWith(byTrack),
            )
        }
        .sortedWith(byName)

fun artistGroups(songs: List<Song>): List<SongGroup> =
    songs.groupBy { it.artist }
        .map { (artist, tracks) ->
            SongGroup(
                key = artist.orEmpty(),
                name = artist,
                artist = null,
                hasSeveralArtists = false,
                songs = tracks.sortedWith(
                    compareBy<Song> { it.album?.normalized().orEmpty() }
                        .thenBy { it.albumId }
                        .then(byTrack)
                ),
            )
        }
        .sortedWith(byName)
