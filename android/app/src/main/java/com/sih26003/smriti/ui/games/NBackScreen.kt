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
import androidx.lifecycle.compose.collectAsStateWithLifecycle

@Composable
fun NBackScreen(vm: NBackViewModel, onExit: () -> Unit) {
    val state by vm.state.collectAsStateWithLifecycle()
    BackHandler(onBack = onExit)
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)
        .verticalScroll(rememberScrollState()).padding(20.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("N-back · Pictures · 1 back", fontSize = 28.sp, modifier = Modifier.weight(1f))
            OutlinedButton(onClick = onExit, modifier = Modifier.heightIn(min = 72.dp)) { Text("Back", fontSize = 24.sp) }
        }
        when (state.phase) {
            NBackPhase.READY -> {
                Text("Is this the same as the previous picture?", fontSize = 32.sp)
                Text("Remember the first picture. For each new picture, choose Same or Different compared with the one immediately before it. There is no time limit.", fontSize = 26.sp)
                Text("12 questions · 1 back stays fixed", fontSize = 24.sp)
                Button(onClick = vm::start, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Text("Start", fontSize = 28.sp) }
            }
            NBackPhase.WARMUP -> {
                Text("Remember this first picture.", fontSize = 28.sp)
                Card { Box(Modifier.padding(24.dp)) { SmallPicture(state.pictures[0], 112) } }
                Text("This is practice only — no answer is needed yet.", fontSize = 24.sp)
                Button(onClick = vm::next, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Text("Next picture", fontSize = 26.sp) }
            }
            NBackPhase.QUESTION, NBackPhase.FEEDBACK -> {
                Text("Question ${state.index} of $NBACK_QUESTIONS", fontSize = 24.sp)
                Card { Box(Modifier.padding(24.dp)) { SmallPicture(state.pictures[state.index], 112) } }
                if (state.phase == NBackPhase.QUESTION) {
                    Text("Same as the previous picture?", fontSize = 28.sp)
                    Button(onClick = { vm.answer(true) }, enabled = !state.saving, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Text("Same", fontSize = 28.sp) }
                    OutlinedButton(onClick = { vm.answer(false) }, enabled = !state.saving, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Text("Different", fontSize = 28.sp) }
                    if (state.saving) Text("Saving…", fontSize = 24.sp)
                } else {
                    val same = nBackMatches(state.pictures, state.index) == true
                    Text(if (state.correct) "Well done!" else "Good effort. Keep going.", fontSize = 28.sp,
                        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                    Text(if (same) "It was the same as the previous picture." else "It was different from the previous picture.", fontSize = 26.sp)
                    Text("Remember this picture for the next question.", fontSize = 24.sp)
                    Button(onClick = vm::next, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) {
                        Text(if (state.index == NBACK_QUESTIONS) "See results" else "Next picture", fontSize = 26.sp)
                    }
                }
            }
            NBackPhase.COMPLETE -> {
                Text("Practice complete", fontSize = 32.sp)
                Text("You answered ${state.score} of $NBACK_QUESTIONS correctly. Thank you for practising!", fontSize = 28.sp)
                Button(onClick = vm::start, modifier = Modifier.fillMaxWidth().heightIn(min = 80.dp)) { Text("Play again", fontSize = 26.sp) }
            }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 24.sp) }
    }
}

