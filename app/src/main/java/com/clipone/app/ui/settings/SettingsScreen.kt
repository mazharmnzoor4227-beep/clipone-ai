package com.clipone.app.ui.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clipone.app.ClipOneApp
import com.clipone.app.core.Palette
import com.clipone.app.core.PanelCard
import com.clipone.app.core.PrimaryButton
import com.clipone.app.data.keys.ProviderDetector
import kotlinx.coroutines.launch

/**
 * Settings is key-only, per the plan: paste a key, tap Test. No base URL
 * field, no model picker, no provider dropdown. The provider is auto-detected
 * from the key format and the best free/fast model is chosen internally.
 */
@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val app = ClipOneApp.instance
    val scope = rememberCoroutineScope()
    var entries by remember { mutableStateOf(app.keyVault.all()) }
    var newKey by remember { mutableStateOf("") }
    var testingId by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }

    fun reload() { entries = app.keyVault.all() }

    Column(Modifier.fillMaxSize().padding(20.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("Back", color = Palette.Accent) }
            Spacer(Modifier.weight(1f))
            Text("AI Keys", color = Palette.TextPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
        Text("Keys stay on this device in encrypted storage. They are never uploaded or logged.", color = Palette.TextSecondary, fontSize = 13.sp)
        Spacer(Modifier.height(16.dp))

        OutlinedTextField(
            value = newKey, onValueChange = { newKey = it },
            placeholder = { Text("Paste API key", color = Palette.TextSecondary) },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = Palette.Accent, cursorColor = Palette.Accent)
        )
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Add + Test", enabled = newKey.isNotBlank(), modifier = Modifier.fillMaxWidth()) {
            val key = newKey.trim()
            val entry = app.keyVault.add(key)
            newKey = ""
            reload()
            testingId = entry.id
            scope.launch {
                val provider = ProviderDetector.detect(key)
                val result = ProviderDetector.test(key)
                app.keyVault.setStatus(entry.id, if (result == null) "Connected" else "Failed")
                message = if (result == null) "$provider connected" else "$provider: $result"
                testingId = null
                reload()
            }
        }
        message?.let { Spacer(Modifier.height(8.dp)); Text(it, color = Palette.TextSecondary, fontSize = 13.sp) }
        Spacer(Modifier.height(16.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(entries) { e ->
                PanelCard {
                    Column(Modifier.weight(1f)) {
                        Text(e.provider, color = Palette.TextPrimary, fontSize = 15.sp)
                        Text(e.masked, color = Palette.TextSecondary, fontSize = 13.sp)
                        Text(e.status, color = if (e.status == "Connected") Palette.Accent else Palette.TextSecondary, fontSize = 12.sp)
                    }
                    if (testingId == e.id) {
                        Text("Testing…", color = Palette.Accent, fontSize = 12.sp)
                    } else {
                        TextButton(onClick = {
                            scope.launch {
                                val raw = app.keyVault.rawKey(e.id) ?: return@launch
                                testingId = e.id
                                val result = ProviderDetector.test(raw)
                                app.keyVault.setStatus(e.id, if (result == null) "Connected" else "Failed")
                                message = if (result == null) "Connected" else "Failed: $result"
                                testingId = null
                                reload()
                            }
                        }) { Text("Test", color = Palette.Accent) }
                        TextButton(onClick = { app.keyVault.delete(e.id); reload() }) { Text("Delete", color = Palette.Danger) }
                    }
                }
            }
        }
    }
}
