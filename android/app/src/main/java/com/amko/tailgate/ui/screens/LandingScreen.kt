package com.amko.tailgate.ui.screens

import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import com.amko.tailgate.R
import com.amko.tailgate.models.ServerEntry
import com.amko.tailgate.ui.theme.*
import com.amko.tailgate.viewmodels.LandingViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LandingScreen(
    navController: NavController,
    onServerSelected: (ServerEntry) -> Unit
) {
    LaunchedEffect(Unit) {
        ThemeManager.applyDistro("default")
        ThemeManager.themeApplied.value = false
    }
    val context = LocalContext.current
    val vm: LandingViewModel = viewModel()
    val servers by vm.servers.collectAsState()
    val isConnecting by vm.isConnecting.collectAsState()
    val connectionError by vm.connectionError.collectAsState()

    var showDialog by remember { mutableStateOf(false) }
    var editingServer by remember { mutableStateOf<ServerEntry?>(null) }

    val primaryColor by remember { derivedStateOf { ThemeManager.getPrimaryColor() } }
    val bgColor by remember { derivedStateOf { ThemeManager.getBgColor() } }
    val glowColor = primaryColor.copy(alpha = 0.15f)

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

    LaunchedEffect(Unit) {
        vm.loadServers(context)
    }

    connectionError?.let { err ->
        AlertDialog(
            onDismissRequest = { vm.clearError() },
            containerColor = CardWhite,
            titleContentColor = TextMain,
            textContentColor = TextMuted,
            title = { Text("Connection Failed", fontWeight = FontWeight.Bold) },
            text = { Text(err) },
            confirmButton = {
                Button(
                    onClick = { vm.clearError() },
                    colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
                ) {
                    Text("OK", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }
        )
    }

    if (showDialog) {
        ServerDialog(
            isConnecting = isConnecting,
            existingServer = editingServer,
            onDismiss = { if (!isConnecting) { showDialog = false; editingServer = null } },
            onSave = { ip, apiKey, username, password, nickname ->
                if (editingServer == null) {
                    vm.addServer(context, ip, apiKey, username, password, nickname, onSuccess = {
                        showDialog = false
                    })
                } else {
                    vm.updateServer(context, editingServer!!.id, ip, apiKey, username, password, nickname, onSuccess = {
                        showDialog = false
                        editingServer = null
                    })
                }
            }
        )
    }

    Scaffold(
        containerColor = bgColor,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editingServer = null; showDialog = true },
                containerColor = primaryColor
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add server", tint = Color.White)
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(48.dp))

            Box(
                modifier = Modifier
                    .size(80.dp)
                    .scale(glowScale)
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
                "Tailgate",
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = TextMain,
                letterSpacing = 1.sp
            )
            Text(
                "Select a server to connect",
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

            Spacer(modifier = Modifier.height(32.dp))

            if (servers.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 80.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("No servers added yet", color = TextMuted)
                        Spacer(modifier = Modifier.height(8.dp))
                        TextButton(onClick = { editingServer = null; showDialog = true }) {
                            Text("+ Add device", color = primaryColor)
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(servers, key = { it.id }) { server ->
                        ServerCard(
                            server = server,
                            onClick = { onServerSelected(server) },
                            onEdit = {
                                editingServer = server
                                showDialog = true
                            },
                            onDelete = { vm.removeServer(context, server) }
                        )
                    }
                    item { Spacer(modifier = Modifier.height(80.dp)) }
                }
            }
        }
    }
}

@Composable
fun ServerCard(
    server: ServerEntry,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val primaryColor by remember { derivedStateOf { ThemeManager.getPrimaryColor() } }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CardWhite,
            titleContentColor = TextMain,
            textContentColor = TextMuted,
            title = { Text("Remove server?", fontWeight = FontWeight.Bold) },
            text = { Text("Remove ${server.nickname} from the list?") },
            confirmButton = {
                Button(
                    onClick = { onDelete(); showDeleteConfirm = false },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Remove", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Cancel", color = TextMuted)
                }
            }
        )
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(primaryColor.copy(alpha = 0.15f)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = server.nickname.take(1).uppercase(),
                    fontWeight = FontWeight.Bold,
                    color = primaryColor,
                    fontSize = 20.sp
                )
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = server.nickname,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = TextMain
                )
                Text(
                    text = server.ip,
                    fontSize = 13.sp,
                    color = TextMuted
                )
            }
            Row {
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit",
                        tint = TextMuted
                    )
                }
                IconButton(onClick = { showDeleteConfirm = true }) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = "Remove",
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ServerDialog(
    isConnecting: Boolean,
    existingServer: ServerEntry? = null,
    onDismiss: () -> Unit,
    onSave: (ip: String, apiKey: String, username: String, password: String, nickname: String) -> Unit
) {
    val primaryColor by remember { derivedStateOf { ThemeManager.getPrimaryColor() } }
    var ip by remember { mutableStateOf(existingServer?.ip ?: "") }
    var apiKey by remember { mutableStateOf(existingServer?.apiKey ?: "") }
    var username by remember { mutableStateOf(existingServer?.username ?: "") }
    var password by remember { mutableStateOf(existingServer?.password ?: "") }
    var nickname by remember { mutableStateOf(existingServer?.nickname ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CardWhite,
        titleContentColor = TextMain,
        textContentColor = TextMuted,
        title = { Text(if (existingServer == null) "Add device" else "Edit device", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = ip,
                    onValueChange = { ip = it },
                    label = { Text("IP Address") },
                    singleLine = true,
                    enabled = !isConnecting,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = apiKey,
                    onValueChange = { apiKey = it },
                    label = { Text("API Key") },
                    singleLine = true,
                    enabled = !isConnecting,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = username,
                    onValueChange = { username = it },
                    label = { Text("Username") },
                    singleLine = true,
                    enabled = !isConnecting,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("Password") },
                    singleLine = true,
                    enabled = !isConnecting,
                    visualTransformation = PasswordVisualTransformation(),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nickname,
                    onValueChange = { nickname = it },
                    label = { Text("Nickname (optional)") },
                    singleLine = true,
                    enabled = !isConnecting,
                    modifier = Modifier.fillMaxWidth()
                )
                if (isConnecting) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp, color = primaryColor)
                        Text("Connecting...", fontSize = 13.sp, color = TextMuted)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(ip.trim(), apiKey.trim(), username.trim(), password.trim(), nickname.trim()) },
                enabled = ip.isNotBlank() && apiKey.isNotBlank() && username.isNotBlank() && password.isNotBlank() && !isConnecting,
                colors = ButtonDefaults.buttonColors(containerColor = primaryColor)
            ) {
                Text(if (existingServer == null) "Add" else "Save", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isConnecting
            ) {
                Text("Cancel", color = primaryColor)
            }
        }
    )
}