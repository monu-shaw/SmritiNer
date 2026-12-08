package com.sih26003.smriti.ui.games

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import com.sih26003.smriti.R
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.*
import java.util.Locale

@Composable
fun FamilyQuizScreen(vm: QuizViewModel, onExit: () -> Unit) = QuizScreen("Identify Family", vm, onExit)

@Composable
fun CognitiveQuizScreen(title: String, vm: QuizViewModel, onExit: () -> Unit) = QuizScreen(title, vm, onExit)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizScreen(title: String, vm: QuizViewModel, onExit: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val question = state.questions.getOrNull(state.index)
    val context = LocalContext.current.applicationContext
    val owner = LocalLifecycleOwner.current
    var speech by remember { mutableStateOf<TextToSpeech?>(null) }
    var speechAvailable by remember { mutableStateOf(false) }
    val spokenText = state.feedback ?: question?.prompt.orEmpty()

    DisposableEffect(context, owner, state.locale) {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        speechAvailable = false
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) scope.launch {
                val voice = withContext(Dispatchers.IO) {
                    val voices = engine.voices.orEmpty()
                    voices.firstOrNull { !it.isNetworkConnectionRequired && it.locale.language == Locale.forLanguageTag(state.locale).language }
                        ?: voices.firstOrNull { !it.isNetworkConnectionRequired && it.locale.language == "en" }
                }
                if (voice != null) { engine.voice = voice; speechAvailable = true }
            }
        }
        speech = engine
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_PAUSE) engine.stop() }
        owner.lifecycle.addObserver(observer)
        onDispose { scope.cancel(); owner.lifecycle.removeObserver(observer); engine.stop(); engine.shutdown() }
    }
    // Changing a question or showing feedback must never start an announcement.
    LaunchedEffect(question?.id, state.feedback, state.finished) {
        speech?.stop()
    }

    QuizContent(title, state, onExit, vm::answer, vm::next,
        {
            if (speechAvailable && spokenText.isNotBlank() && owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)) {
                speech?.speak(spokenText, TextToSpeech.QUEUE_FLUSH, null, "quiz-listen-tap")
            }
        }, speechAvailable, vm::markVisible)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuizContent(title: String, state: QuizState, onExit: () -> Unit, onAnswer: (String) -> Unit,
    onNext: () -> Unit, onReplay: () -> Unit, speechAvailable: Boolean, onVisible: () -> Unit) {
    val question = state.questions.getOrNull(state.index)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
            Text(title, fontSize = 28.sp, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onExit, modifier = Modifier.heightIn(min = 72.dp)) { Text("Back", fontSize = 24.sp) }
        }
        when {
            state.loading -> Text("Loading your saved activity…", fontSize = 24.sp)
            state.finished -> {
                Text("Thank you! You have finished this activity.", fontSize = 28.sp)
                Button(onClick = onExit, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)) { Text("Return Home", fontSize = 24.sp) }
            }
            question == null -> Text(state.error ?: "No family photos are ready yet. Ask your caregiver to add a family card, then sync this tablet.", fontSize = 24.sp)
            else -> {
                Text("Question ${state.index + 1} of ${state.questions.size} · Level ${state.level}", fontSize = 24.sp)
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(24.dp), verticalArrangement = Arrangement.spacedBy(20.dp), maxItemsInEachRow = 2) {
                    Column(Modifier.weight(1f).widthIn(min = 300.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        question.imagePath?.let { path -> key(question.id) { FamilyPhoto(path, onVisible) } }
                        Text(question.prompt, fontSize = 28.sp, lineHeight = 36.sp)
                        Button(onClick = { onReplay() },
                            enabled = speechAvailable, modifier = Modifier.size(72.dp),
                            shape = CircleShape, contentPadding = PaddingValues(16.dp)) {
                            Icon(painterResource(R.drawable.ic_speaker), contentDescription = "Listen",
                                modifier = Modifier.size(36.dp))
                        }
                        if (!speechAvailable) Text("An offline voice is not available. You can still read the question and play.", fontSize = 20.sp)
                    }
                    Column(Modifier.weight(1f).widthIn(min = 300.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        question.choices.forEach { choice ->
                            Button(onClick = { onAnswer(choice) }, enabled = state.feedback == null && !state.saving,
                                modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp), shape = RoundedCornerShape(18.dp)) {
                                Text(choice, fontSize = 24.sp, lineHeight = 32.sp, textAlign = TextAlign.Center)
                            }
                        }
                        state.feedback?.let { feedback ->
                            Text(feedback, fontSize = 24.sp, lineHeight = 32.sp, color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp))
                                    .padding(18.dp).semantics { liveRegion = LiveRegionMode.Polite })
                            Button(onClick = onNext, modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)) {
                                Text(if (state.index == state.questions.lastIndex) "Finish" else "Next photo / question", fontSize = 24.sp)
                            }
                        }
                        state.error?.let { Text(it, fontSize = 24.sp, color = MaterialTheme.colorScheme.error) }
                    }
                }
                if (question.imagePath == null) SideEffect { onVisible() }
            }
        }
    }
}

@androidx.compose.ui.tooling.preview.Preview(name = "Phone", widthDp = 360, heightDp = 800, showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "Foldable", widthDp = 673, heightDp = 841, showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "Tablet", widthDp = 1280, heightDp = 800, showBackground = true)
@androidx.compose.ui.tooling.preview.Preview(name = "Desktop", widthDp = 1440, heightDp = 900, showBackground = true)
@Composable
private fun FamilyQuizPreview() {
    com.sih26003.smriti.ui.theme.SmritiTheme {
        QuizContent("Identify Family", QuizState(loading = false, questions = listOf(
            QuizQuestion("preview", "Who is this family member?", listOf("Anjali", "Ranjit", "Madhuri", "Thoibi"), "Anjali", imagePath = "/preview/photo.jpg")
        )), {}, {}, {}, {}, true, {})
    }
}

@Composable
private fun FamilyPhoto(path: String, onReady: () -> Unit) {
    val photo by produceState(CachedPhoto(), path) {
        val decoded = withContext(Dispatchers.IO) {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(path, bounds)
            val options = BitmapFactory.Options().apply {
                while (bounds.outWidth / inSampleSize.coerceAtLeast(1) > 1024 || bounds.outHeight / inSampleSize.coerceAtLeast(1) > 1024) {
                    inSampleSize = inSampleSize.coerceAtLeast(1) * 2
                }
            }
            BitmapFactory.decodeFile(path, options)
        }
        value = CachedPhoto(decoded, true)
    }
    val image = photo.image
    if (image != null) {
        Image(image.asImageBitmap(), "Photo of a family member", contentScale = ContentScale.Fit,
            modifier = Modifier.fillMaxWidth().height(300.dp).background(Color.White).border(4.dp, Color(0xFF102A43)).padding(8.dp))
        SideEffect { onReady() }
    }
    else Text(if (photo.loaded) "The saved photo could not be opened. Please go back and sync again." else "Loading saved photo…", fontSize = 24.sp, modifier = Modifier.fillMaxWidth().heightIn(min = 180.dp).border(4.dp, Color(0xFF102A43)).padding(24.dp))
}

private data class CachedPhoto(val image: Bitmap? = null, val loaded: Boolean = false)
