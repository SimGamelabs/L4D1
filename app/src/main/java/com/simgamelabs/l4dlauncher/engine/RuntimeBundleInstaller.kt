package com.simgamelabs.l4dlauncher.engine

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

/** Imports a user-supplied, legally obtained runtime bundle into app-private storage. */
object RuntimeBundleInstaller {
    private const val MAX_UNPACKED_BYTES = 6L * 1024 * 1024 * 1024
    private const val MAX_ENTRIES = 100_000

    fun install(context: Context, archive: Uri): Result<String> = runCatching {
        val resolver = context.contentResolver
        val displayName = resolver.query(archive, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        require(displayName == null || displayName.endsWith(".zip", ignoreCase = true)) {
            "Choose a .zip runtime bundle."
        }

        val parent = File(context.filesDir, "runtime-import")
        if (!parent.exists()) check(parent.mkdirs()) { "Cannot create runtime staging directory." }
        val staging = File(parent, "l4d-runtime-${System.currentTimeMillis()}")
        check(staging.mkdirs()) { "Cannot create staging directory." }

        var total = 0L
        var entries = 0
        try {
            val input = resolver.openInputStream(archive) ?: error("Cannot read selected archive.")
            input.use { raw ->
                ZipInputStream(raw.buffered()).use { zip ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        val entry = zip.nextEntry ?: break
                        entries++
                        require(entries <= MAX_ENTRIES) { "Bundle has too many files." }
                        val target = File(staging, entry.name)
                        val canonicalRoot = staging.canonicalFile
                        val canonicalTarget = target.canonicalFile
                        require(canonicalTarget.path == canonicalRoot.path ||
                            canonicalTarget.path.startsWith(canonicalRoot.path + File.separator)) {
                            "Unsafe path in runtime ZIP: ${entry.name}"
                        }

                        if (entry.isDirectory) {
                            check(target.isDirectory || target.mkdirs()) { "Cannot create ${entry.name}" }
                        } else {
                            check(target.parentFile?.isDirectory == true || target.parentFile?.mkdirs() == true) {
                                "Cannot create parent folder for ${entry.name}"
                            }
                            FileOutputStream(target).use { output ->
                                while (true) {
                                    val count = zip.read(buffer)
                                    if (count < 0) break
                                    total += count
                                    require(total <= MAX_UNPACKED_BYTES) { "Runtime bundle exceeds 6 GiB unpacked." }
                                    output.write(buffer, 0, count)
                                }
                            }
                        }
                        zip.closeEntry()
                    }
                }
            }

            val box64 = File(staging, "bin/box64")
            val wine = File(staging, "wine/bin/wine")
            val prefix = File(staging, "prefix")
            require(box64.isFile && wine.isFile && prefix.isDirectory) {
                "Invalid bundle layout. ZIP root must contain bin/box64, wine/bin/wine, and prefix/."
            }
            require(box64.length() > 0 && wine.length() > 0) { "Runtime executables are empty." }
            check(box64.setExecutable(true, true)) { "Cannot mark Box64 executable." }
            check(wine.setExecutable(true, true)) { "Cannot mark Wine executable." }

            val finalDir = File(context.filesDir, "l4d-runtime")
            val backup = File(context.filesDir, "l4d-runtime-backup")
            if (backup.exists()) backup.deleteRecursively()
            if (finalDir.exists()) check(finalDir.renameTo(backup)) { "Cannot replace existing runtime directory." }
            if (!staging.renameTo(finalDir)) {
                if (backup.exists()) backup.renameTo(finalDir)
                error("Could not activate runtime bundle.")
            }
            backup.deleteRecursively()
            "Runtime bundle imported ($entries entries, ${total / (1024 * 1024)} MiB unpacked). Binary compatibility and gameplay still require device testing."
        } catch (error: Throwable) {
            staging.deleteRecursively()
            throw error
        }
    }
}
