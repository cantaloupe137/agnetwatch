package com.agentwatch.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.agentwatch.app.ui.home.MainViewModel
import com.agentwatch.app.ui.navigation.AppNav
import com.agentwatch.app.ui.theme.AgentWatchTheme

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val state by vm.state.collectAsState()
            AgentWatchTheme(elderMode = state.elderMode) {
                AppNav(vm)
            }
        }
    }
}
