package com.clipone.app.ui.home

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clipone.app.ClipOneApp
import com.clipone.app.core.*
import com.clipone.app.logic.Frames
import com.clipone.app.logic.Durations
import com.clipone.app.logic.JobRunner
import kotlinx.coroutines.launch
import com.clipone.app.logic.RightsGate
import com.clipone.app.ui.common.clickableNoRipple

@Composable
fun HomeScreen(onJobStarted: (String) -> Unit, onOpenSettings: () -> Unit, onOpenLibrary: () -> Unit) {
    val app = ClipOneApp.instance
    val clipboard = LocalClipboardManager.current
    var source by remember { mutableStateOf<String?>(null) }
    var linkText by remember { mutableStateOf("") }
    var duration by remember { mutableStateOf(30) }
    var frameId by remember { mutableStateOf(Frames.ALL.first().id) }
    var layoutId by remember { mutableStateOf("facecam_top") }
    var captionId by remember { mutableStateOf("hormozi_bold") }
    var showRights by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var starting by remember { mutableStateOf(false) }

    val pickVideo = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) { source = uri.toString(); linkText = "" }
    }
    val scope = rememberCoroutineScope()

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp)
    ) {
        Spacer(Modifier.windowInsetsPadding(WindowInsets.statusBars).height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("ClipOne AI", color = Palette.TextPrimary, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Spacer(Modifier.weight(1f))
            IconButton(onClick = onOpenSettings) { Icon(Icons.Default.Settings, "Settings", tint = Palette.TextSecondary) }
            IconButton(onClick = onOpenLibrary) { Icon(Icons.Filled.VideoLibrary, "Library", tint = Palette.TextSecondary) }
        }
        Spacer(Modifier.height(16.dp))

        // Link box
        Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(20.dp)).background(Palette.Panel).heightIn(min = 64.dp)) {
            androidx.compose.material3.OutlinedTextField(
                value = linkText,
                onValueChange = { linkText = it; source = null },
                placeholder = { Text("Paste YouTube video or live link", color = Palette.TextSecondary) },
                modifier = Modifier.fillMaxWidth().padding(end = 88.dp),
                colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Palette.Accent,
                    unfocusedBorderColor = Color.Transparent,
                    cursorColor = Palette.Accent,
                    focusedTextColor = Palette.TextPrimary,
                    unfocusedTextColor = Palette.TextPrimary,
                    focusedContainerColor = Color.Transparent,
                    unfocusedContainerColor = Color.Transparent
                )
            )
            Text(
                "Paste",
                color = Palette.Accent,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 16.dp).clickableNoRipple {
                    clipboard.getText()?.text?.let { linkText = it; source = null }
                }
            )
        }
        Text(
            "Upload video",
            color = Palette.Accent,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(top = 8.dp).clickableNoRipple { pickVideo.launch("video/*") }
        )

        Spacer(Modifier.height(20.dp))
        SectionTitle("Clip duration")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Durations.ALL) { d ->
                ChipPill("$d s", selected = duration == d, onClick = { duration = d })
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Frame / platform")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(Frames.ALL) { f ->
                Box(modifier = Modifier.clickableNoRipple { frameId = f.id }) {
                    PanelCard(selected = frameId == f.id) {
                        Column {
                            Text(f.label, color = if (frameId == f.id) Palette.Accent else Palette.TextPrimary, fontSize = 14.sp)
                            Text(f.ratio, color = Palette.TextSecondary, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Layout templates")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(app.templates.layouts()) { t ->
                Box(modifier = Modifier.clickableNoRipple { layoutId = t.id }) {
                    PanelCard(selected = layoutId == t.id) {
                        Text(t.name, color = if (layoutId == t.id) Palette.Accent else Palette.TextPrimary, fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
        SectionTitle("Caption templates")
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(app.templates.captions()) { t ->
                Box(modifier = Modifier.clickableNoRipple { captionId = t.id }) {
                    PanelCard(selected = captionId == t.id) {
                        Text(t.name, color = if (captionId == t.id) Palette.Accent else Palette.TextPrimary, fontSize = 14.sp)
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))
        val ready = (source != null || linkText.isNotBlank())
        PrimaryButton("Make Clips", enabled = ready && !starting, modifier = Modifier.fillMaxWidth()) {
            val src = source ?: linkText.trim()
            pending = src
            if (RightsGate.needsConfirmation(src)) {
                showRights = true
            } else {
                starting = true
                scope.launch {
                    startJob(app, src, duration, frameId, layoutId, captionId, onJobStarted, onError = { error = it; starting = false })
                }
            }
        }
        error?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Palette.Danger, fontSize = 13.sp) }
        Spacer(Modifier.height(28.dp))
    }

    if (showRights) {
        RightsDialog(
            title = RightsGate.CONFIRMATION_TITLE,
            body = RightsGate.CONFIRMATION_BODY,
            onConfirm = {
                showRights = false
                val src = pending ?: return@RightsDialog
                starting = true
                scope.launch {
                    startJob(app, src, duration, frameId, layoutId, captionId, onJobStarted, onError = { error = it; starting = false })
                }
            },
            onDismiss = { showRights = false }
        )
    }
}

private suspend fun startJob(
    app: ClipOneApp, src: String, duration: Int, frameId: String, layoutId: String, captionId: String,
    onJobStarted: (String) -> Unit, onError: (String) -> Unit
) {
    val runner = JobRunner(app)
    runner.start(
        sourceUri = if (src.startsWith("content://")) src else null,
        sourceUrl = if (src.startsWith("http")) src else null,
        durationSec = duration, frameId = frameId, layoutId = layoutId, captionId = captionId,
        hookTitle = true,
        aiKey = app.keyVault.all().firstOrNull()?.let { app.keyVault.rawKey(it.id) }
    ).fold(
        onSuccess = { onJobStarted(it) },
        onFailure = { onError("Could not start: " + (it.message ?: "unknown error")) }
    )
}
