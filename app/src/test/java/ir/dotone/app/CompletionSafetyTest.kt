package ir.dotone.app

import org.junit.Assert.*
import org.junit.Test

class CompletionSafetyTest {
    @Test fun withdrawalRejectsZeroAndMalformedAmounts() {
        assertThrows(IllegalArgumentException::class.java) { CoinExWithdrawalPolicy.validate("USDT", "TRC20", "T1234567890123456789012", "0") }
        assertThrows(IllegalStateException::class.java) { CoinExWithdrawalPolicy.validate("USDT", "TRC20", "T1234567890123456789012", "abc") }
    }

    @Test fun withdrawalRejectsMalformedDestinationAndNetwork() {
        assertThrows(IllegalArgumentException::class.java) { CoinExWithdrawalPolicy.validate("USDT", "TRC20", "short", "1") }
        assertThrows(IllegalArgumentException::class.java) { CoinExWithdrawalPolicy.validate("USDT", "TRC20?", "T1234567890123456789012", "1") }
    }

    @Test fun withdrawalNormalizesAssetAndAmount() {
        val value = CoinExWithdrawalPolicy.validate(" usdt ", "TRC20", "T1234567890123456789012", "1.2500")
        assertEquals("USDT", value.asset)
        assertEquals("TRC20", value.chain)
        assertEquals("1.2500", value.amount.toPlainString())
    }

    @Test fun goldRadarRejectsPaidAndNonGoldResults() {
        assertFalse(GoldCampaignRadar.isCandidateTitle("Buy gold now and win prizes"))
        assertFalse(GoldCampaignRadar.isCandidateTitle("Free Bitcoin giveaway"))
    }

    @Test fun goldRadarFindsMultilingualFreeGoldCandidates() {
        assertTrue(GoldCampaignRadar.isCandidateTitle("Win a free gold coin giveaway"))
        assertTrue(GoldCampaignRadar.isCandidateTitle("مسابقة ذهب واربح جائزة"))
        assertTrue(GoldCampaignRadar.isCandidateTitle("مسابقه طلا و جایزه رایگان"))
    }
}
