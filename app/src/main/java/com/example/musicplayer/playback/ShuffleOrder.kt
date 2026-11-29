package com.example.musicplayer.playback

import kotlin.random.Random

/**
 * A random order of the indices `0 until count` that starts at [first], so every song
 * plays once before the queue ends.
 */
fun shuffledOrder(count: Int, first: Int, random: Random = Random.Default): IntArray {
    if (first !in 0 until count) return IntArray(0)
    val others = (0 until count).filter { it != first }.shuffled(random)
    return (listOf(first) + others).toIntArray()
}
