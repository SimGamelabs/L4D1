package com.simgamelabs.l4dlauncher

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ExitToApp
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Gamepad
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.documentfile.provider.DocumentFile
import com.simgamelabs.l4dlauncher.engine.L4DEngineCoordinator\nimport com.simgamelabs.l4dlauncher.engine.RuntimeBundleInstaller\nimport kotlinx.coroutines.Dispatchers\nimport kotlinx.coroutines.launch\nimport kotlinx.coroutines.withContext

private val Night = Color(0xFF070D16)
private val Panel = Color(0xFF111D2B)
private val Panel2 = Color(0xFF18283A)
private val Cyan = Color(0xFF58E1FF)
private val White = Color(0xFFF4F8FC)
private val Muted = Color(0xFF9CB0C4)
private val Red = Color(0xFFFF5E67)

class MainActivity : ComponentActivity() {
    private val prefs by lazy { getSharedPreferences("l4d_launcher", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = android.graphics.Color.rgb(7, 13, 22)
        window.navigationBarColor = android.graphics.Color.rgb(7, 13, 22)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme(
                primary = Cyan, onPrimary = Night, background = Night, surface = Panel,
                onBackground = White, onSurface = White
            )) {
                L4DApp(
                    initialUri = prefs.getString("game_folder_uri", null)?.let(Uri::parse),
                    onFolderSelected = { uri ->
                        val flags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                        try { contentResolver.takePersistableUriPermission(uri, flags) }
                        catch (_: SecurityException) {
                            try { contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                            catch (_: SecurityException) { }
                        }
                        prefs.edit().putString("game_folder_uri", uri.toString()).apply()
                    },
                    onExit = { finish() }
                )
            }
        }
    }
}

@Composable
private fun L4DApp(initialUri: Uri?, onFolderSelected: (Uri) -> Unit, onExit: () -> Unit) {
    val context = LocalContext.current
    var gameUri by remember { mutableStateOf(initialUri) }
    var screen by remember { mutableStateOf("intro") }
    var dialog by remember { mutableStateOf<String?>(null) }
    var graphics by remember { mutableStateOf("Balanced") }
    var resolution by remember { mutableStateOf("Native") }
    var fps by remember { mutableStateOf(30f) }
    var showFps by remember { mutableStateOf(false) }
    var touchLayout by remember { mutableStateOf("Classic") }
    var leftHanded by remember { mutableStateOf(false) }
    var folderName by remember { mutableStateOf(initialUri?.let { DocumentFile.fromTreeUri(context, it)?.name } ?: "No game folder selected") }
    val scope = rememberCoroutineScope()
    val runtimePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                dialog = "Importing runtime bundle…"
                val result = withContext(Dispatchers.IO) { RuntimeBundleInstaller.install(context, uri) }
                dialog = result.fold(
                    onSuccess = { it },
                    onFailure = { "Runtime import failed.\\n\\n${it.message ?: "Unknown error"}" }
                )
            }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) {
            gameUri = uri
            folderName = DocumentFile.fromTreeUri(context, uri)?.name ?: "Selected game folder"
            onFolderSelected(uri)
            dialog = "Game folder saved. Next time the app opens, it will go straight to the custom menu."
        }
    }

    when (screen) {
        "intro" -> IntroScreen(onContinue = {
            screen = "menu"
            if (gameUri == null) picker.launch(null)
        })
        "graphics" -> SettingsScreen(title = "GRAPHICS", onBack = { screen = "menu" }) {
            Text("PRESET", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            listOf("Performance", "Balanced", "Quality").forEach { option ->
                SelectRow(option, graphics == option) { graphics = option }
            }
            Spacer(Modifier.height(12.dp))
            Text("RESOLUTION", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            listOf("Native", "75%", "50%").forEach { option ->
                SelectRow(option, resolution == option) { resolution = option }
            }
            Spacer(Modifier.height(12.dp))
            Text("FRAME RATE TARGET · ${fps.toInt()} FPS", color = Muted, fontSize = 11.sp)
            Slider(value = fps, onValueChange = { fps = it }, valueRange = 20f..60f, steps = 3)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Show FPS counter", modifier = Modifier.weight(1f), color = White)
                Switch(checked = showFps, onCheckedChange = { showFps = it })
            }
            Text("Settings are saved for the launcher UI. Actual rendering options take effect after the game runtime is integrated.", color = Muted, fontSize = 12.sp)
        }
        "controls" -> SettingsScreen(title = "CONTROL LAYOUT", onBack = { screen = "menu" }) {
            Text("TOUCH CONTROL PRESET", color = Muted, fontSize = 11.sp, letterSpacing = 1.5.sp)
            listOf("Classic", "Compact", "Large buttons").forEach { option ->
                SelectRow(option, touchLayout == option) { touchLayout = option }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Left-handed layout", color = White, fontWeight = FontWeight.SemiBold)
                    Text("Mirror the planned touch HUD", color = Muted, fontSize = 12.sp)
                }
                Switch(checked = leftHanded, onCheckedChange = { leftHanded = it })
            }
            ControlPreview(touchLayout, leftHanded)
            Text("Layout preferences are ready in the launcher. In-game touch mapping becomes active with runtime/input integration.", color = Muted, fontSize = 12.sp)
        }
        else -> MainMenu(
            folderName = folderName,
            hasFolder = gameUri != null,
            onStart = {
                val uri = gameUri
                if (uri == null) {
                    picker.launch(null)
                } else {
                    val engine = L4DEngineCoordinator()
                    val status = engine.inspect(context, uri)
                    dialog = if (status.phase == com.simgamelabs.l4dlauncher.engine.EnginePhase.READY_TO_LAUNCH) {
                        val result = engine.launch(context, uri)
                        result.fold(
                            onSuccess = { "Runtime process started. This confirms only process startup, not successful rendering or playable gameplay." },
                            onFailure = { "Launch failed safely.\n\n${it.message ?: "Unknown runtime error"}" }
                        )
                    } else {
                        "${status.title}\n\n${status.details}"
                    }
                }
            },
            onGraphics = { screen = "graphics" },
            onControls = { screen = "controls" },
            onChangeFolder = { picker.launch(null) },
            onInstallRuntime = { runtimePicker.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) },
            onExit = onExit
        )
    }

    dialog?.let { msg ->
        AlertDialog(
            onDismissRequest = { dialog = null },
            title = { Text("SIMGAMELABS · LEFT 4 DEAD") },
            text = { Text(msg) },
            confirmButton = { TextButton(onClick = { dialog = null }) { Text("OK") } },
            containerColor = Panel
        )
    }
}

