package ir.dotone.app

internal object AIIncomeHunterRules {
    fun score(payEuro: Double?, hours: Double?, acceptance: Double, aiFit: Double, trust: Double): Int {
        val hourly = if (payEuro != null && hours != null && hours > 0.0) payEuro / hours else 0.0
        val payScore = 30.0 * (hourly / (hourly + 20.0))
        val acceptanceScore = 25.0 * acceptance.coerceIn(0.0, 100.0) / 100.0
        val timeScore = 20.0 * if (hours != null && hours > 0.0) 1.0 / (1.0 + hours / 10.0) else 0.0
        val aiScore = 15.0 * aiFit.coerceIn(0.0, 100.0) / 100.0
        val trustScore = 10.0 * trust.coerceIn(0.0, 100.0) / 100.0
        return (payScore + acceptanceScore + timeScore + aiScore + trustScore).coerceIn(0.0, 100.0).toInt()
    }
}
