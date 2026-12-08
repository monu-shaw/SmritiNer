package com.sih26003.smriti.ui.games

import android.os.SystemClock
import androidx.lifecycle.*
import com.sih26003.smriti.data.local.SmritiRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

data class QuizState(
    val loading: Boolean = true,
    val questions: List<QuizQuestion> = emptyList(),
    val index: Int = 0,
    val level: Int = 1,
    val locale: String = "en",
    val saving: Boolean = false,
    val feedback: String? = null,
    val error: String? = null,
    val finished: Boolean = false,
)

class QuizViewModel(private val repository: SmritiRepository, private val domain: String, fallback: List<QuizQuestion>) : ViewModel() {
    private val mutableState = MutableStateFlow(QuizState())
    val state = mutableState.asStateFlow()
    private var shownAt: Long = 0
    private var pendingAnswer: Pair<Boolean, Long>? = null
    private var photoSnapshots: List<String> = emptyList()

    init {
        viewModelScope.launch {
            try {
                val loaded = withContext(Dispatchers.IO) {
                    val config = repository.gameConfig(domain)
                    val rounds = if (domain == "FAMILY_FACE") {
                        val cards = repository.familyCards()
                        photoSnapshots = cards.map { it.localImagePath }
                        familyQuestions(cards)
                    } else dynamicQuestions(config, fallback)
                    QuizState(loading = false, questions = rounds, level = repository.difficulty(domain, config?.difficultyLevel ?: 1).difficultyLevel, locale = repository.language())
                }
                mutableState.value = loaded
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutableState.value = QuizState(loading = false, error = "Could not load this activity. Please go back and try again.") }
        }
    }

    fun markVisible() { if (shownAt == 0L) shownAt = SystemClock.elapsedRealtime() }
    fun close() {
        viewModelScope.launch(Dispatchers.IO) { photoSnapshots.forEach { java.io.File(it).delete() }; photoSnapshots = emptyList() }
    }

    fun answer(choice: String) {
        val current = mutableState.value
        if (current.saving || current.feedback != null || current.finished || shownAt == 0L) return
        val question = current.questions.getOrNull(current.index) ?: return
        // Freeze response timing before any disk I/O, and retain it for a failed-save retry.
        val result = pendingAnswer ?: ((choice == question.answer) to (SystemClock.elapsedRealtime() - shownAt).coerceAtLeast(0)).also { pendingAnswer = it }
        mutableState.value = current.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                val next = withContext(Dispatchers.IO) { repository.recordAnswer(domain, result.first, result.second, current.level) }
                mutableState.value = current.copy(level = next.difficultyLevel, feedback = if (result.first) "Well done! Thank you for trying." else "Thank you for trying. The answer is ${question.answer}. Let's keep going.")
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutableState.value = current.copy(error = "Your answer could not be saved. Tap an answer to retry.") }
        }
    }

    fun next() {
        val current = mutableState.value
        if (current.feedback == null || current.saving) return
        pendingAnswer = null
        shownAt = 0
        mutableState.value = if (current.index == current.questions.lastIndex) current.copy(finished = true)
            else current.copy(index = current.index + 1, feedback = null, error = null)
    }

    class Factory(private val repository: SmritiRepository, private val domain: String, private val fallback: List<QuizQuestion>) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = QuizViewModel(repository, domain, fallback) as T
    }
}
