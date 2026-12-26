package ir.dotone.app

import org.junit.Assert.assertTrue
import org.junit.Test

class CryptoHunterRulesTest {
    private val lead = CryptoBountyLead(
        title = "Web3 bounty",
        url = "https://github.com/example/project/issues/1",
        repository = "example/project",
        state = "open",
        updatedAt = "2026-12-25T00:00:00Z",
        body = "A possible bounty; payment terms are not confirmed.",
        labels = listOf("bounty")
    )

    @Test fun reviewPromptNeverAssumesPayment() {
        val prompt = CryptoHunterRules.reviewPrompt(lead)
        assertTrue(prompt.contains("تضمین‌شده نیست"))
        assertTrue(prompt.contains("مبلغ یا پرداخت را حدس نزن"))
        assertTrue(prompt.contains("هیچ تراکنش"))
    }

    @Test fun taskPromptRequiresAuthorizationAndNoFabrication() {
        val prompt = CryptoHunterRules.taskPrompt(lead, "Review a smart contract")
        assertTrue(prompt.contains("مجوز صریح"))
        assertTrue(prompt.contains("آسیب‌پذیری ساختگی"))
        assertTrue(prompt.contains("فقط با تأیید کاربر"))
    }
    @Test fun featuredProgramsUseOfficialHttpsEntryPoints() {
        assertTrue(CryptoBountyPrograms.featured.isNotEmpty())
        assertTrue(CryptoBountyPrograms.featured.all { it.url.startsWith("https://") })
    }

    @Test fun codeReviewPromptIsRestrictedToAuthorizedLocalReview() {
        val prompt = CryptoHunterRules.codeReviewPrompt("contract source", "authorized local review")
        assertTrue(prompt.contains("مالک آن است یا اجازه بررسی‌اش را دارد"))
        assertTrue(prompt.contains("محیط محلی"))
        assertTrue(prompt.contains("کد اکسپلویت عملیاتی"))
        assertTrue(prompt.contains("فقط با تأیید کاربر"))
    }

}
