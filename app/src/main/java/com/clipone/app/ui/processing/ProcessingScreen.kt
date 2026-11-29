package com.clipone.app.ui.processing

import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clipone.app.ClipOneApp
import com.clipone.app.core.Palette
import com.clipone.app.logic.JobRunner
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ProcessingScreen(jobId: String, onDone: (String) -> Unit, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableStateOf("Reading link") }
    var progress by remember { mutableStateOf(0) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(jobId) {
        val runner = JobRunner(ClipOneApp.instance)
        while (true) {
            val p = runner.poll(jobId)
            step = p.step; progress = p.percent
            if (p.error != null) { error = p.error; break }
            if (p.done) { onDone(jobId); return@LaunchedEffect }
            delay(1000)
        }
    }

    Column(
        Modifier.fillMaxSize().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ProgressRing(progress)
        Spacer(Modifier.height(24.dp))
        Text(step, color = Palette.TextPrimary, fontSize = 16.sp)
        Spacer(Modifier.height(32.dp))
        TextButton(onClick = {
            scope.launch { ClipOneApp.instance.db.jobDao().delete(jobId); onBack() }
        }) { Text("Cancel", color = Palette.TextSecondary) }
        error?.let {
            Spacer(Modifier.height(16.dp))
            Text(it, color = Palette.Danger)
            TextButton(onClick = onBack) { Text("Back", color = Palette.Accent) }
        }
    }
}
