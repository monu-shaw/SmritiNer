package com.sih26003.smriti

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.json.JSONObject
import org.json.JSONArray
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import androidx.lifecycle.viewmodel.compose.viewModel
import com.sih26003.smriti.data.local.ReminderEntity
import com.sih26003.smriti.data.local.GameSessionEntity
import com.sih26003.smriti.ui.SmritiViewModel
import com.sih26003.smriti.ui.theme.SmritiTheme

private enum class Page(val title: String, val symbol: String) {
    HOME("Home", "⌂"), GAMES("Games", "✦"), REMINDERS("Reminders", "◷"), CAREGIVER("Caregiver", "♡")
}

private data class GameCard(val domain: String, val description: String, val symbol: String, val color: Long)

private data class Question(val prompt: String, val choices: List<String>, val answer: Int, val hint: String, val imagePath: String? = null)

private val games = listOf(
    GameCard("Memory", "Remember familiar details", "🧠", 0xFFE6F2EC),
    GameCard("Attention", "Find what is different", "👀", 0xFFE9F0F8),
    GameCard("Daily routine", "Recall everyday steps", "🌤️", 0xFFFFF0D8),
    GameCard("Patterns", "Continue a simple pattern", "🧩", 0xFFF3EAF6),
    GameCard("Identify Family", "Recognise your loved ones", "♡", 0xFFE6F2EC),
    GameCard("Word list · Delayed", "Remember words after a short pause", "📝", 0xFFE9F0F8),
    GameCard("Picture sequence · Forward", "Remember pictures in order", "🖼️", 0xFFFFF0D8),
    GameCard("N-back · Pictures · 1 back", "Is it the same as the previous picture?", "🍐", 0xFFE6F2EC),
)

private val questions = mapOf(
    "Memory" to listOf(
        Question("Remember these numbers: 4 · 8 · 2. Which number was in the middle?", listOf("4", "8", "2"), 1, "Take your time. You can try your best."),
        Question("Anjali brought Assam tea, a flower, and a book. What did she bring to read?", listOf("A flower", "A book", "Tea"), 1, "Think of something you can read."),
        Question("The red umbrella is beside the door. What colour is the umbrella?", listOf("Blue", "Red", "Green"), 1, "Picture the umbrella by the door."),
    ),
    "Attention" to listOf(
        Question("Find the one that is different.", listOf("●", "●", "▲"), 2, "Look at each shape slowly."),
        Question("Which place is different?", listOf("Guwahati", "Majuli", "A chair"), 2, "Two choices are places in Assam."),
        Question("Find the different number.", listOf("5", "5", "3"), 2, "Compare the three numbers."),
    ),
    "Daily routine" to listOf(
        Question("Before sharing morning Assam tea with family, what might you do?", listOf("Brush your teeth", "Go to bed", "Eat dinner"), 0, "Think about a familiar morning."),
        Question("When it is time for your medicine, what can help you remember?", listOf("A reminder", "A game", "A song only"), 0, "A caregiver can help too."),
        Question("Before going outside in the rain, what should you take?", listOf("An umbrella", "A pillow", "A plate"), 0, "Think about staying dry."),
    ),
    "Patterns" to listOf(
        Question("What comes next?  ○  △  ○  △  ○  ?", listOf("○", "△", "□"), 1, "The two shapes take turns."),
        Question("What comes next?  1  ·  2  ·  1  ·  2  ·  ?", listOf("1", "2", "3"), 0, "The numbers repeat."),
        Question("What comes next?  🌼  🍃  🌼  🍃  ?", listOf("🍃", "🌼", "☀️"), 1, "Look at the flower and leaf."),
    ),
)

class MainActivity : ComponentActivity() {
    override fun onResume() {
        super.onResume()
        lifecycleScope.launch(kotlinx.coroutines.Dispatchers.IO) {
            val app = application as SmritiApplication
            val rows = app.database.reminderDao().all()
            com.sih26003.smriti.data.alarm.ReminderAlarmScheduler(this@MainActivity).replace(rows, rows)
        }
    }
    private val notificationsPermission = registerForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 33 && checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) {
            notificationsPermission.launch(android.Manifest.permission.POST_NOTIFICATIONS)
        }
        val repository = (application as SmritiApplication).repository
        setContent {
            SmritiTheme {
                val vm: SmritiViewModel = viewModel(factory = SmritiViewModel.Factory(repository, (application as SmritiApplication).patientSync))
                SmritiApp(vm)
            }
        }
    }
}

