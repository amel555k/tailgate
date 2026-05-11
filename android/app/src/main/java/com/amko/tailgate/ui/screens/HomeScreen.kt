package com.amko.tailgate.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.amko.tailgate.R
import com.amko.tailgate.network.ApiClient
import com.amko.tailgate.models.LoginRequest
import kotlinx.coroutines.launch
import com.amko.tailgate.network.AppConfig
import com.amko.tailgate.ui.theme.*
import com.amko.tailgate.ui.components.NavCard

@Composable
fun HomeScreen(navController: NavController, token: String, onTokenReceived: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var errorMsg by remember { mutableStateOf("") }
    var showDialog by remember { mutableStateOf(false) }
    var dialogMsg by remember { mutableStateOf("") }
    var pendingAction by remember { mutableStateOf("") }
    var systemInfo by remember { mutableStateOf("") }
    var detectedDistro by remember { mutableStateOf("default") }
    var showInfoDialog by remember { mutableStateOf(false) }

    val primaryColor by remember { derivedStateOf { ThemeManager.getPrimaryColor() } }
    val bgColor by remember { derivedStateOf { ThemeManager.getBgColor() } }
    val glowColor = primaryColor.copy(alpha = 0.15f)

    LaunchedEffect(Unit) {
        if (ThemeManager.themeApplied.value) return@LaunchedEffect
        try {
            val response = ApiClient.service.login(LoginRequest(AppConfig.USERNAME, AppConfig.PASSWORD))
            onTokenReceived(response.token)
            val info = ApiClient.service.getSystemInfo("Bearer ${response.token}", ApiClient.API_KEY)
            systemInfo = info["name"] ?: "Unknown"
            detectedDistro = info["distro"] ?: "default"
            showInfoDialog = true
        } catch (e: Exception) {
            errorMsg = "Connection failed: ${e.message}"
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowScale by infiniteTransition.animateFloat(
        initialValue = 0.95f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(2800, easing = EaseInOutSine),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glowScale"
    )

    fun ensureToken(onReady: (String) -> Unit) {
        if (token.isNotEmpty()) {
            onReady(token)
            return
        }
        scope.launch {
            try {
                val response = ApiClient.service.login(LoginRequest(AppConfig.USERNAME, AppConfig.PASSWORD))
                onTokenReceived(response.token)
                onReady(response.token)
            } catch (e: Exception) {
                errorMsg = "Connection failed: ${e.message}"
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            containerColor = CardWhite,
            titleContentColor = TextMain,
            textContentColor = TextMuted,
            title = { Text("System Detected", fontWeight = FontWeight.Bold) },
            text = { Text("Detected $systemInfo.\nApply ${detectedDistro.replaceFirstChar { it.uppercase() }} theme?") },
            confirmButton = {
                TextButton(onClick = {
                    ThemeManager.applyDistro(detectedDistro)
                    ThemeManager.themeApplied.value = true
                    showInfoDialog = false
                }) {
                    Text("Yes", color = primaryColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    ThemeManager.applyDistro("default")
                    ThemeManager.themeApplied.value = true
                    showInfoDialog = false
                }) {
                    Text("No", color = TextMuted)
                }
            }
        )
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            containerColor = CardWhite,
            titleContentColor = TextMain,
            textContentColor = TextMuted,
            title = { Text("Confirm", fontWeight = FontWeight.Bold) },
            text = { Text(dialogMsg) },
            confirmButton = {
                TextButton(onClick = {
                    showDialog = false
                    ensureToken { t ->
                        scope.launch {
                            try {
                                when (pendingAction) {
                                    "suspend" -> ApiClient.service.suspend("Bearer $t", ApiClient.API_KEY)
                                    "shutdown" -> ApiClient.service.shutdown("Bearer $t", ApiClient.API_KEY)
                                    "reboot" -> ApiClient.service.reboot("Bearer $t", ApiClient.API_KEY)
                                }
                            } catch (e: Exception) {
                                errorMsg = e.message ?: "Error"
                            }
                        }
                    }
                }) { Text("Yes", color = primaryColor, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) { Text("No", color = TextMuted) }
            }
        )
    }

    Scaffold(
        containerColor = bgColor,
        bottomBar = {
            BottomAppBar(containerColor = MaterialTheme.colorScheme.surface) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = {
                        pendingAction = "suspend"
                        dialogMsg = "Do you want to suspend?"
                        showDialog = true
                    }) {
                        Icon(painterResource(R.drawable.ic_suspend), contentDescription = "Suspend", modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = {
                        pendingAction = "shutdown"
                        dialogMsg = "Do you want to shutdown?"
                        showDialog = true
                    }) {
                        Icon(painterResource(R.drawable.ic_shutdown), contentDescription = "Shutdown", modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = {
                        pendingAction = "reboot"
                        dialogMsg = "Do you want to reboot?"
                        showDialog = true
                    }) {
                        Icon(painterResource(R.drawable.ic_reboot), contentDescription = "Reboot", modifier = Modifier.size(32.dp))
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(bgColor)
                .padding(padding)
        ) {
            Box(
                modifier = Modifier
                    .size(320.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = (-80).dp)
                    .scale(glowScale)
                    .background(
                        Brush.radialGradient(colors = listOf(glowColor, Color.Transparent)),
                        shape = CircleShape
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .background(
                            Brush.radialGradient(colors = listOf(glowColor, Color.Transparent)),
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_logo),
                        contentDescription = "Logo",
                        modifier = Modifier.size(48.dp),
                        tint = primaryColor
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Tailgate",
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextMain,
                    letterSpacing = 1.sp
                )

                Text(
                    text = "Linux system control",
                    fontSize = 13.sp,
                    color = TextMuted,
                    letterSpacing = 2.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .width(48.dp)
                        .height(2.dp)
                        .background(
                            Brush.horizontalGradient(listOf(primaryColor, primaryColor.copy(alpha = 0.4f))),
                            shape = RoundedCornerShape(1.dp)
                        )
                )

                Spacer(modifier = Modifier.height(52.dp))

                NavCard(
                    icon = R.drawable.ic_monitor,
                    title = "Monitoring",
                    subtitle = "Live system metrics",
                    onClick = { navController.navigate("monitor") }
                )

                Spacer(modifier = Modifier.height(14.dp))

                NavCard(
                    icon = R.drawable.ic_folder,
                    title = "File Explorer",
                    subtitle = "Browse & manage files",
                    onClick = { }
                )

                if (errorMsg.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(
                        text = errorMsg,
                        color = Color(0xFFE53935),
                        fontSize = 13.sp,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}