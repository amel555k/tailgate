package com.amko.tailgate.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.amko.tailgate.R
import com.amko.tailgate.models.ServerEntry
import com.amko.tailgate.ui.components.NavCard
import com.amko.tailgate.ui.theme.*
import com.amko.tailgate.viewmodels.HomeViewModel

@Composable
fun HomeScreen(
    navController: NavController,
    token: String,
    onTokenReceived: (String) -> Unit,
    server: ServerEntry? = null,
    vm: HomeViewModel = viewModel()
) {
    val context = LocalContext.current

    LaunchedEffect(server) {
        server?.let {
            vm.setServer(it)
            vm.loadSystemInfo(context)
        }
    }

    val errorMsg by vm.errorMsg.collectAsState()
    val systemInfo by vm.systemInfo.collectAsState()
    val detectedDistro by vm.detectedDistro.collectAsState()
    val showInfoDialog by vm.showInfoDialog.collectAsState()
    val vmToken by vm.token.collectAsState()

    var showConfirmDialog by remember { mutableStateOf(false) }
    var dialogMsg by remember { mutableStateOf("") }
    var pendingAction by remember { mutableStateOf("") }

    val primaryColor by remember { derivedStateOf { ThemeManager.getPrimaryColor() } }
    val bgColor by remember { derivedStateOf { ThemeManager.getBgColor() } }
    val glowColor = primaryColor.copy(alpha = 0.15f)
    val scrollState = rememberScrollState()

    LaunchedEffect(vmToken) {
        if (vmToken.isNotEmpty()) onTokenReceived(vmToken)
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

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { vm.dismissInfoDialog() },
            containerColor = CardWhite,
            titleContentColor = TextMain,
            textContentColor = TextMuted,
            title = { Text("System Detected", fontWeight = FontWeight.Bold) },
            text = { Text("Detected $systemInfo.\nApply ${detectedDistro.replaceFirstChar { it.uppercase() }} theme?") },
            confirmButton = {
                TextButton(onClick = { vm.applyTheme(context, detectedDistro) }) {
                    Text("Yes", color = primaryColor, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { vm.applyTheme(context, "default") }) {
                    Text("No", color = TextMuted)
                }
            }
        )
    }

    if (showConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showConfirmDialog = false },
            containerColor = CardWhite,
            titleContentColor = TextMain,
            textContentColor = TextMuted,
            title = { Text("Confirm", fontWeight = FontWeight.Bold) },
            text = { Text(dialogMsg) },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDialog = false
                    vm.executePowerAction(pendingAction)
                }) { Text("Yes", color = primaryColor, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { showConfirmDialog = false }) { Text("No", color = TextMuted) }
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
                    IconButton(onClick = { pendingAction = "suspend"; dialogMsg = "Do you want to suspend?"; showConfirmDialog = true }) {
                        Icon(painterResource(R.drawable.ic_suspend), contentDescription = "Suspend", modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = { pendingAction = "shutdown"; dialogMsg = "Do you want to shutdown?"; showConfirmDialog = true }) {
                        Icon(painterResource(R.drawable.ic_shutdown), contentDescription = "Shutdown", modifier = Modifier.size(32.dp))
                    }
                    IconButton(onClick = { pendingAction = "reboot"; dialogMsg = "Do you want to reboot?"; showConfirmDialog = true }) {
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
                    .verticalScroll(scrollState)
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

                Text("Tailgate", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = TextMain, letterSpacing = 1.sp)
                Text("Linux system control", fontSize = 13.sp, color = TextMuted, letterSpacing = 2.sp)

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
                NavCard(icon = R.drawable.ic_terminal, title = "Terminal", subtitle = "", onClick = { navController.navigate("terminal") })
                Spacer(modifier = Modifier.height(14.dp))
                NavCard(icon = R.drawable.ic_monitor, title = "Monitoring", subtitle = "Live system metrics", onClick = { navController.navigate("monitor") })
                Spacer(modifier = Modifier.height(14.dp))
                NavCard(icon = R.drawable.ic_folder, title = "File Explorer", subtitle = "Browse & manage files", onClick = { })

                if (errorMsg.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(20.dp))
                    Text(text = errorMsg, color = Color(0xFFE53935), fontSize = 13.sp, textAlign = TextAlign.Center)
                }
            }
        }
    }
}