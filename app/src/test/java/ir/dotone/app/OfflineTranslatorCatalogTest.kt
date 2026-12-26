package ir.dotone.app

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineTranslatorCatalogTest {
    @Test fun catalogContainsPersianAndEnglish() {
        assertTrue(OfflineTranslator.languages.any { it.code == "fa" && it.label == "فارسی" })
        assertTrue(OfflineTranslator.languages.any { it.code == "en" && it.label == "انگلیسی" })
    }

    @Test fun catalogHasUniqueCodesAndExpectedCoverage() {
        val codes = OfflineTranslator.languages.map { it.code }
        assertEquals(codes.size, codes.toSet().size)
        assertTrue(codes.size >= 50)
    }
}
