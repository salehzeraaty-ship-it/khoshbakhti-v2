package ir.dotone.app

import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class AIIncomeOrchestratorTest {
    @Test fun rejectsEmptyOpportunity() {
        val input = AIIncomeOrchestrator.Opportunity("", null, null, 50, 50, 50, "")
        assertNotNull(AIIncomeOrchestrator.validate(input))
    }

    @Test fun rejectsInvalidHoursAndLongDescription() {
        val zeroHours = AIIncomeOrchestrator.Opportunity("job", 10.0, 0.0, 50, 50, 50, "details")
        assertNotNull(AIIncomeOrchestrator.validate(zeroHours))
        val longText = AIIncomeOrchestrator.Opportunity("job", 10.0, 1.0, 50, 50, 50, "x".repeat(12001))
        assertNotNull(AIIncomeOrchestrator.validate(longText))
    }

    @Test fun runsFourDistinctAgentsInOrder() = runBlocking {
        val seen = mutableListOf<String>()
        val input = AIIncomeOrchestrator.Opportunity("Translation", 80.0, 4.0, 60, 90, 75, "Remote translation task")
        val result = AIIncomeOrchestrator.run(input, { prompt -> seen += prompt; "test-output-${seen.size}" })
        assertEquals(listOf("AI Scout", "AI Analyst", "AI Planner", "AI Auditor"), result.map { it.agent })
        assertEquals(4, seen.size)
        assertTrue(seen.last().contains("AI Planner"))
    }

    @Test fun failsFastOnInvalidInputWithoutCallingModel() = runBlocking {
        var calls = 0
        val input = AIIncomeOrchestrator.Opportunity("", null, null, 50, 50, 50, "")
        try { AIIncomeOrchestrator.run(input, { calls++; "unexpected" }); fail("Expected validation error") }
        catch (_: IllegalArgumentException) { }
        assertEquals(0, calls)
    }
}
