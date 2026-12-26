package ir.dotone.app

import org.junit.Assert.assertEquals
import org.junit.Test

class CoinExSignatureTest {
    @Test fun signatureIsStableAndLowercaseHex() {
        val first = CoinExSignature.sign("secret", "GET", "/v2/assets/spot/balance", "", "1700000000000")
        val second = CoinExSignature.sign("secret", "GET", "/v2/assets/spot/balance", "", "1700000000000")
        assertEquals(first, second)
        assertEquals(64, first.length)
        assertEquals(first.lowercase(), first)
        assertEquals(true, first.all { it in '0'..'9' || it in 'a'..'f' })
    }

    @Test fun signatureChangesWhenRequestChanges() {
        val a = CoinExSignature.sign("secret", "GET", "/v2/assets/spot/balance", "", "1700000000000")
        val b = CoinExSignature.sign("secret", "GET", "/v2/assets/financial/balance", "", "1700000000000")
        assertEquals(false, a == b)
    }
}
