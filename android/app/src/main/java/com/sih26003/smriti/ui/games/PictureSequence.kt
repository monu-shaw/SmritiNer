package com.sih26003.smriti.ui.games

import kotlin.random.Random

const val PICTURE_MODE = "PICTURES_FORWARD"
val pictureIds = listOf("apple", "banana", "bike", "colt_car_yellow", "hamburger", "lemons", "orange", "pineapple", "sm2", "smile")
data class PictureRound(val targets: List<String>, val choices: List<String>)
fun makePictureRound(level: Int, random: Random = Random.Default): PictureRound {
    val pool = pictureIds.shuffled(random).take(level.coerceIn(2, 6) + 2)
    return PictureRound(pool.take(level.coerceIn(2, 6)), pool.shuffled(random))
}
fun pictureAnswerCorrect(round: PictureRound, answer: List<String>): Boolean = answer == round.targets
fun nextPictureLevel(level: Int, correct: Boolean): Int = (level.coerceIn(2, 6) + if (correct) 1 else -1).coerceIn(2, 6)

