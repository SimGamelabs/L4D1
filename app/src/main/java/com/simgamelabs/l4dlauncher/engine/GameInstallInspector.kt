package com.simgamelabs.l4dlauncher.engine

import android.content.Context
import android.net.Uri
import android.os.Build
import androidx.documentfile.provider.DocumentFile

/**
 * First stage of the dedicated L4D1 engine: inspect the user's selected installation
 * through Android's Storage Access Framework. No game data is bundled with this app.
 */
data class InstallReport(
    val valid: Boolean,
    val executableFound: Boolean,
    val gameDirectoryFound: Boolean,
    val binDirectoryFound: Boolean,
    val missing: List<String>,
    val detectedExecutable: String? = null
) {
    fun summary(): String = when {
        valid -> "Game installation looks valid."
        else -> "Installation incomplete: " + missing.joinToString(", ")
    }
}

object GameInstallInspector {
    private val executableCandidates = listOf("left4dead.exe", "Left4Dead.exe")

    fun inspect(context: Context, treeUri: Uri): InstallReport {
        val root = DocumentFile.fromTreeUri(context, treeUri)
            ?: return InstallReport(false, false, false, false, listOf("accessible game folder"))

        if (!root.isDirectory || !root.canRead()) {
            return InstallReport(false, false, false, false, listOf("readable game folder"))
        }

        val children = runCatching { root.listFiles().toList() }.getOrDefault(emptyList())
        val exe = children.firstOrNull {
            it.isFile && executableCandidates.any { candidate ->
                it.name.equals(candidate, ignoreCase = true)
            }
        }
        val gameDir = children.firstOrNull {
            it.isDirectory && it.name.equals("left4dead", ignoreCase = true)
        }
        val binDir = children.firstOrNull {
            it.isDirectory && it.name.equals("bin", ignoreCase = true)
        }

        val missing = buildList {
            if (exe == null) add("left4dead.exe in the selected folder")
            if (gameDir == null) add("left4dead/ game data directory")
            if (binDir == null) add("bin/ directory")
        }

        return InstallReport(
            valid = missing.isEmpty(),
            executableFound = exe != null,
            gameDirectoryFound = gameDir != null,
            binDirectoryFound = binDir != null,
            missing = missing,
            detectedExecutable = exe?.name
        )
    }
}

/** Reports host capabilities before the native compatibility runtime is bootstrapped. */
object HostDiagnostics {
    fun supportedAbis(): List<String> = Build.SUPPORTED_ABIS.toList()
    fun isArm64Host(): Boolean = Build.SUPPORTED_ABIS.any { it.equals("arm64-v8a", ignoreCase = true) }
}
