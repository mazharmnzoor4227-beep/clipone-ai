package com.clipone.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.clipone.app.core.ClipOneTheme
import com.clipone.app.ui.ClipOneNavHost

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { ClipOneTheme { ClipOneNavHost() } }
    }
}
