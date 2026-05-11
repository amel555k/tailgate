package com.amko.tailgate

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.*
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.amko.tailgate.models.ServerEntry
import com.amko.tailgate.ui.screens.HomeScreen
import com.amko.tailgate.ui.screens.LandingScreen
import com.amko.tailgate.ui.screens.MonitorScreen
import com.amko.tailgate.ui.screens.TerminalScreen
import com.amko.tailgate.ui.theme.TailgateTheme
import android.os.Build

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 100)
        }
        setContent {
            TailgateTheme {
                val navController = rememberNavController()
                var token by remember { mutableStateOf("") }
                var selectedServer by remember { mutableStateOf<ServerEntry?>(null) }

                NavHost(navController = navController, startDestination = "landing") {
                    composable("landing") {
                        LandingScreen(
                            navController = navController,
                            onServerSelected = { server ->
                                selectedServer = server
                                navController.navigate("home")
                            }
                        )
                    }
                    composable("home") {
                        HomeScreen(
                            navController = navController,
                            token = token,
                            onTokenReceived = { token = it },
                            server = selectedServer
                        )
                    }
                    composable("monitor") {
                        MonitorScreen(
                            navController = navController,
                            token = token,
                            onTokenReceived = { token = it },
                            server = selectedServer
                        )
                    }
                    composable("terminal") {
                        TerminalScreen(
                            navController = navController,
                            token = token,
                            server = selectedServer
                        )
                    }
                }
            }
        }
    }
}