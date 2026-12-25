package org.fossify.messages.organizer

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File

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

    @Test fun friendSendingALinkIsNotSpam() {
        assertEquals(OrganizerFolder.PERSONAL, folder("+8801712345678", "Look at this http://photos.example"))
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

    @Test fun starterMessagesSortUnseenMessagesOnANewInstall() {
        val data = ClassifierData(model = File("src/main/assets/organizer_seed.csv").useLines(block = SeedData::model))
        val expected = mapOf(
            "Ami ashtesi, tumi basay thako" to OrganizerFolder.PERSONAL,
            "Can you call me after your class?" to OrganizerFolder.PERSONAL,
            "রাতে বাসায় আসবে তো? কল দিও" to OrganizerFolder.PERSONAL,
            "Tk 700.00 received from 01800000000. Balance Tk 900.00. TrxID ZZ91AA" to OrganizerFolder.TRANSACTIONS,
            "Your parcel has been shipped and will arrive today" to OrganizerFolder.TRANSACTIONS,
            "Weekend offer! Get 40% discount on all shoes, shop today" to OrganizerFolder.PROMOTIONS,
            "মাত্র ৯৯ টাকায় ৫ জিবি ইন্টারনেট, আজই চালু করুন" to OrganizerFolder.PROMOTIONS,
            "You have been selected to win a cash prize, send your details" to OrganizerFolder.SPAM,
            "ঘরে বসে আয় করুন প্রতিদিন ৩০০০ টাকা" to OrganizerFolder.SPAM,
        )
        expected.forEach { (body, folder) -> assertEquals(body, folder, folder("SHOP", body, data)) }
    }

    @Test fun modelStaysQuietWithoutEnoughData() {
        val model = WordModel(docs = mapOf(OrganizerFolder.SPAM to 2), words = mapOf("hello" to mapOf(OrganizerFolder.SPAM to 2)))
        assertNull(model.predict("hello hello there"))
    }
}
