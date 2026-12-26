package ir.dotone.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class IncomeEngineTest {
    @Test fun netProfitSubtractsAllCosts() {
        assertEquals(96.5, ProfitCalculator.net(100.0, 1.0, 1.0, 1.0, 0.5), 0.000001)
    }

    @Test fun seedPhraseRequestIsAlwaysBlocked() {
        val result = OpportunityRiskEngine.assess(true, true, false, true, false, true, true)
        assertEquals(100, result.score)
        assertTrue(result.grade.startsWith("D"))
    }

    @Test fun fundedEscrowAndOfficialSourceReduceRisk() {
        val result = OpportunityRiskEngine.assess(true, true, false, false, false, true, true)
        assertTrue(result.score < 40)
    }
}
