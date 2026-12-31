package com.cca.app.runtime

import android.content.Context
import java.io.File

/**
 * Universal Android Desktop Compatibility Base (PRoot + glibc rootfs launcher).
 * Executes unmodified ARM64 (or optional Box64 x86_64) desktop applications
 * from nativeLibraryDir to comply with Android W^X (targetSdk >= 35).
 */
class PRootLauncher(private val context: Context) {

    val nativeLibDir: File = File(context.applicationInfo.nativeLibraryDir)
    val rootfsDir: File = File(context.filesDir, "rootfs")
    val shmDir: File = File(context.filesDir, "shm").apply { mkdirs() }
    val homeDir: File = File(rootfsDir, "home/cca").apply { mkdirs() }

    val prootBinary: File get() = File(nativeLibDir, "libproot.so")
    val box64Binary: File get() = File(nativeLibDir, "libbox64.so")

    fun isRootfsReady(): Boolean {
        return File(rootfsDir, "bin/sh").exists() && File(rootfsDir, "usr/lib").exists()
    }

    fun buildLaunchCommand(
        desktopAppCommand: String,
        useBox64: Boolean = false,
        display: String = ":0",
        scaleFactor: Float = 1.5f
    ): List<String> {
        val prootPath = if (prootBinary.exists()) prootBinary.absolutePath else "/system/bin/sh"
        val cmd = mutableListOf(
            prootPath,
            "--kill-on-exit",
            "-r", rootfsDir.absolutePath,
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys",
            "-b", "${shmDir.absolutePath}:/dev/shm",
            "-w", "/home/cca"
        )

        if (useBox64 && box64Binary.exists()) {
            cmd.addAll(listOf("-q", box64Binary.absolutePath))
        }

        val envPrefix = listOf(
            "HOME=/home/cca",
            "DISPLAY=$display",
            "GDK_SCALE=$scaleFactor",
            "QT_SCALE_FACTOR=$scaleFactor",
            "TERM=xterm-256color",
            "DBUS_SESSION_BUS_ADDRESS=unix:path=/tmp/dbus-cca.sock"
        ).joinToString(" ")

        cmd.addAll(listOf("/usr/bin/env", "-i", "PATH=/usr/local/bin:/usr/bin:/bin", "/bin/sh", "-c", "$envPrefix $desktopAppCommand"))
        return cmd
    }
}