@Composable
private fun IntroScreen(onContinue: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(
            Brush.verticalGradient(listOf(Color(0xFF050A11), Color(0xFF10283A), Color(0xFF080F19)))
        ).padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            BrandMark(Modifier.size(116.dp))
            Spacer(Modifier.height(26.dp))
            Text("SIMGAMELABS", color = Cyan, fontSize = 25.sp, fontWeight = FontWeight.Black, letterSpacing = 3.sp)
            Text("GAME PORTING PROJECT", color = Muted, fontSize = 10.sp, letterSpacing = 3.sp)
            Spacer(Modifier.height(30.dp))
            Text("LEFT 4 DEAD", color = White, fontSize = 35.sp, fontWeight = FontWeight.Black, textAlign = TextAlign.Center)
            Text("PORT BY SIMGAMELABS", color = Cyan, fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
            Spacer(Modifier.height(42.dp))
            Button(onClick = onContinue, modifier = Modifier.fillMaxWidth().height(54.dp), shape = RoundedCornerShape(14.dp)) {
                Text("ENTER SAFE HOUSE  →", fontWeight = FontWeight.Black, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(18.dp))
            Text("FOUR SURVIVORS. ONE WAY OUT.", color = Muted, fontSize = 10.sp, letterSpacing = 1.6.sp)
        }
    }
}

