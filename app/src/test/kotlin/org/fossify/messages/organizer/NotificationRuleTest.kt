package org.fossify.messages.organizer

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NotificationRuleTest {
    private fun unwanted(sender: String, body: String) = SmartClassifier.classify(sender, body).folder.isUnwanted

    @Test fun offersAndScamsStaySilent() {
        assertTrue(unwanted("VM-SHOPIN-P", "Big savings this weekend"))
        assertTrue(unwanted("16216", "50% discount on your next order"))
        assertTrue(unwanted("+8801712345678", "You have won a lottery, claim now http://x.example"))
    }

    @Test fun movingAWalletOfferKeepsItsMoneyAlertsAudible() {
        val moved = ClassifierData(yourSenders = mapOf("BKASH" to OrganizerFolder.PROMOTIONS))
        assertTrue(SmartClassifier.classify("bKash", "50% discount today", moved).folder.isUnwanted)
        assertFalse(SmartClassifier.classify("bKash", "Your balance is Tk 900", moved).folder.isUnwanted)
    }

    @Test fun personalMessagesAndTransactionsNotify() {
        assertFalse(unwanted("+8801712345678", "Are we still meeting tonight?"))
        assertFalse(unwanted("16216", "Your account has been credited with Tk 500"))
        assertFalse(unwanted("16216", "Your OTP is 123456"))
    }
}
