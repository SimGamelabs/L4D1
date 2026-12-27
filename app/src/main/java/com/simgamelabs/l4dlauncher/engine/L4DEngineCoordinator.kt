package com.simgamelabs.l4dlauncher.engine

import android.content.Context
import android.net.Uri

enum class EnginePhase {
    CHECKING_INSTALL,
    HOST_UNSUPPORTED,
    INSTALL_INVALID,
    RUNTIME_MISSING,
    READY_TO_LAUNCH
}

data class EngineStatus(
    val phase: EnginePhase,
    val title: String,
    val details: String,
    val installReport: InstallReport? = null
)

/**
 * Runtime boundary for the dedicated game launcher.
 *
 * The backend is deliberately an interface: the upstream Wine/Box64 runtime must be
 * integrated and packaged separately before the app can execute a Windows game.
 * This prevents the UI from claiming that a game launched when no engine exists.
 */
interface L4DRuntimeBackend {
    /** True only after the Wine prefix, Box64, graphics translation and required libraries are ready. */
    fun isReady(context: Context): Boolean

    /** Starts the game's executable using the selected installation and configured runtime. */
    fun launch(context: Context, gameFolder: Uri): Result<Unit>
}

class L4DEngineCoordinator(
    private val backend: L4DRuntimeBackend? = RuntimeDirectoryBackend()
) {
    fun inspect(context: Context, gameFolder: Uri): EngineStatus {
        if (!HostDiagnostics.isArm64Host()) {
            return EngineStatus(
                EnginePhase.HOST_UNSUPPORTED,
                "Unsupported device architecture",
                "This build currently targets 64-bit ARM Android (arm64-v8a)."
            )
        }

        val install = GameInstallInspector.inspect(context, gameFolder)
        if (!install.valid) {
            return EngineStatus(
                EnginePhase.INSTALL_INVALID,
                "Game files not recognised",
                install.summary(),
                install
            )
        }

        val activeBackend = backend
        if (activeBackend == null || !runCatching { activeBackend.isReady(context) }.getOrDefault(false)) {
            return EngineStatus(
                EnginePhase.RUNTIME_MISSING,
                "Compatibility engine not installed",
                "The game folder is recognised, but the Wine/Box64 runtime and graphics translation layer are not integrated yet.",
                install
            )
        }

        return EngineStatus(
            EnginePhase.READY_TO_LAUNCH,
            "Ready to launch",
            "Game files and runtime checks passed.",
            install
        )
    }

    fun launch(context: Context, gameFolder: Uri): Result<Unit> {
        val activeBackend = backend
            ?: return Result.failure(IllegalStateException("Wine/Box64 runtime backend is not integrated."))
        val status = inspect(context, gameFolder)
        if (status.phase != EnginePhase.READY_TO_LAUNCH) {
            return Result.failure(IllegalStateException("${status.title}: ${status.details}"))
        }
        return activeBackend.launch(context, gameFolder)
    }
}
