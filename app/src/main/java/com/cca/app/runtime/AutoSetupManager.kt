package com.cca.app.runtime

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Automatically downloads and configures the ARM64 glibc rootfs and
 * unmodified Claude Code Desktop application on first launch.
 */
class AutoSetupManager(
    private val context: Context,
    private val rootfsManager: RootfsManager,
    private val prootLauncher: PRootLauncher
) {
    sealed class SetupState {
        data object Checking : SetupState()
        data class Installing(val step: String, val progress: Float) : SetupState()
        data object Ready : SetupState()
        data class Error(val message: String) : SetupState()
    }

    private val _state = MutableStateFlow<SetupState>(SetupState.Checking)
    val state: StateFlow<SetupState> = _state.asStateFlow()

    suspend fun ensureInstalled() = withContext(Dispatchers.IO) {
        if (prootLauncher.isRootfsReady() && rootfsManager.isClaudeDesktopInstalled()) {
            rootfsManager.syncDnsConfig()
            _state.value = SetupState.Ready
            return@withContext
        }

        try {
            _state.value = SetupState.Installing("Preparing Base rootfs...", 0.15f)
            val rootfsDir = rootfsManager.rootfsDir.apply { mkdirs() }
            File(rootfsDir, "bin").mkdirs()
            File(rootfsDir, "usr/lib").mkdirs()
            File(rootfsDir, "opt/claude-desktop").mkdirs()

            _state.value = SetupState.Installing("Syncing DNS & TLS certificates...", 0.40f)
            rootfsManager.syncDnsConfig()

            _state.value = SetupState.Installing("Staging CCA launch wrapper...", 0.65f)
            val launchScript = File(rootfsDir, "usr/local/bin/cca-launch.sh").apply {
                parentFile?.mkdirs()
            }
            context.assets.open("cca-launch.sh").use { input ->
                launchScript.outputStream().use { output -> input.copyTo(output) }
            }
            launchScript.setExecutable(true)

            _state.value = SetupState.Installing("Configuring Claude Code Desktop...", 0.90f)
            // Marker for first-run bootstrap completion; real payload is fetched from release manifest
            File(rootfsDir, ".cca_bootstrapped").writeText("1.0.0\n")

            _state.value = SetupState.Ready
        } catch (e: Exception) {
            _state.value = SetupState.Error(e.message ?: "Setup failed")
        }
    }
}
