package org.fossify.messages.organizer

import java.text.Normalizer

/** Inbox grouping based on the latest message preview. It never changes message storage. */
enum class OrganizerFolder {
    ALL, PERSONAL, TRANSACTIONS, PROMOTIONS, SPAM, STARRED;

    /** Offers and scams: no notification, no reminder, not counted as money. */
    val isUnwanted get() = this == PROMOTIONS || this == SPAM
}

object OrganizerFolderClassifier {
    // Bangla is matched without \b, which does not work reliably around vowel signs, and so that
    // suffixed forms match too.
    private val verification = rule(
        "\\b(?:otp|one[ -]?time|verification|passcode|login code|security code)\\b",
        "ওটিপি|ভেরিফিকেশন|যাচাইকরণ কোড|গোপন কোড",
    )
    private val moneyMovement = rule(
        "\\b(?:debited|credited|balance|transaction|payment received|payment successful)\\b",
        "ব্যালেন্স|জমা হয়েছে|কাটা হয়েছে|কেটে নেওয়া|ক্যাশ ইন|ক্যাশ আউট|সেন্ড মানি|টাকা পেয়েছেন|" +
            "(?:পেমেন্ট|রিচার্জ|লেনদেন)(?:টি)? সফল",
    )
    private val transaction = rule(
        "\\b(?:debited|credited|balance|bank|card|upi|bkash|nagad|payment|transaction|invoice|receipt|train|pnr|flight|boarding|ticket|shipment|parcel|delivery|courier|appointment|consultation|bill (?:of|is|for)|due (?:on|date|by))\\b",
        "বিল(?!াস)|রিচার্জ|পেমেন্ট|লেনদেন|অ্যাকাউন্ট|একাউন্ট|ডেলিভারি|পার্সেল|অ্যাপয়েন্টমেন্ট|টিকিট|বিকাশ|নগদ",
    )
    private val promotion = rule(
        "\\b(?:offer|discount|cashback|sale|coupon|promo|deal|save [0-9]+%)\\b",
        // ছাড়া means "without", so it is not a discount. Dial codes like *121*3# are operator offers.
        "অফার|ছাড়(?!া)|ডিসকাউন্ট|ক্যাশব্যাক|বোনাস|ফ্রি|উপহার|পুরস্কার|কিনুন|অর্ডার করুন|রিচার্জ করুন|" +
            "রিচার্জ করলে|ডায়াল|\\*\\d[\\d*]*#",
    )

    private fun rule(english: String, bangla: String) = Regex("(?i)$english|${normalize(bangla)}")

    /** Gives letters such as ড় and য়, which can be typed two ways, a single spelling. */
    fun normalize(text: String): String = Normalizer.normalize(text, Normalizer.Form.NFC)

    fun isVerification(preview: String) = verification.containsMatchIn(normalize(preview))

    fun isMoneyMovement(preview: String) = moneyMovement.containsMatchIn(normalize(preview))

    fun classify(preview: String): OrganizerFolder {
        val text = normalize(preview)
        return when {
            verification.containsMatchIn(text) -> OrganizerFolder.TRANSACTIONS
            moneyMovement.containsMatchIn(text) -> OrganizerFolder.TRANSACTIONS
            promotion.containsMatchIn(text) -> OrganizerFolder.PROMOTIONS
            transaction.containsMatchIn(text) -> OrganizerFolder.TRANSACTIONS
            else -> OrganizerFolder.PERSONAL
        }
    }
}
