package org.fossify.messages.organizer

import kotlin.math.exp
import kotlin.math.ln

enum class VerdictReason { YOUR_CHOICE, SCAM_SIGNS, SENDER_CODE, SENDER_LIST, LEARNED, KEYWORDS, PHONE_NUMBER }

data class Verdict(val folder: OrganizerFolder, val confidence: Int, val reason: VerdictReason)

/** Word counts per folder. [docs] is the number of messages learned for each folder. */
class WordModel(
    val docs: Map<OrganizerFolder, Int> = emptyMap(),
    val words: Map<String, Map<OrganizerFolder, Int>> = emptyMap(),
) {
    private val totals: Map<OrganizerFolder, Int> = docs.keys.associateWith { folder -> words.values.sumOf { it[folder] ?: 0 } }

    /** Naive Bayes. Returns null until there is enough data to say anything useful. */
    fun predict(text: String): Pair<OrganizerFolder, Double>? {
        val totalDocs = docs.values.sum()
        val known = Tokenizer.tokens(text).filter { it in words }
        if (docs.size < 2 || totalDocs < MIN_DOCS || known.size < MIN_KNOWN_WORDS) return null

        val scores = docs.filterValues { it > 0 }.mapValues { (folder, count) ->
            val denominator = (totals.getValue(folder) + words.size).toDouble()
            ln(count.toDouble() / totalDocs) + known.sumOf { ln(((words.getValue(it)[folder] ?: 0) + 1) / denominator) }
        }
        val best = scores.maxByOrNull { it.value } ?: return null
        if (docs.getValue(best.key) < MIN_DOCS_IN_FOLDER) return null
        return best.key to 1.0 / scores.values.sumOf { exp(it - best.value) }
    }

    private companion object {
        const val MIN_DOCS = 20
        const val MIN_DOCS_IN_FOLDER = 5
        const val MIN_KNOWN_WORDS = 3
    }
}

/** Must stay in step with `tokens()` in backend/model.py. */
object Tokenizer {
    private val link = Regex("(?i)(?:https?://|www\\.)\\S+")
    private val separator = Regex("[^\\p{L}\\p{M}\\p{N}]+")
    private val digit = Regex("\\p{N}")

    fun tokens(text: String): Set<String> = text.replace(link, " urltoken ")
        .lowercase()
        .split(separator)
        .map { if (digit.containsMatchIn(it)) "numtoken" else it }
        .filter { it.length > 1 }
        .toSet()
}

data class ClassifierData(
    val yourSenders: Map<String, OrganizerFolder> = emptyMap(),
    val sharedSenders: Map<String, OrganizerFolder> = emptyMap(),
    val model: WordModel = WordModel(),
)

/** Decides which folder a message belongs to. Pure, and never changes message storage. */
object SmartClassifier {
    // India's TRAI headers look like VM-HDFCBK-T. The last letter is the registered message type.
    private val senderCode = Regex("^[A-Z]{2}-([A-Z0-9]{3,9})-([PSTG])$")
    private val operatorPrefix = Regex("^[A-Z]{2}-(?=[A-Z0-9]{3,9}(?:-[PSTG])?$)")
    private val phoneNumber = Regex("^\\+?[0-9 ()-]{7,}$")
    private val link = Regex("(?i)(?:https?://|www\\.|\\bbit\\.ly/|\\btinyurl\\.com/)")
    private val bait = Regex(
        "(?i)\\b(?:lottery|prize|you(?:'ve| have)? won|claim (?:now|your)|kyc|(?:account|card) (?:is |has been |will be )?(?:blocked|suspended))\\b|লটারি|জিতেছেন|বন্ধ করা হবে|বন্ধ হয়ে যাবে"
    )

    /** The same business sends through several operators, so the operator prefix is dropped. */
    fun senderKey(sender: String): String = sender.trim().uppercase().replace(operatorPrefix, "")

    fun classify(sender: String, body: String, data: ClassifierData = ClassifierData()): Verdict {
        val key = senderKey(sender)
        val verification = OrganizerFolderClassifier.isVerification(body)

        data.yourSenders[key]?.let {
            // never tuck a login code or a money alert away with the offers: banks and wallets send both
            val important = verification || OrganizerFolderClassifier.isMoneyMovement(body)
            if (!(important && it == OrganizerFolder.PROMOTIONS)) return Verdict(it, 100, VerdictReason.YOUR_CHOICE)
        }

        // checked before the code rule, since scams often mention a "verification"
        if (phoneNumber.matches(sender.trim()) && link.containsMatchIn(body) && bait.containsMatchIn(OrganizerFolderClassifier.normalize(body))) {
            return Verdict(OrganizerFolder.SPAM, 80, VerdictReason.SCAM_SIGNS)
        }
        if (verification) return Verdict(OrganizerFolder.TRANSACTIONS, 95, VerdictReason.KEYWORDS)

        senderCode.find(sender.trim().uppercase())?.let {
            val folder = if (it.groupValues[2] == "P") OrganizerFolder.PROMOTIONS else OrganizerFolder.TRANSACTIONS
            return Verdict(folder, 95, VerdictReason.SENDER_CODE)
        }
        data.sharedSenders[key]?.let { return Verdict(it, 90, VerdictReason.SENDER_LIST) }

        // people write from ordinary numbers, businesses mostly from names and short codes
        if (phoneNumber.matches(sender.trim()) && sender.count { it.isDigit() } >= MIN_NUMBER_DIGITS) {
            return Verdict(OrganizerFolder.PERSONAL, 80, VerdictReason.PHONE_NUMBER)
        }

        data.model.predict(body)?.let { (folder, probability) ->
            if (probability >= MIN_PROBABILITY) return Verdict(folder, (probability * 100).toInt().coerceAtMost(99), VerdictReason.LEARNED)
        }

        val folder = OrganizerFolderClassifier.classify(body)
        return Verdict(folder, if (folder == OrganizerFolder.PERSONAL) 50 else 70, VerdictReason.KEYWORDS)
    }

    private const val MIN_PROBABILITY = 0.85
    private const val MIN_NUMBER_DIGITS = 10
}
