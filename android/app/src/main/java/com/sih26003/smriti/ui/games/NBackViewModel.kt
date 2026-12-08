package com.sih26003.smriti.ui.games

import android.os.SystemClock
import androidx.lifecycle.*
import com.sih26003.smriti.data.local.SmritiRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

enum class NBackPhase { READY, WARMUP, QUESTION, FEEDBACK, COMPLETE }
data class NBackState(
    val phase: NBackPhase = NBackPhase.READY,
    val pictures: List<String> = emptyList(),
    val index: Int = 0,
    val score: Int = 0,
    val correct: Boolean = false,
    val saving: Boolean = false,
    val error: String? = null,
)
class NBackViewModel(private val repository: SmritiRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(NBackState())
    val state = mutableState.asStateFlow()
    private var startedAt = 0L
    private var pendingAnswer: Boolean? = null
    private var latency = 0L

    fun start() {
        if (state.value.phase !in listOf(NBackPhase.READY, NBackPhase.COMPLETE)) return
        mutableState.value = NBackState(phase = NBackPhase.WARMUP, pictures = makeNBackPictures())
    }
    fun next() {
        val s = state.value
        if (s.phase != NBackPhase.WARMUP && s.phase != NBackPhase.FEEDBACK) return
        pendingAnswer = null
        if (s.index == s.pictures.lastIndex) mutableState.value = s.copy(phase = NBackPhase.COMPLETE)
        else {
            startedAt = SystemClock.elapsedRealtime()
            mutableState.value = s.copy(phase = NBackPhase.QUESTION, index = s.index + 1, error = null)
        }
    }
    fun answer(same: Boolean) {
        val s = state.value
        if (s.phase != NBackPhase.QUESTION || s.saving || (pendingAnswer != null && pendingAnswer != same)) return
        val expected = nBackMatches(s.pictures, s.index) ?: return
        if (pendingAnswer == null) {
            pendingAnswer = same
            latency = (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(0)
        }
        val correct = same == expected
        mutableState.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.recordDelayedWordList(correct, latency, 1, NBACK_MODE) }
                mutableState.value = s.copy(phase = NBackPhase.FEEDBACK, correct = correct, score = s.score + if (correct) 1 else 0)
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutableState.value = s.copy(error = "Could not save. Please retry the same answer.") }
        }
    }
    class Factory(private val repository: SmritiRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = NBackViewModel(repository) as T
    }
}

