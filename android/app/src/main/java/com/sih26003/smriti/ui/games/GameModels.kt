package com.sih26003.smriti.ui.games

import com.sih26003.smriti.data.local.*
import kotlinx.serialization.json.*
import kotlin.random.Random

data class QuizQuestion(val id: String, val prompt: String, val choices: List<String>, val answer: String,
    val hint: String = "Take your time. There is no rush.", val imagePath: String? = null)

/** Two consecutive correct answers raise the level; one incorrect answer lowers it. */
fun staircase(state: AdaptiveStateEntity, correct: Boolean): AdaptiveStateEntity {
    val streak = if (correct) state.consecutiveCorrect + 1 else 0
    val level = when { !correct -> state.difficultyLevel - 1; streak >= 2 -> state.difficultyLevel + 1; else -> state.difficultyLevel }
    return state.copy(difficultyLevel = level.coerceIn(1, 10), consecutiveCorrect = if (streak >= 2) 0 else streak)
}

private fun JsonObject.text(key: String) = (get(key) as? JsonPrimitive)?.contentOrNull.orEmpty()
private fun JsonObject.strings(key: String) = (get(key) as? JsonArray)?.mapNotNull { (it as? JsonPrimitive)?.contentOrNull }.orEmpty()

fun dynamicQuestions(config: GameConfigEntity?, fallback: List<QuizQuestion>): List<QuizQuestion> {
    if (config == null) return fallback
    val rows = runCatching { Json.parseToJsonElement(config.payload).jsonObject["rounds"]?.jsonArray }.getOrNull() ?: return fallback
    val instructions = runCatching { Json.parseToJsonElement(config.payload).jsonObject.text("instructions") }.getOrDefault("")
    val questions = rows.mapIndexedNotNull { index, element ->
        runCatching {
            val row = element.jsonObject
            val sequence = row.strings("sequence")
            val grid = row.strings("grid")
            val answer = row.text("answer").ifBlank { row.text("target") }.ifBlank { sequence.firstOrNull().orEmpty() }
            val explicit = row.strings("options").ifEmpty { row.strings("choices") }
            val choices = explicit.ifEmpty { sequence }.ifEmpty {
                answer.toIntOrNull()?.let { listOf((it - 1).toString(), it.toString(), (it + 1).toString()) }.orEmpty()
            }.filter { it.isNotBlank() }.distinct().shuffled()
            if (answer.isBlank() || answer !in choices || choices.size !in 2..6) return@runCatching null
            val prompt = row.text("prompt").ifBlank {
                when { sequence.isNotEmpty() -> "Which activity comes first?"
                    grid.isNotEmpty() -> "What comes next? ${grid.joinToString(" · ")}"; else -> "Find: $answer" }
            }
            QuizQuestion("${config.id}:$index", prompt, choices, answer, instructions.ifBlank { "Take your time." })
        }.getOrNull()
    }
    return questions.ifEmpty { fallback }
}

fun familyQuestions(cards: List<FamilyCardEntity>, random: Random = Random.Default): List<QuizQuestion> = cards.mapNotNull { card ->
    runCatching {
        val options = Json.parseToJsonElement(card.distractorOptions).jsonObject
        val relationship = options.text("mode") == "WHAT_RELATIONSHIP"
        val answer = (if (relationship) card.relationship else card.personName).trim()
        if (answer.isBlank()) return@runCatching null
        val pool = options.strings("options") + cards.map { if (relationship) it.relationship else it.personName } +
            if (relationship) listOf("Sister", "Brother", "Daughter", "Son", "Friend", "Grandchild")
            else listOf("Anjali", "Ranjit", "Madhuri", "Meban", "Lalruati", "Thoibi")
        val seen = mutableSetOf(answer.lowercase())
        val distractors = pool.map { it.trim() }.filter { it.isNotBlank() && seen.add(it.lowercase()) }.take(3)
        if (distractors.size != 3) return@runCatching null
        QuizQuestion(card.id, if (relationship) "What is ${card.personName}'s relationship to you?" else "Who is this family member?",
            (distractors + answer).shuffled(random), answer, imagePath = card.localImagePath)
    }.getOrNull()
}
