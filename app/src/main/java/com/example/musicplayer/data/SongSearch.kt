package com.example.musicplayer.data

import java.text.Normalizer

private val diacritics = Regex("\\p{Mn}+")

/** Drops case and accents, so "solucao" finds "Solução". */
internal fun String.normalized(): String =
    Normalizer.normalize(this, Normalizer.Form.NFD).replace(diacritics, "").lowercase()

/** True if any of [fields] contains [query]. A blank query matches everything. */
fun matchesQuery(query: String, vararg fields: String?): Boolean {
    val wanted = query.trim().normalized()
    return wanted.isEmpty() || fields.any { it != null && wanted in it.normalized() }
}

fun Song.matches(query: String): Boolean = matchesQuery(query, title, artist, album)
