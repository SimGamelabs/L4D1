package com.simgamelabs.l4dlauncher.engine

import android.content.Context
import android.net.Uri
import androidx.documentfile.provider.DocumentFile
import java.io.File

/**
 * Experimental runtime adapter for a user-supplied, license-compliant runtime bundle.
 *
 * Expected layout under filesDir/l4d-runtime:
 *   bin/box64
 *   wine/bin/wine
 *   wine/lib/...
 *   prefix/                 (prepared Wine prefix)
 *
 * This adapter deliberately refuses to report readiness when any required runtime
 * component is missing. A complete Wine/Box64 bundle and graphics/audio drivers are
 * NOT shipped in this repository yet.
 */
class RuntimeDirectoryBackend : L4DRuntimeBackend {
    private fun runtimeRoot(context: Context) = File(context.filesDir, "l4d-runtime")

    override fun isReady(context: Context): Boolean {
        if (!HostDiagnostics.isArm64Host()) return false
        val root = runtimeRoot(context)
        val box64 = File(root, "bin/box64")
        val wine = File(root, "wine/bin/wine")
        val prefix = File(root, "prefix")
        return box64.isFile && box64.canExecute() &&
            wine.isFile && wine.canExecute() && prefix.isDirectory &&
            hasElfMachine(box64, 183) && hasElfMachine(wine, 62)
    }

    /** ELF e_machine: AArch64=183 for Box64, x86-64=62 for Wine under Box64. */
    private fun hasElfMachine(file: File, expectedMachine: Int): Boolean = runCatching {
        file.inputStream().buffered().use { input ->
            val header = ByteArray(20)
            var offset = 0
            while (offset < header.size) {
                val count = input.read(header, offset, header.size - offset)
                if (count < 0) return false
                offset += count
            }
            header[0] == 0x7f.toByte() &&
                header[1] == 'E'.code.toByte() &&
                header[2] == 'L'.code.toByte() &&
                header[3] == 'F'.code.toByte() &&
                header[4] == 2.toByte() &&
                ((header[18].toInt() and 0xff) or ((header[19].toInt() and 0xff) shl 8)) == expectedMachine
        }
    }.getOrDefault(false)

    override fun launch(context: Context, gameFolder: Uri): Result<Unit> = runCatching {
        check(isReady(context)) {
            "Runtime files are missing. Expected Box64, Wine and a prepared Wine prefix in app-private l4d-runtime/."
        }

        val root = runtimeRoot(context)
        val install = GameInstallInspector.inspect(context, gameFolder)
        check(install.valid) { install.summary() }

        // SAF document URIs are not POSIX paths. Do not pass a content:// URI to Wine
        // or silently assume that the selected folder is visible to native processes.
        val nativeGamePath = resolvePrimaryStoragePath(gameFolder)
        check(nativeGamePath != null) {
            "This folder provider does not expose a safe native path. Game-folder staging/mount support is required before launch."
        }

        val exe = File(nativeGamePath, install.detectedExecutable ?: "left4dead.exe")
        check(exe.isFile) {
            "The selected game directory is not directly readable by the native runtime. Copy/stage it into an accessible game directory first."
        }

        val box64 = File(root, "bin/box64").absolutePath
        val wine = File(root, "wine/bin/wine").absolutePath
        val prefix = File(root, "prefix").absolutePath
        val env = linkedMapOf(
            "HOME" to root.absolutePath,
            "WINEPREFIX" to prefix,
            "BOX64_LOG" to "1",
            "PATH" to "${root.absolutePath}/bin:${root.absolutePath}/wine/bin:/system/bin",
            "LD_LIBRARY_PATH" to "${root.absolutePath}/lib:${root.absolutePath}/wine/lib"
        )

        // Persist stdout/stderr to a file instead of leaving a PIPE unread.
        // An unread process pipe can fill and stall Wine/Box64 during startup.
        val logDir = File(root, "logs")
        check(logDir.isDirectory || logDir.mkdirs()) { "Cannot create runtime log directory." }
        val launchLog = File(logDir, "l4d-launch.log")
        val process = ProcessBuilder(box64, wine, exe.absolutePath)
            .directory(File(nativeGamePath))
            .redirectErrorStream(true)
            .redirectOutput(launchLog)
            .apply {
                environment().putAll(env)
                environment()["WINEDEBUG"] = "-all"
            }
            .start()

        // Give the process a short window to catch immediate loader/ELF failures.
        // This still does not prove rendering or gameplay works.
        val exitedImmediately = runCatching { process.waitFor(400, java.util.concurrent.TimeUnit.MILLISECONDS) }
            .getOrDefault(false)
        check(!exitedImmediately || process.exitValue() == 0) {
            "Wine/Box64 exited during startup (exit ${process.exitValue()}). See ${launchLog.absolutePath}"
        }
        check(process.isAlive || process.exitValue() == 0) {
            "Wine/Box64 exited with code ${process.exitValue()}. See ${launchLog.absolutePath}"
        }
    }

    /**
     * Resolve only the primary shared-storage SAF tree. Other document providers need
     * an explicit staging implementation rather than unsafe URI-to-path guessing.
     */
    private fun resolvePrimaryStoragePath(treeUri: Uri): String? {
        return runCatching {
            val docId = android.provider.DocumentsContract.getTreeDocumentId(treeUri)
            if (!docId.startsWith("primary:", ignoreCase = true)) return null
            val relative = docId.substringAfter(':').trim('/')
            val root = File("/storage/emulated/0")
            val resolved = if (relative.isBlank()) root else File(root, relative)
            val canonicalRoot = root.canonicalFile
            val canonical = resolved.canonicalFile
            if (canonical.path == canonicalRoot.path || canonical.path.startsWith(canonicalRoot.path + File.separator)) {
                canonical.absolutePath
            } else null
        }.getOrNull()
    }
}
