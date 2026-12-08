package com.sih26003.smriti.ui.games

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class PictureSequenceTest {
    @Test fun allPicturesAreUniqueAndAvailable() {
        assertEquals(10, pictureIds.size)
        assertEquals(pictureIds.size, pictureIds.toSet().size)
    }
    @Test fun roundsHaveTargetsAndTwoDistractors() {
        for (level in 2..6) repeat(30) { seed ->
            val round = makePictureRound(level, Random(seed))
            assertEquals(level, round.targets.size)
            assertEquals(level + 2, round.choices.size)
            assertEquals(round.choices.size, round.choices.toSet().size)
            assertTrue(round.choices.containsAll(round.targets))
        }
    }
    @Test fun orderMattersAndPartialOrExtraAnswersFail() {
        val round = makePictureRound(4, Random(2))
        assertTrue(pictureAnswerCorrect(round, round.targets))
        assertFalse(pictureAnswerCorrect(round, round.targets.reversed()))
        assertFalse(pictureAnswerCorrect(round, round.targets.dropLast(1)))
        assertFalse(pictureAnswerCorrect(round, round.targets + round.targets.first()))
    }
    @Test fun difficultyMovesOneStepAndStaysWithinBounds() {
        for (level in 2..6) {
            assertEquals((level + 1).coerceAtMost(6), nextPictureLevel(level, true))
            assertEquals((level - 1).coerceAtLeast(2), nextPictureLevel(level, false))
        }
        assertEquals(2, makePictureRound(-1).targets.size)
        assertEquals(6, makePictureRound(99).targets.size)
    }
}
