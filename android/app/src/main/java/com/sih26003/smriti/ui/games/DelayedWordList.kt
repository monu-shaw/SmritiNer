package com.sih26003.smriti.ui.games

import kotlin.random.Random

const val WORD_LIST_MODE = "WORDLIST_DELAYED"
const val WORD_LIST_GAP_SECONDS = 3

val wordListVocabulary = listOf(
    "mango", "lemon", "apple", "banana", "orange", "papaya", "guava", "coconut",
    "flower", "garden", "bamboo", "river", "forest", "valley", "mountain", "sunrise",
    "basket", "market", "window", "pillow", "blanket", "bottle", "spoon", "plate",
    "chair", "table", "candle", "ribbon", "button", "cotton", "jacket", "sandal",
    "family", "friend", "sister", "brother", "school", "village", "temple", "bridge",
    "rabbit", "parrot", "turtle", "kitten", "puppy", "butter", "honey", "peanut",
)

data class DelayedWordRound(val targets: List<String>, val choices: List<String>)

fun makeDelayedWordRound(level: Int, random: Random = Random.Default): DelayedWordRound {
    val count = level.coerceIn(1, 6)
    val words = wordListVocabulary.shuffled(random).take(count + 2)
    return DelayedWordRound(words.take(count), words.shuffled(random))
}

fun delayedWordAnswerCorrect(round: DelayedWordRound, selected: Set<String>): Boolean = selected == round.targets.toSet()
fun nextWordListLevel(level: Int, correct: Boolean): Int = (level.coerceIn(1, 6) + if (correct) 1 else -1).coerceIn(1, 6)
