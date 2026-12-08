package com.sih26003.smriti.ui.games

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.*
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DelayedWordListScreen(vm: DelayedWordListViewModel, onExit: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    val owner = LocalLifecycleOwner.current
    BackHandler(onBack = onExit)
    // Pause the gap in the background. Rotation retains its remaining seconds in the ViewModel.
    LaunchedEffect(vm, owner) {
        owner.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            vm.state.map { it.phase }.distinctUntilChanged().collectLatest { phase ->
                if (phase == WordListPhase.GAP) while (vm.state.value.phase == WordListPhase.GAP) {
                    delay(1000)
                    vm.tick()
                }
            }
        }
    }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing).verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Word list · Delayed", fontSize = 28.sp, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onExit, modifier = Modifier.heightIn(min = 72.dp)) { Text("Back", fontSize = 24.sp) }
        }
        Text("Level ${state.level} of 6", fontSize = 24.sp)
        when (state.phase) {
            WordListPhase.LOADING -> Text("Loading your activity…", fontSize = 24.sp)
            WordListPhase.MEMORIZE -> {
                Text("Remember ${state.level} ${if (state.level == 1) "word" else "words"}. Take your time, then tap I'm ready.", fontSize = 28.sp, lineHeight = 36.sp)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.round.targets.forEach { word ->
                        Card { Text(word, fontSize = 32.sp, modifier = Modifier.padding(24.dp)) }
                    }
                }
                Button(onClick = vm::ready, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Text("I'm ready", fontSize = 28.sp) }
            }
            WordListPhase.GAP -> {
                Text("Keep the words in mind…", fontSize = 32.sp)
                Text("${state.seconds}", fontSize = 48.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                Text("The choices will appear after this three-second pause.", fontSize = 24.sp)
            }
            WordListPhase.RECALL, WordListPhase.FEEDBACK -> {
                Text("Pick the ${state.level} ${if (state.level == 1) "word you saw" else "words you saw"}.", fontSize = 28.sp)
                Text("Selected ${state.selected.size} of ${state.level}", fontSize = 24.sp)
                FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    state.round.choices.forEach { word ->
                        OutlinedButton(onClick = { vm.toggle(word) }, enabled = state.phase == WordListPhase.RECALL && !state.saving,
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (word in state.selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface),
                            modifier = Modifier.widthIn(min = 144.dp).heightIn(min = 72.dp).semantics { selected = word in state.selected }) {
                            Text(if (word in state.selected) "✓ $word" else word, fontSize = 26.sp)
                        }
                    }
                }
                if (state.phase == WordListPhase.RECALL) Button(onClick = vm::check,
                    enabled = state.selected.size == state.level && !state.saving, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) {
                    Text(if (state.saving) "Saving…" else "Check", fontSize = 28.sp)
                }
                else {
                    Text(if (state.correct) "Well done! You remembered the list." else "Good effort. The words were: ${state.round.targets.joinToString(", ")}.",
                        fontSize = 28.sp, lineHeight = 36.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    Text("Next list: ${state.nextLevel} ${if (state.nextLevel == 1) "word" else "words"}.", fontSize = 24.sp)
                    Button(onClick = vm::next, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Text("Next round", fontSize = 28.sp) }
                }
            }
        }
        state.error?.let { Text(it, fontSize = 24.sp, color = MaterialTheme.colorScheme.error) }
    }
}
