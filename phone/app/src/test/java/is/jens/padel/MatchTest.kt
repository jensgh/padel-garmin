package `is`.jens.padel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MatchTest {
    @Test fun sharedVectors() {
        val lines = javaClass.getResource("/vectors.txt")!!.readText().trim().lines()
        assertTrue(lines.size > 50)
        lines.forEach { l ->
            val (setup, log, want) = l.split(";", limit = 3)
            val (first, golden, need) = setup.split(",").map { it.toInt() }
            assertEquals(log, want, Match(first, log, golden, need).describe())
        }
    }

    @Test fun thirdDeuceIsGolden() {
        assertEquals("D1", Match(0, "000111").label)
        assertEquals("D2", Match(0, "00011101").label)
        assertEquals("GOLD", Match(0, "0001110101").label)
        assertEquals(1, Match(0, "00011101011").games[1])
    }

    @Test fun changeEndsAfterOddGames() {
        assertTrue(Match(0, "0000").changeEnds)
        assertTrue(!Match(0, "00000000").changeEnds)
    }
}
