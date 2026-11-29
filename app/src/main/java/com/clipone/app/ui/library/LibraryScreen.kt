package com.clipone.app.ui.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clipone.app.ClipOneApp
import com.clipone.app.core.Palette
import com.clipone.app.data.db.ClipEntity
import com.clipone.app.ui.result.ClipCard

@Composable
fun LibraryScreen() {
    val clips by ClipOneApp.instance.db.clipDao().all().collectAsState(initial = emptyList())
    var query by remember { mutableStateOf("") }
    val filtered = clips.filter { it.hookTitle.contains(query, true) || it.sourceLabel.contains(query, true) }
    val grouped = filtered.groupBy { it.sourceLabel }

    Column(Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = query, onValueChange = { query = it },
            placeholder = { Text("Search clips", color = Palette.TextSecondary) },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Palette.Accent, cursorColor = Palette.Accent)
        )
        LazyColumn(contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            grouped.forEach { (sourceLabel, group) ->
                item { Text(sourceLabel, color = Palette.TextSecondary, fontSize = 13.sp) }
                items(group) { clip -> ClipCard(clip) }
            }
        }
    }
}