@Composable
private fun SmritiApp(vm: SmritiViewModel) {
    val profile by vm.profile.collectAsStateWithLifecycle()
    val busy by vm.setupBusy.collectAsStateWithLifecycle()
    val error by vm.setupError.collectAsStateWithLifecycle()
    if (profile == null || busy) {
        PatientSetupScreen(busy, error, vm::setup)
        return
    }
    var page by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(Page.HOME) }
    var activeGame by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf<String?>(null) }
    var runId by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    androidx.activity.compose.BackHandler(enabled = activeGame != null || page != Page.HOME) {
        if (activeGame != null) activeGame = null else page = Page.HOME
    }
    fun startGame(domain: String) { runId = java.util.UUID.randomUUID().toString(); activeGame = domain }
    val sessions by vm.sessions.collectAsStateWithLifecycle()
    val reminders by vm.reminders.collectAsStateWithLifecycle()
    val pending by vm.pendingSyncCount.collectAsStateWithLifecycle()
    val logoutBusy by vm.logoutBusy.collectAsStateWithLifecycle()
    val logoutError by vm.logoutError.collectAsStateWithLifecycle()

    Scaffold(containerColor = MaterialTheme.colorScheme.background) { scaffoldPadding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(scaffoldPadding)) {
            val isWide = maxWidth >= 760.dp
            Row(Modifier.fillMaxSize()) {
                if (isWide && activeGame == null) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight().padding(vertical = 12.dp),
                        containerColor = MaterialTheme.colorScheme.background,
                    ) {
                        Page.entries.forEach { item ->
                            NavigationRailItem(
                                selected = page == item,
                                onClick = { page = item; activeGame = null },
                                icon = { Text(item.symbol, style = MaterialTheme.typography.titleLarge) },
                                label = { Text(item.title) },
                            )
                        }
                    }
                }

                Column(Modifier.weight(1f).fillMaxHeight()) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        when {
                            activeGame != null -> GameRunner(
                                domain = activeGame!!,
                                runId = runId,
                                vm = vm,
                                onExit = { activeGame = null },
                            )
                            page == Page.HOME -> HomeScreen(
                                sessions = sessions,
                                pendingSyncCount = pending,
                                onStart = { startGame("Memory") },
                                onFamily = { startGame("Identify Family") },
                                onGames = { page = Page.GAMES },
                                onReminders = { page = Page.REMINDERS },
                            )
                            page == Page.GAMES -> GamesScreen(onStart = { startGame(it) })
                            page == Page.REMINDERS -> RemindersScreen(reminders, vm::completeReminder)
                            else -> CaregiverScreen(sessions, pending, logoutBusy, logoutError, vm::logout)
                        }
                    }
                    if (!isWide && activeGame == null) {
                        NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                            Page.entries.forEach { item ->
                                NavigationBarItem(
                                    selected = page == item,
                                    onClick = { page = item },
                                    icon = { Text(item.symbol, style = MaterialTheme.typography.titleLarge) },
                                    label = { Text(item.title) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PatientSetupScreen(busy: Boolean, error: String?, connect: (String?) -> Unit) {
    var backHint by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    androidx.activity.compose.BackHandler { backHint = true }
    var code by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    Surface(color = Color.White, contentColor = Color(0xFF102A43), modifier = Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize().padding(32.dp).androidxScroll(),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(24.dp, Alignment.CenterVertically)) {
            Text("Patient Setup", style = MaterialTheme.typography.headlineLarge)
            if (backHint) Text("Connect this tablet or load the offline demo to continue to Home.", style = MaterialTheme.typography.bodyLarge)
            Text("Enter the 6-character code from your caregiver.", style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            androidx.compose.material3.OutlinedTextField(
                value = code, onValueChange = { value -> code = value.filter { it in 'a'..'z' || it in 'A'..'Z' || it in '0'..'9' }.take(6).uppercase(java.util.Locale.ROOT) },
                label = { Text("Pairing code") }, placeholder = { Text("A7K9P2") }, singleLine = true, enabled = !busy,
                textStyle = MaterialTheme.typography.headlineLarge.copy(textAlign = TextAlign.Center),
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(capitalization = androidx.compose.ui.text.input.KeyboardCapitalization.Characters, autoCorrectEnabled = false),
            )
            Button(onClick = { connect(code) }, enabled = code.matches(Regex("[A-Z0-9]{6}")) && !busy, modifier = Modifier.fillMaxWidth().height(72.dp)) {
                Text(if (busy) "Saving offline content…" else "Connect Tablet", style = MaterialTheme.typography.titleLarge)
            }
            error?.let { Text(it, color = Color(0xFF9B1C1C), style = MaterialTheme.typography.bodyLarge) }
            
        }
    }
}

@Composable
private fun Modifier.androidxScroll(): Modifier = this.verticalScroll(rememberScrollState())

@Composable
private fun HomeScreen(
    sessions: List<GameSessionEntity>,
    pendingSyncCount: Int,
    onStart: () -> Unit,
    onFamily: () -> Unit,
    onGames: () -> Unit,
    onReminders: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 30.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item(key = "identify-family", contentType = "family-action") {
            ActionCard("Identify Family", "Look at a familiar photo and choose an answer", "♡", onFamily, Modifier.fillMaxWidth(), 0xFFE6F2EC)
        }
        item {
            Text("Good day", style = MaterialTheme.typography.headlineLarge, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(4.dp))
            Text("What would you like to do?", style = MaterialTheme.typography.bodyLarge)
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                ActionCard("Play a game", "A few gentle questions", "✦", onStart, Modifier.weight(1f))
                ActionCard("My reminders", "Medicine and daily plans", "◷", onReminders, Modifier.weight(1f))
            }
        }
        item {
            Text("Choose an activity", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(10.dp))
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxWidth().height(390.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                userScrollEnabled = false,
            ) {
                items(games.take(4), key = { it.domain }, contentType = { "game" }) { game ->
                    ActionCard(game.domain, game.description, game.symbol, onGames, Modifier.fillMaxWidth(), game.color)
                }
            }
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Your progress", style = MaterialTheme.typography.titleLarge)
                    Text("${sessions.size} activities completed", style = MaterialTheme.typography.bodyLarge)
                    Text(
                        if (pendingSyncCount == 0) "Saved on this tablet" else "$pendingSyncCount items waiting to sync",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@Composable
private fun ActionCard(
    title: String,
    detail: String,
    symbol: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Long? = null,
) {
    Card(
        modifier = modifier,
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = color?.let { Color(it) } ?: MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
    ) {
        Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text(symbol, style = MaterialTheme.typography.headlineMedium)
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(detail, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun GamesScreen(onStart: (String) -> Unit) {
    Column(Modifier.fillMaxSize().padding(24.dp)) {
        Text("Let’s play", style = MaterialTheme.typography.headlineLarge)
        Text("Choose one activity. There is no rush.", style = MaterialTheme.typography.bodyLarge)
        Spacer(Modifier.height(18.dp))
        LazyVerticalGrid(
            columns = GridCells.Adaptive(250.dp),
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            items(games, key = { it.domain }, contentType = { "game" }) { game ->
                ActionCard(game.domain, game.description, game.symbol, { onStart(game.domain) }, Modifier.fillMaxWidth(), game.color)
            }
        }
    }
}

@Composable
private fun GameRunner(domain: String, runId: String, vm: SmritiViewModel, onExit: () -> Unit) {
    if (domain == "N-back · Pictures · 1 back") {
        val nbackVm: com.sih26003.smriti.ui.games.NBackViewModel = viewModel(key = "nback-$runId", factory = vm.nbackFactory())
        com.sih26003.smriti.ui.games.NBackScreen(nbackVm, onExit)
        return
    }
    if (domain == "Picture sequence · Forward") {
        val pictureVm: com.sih26003.smriti.ui.games.PictureSequenceViewModel = viewModel(key = "pictures-$runId", factory = vm.pictureFactory())
        com.sih26003.smriti.ui.games.PictureSequenceScreen(pictureVm, onExit)
        return
    }
    if (domain == "Word list · Delayed") {
        val wordVm: com.sih26003.smriti.ui.games.DelayedWordListViewModel = viewModel(key = "wordlist-$runId", factory = vm.wordListFactory())
        com.sih26003.smriti.ui.games.DelayedWordListScreen(wordVm, onExit)
        return
    }
    val fallback = remember(domain) {
        (questions[domain] ?: emptyList()).mapIndexed { index, question ->
            com.sih26003.smriti.ui.games.QuizQuestion("bundled-$domain-$index", question.prompt, question.choices,
                question.choices[question.answer], question.hint)
        }
    }
    val gameVm: com.sih26003.smriti.ui.games.QuizViewModel = viewModel(
        key = "quiz-$runId", factory = vm.gameFactory(domainKey(domain), fallback),
    )
    val exit = { gameVm.close(); onExit() }
    androidx.activity.compose.BackHandler(onBack = exit)
    if (domain == "Identify Family") com.sih26003.smriti.ui.games.FamilyQuizScreen(gameVm, exit)
    else com.sih26003.smriti.ui.games.CognitiveQuizScreen(domain, gameVm, exit)
}

private fun domainKey(domain: String) = when (domain) {
    "Memory" -> "MEMORY"; "Attention" -> "ATTENTION"; "Daily routine" -> "ROUTINE"
    "Patterns" -> "PATTERN"; "Identify Family" -> "FAMILY_FACE"; else -> domain
}

@Composable
private fun RemindersScreen(reminders: List<ReminderEntity>, onComplete: (ReminderEntity) -> Unit) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item(key = "alarm-permissions", contentType = "permissions") {
            com.sih26003.smriti.ui.reminders.ReminderPermissions()
        }
        item {
            Text("My reminders", style = MaterialTheme.typography.headlineLarge)
            Text("Your plan is saved on this tablet.", style = MaterialTheme.typography.bodyLarge)
        }
        items(reminders, key = { it.id }, contentType = { "reminder" }) { reminder ->
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Row(
                    Modifier.fillMaxWidth().padding(18.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(reminder.title, style = MaterialTheme.typography.titleLarge)
                        Text("${reminder.category} · ${reminder.dueLabel}", style = MaterialTheme.typography.bodyLarge)
                        Text(reminder.detail, style = MaterialTheme.typography.bodyMedium)
                    }
                    Button(onClick = { onComplete(reminder) }, modifier = Modifier.height(60.dp)) {
                        Text("Done", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun CaregiverScreen(sessions: List<GameSessionEntity>, pendingSyncCount: Int, logoutBusy: Boolean, logoutError: String?, onLogout: () -> Unit) {
    var confirmLogout by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    if (confirmLogout) androidx.compose.material3.AlertDialog(
        onDismissRequest = { if (!logoutBusy) confirmLogout = false },
        title = { Text("Change patient on this tablet?") },
        text = { Text("This removes the current patient's profile, cached activities, reminders and photos from this tablet, and cancels their alarms. Synced web data is not deleted. Any unsent records stay linked to the previous patient and will upload only if that patient is paired again. You can then enter the next patient's 6-character code.") },
        confirmButton = { TextButton(onClick = { confirmLogout = false; onLogout() }, enabled = !logoutBusy) { Text("Log out / Change patient") } },
        dismissButton = { TextButton(onClick = { confirmLogout = false }, enabled = !logoutBusy) { Text("Cancel") } },
    )
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("Caregiver overview", style = MaterialTheme.typography.headlineLarge)
            Text("Activity recorded on this tablet", style = MaterialTheme.typography.bodyLarge)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text("Local activity", style = MaterialTheme.typography.titleLarge)
                    Text("${sessions.size} completed game sessions", style = MaterialTheme.typography.bodyLarge)
                    Text("$pendingSyncCount records queued for secure sync", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
        listOf("Memory", "Attention", "Daily routine", "Patterns").forEach { domain ->
            val domainSessions = sessions.filter { it.domain == domain || it.domain == domainKey(domain) }
            val percent = if (domainSessions.isEmpty()) null else
                (domainSessions.sumOf { it.correctAnswers }.toFloat() / domainSessions.sumOf { it.questionCount }.coerceAtLeast(1) * 100).toInt()
            item(key = domain) {
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                    Column(Modifier.fillMaxWidth().padding(18.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(domain, style = MaterialTheme.typography.titleLarge)
                        Text(percent?.let { "$it% average correct across ${domainSessions.size} sessions" } ?: "No sessions recorded yet", style = MaterialTheme.typography.bodyLarge)
                    }
                }
            }
        }
        item {
            Text("These game results are activity summaries, not a medical assessment.", style = MaterialTheme.typography.bodyMedium)
        }
        item(key = "logout", contentType = "logout") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Use this tablet for another patient", style = MaterialTheme.typography.titleLarge)
                Text("Log out, then connect using the next patient's 6-character pairing code.", style = MaterialTheme.typography.bodyLarge)
                logoutError?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyLarge) }
                androidx.compose.material3.OutlinedButton(onClick = { confirmLogout = true }, enabled = !logoutBusy,
                    modifier = Modifier.fillMaxWidth().height(80.dp)) {
                    Text(if (logoutBusy) "Logging out…" else "Log out / Change patient", style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}
