package com.example.musicplayer

import com.example.musicplayer.data.matchesQuery
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SongSearchTest {

    @Test
    fun ignoresCaseAndAccents() {
        assertTrue(matchesQuery("solucao", "100 Anos / Solução"))
        assertTrue(matchesQuery("SOLUÇÃO", "solucao"))
    }

    @Test
    fun searchesEveryFieldAndSkipsMissingOnes() {
        assertTrue(matchesQuery("falamansa", "Xote", "Falamansa", null))
        assertTrue(matchesQuery("ao vivo", "Xote", null, "MTV Ao Vivo"))
        assertFalse(matchesQuery("rock", "Xote", null, null))
    }

    @Test
    fun blankQueryMatchesEverything() {
        assertTrue(matchesQuery("", "Xote"))
        assertTrue(matchesQuery("   ", null))
    }

    @Test
    fun ignoresSpacesAroundTheQuery() {
        assertTrue(matchesQuery("  xote ", "Xote dos Milagres"))
    }
}
