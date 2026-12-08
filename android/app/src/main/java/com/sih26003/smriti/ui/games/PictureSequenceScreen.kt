package com.sih26003.smriti.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.*
import androidx.lifecycle.repeatOnLifecycle
import com.sih26003.smriti.R
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*

private val pictureResources = mapOf(
    "apple" to R.drawable.sequence_apple, "banana" to R.drawable.sequence_banana,
    "bike" to R.drawable.sequence_bike, "colt_car_yellow" to R.drawable.sequence_colt_car_yellow,
    "hamburger" to R.drawable.sequence_hamburger, "lemons" to R.drawable.sequence_lemons,
    "orange" to R.drawable.sequence_orange, "pineapple" to R.drawable.sequence_pineapple,
    "sm2" to R.drawable.sequence_sm2, "smile" to R.drawable.sequence_smile,
)
private fun pictureLabel(id: String): String = when (id) {
    "colt_car_yellow" -> "Yellow car"
    "sm2" -> "Heart-eyes smile"
    "smile" -> "Sunglasses smile"
    else -> id.replaceFirstChar { it.uppercase() }
}

@Composable
internal fun SmallPicture(id: String, size: Int = 80) {
    Image(painterResource(pictureResources.getValue(id)), contentDescription = pictureLabel(id),
        modifier = Modifier.size(size.dp), contentScale = ContentScale.Fit)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PictureSequenceScreen(vm: PictureSequenceViewModel, onExit: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    BackHandler(onBack = onExit)
    // Foreground-only pacing; rotation retains the displayed index in the ViewModel.
    LaunchedEffect(vm, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            vm.state.map { it.phase }.distinctUntilChanged().collectLatest { phase ->
                if (phase == PicturePhase.SHOW) while (vm.state.value.phase == PicturePhase.SHOW) {
                    delay(2000)
                    vm.tick()
                }
            }
        }
    }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
        .verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Picture sequence · Forward", fontSize = 28.sp, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onExit, modifier = Modifier.heightIn(min = 72.dp)) { Text("Back", fontSize = 24.sp) }
        }
        Text("Sequence length: ${state.level} · maximum 6", fontSize = 24.sp)
        when (state.phase) {
            PicturePhase.LOADING -> Text("Loading…", fontSize = 24.sp)
            PicturePhase.READY -> {
                Text("Watch the pictures one at a time. Then tap them in the same order.", fontSize = 28.sp)
                Text("Each picture appears for two seconds. Take your time answering.", fontSize = 24.sp)
                Button(onClick = vm::start, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Text("Start sequence", fontSize = 26.sp) }
            }
            PicturePhase.SHOW -> {
                Text("Remember picture ${state.index + 1} of ${state.level}", fontSize = 28.sp)
                key(state.index) {
                    Card { Box(Modifier.padding(24.dp)) { SmallPicture(state.round.targets[state.index], 112) } }
                }
                Text("Watch and remember the order…", fontSize = 24.sp)
            }
            PicturePhase.RECALL, PicturePhase.FEEDBACK -> {
                Text("Tap the pictures in the order you saw them.", fontSize = 28.sp)
                Text("Your order: ${state.answer.size} of ${state.level}", fontSize = 24.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    state.answer.forEachIndexed { index, id ->
                        Card { Column(Modifier.padding(8.dp)) { Text("${index + 1}", fontSize = 24.sp); SmallPicture(id, 48) } }
                    }
                }
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.round.choices.forEach { id ->
                        OutlinedButton(onClick = { vm.choose(id) },
                            enabled = state.phase == PicturePhase.RECALL && !state.saving && id !in state.answer && state.answer.size < state.level,
                            contentPadding = PaddingValues(12.dp),
                            modifier = Modifier.size(112.dp).semantics { contentDescription = pictureLabel(id); selected = id in state.answer }) {
                            SmallPicture(id)
                        }
                    }
                }
                if (state.phase == PicturePhase.RECALL) {
                    OutlinedButton(onClick = vm::undo, enabled = state.answer.isNotEmpty() && !state.saving,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)) { Text("Undo last choice", fontSize = 24.sp) }
                    Button(onClick = vm::check, enabled = state.answer.size == state.level && !state.saving,
                        modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Text(if (state.saving) "Saving…" else "Check", fontSize = 26.sp) }
                } else {
                    Text(if (state.correct) "Well done! You remembered the order." else "Good effort. Here is the order to remember:",
                        fontSize = 28.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    if (!state.correct) FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        state.round.targets.forEachIndexed { index, id ->
                            Card { Column(Modifier.padding(8.dp)) { Text("${index + 1}", fontSize = 24.sp); SmallPicture(id, 48) } }
                        }
                    }
                    Text("Next sequence: ${state.nextLevel} pictures", fontSize = 24.sp)
                    Button(onClick = vm::next, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Text("Next round", fontSize = 26.sp) }
                }
            }
        }
        state.error?.let { Text(it, fontSize = 24.sp, color = MaterialTheme.colorScheme.error) }
    }
}

