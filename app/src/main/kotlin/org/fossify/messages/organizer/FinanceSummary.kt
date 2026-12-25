package org.fossify.messages.organizer

import java.util.Locale

data class MoneyTotal(val currency: String, val moneyIn: Double, val moneyOut: Double)

/** Adds up detected transactions, keeping each currency apart. */
object FinanceSummary {
    fun totals(transactions: List<Insight>): List<MoneyTotal> = transactions
        .filter { it.type == InsightType.TRANSACTION && it.amount != null }
        .groupBy { currency(it.amount!!) }
        .map { (currency, list) ->
            val (incoming, outgoing) = list.partition { it.isCredit == true }
            MoneyTotal(currency, incoming.sumOf { value(it.amount!!) }, outgoing.sumOf { value(it.amount!!) })
        }

    private fun currency(amount: String): String {
        val name = amount.takeWhile { !it.isDigit() }.trim().trimEnd('.').uppercase(Locale.ROOT)
        return if (name == "TK" || name == "\u09F3") "BDT" else name
    }

    private fun value(amount: String) = amount.dropWhile { !it.isDigit() }.replace(",", "").toDoubleOrNull() ?: 0.0
}
