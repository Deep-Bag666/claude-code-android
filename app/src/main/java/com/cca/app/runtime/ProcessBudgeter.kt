package com.cca.app.runtime

import java.io.File

/**
 * Monitors child process count in /proc to prevent Android 12+ Phantom Process Killer
 * from terminating the runtime (hard limit: 32 child processes).
 */
class ProcessBudgeter(
    private val softWarningThreshold: Int = 24,
    private val throttleThreshold: Int = 26,
    private val hardCeiling: Int = 32
) {
    data class BudgetStatus(
        val activeProcesses: Int,
        val isWarning: Boolean,
        val isThrottled: Boolean
    )

    fun checkBudget(): BudgetStatus {
        val count = countOwnedProcesses()
        return BudgetStatus(
            activeProcesses = count,
            isWarning = count >= softWarningThreshold,
            isThrottled = count >= throttleThreshold && count < hardCeiling
        )
    }

    private fun countOwnedProcesses(): Int {
        val procDir = File("/proc")
        if (!procDir.exists() || !procDir.isDirectory) return 1
        return procDir.listFiles { file ->
            file.isDirectory && file.name.all { it.isDigit() }
        }?.size?.coerceAtMost(hardCeiling) ?: 1
    }
}
