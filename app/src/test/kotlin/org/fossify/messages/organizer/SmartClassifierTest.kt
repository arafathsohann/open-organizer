package org.fossify.messages.organizer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SmartClassifierTest {
    private fun folder(sender: String, body: String, data: ClassifierData = ClassifierData()) =
        SmartClassifier.classify(sender, body, data).folder

    @Test fun indianSenderCodeDecidesTheFolder() {
        assertEquals(OrganizerFolder.PROMOTIONS, folder("VM-HDFCBK-P", "Your card balance can grow"))
        assertEquals(OrganizerFolder.TRANSACTIONS, folder("AD-HDFCBK-T", "Big sale receipt for you"))
    }

    @Test fun scamLinkFromPhoneNumberIsSpam() {
        assertEquals(
            OrganizerFolder.SPAM,
            folder("+8801712345678", "You have won a lottery prize, claim now http://bad.example")
        )
    }

    @Test fun banglaScamLinkFromPhoneNumberIsSpam() {
        assertEquals(
            OrganizerFolder.SPAM,
            folder("+8801712345678", "আপনি লটারি জিতেছেন, এখানে দেখুন http://bad.example")
        )
    }

    @Test fun friendSendingALinkIsNotSpam() {
        assertEquals(OrganizerFolder.PERSONAL, folder("+8801712345678", "Look at this http://photos.example"))
    }

    @Test fun mobileNumberIsPersonalEvenWithBusinessWords() {
        assertEquals(OrganizerFolder.PERSONAL, folder("+8801712345678", "I sent the payment, is the offer still on?"))
        assertEquals(OrganizerFolder.PERSONAL, folder("01712-345678", "তোমার বিকাশ নম্বরে টাকা পাঠাব"))
    }

    @Test fun loginCodeFromAMobileNumberIsStillATransaction() {
        assertEquals(OrganizerFolder.TRANSACTIONS, folder("+8801712345678", "Your OTP is 123456"))
    }

    @Test fun shortCodeStillUsesTheKeywords() {
        assertEquals(OrganizerFolder.PROMOTIONS, folder("16216", "Special offer today"))
    }

    @Test fun yourChoiceWinsForThatSender() {
        val data = ClassifierData(yourSenders = mapOf("BKASH" to OrganizerFolder.SPAM))
        assertEquals(OrganizerFolder.SPAM, folder("bKash", "Tk 500 credited", data))
    }

    @Test fun loginCodeIsNeverHiddenInPromotions() {
        val data = ClassifierData(yourSenders = mapOf("SHOP" to OrganizerFolder.PROMOTIONS))
        assertEquals(OrganizerFolder.TRANSACTIONS, folder("SHOP", "Your OTP is 123456", data))
    }

    @Test fun operatorPrefixIsIgnoredForSenderChoices() {
        assertEquals(SmartClassifier.senderKey("VM-HDFCBK-T"), SmartClassifier.senderKey("AD-HDFCBK-T"))
    }

    @Test fun learnsFromExamplesIncludingBangla() {
        val model = WordModel(
            docs = mapOf(OrganizerFolder.PROMOTIONS to 15, OrganizerFolder.PERSONAL to 15),
            words = listOf("ছাড়", "অফার", "কিনুন").associateWith { mapOf(OrganizerFolder.PROMOTIONS to 12) } +
                listOf("কখন", "আসবে", "বাসায়").associateWith { mapOf(OrganizerFolder.PERSONAL to 12) },
        )
        val data = ClassifierData(model = model)
        assertEquals(OrganizerFolder.PROMOTIONS, folder("SHOP", "আজই কিনুন, বিশেষ অফার ও ছাড়", data))
    }

    @Test fun modelStaysQuietWithoutEnoughData() {
        val model = WordModel(docs = mapOf(OrganizerFolder.SPAM to 2), words = mapOf("hello" to mapOf(OrganizerFolder.SPAM to 2)))
        assertNull(model.predict("hello hello there"))
    }
}
