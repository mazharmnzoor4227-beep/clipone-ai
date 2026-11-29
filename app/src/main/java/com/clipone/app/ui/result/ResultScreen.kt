package com.clipone.app.ui.result

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clipone.app.ClipOneApp
import com.clipone.app.core.Palette
import com.clipone.app.data.db.ClipEntity

@Composable
fun ResultScreen(jobId: String, onBack: () -> Unit) {
    val clips = remember { mutableStateOf<List<ClipEntity>>(emptyList()) }
    LaunchedEffect(jobId) {
        clips.value = ClipOneApp.instance.db.clipDao().forJob(jobId)
    }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back", color = Palette.Accent) }
            Spacer(Modifier.weight(1f))
            Text("Your clips", color = Palette.TextPrimary, fontSize = 18.sp)
        }
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(clips.value) { clip -> ClipCard(clip) }
        }
    }
}

@Composable
fun ClipCard(clip: ClipEntity) {
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.Panel).padding(14.dp)) {
        Text(clip.hookTitle, color = Palette.TextPrimary, fontSize = 15.sp)
        Spacer(Modifier.height(6.dp))
        Row {
            Text("${'$'}{clip.durationMs / 1000}s", color = Palette.TextSecondary, fontSize = 13.sp)
            Spacer(Modifier.width(12.dp))
            Text("score ${'$'}{clip.score}", color = Palette.Accent, fontSize = 13.sp)
        }
    }
}
