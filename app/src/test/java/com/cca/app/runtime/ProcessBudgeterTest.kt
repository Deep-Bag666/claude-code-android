package com.cca.app.runtime

import org.junit.Assert.assertTrue
import org.junit.Test

class ProcessBudgeterTest {

    @Test
    fun checkBudget_returnsWithinHardCeiling() {
        val budgeter = ProcessBudgeter(
            softWarningThreshold = 24,
            throttleThreshold = 26,
            hardCeiling = 32
        )
        val status = budgeter.checkBudget()
        assertTrue(status.activeProcesses in 1..32)
    }
}
