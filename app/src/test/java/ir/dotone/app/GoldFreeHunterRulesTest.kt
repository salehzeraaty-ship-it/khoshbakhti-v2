package ir.dotone.app

import org.junit.Assert.assertTrue
import org.junit.Test

class GoldFreeHunterRulesTest {
    @Test fun opportunityReviewRequiresNoClaimAndCostReview() {
        val prompt = GoldFreeHunterRules.opportunityReviewPrompt("sample")
        assertTrue(prompt.contains("سپرده"))
        assertTrue(prompt.contains("هیچ claim یا تراکنشی انجام نده"))
    }

    @Test fun taskPromptDoesNotBypassHumanChecks() {
        val prompt = GoldFreeHunterRules.taskPrompt("sample")
        assertTrue(prompt.contains("CAPTCHA"))
        assertTrue(prompt.contains("حضور انسانی"))
    }

    @Test fun referralPromptIsNonMisleading() {
        val prompt = GoldFreeHunterRules.referralPrompt("gold", "Arabic", "https://example.test")
        assertTrue(prompt.contains("غیرگمراه‌کننده"))
        assertTrue(prompt.contains("اسپم"))
    }
}
