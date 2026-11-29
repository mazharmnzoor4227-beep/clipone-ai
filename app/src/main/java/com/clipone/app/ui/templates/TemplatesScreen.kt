package com.clipone.app.ui.templates

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clipone.app.ClipOneApp
import com.clipone.app.core.Palette
import com.clipone.app.core.PanelCard

@Composable
fun TemplatesScreen() {
    val app = ClipOneApp.instance
    val templates by remember { mutableStateOf(app.templates.load().templates) }
    LaunchedEffect(Unit) { app.templates.refresh() }

    LazyColumn(contentPadding = PaddingValues(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item { Text("Captions", color = Palette.TextSecondary, fontSize = 13.sp) }
        items(templates.filter { it.type == "caption" }) { t ->
            PanelCard { Column { Text(t.name, color = Palette.TextPrimary); Text(t.fontFamily ?: "", color = Palette.TextSecondary, fontSize = 12.sp) } }
        }
        item { Spacer(Modifier.height(8.dp)); Text("Layouts", color = Palette.TextSecondary, fontSize = 13.sp) }
        items(templates.filter { it.type == "layout" }) { t ->
            PanelCard { Text(t.name, color = Palette.TextPrimary) }
        }
    }
}
