package org.fossify.messages.organizer

/** Inbox grouping based on the latest message preview. It never changes message storage. */
enum class OrganizerFolder { ALL, PERSONAL, TRANSACTIONS, PROMOTIONS, SPAM, STARRED }

object OrganizerFolderClassifier {
    private val verification = Regex("(?i)\\b(?:otp|one[ -]?time|verification|passcode|login code|security code)\\b")
    private val moneyMovement = Regex("(?i)\\b(?:debited|credited|balance|transaction|payment received|payment successful)\\b")
    private val transaction = Regex("(?i)\\b(?:debited|credited|balance|bank|card|upi|bkash|nagad|payment|transaction|invoice|receipt|train|pnr|flight|boarding|ticket|shipment|parcel|delivery|courier|appointment|consultation|bill (?:of|is|for)|due (?:on|date|by))\\b")
    private val promotion = Regex("(?i)\\b(?:offer|discount|cashback|sale|coupon|promo|deal|save [0-9]+%)\\b")

    fun isVerification(preview: String) = verification.containsMatchIn(preview)

    fun classify(preview: String): OrganizerFolder = when {
        verification.containsMatchIn(preview) -> OrganizerFolder.TRANSACTIONS
        moneyMovement.containsMatchIn(preview) -> OrganizerFolder.TRANSACTIONS
        promotion.containsMatchIn(preview) -> OrganizerFolder.PROMOTIONS
        transaction.containsMatchIn(preview) -> OrganizerFolder.TRANSACTIONS
        else -> OrganizerFolder.PERSONAL
    }
}
