package com.sih26003.smriti.ui.games

import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class DelayedWordListTest {
    @Test fun allWordsHaveFourToEightAlphabeticLetters() {
        assertTrue(wordListVocabulary.size >= 8)
        assertEquals(wordListVocabulary.size, wordListVocabulary.distinct().size)
        assertTrue(wordListVocabulary.all { it.matches(Regex("[a-z]{4,8}")) })
    }

    @Test fun eachLevelHasNTargetsAndNPlusTwoUniqueChoices() {
        for (level in 1..6) repeat(30) { seed ->
            val round = makeDelayedWordRound(level, Random(seed))
            assertEquals(level, round.targets.size)
            assertEquals(level + 2, round.choices.size)
            assertEquals(level + 2, round.choices.distinct().size)
            assertTrue(round.choices.containsAll(round.targets))
            assertEquals(2, (round.choices.toSet() - round.targets.toSet()).size)
        }
    }

    @Test fun gradingRequiresExactlyTheOriginalWords() {
        val round = makeDelayedWordRound(3, Random(7))
        assertTrue(delayedWordAnswerCorrect(round, round.targets.reversed().toSet()))
        assertFalse(delayedWordAnswerCorrect(round, round.targets.drop(1).toSet()))
        assertFalse(delayedWordAnswerCorrect(round, round.choices.toSet()))
        val wrong = round.choices.first { it !in round.targets }
        assertFalse(delayedWordAnswerCorrect(round, (round.targets.drop(1) + wrong).toSet()))
    }

    @Test fun correctIncreasesImmediatelyWrongDecreasesAndBoundsHold() {
        assertEquals(2, nextWordListLevel(1, true))
        assertEquals(4, nextWordListLevel(3, true))
        assertEquals(2, nextWordListLevel(3, false))
        assertEquals(6, nextWordListLevel(6, true))
        assertEquals(1, nextWordListLevel(1, false))
    }

    @Test fun invalidStartingLevelsAreClamped() {
        assertEquals(1, makeDelayedWordRound(-2, Random(0)).targets.size)
        assertEquals(6, makeDelayedWordRound(20, Random(0)).targets.size)
        assertEquals(3, WORD_LIST_GAP_SECONDS)
    }
}
