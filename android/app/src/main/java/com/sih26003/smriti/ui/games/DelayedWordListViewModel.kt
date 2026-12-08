package com.sih26003.smriti.ui.games

import android.os.SystemClock
import androidx.lifecycle.*
import com.sih26003.smriti.data.local.SmritiRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

enum class WordListPhase { LOADING, MEMORIZE, GAP, RECALL, FEEDBACK }
data class WordListState(
    val phase: WordListPhase = WordListPhase.LOADING,
    val level: Int = 1,
    val round: DelayedWordRound = DelayedWordRound(emptyList(), emptyList()),
    val seconds: Int = WORD_LIST_GAP_SECONDS,
    val selected: Set<String> = emptySet(),
    val correct: Boolean = false,
    val nextLevel: Int = 1,
    val saving: Boolean = false,
    val error: String? = null,
)

class DelayedWordListViewModel(private val repository: SmritiRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(WordListState())
    val state = mutableState.asStateFlow()
    private var recallStartedAt = 0L
    private var latency: Long? = null

    init { viewModelScope.launch {
        try {
            val level = withContext(Dispatchers.IO) { repository.difficulty(WORD_LIST_MODE, 1).difficultyLevel.coerceIn(1, 6) }
            startRound(level)
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { mutableState.value = WordListState(error = "Could not load this activity. Please go back and try again.") }
    } }

    private fun startRound(level: Int) {
        latency = null
        recallStartedAt = 0
        mutableState.value = WordListState(phase = WordListPhase.MEMORIZE, level = level, round = makeDelayedWordRound(level))
    }

    fun ready() {
        if (state.value.phase == WordListPhase.MEMORIZE) mutableState.value = state.value.copy(phase = WordListPhase.GAP)
    }

    fun tick() {
        val current = state.value
        if (current.phase != WordListPhase.GAP) return
        if (current.seconds > 1) mutableState.value = current.copy(seconds = current.seconds - 1)
        else {
            recallStartedAt = SystemClock.elapsedRealtime()
            mutableState.value = current.copy(phase = WordListPhase.RECALL, seconds = 0)
        }
    }

    fun toggle(word: String) {
        val current = state.value
        if (current.phase != WordListPhase.RECALL || current.saving || word !in current.round.choices) return
        latency = null
        val selected = if (word in current.selected) current.selected - word else {
            if (current.selected.size >= current.level) return
            current.selected + word
        }
        mutableState.value = current.copy(selected = selected, error = null)
    }

    fun check() {
        val current = state.value
        if (current.phase != WordListPhase.RECALL || current.saving || current.selected.size != current.level) return
        val correct = delayedWordAnswerCorrect(current.round, current.selected)
        val elapsed = latency ?: (SystemClock.elapsedRealtime() - recallStartedAt).coerceAtLeast(0).also { latency = it }
        mutableState.value = current.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.recordDelayedWordList(correct, elapsed, current.level) }
                mutableState.value = current.copy(phase = WordListPhase.FEEDBACK, correct = correct, nextLevel = nextWordListLevel(current.level, correct))
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutableState.value = current.copy(error = "Your answer could not be saved. Please tap Check again.") }
        }
    }

    fun next() { if (state.value.phase == WordListPhase.FEEDBACK) startRound(state.value.nextLevel) }

    class Factory(private val repository: SmritiRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = DelayedWordListViewModel(repository) as T
    }
}
