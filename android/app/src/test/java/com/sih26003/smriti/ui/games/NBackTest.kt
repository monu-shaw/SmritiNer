package com.sih26003.smriti.ui.games

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class NBackTest {
    @Test fun warmupAndInvalidIndicesAreNeverScored() {
        val pictures = listOf("apple", "apple")
        assertNull(nBackMatches(pictures, 0))
        assertNull(nBackMatches(pictures, -1))
        assertNull(nBackMatches(pictures, 2))
        assertNull(nBackMatches(emptyList(), 1))
    }
    @Test fun comparisonUsesImmediatelyPreviousNotFirstPicture() {
        val pictures = listOf("apple", "banana", "banana", "apple")
        assertEquals(false, nBackMatches(pictures, 1))
        assertEquals(true, nBackMatches(pictures, 2))
        assertEquals(false, nBackMatches(pictures, 3))
    }
    @Test fun generatedSessionsHaveTwelveBalancedTrialsAndValidAssets() {
        repeat(100) { seed ->
            val pictures = makeNBackPictures(Random(seed))
            assertEquals(13, pictures.size)
            assertTrue(pictures.all { it in pictureIds })
            assertEquals(6, (1 until pictures.size).count { nBackMatches(pictures, it) == true })
            assertEquals(6, (1 until pictures.size).count { nBackMatches(pictures, it) == false })
        }
    }
    @Test fun seededGenerationIsRepeatable() {
        assertEquals(makeNBackPictures(Random(4)), makeNBackPictures(Random(4)))
    }
}
