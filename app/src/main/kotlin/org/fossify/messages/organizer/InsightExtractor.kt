package org.fossify.messages.organizer

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

enum class InsightType { TRANSACTION, APPOINTMENT, SHIPMENT, BILL, TRAVEL }

data class Insight(
    val type: InsightType,
    val amount: String? = null,
    val isCredit: Boolean? = null,
    val reference: String? = null,
    val dateTime: LocalDateTime? = null,
)

/** Pulls structured details out of one message. Pure and read-only. */
object InsightExtractor {
    private val amount = Regex("(?i)(?:\\b(?:rs\\.?|inr|bdt|tk\\.?|usd|gbp|eur)|[₹৳\$£€])\\s?\\d[\\d,]*(?:\\.\\d{1,2})?")
    private val credit = Regex("(?i)\\b(?:credited|received|refund(?:ed)?|deposit(?:ed)?|cash in)\\b")
    private val debit = Regex("(?i)\\b(?:debited|spent|paid|withdrawn|purchase[d]?|sent|payment|cash out|charged)\\b")
    private val appointment = Regex("(?i)\\b(?:appointment|consultation)\\b")
    private val medical = Regex("(?i)(?:\\bdoctor\\b|\\bclinic\\b|\\bhospital\\b|\\bdentist\\b|\\bdr\\.\\s*[a-z]{3,})")
    private val shipment = Regex("(?i)\\b(?:shipment|shipped|parcel|courier|out for delivery|delivered|dispatched)\\b")
    private val due = Regex("(?i)\\b(?:due (?:on|date|by)|is due|due:|last date|pay (?:by|before))")
    private val travel = Regex("(?i)\\b(?:flight|train|pnr|boarding|departure|departs)\\b")
    private val reference = Regex("(?i)\\b(?:trx\\s?id|txn(?:\\s?id)?|ref(?:erence)?(?:\\s?no)?|tracking(?:\\s?(?:id|no|number))?|awb|order(?:\\s?(?:id|no))?|pnr)\\b\\.?\\s*[:#-]?\\s*((?=[a-z-]*\\d)[a-z0-9-]{5,})")

    private const val MONTHS = "(jan|feb|mar|apr|may|jun|jul|aug|sep|oct|nov|dec)[a-z]*"
    private val numericDate = Regex("\\b(\\d{1,2})[/.-](\\d{1,2})[/.-](\\d{4}|\\d{2})\\b")
    private val dayMonth = Regex("(?i)\\b(\\d{1,2})(?:st|nd|rd|th)?[\\s-]+$MONTHS\\b(?:[\\s,-]+(\\d{4}))?")
    private val monthDay = Regex("(?i)\\b$MONTHS\\s+(\\d{1,2})(?:st|nd|rd|th)?\\b(?:[\\s,]+(\\d{4}))?")
    private val clock = Regex("(?i)\\b(\\d{1,2})(?::(\\d{2}))?\\s?([ap])\\.?m\\b|\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b")
    private val monthNames = listOf("jan", "feb", "mar", "apr", "may", "jun", "jul", "aug", "sep", "oct", "nov", "dec")

    fun extract(body: String, received: LocalDateTime): Insight? {
        val folder = OrganizerFolderClassifier.classify(body)
        if (folder == OrganizerFolder.PROMOTIONS) return null

        val ref = reference.find(body)?.groupValues?.get(1)
        val date = findDate(body, received.toLocalDate())
        if (appointment.containsMatchIn(body) || (date != null && medical.containsMatchIn(body))) {
            return Insight(InsightType.APPOINTMENT, reference = ref, dateTime = date?.atTime(findTime(body) ?: LocalTime.of(9, 0)))
        }

        val money = amount.find(body)?.value
        val isCredit = credit.containsMatchIn(body)
        if (date != null && due.containsMatchIn(body) && !body.contains("debited", true) && !body.contains("credited", true)) {
            return Insight(InsightType.BILL, money, reference = ref, dateTime = date.atTime(9, 0))
        }
        val time = findTime(body)
        if (date != null && time != null && travel.containsMatchIn(body)) {
            return Insight(InsightType.TRAVEL, reference = ref, dateTime = date.atTime(time))
        }
        if (money != null && (isCredit || debit.containsMatchIn(body))) {
            // "debited ... and credited to merchant" is still money leaving the account
            return Insight(InsightType.TRANSACTION, money, isCredit && !body.contains("debited", true), ref)
        }

        if (shipment.containsMatchIn(body)) {
            return Insight(InsightType.SHIPMENT, reference = ref, dateTime = date?.atTime(findTime(body) ?: LocalTime.of(9, 0)))
        }
        return null
    }

    private fun findDate(body: String, received: LocalDate): LocalDate? {
        numericDate.find(body)?.destructured?.let { (first, second, year) ->
            val fullYear = if (year.length == 2) 2000 + year.toInt() else year.toInt()
            // day-first unless the second part can't be a month
            val (day, month) = if (second.toInt() > 12) second to first else first to second
            return dateOf(fullYear, month.toInt(), day.toInt())
        }
        dayMonth.find(body)?.destructured?.let { (day, month, year) ->
            return namedDate(day, month, year, received)
        }
        monthDay.find(body)?.destructured?.let { (month, day, year) ->
            return namedDate(day, month, year, received)
        }
        return when {
            body.contains("tomorrow", true) -> received.plusDays(1)
            body.contains("today", true) -> received
            else -> null
        }
    }

    private fun namedDate(day: String, month: String, year: String, received: LocalDate): LocalDate? {
        val monthNumber = monthNames.indexOf(month.lowercase()) + 1
        val date = dateOf(year.toIntOrNull() ?: received.year, monthNumber, day.toInt()) ?: return null
        return if (year.isEmpty() && date.isBefore(received.minusDays(1))) date.plusYears(1) else date
    }

    private fun dateOf(year: Int, month: Int, day: Int) = runCatching { LocalDate.of(year, month, day) }.getOrNull()

    private fun findTime(body: String): LocalTime? {
        val match = clock.find(body) ?: return null
        val (hour12, minute12, meridiem, hour24, minute24) = match.destructured
        return runCatching {
            if (meridiem.isEmpty()) {
                LocalTime.of(hour24.toInt(), minute24.toInt())
            } else {
                val hour = hour12.toInt() % 12 + if (meridiem.equals("p", true)) 12 else 0
                LocalTime.of(hour, minute12.toIntOrNull() ?: 0)
            }
        }.getOrNull()
    }
}
