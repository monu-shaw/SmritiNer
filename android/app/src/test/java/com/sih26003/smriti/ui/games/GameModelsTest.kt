package com.sih26003.smriti.ui.games

import com.sih26003.smriti.data.local.*
import org.junit.Assert.*
import org.junit.Test
import kotlin.random.Random

class GameModelsTest {
    private val initial = AdaptiveStateEntity("MEMORY", 3, 0)
    private val fallback = listOf(QuizQuestion("offline", "Which fruit grows in Assam?", listOf("Mango", "Chair"), "Mango"))

    @Test fun twoCorrectStepUpAndOneIncorrectStepsDown() {
        val first = staircase(initial, true)
        assertEquals(3, first.difficultyLevel)
        assertEquals(1, first.consecutiveCorrect)
        val second = staircase(first, true)
        assertEquals(4, second.difficultyLevel)
        assertEquals(0, second.consecutiveCorrect)
        assertEquals(3, staircase(second, false).difficultyLevel)
    }

    @Test fun incorrectResetsTheStreakAndBoundsAreRespected() {
        assertEquals(0, staircase(staircase(initial, true), false).consecutiveCorrect)
        assertEquals(1, staircase(initial.copy(difficultyLevel = 1), false).difficultyLevel)
        assertEquals(10, staircase(initial.copy(difficultyLevel = 10, consecutiveCorrect = 1), true).difficultyLevel)
    }

    @Test fun everyBackendRoundShapeLoads() {
        val examples = listOf(
            "MEMORY" to """{"prompt":"Remember Anjali","answer":"Anjali","options":["Anjali","Ranjit","Majuli"]}""",
            "ATTENTION" to """{"target":"Majuli","options":["Majuli","Shillong","Anjali"]}""",
            "ROUTINE" to """{"sequence":["Wake up","Have tea","Rest"]}""",
            "PATTERN" to """{"grid":[1,2,3,4],"answer":5}""",
        )
        examples.forEach { (domain, row) ->
            val result = dynamicQuestions(GameConfigEntity("configured", domain, 2, """{"rounds":[$row]}"""), fallback)
            assertEquals("configured:0", result.single().id)
            assertTrue(result.single().answer in result.single().choices)
        }
    }

    @Test fun missingMalformedAndUnanswerablePayloadsFallBack() {
        assertEquals(fallback, dynamicQuestions(null, fallback))
        listOf("broken", "{}", """{"rounds":[{"answer":"missing","options":["one","two"]}]}""").forEach {
            assertEquals(fallback, dynamicQuestions(GameConfigEntity("bad", "MEMORY", 1, it), fallback))
        }
    }

    @Test fun familyAlwaysHasFourDistinctShuffledChoicesAndOneCorrect() {
        val card = FamilyCardEntity("photo", "Anjali", "Daughter", "/internal/photo.jpg", """{"options":["Anjali","anjali","","Ranjit","Ranjit"]}""")
        repeat(10) { seed ->
            val question = familyQuestions(listOf(card), Random(seed)).single()
            assertEquals(4, question.choices.size)
            assertEquals(4, question.choices.map { it.lowercase() }.distinct().size)
            assertEquals(1, question.choices.count { it == question.answer })
            assertEquals(card.localImagePath, question.imagePath)
        }
    }

    @Test fun relationshipPromptUsesTheNameAndRelationshipAnswer() {
        val card = FamilyCardEntity("photo", "Anjali", "Daughter", "/internal/photo.jpg", """{"mode":"WHAT_RELATIONSHIP","options":["Son","Friend","Sister"]}""")
        val question = familyQuestions(listOf(card), Random(0)).single()
        assertTrue(question.prompt.contains("Anjali"))
        assertEquals("Daughter", question.answer)
        assertEquals(4, question.choices.size)
    }
}
