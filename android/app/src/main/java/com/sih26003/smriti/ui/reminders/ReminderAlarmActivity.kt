package com.sih26003.smriti.ui.reminders

import android.content.Intent
import android.media.*
import android.os.*
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.activity.*
import androidx.activity.compose.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sih26003.smriti.SmritiApplication
import com.sih26003.smriti.data.alarm.*
import com.sih26003.smriti.data.local.ReminderEntity
import com.sih26003.smriti.data.local.ReminderAlertEntity
import com.sih26003.smriti.ui.theme.SmritiTheme
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import java.util.Locale

class ReminderAlarmActivity : ComponentActivity() {
    private var alarmIntent by mutableStateOf<Intent?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 27) { setShowWhenLocked(true); setTurnScreenOn(true) }
        else @Suppress("DEPRECATION") window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        alarmIntent = intent
        setContent {
            SmritiTheme {
                val launch = alarmIntent
                val id = launch?.getStringExtra("id").orEmpty()
                val occurrence = launch?.getStringExtra("occurrence").orEmpty()
                if (id.isNotEmpty() && occurrence.isNotEmpty()) {
                    val vm: ReminderAlarmViewModel = viewModel(key = "$id:$occurrence", factory = ReminderAlarmViewModel.Factory(application as SmritiApplication, id, occurrence))
                    key(occurrence) { AlarmScreen(vm, id) { finish() } }
                } else SideEffect { finish() }
            }
        }
    }

    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); setIntent(intent); alarmIntent = intent }
}

data class AlarmScreenState(val loading: Boolean = true, val reminder: ReminderEntity? = null, val resolved: Boolean = false, val alert: ReminderAlertEntity? = null)

class ReminderAlarmViewModel(private val app: SmritiApplication, private val id: String, private val occurrence: String) : ViewModel() {
    val state = combine(app.database.reminderDao().observe(id), app.database.reminderDao().observeAlert(id)) { row, alert ->
        AlarmScreenState(false, row, row?.enabled != true || alert?.occurrenceId != occurrence || alert.status != "RINGING", alert)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AlarmScreenState())
    val busy = MutableStateFlow(false)
    val error = MutableStateFlow<String?>(null)

    fun act(snooze: Boolean) {
        if (busy.value) return
        busy.value = true
        error.value = null
        viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) {
                    val actions = ReminderAlarmActions(app)
                    if (snooze) actions.snooze(id, occurrence) else actions.done(id, occurrence)
                }
            } catch (e: CancellationException) { throw e }
            catch (_: Exception) { error.value = "Could not save your choice. Please try again." }
            finally { busy.value = false }
        }
    }

    class Factory(private val app: SmritiApplication, private val id: String, private val occurrence: String) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = ReminderAlarmViewModel(app, id, occurrence) as T
    }
}

@Composable
private fun AlarmScreen(vm: ReminderAlarmViewModel, id: String, close: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val busy by vm.busy.collectAsStateWithLifecycle()
    val error by vm.error.collectAsStateWithLifecycle()
    val context = androidx.compose.ui.platform.LocalContext.current
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var speaker by remember { mutableStateOf<TextToSpeech?>(null) }
    var voiceReady by remember { mutableStateOf(false) }
    var backHint by remember { mutableStateOf(false) }
    val row = state.reminder
    val text = row?.detail?.ifBlank { row.title }.orEmpty()
    val latestClose by rememberUpdatedState(close)
    val latestState by rememberUpdatedState(state)

    BackHandler { backHint = true }
    if (!state.loading && state.resolved) SideEffect { latestClose() }

    if (row != null && !state.resolved) DisposableEffect(context, owner, row.id, row.locale) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        val ringtone = RingtoneManager.getRingtone(context, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM))?.apply {
            audioAttributes = AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
            if (Build.VERSION.SDK_INT >= 28) { isLooping = true; volume = 0.35f }
        }
        voiceReady = false
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) scope.launch {
                val voice = withContext(Dispatchers.IO) {
                    val voices = engine.voices.orEmpty()
                    voices.firstOrNull { !it.isNetworkConnectionRequired && it.locale.language == Locale.forLanguageTag(row.locale).language }
                        ?: voices.firstOrNull { !it.isNetworkConnectionRequired && it.locale.language == "en" }
                }
                if (voice != null) {
                    engine.voice = voice
                    voiceReady = true
                    if (owner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
                        ringtone?.stop()
                        engine.speak("${row.title}. $text", TextToSpeech.QUEUE_FLUSH, null, "reminder")
                    }
                }
            }
        }
        speaker = engine
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                ReminderNotifications.cancel(context, id)
                if (voiceReady) engine.speak("${row.title}. $text", TextToSpeech.QUEUE_FLUSH, null, "reminder")
                else ringtone?.play()
            }
            if (event == Lifecycle.Event.ON_STOP) {
                ringtone?.stop(); engine.stop()
                val current = latestState
                if (!current.resolved) current.alert?.let { ReminderNotifications.show(context, row, it, fullScreen = false) }
            }
        }
        owner.lifecycle.addObserver(observer)
        scope.launch { delay(5 * 60_000L); ringtone?.stop(); (context as? android.app.Activity)?.window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
        onDispose { scope.cancel(); owner.lifecycle.removeObserver(observer); ringtone?.stop(); engine.stop(); engine.shutdown() }
    }

    Surface(Modifier.fillMaxSize(), color = Color(0xFFFFF8E8), contentColor = Color(0xFF102A43)) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(28.dp), verticalArrangement = Arrangement.spacedBy(24.dp)) {
            val category = when (row?.category?.uppercase()) {
                "MEDICINE" -> "💊 Medicine"; "HYDRATION" -> "💧 Hydration"
                "APPOINTMENT" -> "📅 Appointment"; else -> "☀ Daily activity"
            }
            Text(category, fontSize = 28.sp)
            Text(if (state.loading) "Loading your reminder…" else row?.title.orEmpty(), fontSize = 32.sp, lineHeight = 40.sp)
            if (text.isNotEmpty()) Text(text, fontSize = 32.sp, lineHeight = 42.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            OutlinedButton(onClick = { speaker?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "repeat-reminder") }, enabled = voiceReady, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) {
                Text("🔊 Repeat Voice", fontSize = 26.sp)
            }
            if (row != null && !voiceReady) Text("If an offline voice is unavailable, read the reminder above.", fontSize = 24.sp)
            Button(onClick = { vm.act(false) }, enabled = row != null && !busy && !state.resolved, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) {
                Text(if (busy) "Saving…" else "Done / Taken", fontSize = 28.sp)
            }
            OutlinedButton(onClick = { vm.act(true) }, enabled = row != null && !busy && !state.resolved, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) {
                Text("Remind in 10 Mins", fontSize = 26.sp)
            }
            if (backHint) Text("Choose Done / Taken or Remind in 10 Mins to close this reminder.", fontSize = 24.sp)
            error?.let { Text(it, fontSize = 24.sp, color = Color(0xFF9B1C1C)) }
        }
    }
}
