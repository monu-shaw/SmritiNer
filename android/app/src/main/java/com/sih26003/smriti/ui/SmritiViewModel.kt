package com.sih26003.smriti.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.sih26003.smriti.data.local.ReminderEntity
import com.sih26003.smriti.data.local.SmritiRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SmritiViewModel(private val repository: SmritiRepository, private val sync: com.sih26003.smriti.data.PatientSync) : ViewModel() {
    fun wordListFactory() = com.sih26003.smriti.ui.games.DelayedWordListViewModel.Factory(repository)
    fun pictureFactory() = com.sih26003.smriti.ui.games.PictureSequenceViewModel.Factory(repository)
    fun nbackFactory() = com.sih26003.smriti.ui.games.NBackViewModel.Factory(repository)
    fun gameFactory(domain: String, fallback: List<com.sih26003.smriti.ui.games.QuizQuestion>) =
        com.sih26003.smriti.ui.games.QuizViewModel.Factory(repository, domain, fallback)
    val profile = sync.profile.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
    val configs = sync.configs.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val family = sync.family.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val setupBusy = kotlinx.coroutines.flow.MutableStateFlow(false)
    val setupError = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)
    val logoutBusy = kotlinx.coroutines.flow.MutableStateFlow(false)
    val logoutError = kotlinx.coroutines.flow.MutableStateFlow<String?>(null)

    fun logout() {
        if (logoutBusy.value || setupBusy.value) return
        logoutBusy.value = true
        logoutError.value = null
        viewModelScope.launch {
            try { sync.logout() }
            catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { logoutError.value = "Could not finish clearing this patient. Please try again." }
            finally { logoutBusy.value = false }
        }
    }

    fun setup(code: String? = null) {
        if (setupBusy.value) return
        setupBusy.value = true
        setupError.value = null
        viewModelScope.launch {
            try {
                if (code == null) { sync.demo(); repository.initialize() } else sync.pair(code)
            } catch (e: kotlinx.coroutines.CancellationException) { throw e }
            catch (_: Exception) { setupError.value = "Could not connect and save the offline bundle. Check the code and connection, then try again." }
            finally { setupBusy.value = false }
        }
    }
    val sessions = repository.sessions.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val reminders = repository.reminders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val pendingSyncCount = repository.pendingSyncCount.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    init {
        viewModelScope.launch { repository.initialize() }
    }

    fun saveSession(domain: String, correct: Int, total: Int) {
        val key = when (domain) {
            "Memory" -> "MEMORY"; "Attention" -> "ATTENTION"; "Daily routine" -> "ROUTINE"
            "Patterns" -> "PATTERN"; "Family faces" -> "FAMILY_FACE"; else -> domain
        }
        val difficulty = configs.value.firstOrNull { it.domain == key }?.difficultyLevel ?: 1
        viewModelScope.launch { repository.recordSession(key, correct, total, difficulty) }
    }

    fun completeReminder(reminder: ReminderEntity) {
        viewModelScope.launch { repository.completeReminder(reminder) }
    }

    class Factory(private val repository: SmritiRepository, private val sync: com.sih26003.smriti.data.PatientSync) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(SmritiViewModel::class.java))
            return SmritiViewModel(repository, sync) as T
        }
    }
}
