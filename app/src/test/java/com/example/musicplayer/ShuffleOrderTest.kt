package com.example.musicplayer

import com.example.musicplayer.playback.shuffledOrder
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.random.Random

class ShuffleOrderTest {

    @Test
    fun startsAtCurrentSongAndHasEverySongOnce() {
        repeat(50) { seed ->
            val order = shuffledOrder(count = 10, first = 7, random = Random(seed))

            assertEquals(7, order.first())
            assertEquals((0..9).toList(), order.sorted())
        }
    }

    @Test
    fun handlesEmptyAndSingleSongQueues() {
        assertArrayEquals(IntArray(0), shuffledOrder(count = 0, first = 0))
        assertArrayEquals(intArrayOf(0), shuffledOrder(count = 1, first = 0))
    }
}