@Composable
private fun MainMenu(
    folderName: String, hasFolder: Boolean, onStart: () -> Unit, onGraphics: () -> Unit,
    onControls: () -> Unit, onChangeFolder: () -> Unit, onInstallRuntime: () -> Unit, onExit: () -> Unit
) {
    Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF080D14), Color(0xFF172A38), Night)))) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp, vertical = 18.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BrandMark(Modifier.size(48.dp))
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text("SIMGAMELABS", color = Cyan, fontSize = 17.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
                    Text("LEFT 4 DEAD · ANDROID", color = Muted, fontSize = 9.sp, letterSpacing = 1.3.sp)
                }
                Icon(Icons.Default.GraphicEq, null, tint = Cyan)
            }
            Spacer(Modifier.height(28.dp))
            Box(Modifier.fillMaxWidth().height(218.dp).background(
                Brush.linearGradient(listOf(Color(0xFF263F4B), Color(0xFF121D29), Color(0xFF351F26))),
                RoundedCornerShape(22.dp)
            ).padding(20.dp), contentAlignment = Alignment.BottomStart) {
                Column {
                    Text("NO ONE LEFT BEHIND", color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Spacer(Modifier.height(7.dp))
                    Text("LEFT 4 DEAD", color = White, fontSize = 33.sp, fontWeight = FontWeight.Black)
                    Text("SURVIVE THE OUTBREAK.", color = Color(0xFFD4DEE8), fontSize = 12.sp, letterSpacing = 1.5.sp)
                    Spacer(Modifier.height(15.dp))
                    Text("PORT BY SIMGAMELABS", color = Cyan, fontSize = 10.sp, letterSpacing = 1.7.sp)
                }
            }
            Spacer(Modifier.height(24.dp))
            MenuButton("START GAME", "Inspect installation and launch", Icons.Default.PlayArrow, true, onStart)
            MenuButton("GRAPHICS", "Performance and visual options", Icons.Default.GraphicEq, false, onGraphics)
            MenuButton("CUSTOMIZE CONTROLS", "Touch layout and button size preset", Icons.Default.Tune, false, onControls)
            MenuButton("INSTALL RUNTIME BUNDLE", "Import a licensed Box64 + Wine ZIP", Icons.Default.Settings, false, onInstallRuntime)
            Spacer(Modifier.height(18.dp))
            Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(16.dp)) {
                Row(Modifier.fillMaxWidth().padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.FolderOpen, null, tint = if (hasFolder) Cyan else Red)
                    Column(Modifier.weight(1f).padding(horizontal = 10.dp)) {
                        Text(if (hasFolder) "GAME DIRECTORY SAVED" else "GAME DIRECTORY REQUIRED", color = White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        Text(folderName, color = Muted, fontSize = 11.sp, maxLines = 2)
                    }
                    TextButton(onClick = onChangeFolder) { Text("CHANGE") }
                }
            }
            Spacer(Modifier.height(14.dp))
            OutlinedButton(onClick = onExit, modifier = Modifier.fillMaxWidth().height(48.dp), border = BorderStroke(1.dp, Color(0xFF405164)), shape = RoundedCornerShape(13.dp)) {
                Icon(Icons.Default.ExitToApp, null, tint = Muted)
                Spacer(Modifier.width(8.dp))
                Text("EXIT", color = Muted, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Spacer(Modifier.height(20.dp))
            Text("RUNTIME BUNDLE REQUIRED · NOT INCLUDED", color = Muted, fontSize = 9.sp, letterSpacing = 1.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun MenuButton(title: String, subtitle: String, icon: androidx.compose.ui.graphics.vector.ImageVector, primary: Boolean, onClick: () -> Unit) {
    val bg = if (primary) Cyan else Panel
    val fg = if (primary) Night else White
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp), shape = RoundedCornerShape(15.dp),
        colors = CardDefaults.cardColors(containerColor = bg), border = if (primary) null else BorderStroke(1.dp, Color(0xFF27394B))) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 15.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = if (primary) Night else Cyan, modifier = Modifier.size(27.dp))
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(title, color = fg, fontWeight = FontWeight.Black, fontSize = 14.sp, letterSpacing = 1.sp)
                Text(subtitle, color = if (primary) Color(0xFF21404A) else Muted, fontSize = 11.sp)
            }
            Text("›", color = fg, fontSize = 27.sp)
        }
    }
}

@Composable
private fun SettingsScreen(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(Night).verticalScroll(rememberScrollState()).padding(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Default.ArrowBack, "Back", tint = Cyan) }
            Text(title, color = White, fontSize = 20.sp, fontWeight = FontWeight.Black, letterSpacing = 1.5.sp)
        }
        Spacer(Modifier.height(20.dp))
        Card(colors = CardDefaults.cardColors(containerColor = Panel), shape = RoundedCornerShape(18.dp)) {
            Column(Modifier.fillMaxWidth().padding(18.dp), content = content, verticalArrangement = Arrangement.spacedBy(8.dp))
        }
    }
}

@Composable
private fun SelectRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = if (selected) Color(0xFF183747) else Panel2),
        border = BorderStroke(1.dp, if (selected) Cyan else Color.Transparent)) {
        Row(Modifier.fillMaxWidth().padding(13.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f), color = White, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
            if (selected) Text("✓", color = Cyan, fontWeight = FontWeight.Black)
        }
    }
}

@Composable
private fun ControlPreview(layout: String, leftHanded: Boolean) {
    Card(colors = CardDefaults.cardColors(containerColor = Color(0xFF080F17)), shape = RoundedCornerShape(14.dp)) {
        Row(Modifier.fillMaxWidth().height(118.dp).padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            val first = if (leftHanded) "FIRE" else "MOVE"
            val second = if (leftHanded) "MOVE" else "FIRE"
            ControlCircle(first, layout)
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("TOUCH HUD PREVIEW", color = Muted, fontSize = 8.sp, letterSpacing = 1.sp)
                Text(layout.uppercase(), color = Cyan, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            ControlCircle(second, layout)
        }
    }
}

@Composable
private fun ControlCircle(label: String, layout: String) {
    val size = when (layout) { "Compact" -> 48.dp; "Large buttons" -> 68.dp; else -> 58.dp }
    Box(Modifier.size(size).background(Color(0xFF1B3545), RoundedCornerShape(50)), contentAlignment = Alignment.Center) {
        Text(label, color = Cyan, fontSize = 8.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun BrandMark(modifier: Modifier = Modifier) {
    Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF19364A), Color(0xFF0D1725))), RoundedCornerShape(18.dp)),
        contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Gamepad, null, tint = Cyan, modifier = Modifier.fillMaxWidth(0.62f).height(35.dp))
            Text("L4D", color = White, fontSize = 11.sp, fontWeight = FontWeight.Black, letterSpacing = 2.sp)
        }
    }
}
