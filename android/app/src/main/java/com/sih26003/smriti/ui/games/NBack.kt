package com.sih26003.smriti.ui.games

import kotlin.random.Random

const val NBACK_MODE = "NBACK_PICTURES_1"
const val NBACK_QUESTIONS = 12

/** One warm-up picture followed by a balanced mix of same/different trials. */
fun makeNBackPictures(random: Random = Random.Default): List<String> {
    val matches = (List(NBACK_QUESTIONS / 2) { true } + List(NBACK_QUESTIONS / 2) { false }).shuffled(random)
    val pictures = mutableListOf(pictureIds.random(random))
    matches.forEach { same ->
        pictures.add(if (same) pictures.last() else pictureIds.filter { it != pictures.last() }.random(random))
    }
    return pictures
}

/** The first picture is not scored: it has no preceding item. */
fun nBackMatches(pictures: List<String>, index: Int): Boolean? =
    if (index in 1 until pictures.size) pictures[index] == pictures[index - 1] else null

