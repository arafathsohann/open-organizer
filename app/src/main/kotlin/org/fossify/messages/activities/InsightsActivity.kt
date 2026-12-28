package org.fossify.messages.activities

import android.os.Bundle
import android.provider.Telephony
import org.fossify.commons.extensions.getProperBackgroundColor
import org.fossify.commons.extensions.beGone
import org.fossify.commons.extensions.beVisibleIf
import org.fossify.commons.extensions.showErrorToast
import org.fossify.commons.extensions.updateTextColors
import org.fossify.commons.extensions.viewBinding
import org.fossify.commons.helpers.NavigationIcon
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.R
import org.fossify.messages.databinding.ActivityOrganizerListBinding
import org.fossify.messages.organizer.BottomBar
import org.fossify.messages.organizer.ClassifierStore
import org.fossify.messages.organizer.FinanceSummary
import org.fossify.messages.organizer.Insight
import org.fossify.messages.organizer.InsightExtractor
import org.fossify.messages.organizer.InsightType
import org.fossify.messages.organizer.OrganizerListAdapter
import org.fossify.messages.organizer.ReminderDialog
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** Lists transactions, appointments and shipments found in recent SMS. */
class InsightsActivity : SimpleActivity() {

    private val binding by viewBinding(ActivityOrganizerListBinding::inflate)
    private val formatter = DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT)

    private class Found(val insight: Insight, val sender: String, val body: String, val received: LocalDateTime)

    /** The Finance tab shows only transactions, under this month's totals. */
    private val financeOnly by lazy { intent.getBooleanExtra(EXTRA_FINANCE, false) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(binding.root)
        binding.organizerToolbar.setTitle(if (financeOnly) R.string.finance else R.string.insights)
        setupEdgeToEdge(padBottomSystem = listOf(binding.bottomBar.root))
        if (financeOnly) {
            BottomBar.setup(this, binding.bottomBar.root, BottomBar.Tab.FINANCE, binding.organizerWrapper)
        } else {
            binding.bottomBar.root.beGone()
        }
        updateTextColors(binding.organizerWrapper)
    }

    override fun onResume() {
        super.onResume()
        setupTopAppBar(binding.organizerAppbar, NavigationIcon.Arrow, topBarColor = getProperBackgroundColor())
        load()
    }

    private fun load() {
        ensureBackgroundThread {
            val found = try {
                readInsights()
            } catch (e: Exception) {
                showErrorToast(e)
                emptyList()
            }
            runOnUiThread { show(found) }
        }
    }

    private fun readInsights(): List<Found> {
        val found = mutableListOf<Found>()
        val projection = arrayOf(Telephony.Sms.ADDRESS, Telephony.Sms.BODY, Telephony.Sms.DATE)
        contentResolver.query(Telephony.Sms.Inbox.CONTENT_URI, projection, null, null, "${Telephony.Sms.DATE} DESC")?.use {
            var scanned = 0
            while (it.moveToNext() && scanned++ < MAX_SCANNED) {
                val body = it.getString(1) ?: continue
                if (ClassifierStore.classify(this, it.getString(0).orEmpty(), body).folder.isUnwanted) continue
                val received = LocalDateTime.ofInstant(Instant.ofEpochMilli(it.getLong(2)), ZoneId.systemDefault())
                val insight = InsightExtractor.extract(body, received) ?: continue
                if (financeOnly && insight.type != InsightType.TRANSACTION) continue
                found.add(Found(insight, it.getString(0).orEmpty(), body, received))
            }
        }
        return found
    }

    private fun show(found: List<Found>) {
        binding.organizerPlaceholder.setText(if (financeOnly) R.string.no_transactions else R.string.no_insights)
        binding.organizerPlaceholder.beVisibleIf(found.isEmpty())
        val totals = if (financeOnly) monthTotals(found) else emptyList()
        binding.organizerList.adapter = OrganizerListAdapter(this, totals + found.map { title(it) to detail(it) })
        binding.organizerList.setOnItemClickListener { _, _, position, _ ->
            found.getOrNull(position - totals.size)?.let { onInsightClick(it) }
        }
    }

    private fun monthTotals(found: List<Found>): List<Pair<String, String>> {
        val month = YearMonth.now()
        val thisMonth = found.filter { YearMonth.from(it.received) == month }.map { it.insight }
        val money = NumberFormat.getNumberInstance()
        return FinanceSummary.totals(thisMonth).map {
            getString(R.string.finance_this_month, it.currency) to
                getString(R.string.finance_totals, money.format(it.moneyIn), money.format(it.moneyOut))
        }
    }

    private fun title(found: Found): String {
        val insight = found.insight
        val label = when (insight.type) {
            InsightType.TRANSACTION -> getString(if (insight.isCredit == true) R.string.money_in else R.string.money_out)
            InsightType.APPOINTMENT -> getString(R.string.appointment)
            InsightType.SHIPMENT -> getString(R.string.shipment)
            InsightType.BILL -> getString(R.string.bill_due)
            InsightType.TRAVEL -> getString(R.string.travel)
        }
        return listOfNotNull(label, insight.amount, insight.reference).joinToString(" · ")
    }

    private fun detail(found: Found): String {
        val date = found.insight.dateTime ?: found.received
        return "${date.format(formatter)} · ${found.sender}\n${found.body}"
    }

    private fun onInsightClick(found: Found) {
        android.app.AlertDialog.Builder(this)
            .setMessage(found.body)
            .setPositiveButton(org.fossify.commons.R.string.ok, null)
            .setNeutralButton(R.string.add_reminder) { _, _ ->
                ReminderDialog.show(this, "${title(found)} · ${found.sender}", found.insight.dateTime)
            }
            .show()
    }

    companion object {
        const val EXTRA_FINANCE = "finance"
        private const val MAX_SCANNED = 2000
    }
}
