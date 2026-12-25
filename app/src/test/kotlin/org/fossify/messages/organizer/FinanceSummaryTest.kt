package org.fossify.messages.organizer

import org.junit.Assert.assertEquals
import org.junit.Test

class FinanceSummaryTest {
    private fun transaction(amount: String, credit: Boolean) = Insight(InsightType.TRANSACTION, amount, credit)

    @Test fun addsTakaSpellingsTogetherAndKeepsOtherCurrenciesApart() {
        val totals = FinanceSummary.totals(
            listOf(
                transaction("Tk 1,500.00", true),
                transaction("BDT 200", false),
                transaction("৳50", false),
                transaction("USD 9.50", false),
            )
        )
        assertEquals(listOf(MoneyTotal("BDT", 1500.0, 250.0), MoneyTotal("USD", 0.0, 9.5)), totals)
    }
}
