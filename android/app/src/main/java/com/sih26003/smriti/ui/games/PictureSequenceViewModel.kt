package com.sih26003.smriti.ui.games

import android.os.SystemClock
import androidx.lifecycle.*
import com.sih26003.smriti.data.local.SmritiRepository
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

enum class PicturePhase { LOADING, READY, SHOW, RECALL, FEEDBACK }
data class PictureState(
    val phase: PicturePhase = PicturePhase.LOADING,
    val level: Int = 2,
    val round: PictureRound = PictureRound(emptyList(), emptyList()),
    val index: Int = 0,
    val answer: List<String> = emptyList(),
    val correct: Boolean = false,
    val nextLevel: Int = 2,
    val saving: Boolean = false,
    val error: String? = null,
)
class PictureSequenceViewModel(private val repository: SmritiRepository) : ViewModel() {
    private val mutableState = MutableStateFlow(PictureState())
    val state = mutableState.asStateFlow()
    private var startedAt = 0L
    private var latency: Long? = null
    init { viewModelScope.launch {
        try {
            val level = withContext(Dispatchers.IO) { repository.difficulty(PICTURE_MODE, 2).difficultyLevel.coerceIn(2, 6) }
            round(level)
        } catch (e: CancellationException) { throw e }
        catch (_: Exception) { mutableState.value = PictureState(error = "Could not load. Please go back and try again.") }
    } }
    private fun round(level: Int) {
        latency = null
        mutableState.value = PictureState(phase = PicturePhase.READY, level = level, round = makePictureRound(level))
    }
    fun start() {
        if (state.value.phase == PicturePhase.READY) mutableState.value = state.value.copy(phase = PicturePhase.SHOW)
    }
    fun tick() {
        val s = state.value
        if (s.phase != PicturePhase.SHOW) return
        if (s.index + 1 < s.round.targets.size) mutableState.value = s.copy(index = s.index + 1)
        else {
            startedAt = SystemClock.elapsedRealtime()
            mutableState.value = s.copy(phase = PicturePhase.RECALL)
        }
    }
    fun choose(id: String) {
        val s = state.value
        if (s.phase != PicturePhase.RECALL || s.saving || id !in s.round.choices || id in s.answer || s.answer.size >= s.level) return
        latency = null
        mutableState.value = s.copy(answer = s.answer + id, error = null)
    }
    fun undo() {
        val s = state.value
        if (s.phase == PicturePhase.RECALL && !s.saving) {
            latency = null
            mutableState.value = s.copy(answer = s.answer.dropLast(1), error = null)
        }
    }
    fun check() {
        val s = state.value
        if (s.phase != PicturePhase.RECALL || s.saving || s.answer.size != s.level) return
        val correct = pictureAnswerCorrect(s.round, s.answer)
        val elapsed = latency ?: (SystemClock.elapsedRealtime() - startedAt).coerceAtLeast(0).also { latency = it }
        mutableState.value = s.copy(saving = true, error = null)
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { repository.recordDelayedWordList(correct, elapsed, s.level, PICTURE_MODE) }
                mutableState.value = s.copy(phase = PicturePhase.FEEDBACK, correct = correct, nextLevel = nextPictureLevel(s.level, correct))
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { mutableState.value = s.copy(error = "Could not save. Please tap Check again.") }
        }
    }
    fun next() { if (state.value.phase == PicturePhase.FEEDBACK) round(state.value.nextLevel) }
    class Factory(private val repository: SmritiRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = PictureSequenceViewModel(repository) as T
    }
}

