package com.familia.tarefas

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.familia.core.ui.AppGate
import com.familia.core.ui.CasaTheme

class MainActivity : ComponentActivity() {
    private var route by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        route = intent?.getStringExtra("route")
        ThemeStore.load(this)
        setContent {
            val dark = when (ThemeStore.mode) { 1 -> true; 0 -> false; else -> isSystemInDarkTheme() }
            CasaTheme(dark) { AppGate("Casa em dia", "Tarefas da casa, trocas e saldos") { AppRoot(route) } }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        route = intent.getStringExtra("route")
    }
}
