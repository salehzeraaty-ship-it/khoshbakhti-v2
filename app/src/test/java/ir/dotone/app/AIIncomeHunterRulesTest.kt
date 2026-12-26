package ir.dotone.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AIIncomeHunterRulesTest {
    @Test fun scoreIsBounded() {
        assertEquals(99, AIIncomeHunterRules.score(100000.0, 0.01, 100.0, 100.0, 100.0))
        assertEquals(10, AIIncomeHunterRules.score(0.0, 10.0, 0.0, 0.0, 0.0))
    }

    @Test fun invalidHoursDoNotCreateInfiniteHourlyPay() {
        val score = AIIncomeHunterRules.score(100.0, 0.0, 50.0, 50.0, 50.0)
        assertEquals(25, score)
    }

    @Test fun strongerOpportunityScoresHigher() {
        val low = AIIncomeHunterRules.score(20.0, 10.0, 20.0, 30.0, 30.0)
        val high = AIIncomeHunterRules.score(200.0, 5.0, 90.0, 90.0, 90.0)
        assertEquals(true, high > low)
    }
}
