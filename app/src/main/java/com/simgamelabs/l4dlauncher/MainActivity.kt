package com.simgamelabs.l4dlauncher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.platform.LocalContext
import com.simgamelabs.l4dlauncher.engine.L4DEngineCoordinator
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val Navy = Color(0xFF0A1220)
private val Panel = Color(0xFF111F31)
private val Cyan = Color(0xFF55DFFF)
private val Muted = Color(0xFF9BB0C8)

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("l4d_launcher", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                LauncherScreen(
                    initialUri = prefs.getString("game_folder_uri", null)?.let(Uri::parse),
                    onFolderSelected = { uri ->
                        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        try {
                            contentResolver.takePersistableUriPermission(uri, flags)
                        } catch (_: SecurityException) {
                            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                            catch (_: SecurityException) { }
                        }
                        prefs.edit().putString("game_folder_uri", uri.toString()).apply()
                    }
                )
            }
        }
    }
}

@Composable
private fun LauncherScreen(initialUri: Uri?, onFolderSelected: (Uri) -> Unit) {
    var selectedUri by remember { mutableStateOf(initialUri) }
    var folderLabel by remember { mutableStateOf(initialUri?.lastPathSegment ?: "No game folder selected") }
    var showIntro by remember { mutableStateOf(true) }
    var showSettings by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    val folderPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            selectedUri = uri
            folderLabel = uri.lastPathSegment?.substringAfterLast(':') ?: "Selected folder"
            onFolderSelected(uri)
            message = "Folder saved. Make sure it contains your original Left 4 Dead installation."
        }
    }

    if (showIntro) {
        IntroScreen(onContinue = { showIntro = false })
    } else {
        Surface(Modifier.fillMaxSize(), color = Navy) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(48.dp).background(Panel, RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Gamepad, null, tint = Cyan, modifier = Modifier.size(29.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("SIMGAMELABS", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Black)
                        Text("LEFT 4 DEAD · ANDROID PORT", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                    }
                    TextButton(onClick = { showSettings = true }) { Icon(Icons.Default.Settings, null, tint = Muted) }
                }
                Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = Panel)) {
                    Column(Modifier.padding(22.dp)) {
                        Text("SURVIVE TOGETHER", color = Cyan, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Spacer(Modifier.height(10.dp))
                        Text("LEFT 4 DEAD", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Black)
                        Text("Your game. Your survival.", color = Muted, fontSize = 14.sp)
                        Spacer(Modifier.height(18.dp))
                        Text("PORT BY SIMGAMELABS", color = Cyan, fontSize = 10.sp, letterSpacing = 1.5.sp)
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("GAME INSTALLATION", color = Muted, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                    Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                        Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.FolderOpen, null, tint = Cyan, modifier = Modifier.size(28.dp))
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(if (selectedUri == null) "No folder selected" else "Folder selected", color = Color.White, fontWeight = FontWeight.SemiBold)
                                Text(folderLabel, color = Muted, fontSize = 11.sp, maxLines = 2)
                            }
                            OutlinedButton(onClick = { folderPicker.launch(null) }) {
                                Text(if (selectedUri == null) "Choose" else "Change")
                            }
                        }
                    }
                }
                Button(
                    onClick = {
                        val uri = selectedUri
                        if (uri == null) {
                            message = "Select your existing Left 4 Dead game folder first."
                        } else {
                            val status = L4DEngineCoordinator().inspect(LocalContext.current, uri)
                            message = "${status.title}\\n\\n${status.details}"
                        }
                    },
                    enabled = selectedUri != null,
                    modifier = Modifier.fillMaxWidth().height(54.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)
                ) {
                    Icon(Icons.Default.PlayArrow, null)
                    Text("  PLAY GAME", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
                }
                Text("Runtime integration pending · Launcher preview v0.1.0", color = Muted, fontSize = 11.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            }
        }
    }
    if (message != null) {
        AlertDialog(onDismissRequest = { message = null }, title = { Text("SimGameLabs") }, text = { Text(message!!) },
            confirmButton = { TextButton(onClick = { message = null }) { Text("OK") } })
    }
    if (showSettings) {
        AlertDialog(onDismissRequest = { showSettings = false }, title = { Text("Settings") },
            text = { Text("Performance and graphics settings will be added after runtime integration.") },
            confirmButton = { TextButton(onClick = { showSettings = false }) { Text("Done") } })
    }
}

@Composable
private fun IntroScreen(onContinue: () -> Unit) {
    Box(
        Modifier.fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF07101D), Color(0xFF102B40), Navy)))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(Modifier.size(94.dp).background(Color(0xFF142A40), RoundedCornerShape(28.dp)), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Gamepad, null, tint = Cyan, modifier = Modifier.size(56.dp))
            }
            Spacer(Modifier.height(28.dp))
            Text("SIMGAMELABS", color = Cyan, fontSize = 27.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
            Spacer(Modifier.height(8.dp))
            Text("PRESENTS", color = Muted, fontSize = 11.sp, letterSpacing = 4.sp)
            Spacer(Modifier.height(20.dp))
            Text("LEFT 4 DEAD", color = Color.White, fontSize = 32.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text("PORT BY SIMGAMELABS", color = Cyan, fontSize = 12.sp, letterSpacing = 2.sp)
            Spacer(Modifier.height(54.dp))
            Button(onClick = onContinue, shape = RoundedCornerShape(14.dp), colors = ButtonDefaults.buttonColors(containerColor = Cyan, contentColor = Navy)) {
                Text("CONTINUE", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
        }
    }
}
