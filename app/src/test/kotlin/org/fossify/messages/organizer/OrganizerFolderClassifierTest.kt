package org.fossify.messages.organizer

import org.junit.Assert.assertEquals
import org.junit.Test

class OrganizerFolderClassifierTest {
    @Test fun indiaVerificationCodeIsTransactional() {
        assertEquals(OrganizerFolder.TRANSACTIONS, OrganizerFolderClassifier.classify("Your OTP is 123456 for sign in"))
    }

    @Test fun bangladeshWalletCreditIsTransactional() {
        assertEquals(OrganizerFolder.TRANSACTIONS, OrganizerFolderClassifier.classify("bKash: Tk 500 credited to your account"))
    }

    @Test fun ukDeliveryIsTransactional() {
        assertEquals(OrganizerFolder.TRANSACTIONS, OrganizerFolderClassifier.classify("Your parcel is out for delivery"))
    }

    @Test fun usDiscountIsPromotional() {
        assertEquals(OrganizerFolder.PROMOTIONS, OrganizerFolderClassifier.classify("Save 30% today with this coupon"))
    }

    @Test fun promotionalCardOfferDoesNotBecomeTransaction() {
        assertEquals(OrganizerFolder.PROMOTIONS, OrganizerFolderClassifier.classify("Get a discount on your bank card today"))
    }

    @Test fun friendMessageIsPersonal() {
        assertEquals(OrganizerFolder.PERSONAL, OrganizerFolderClassifier.classify("See you at seven"))
    }

    @Test fun utilityBillIsTransactional() {
        assertEquals(OrganizerFolder.TRANSACTIONS, OrganizerFolderClassifier.classify("Your electricity bill of Tk 850 is due on 12/01/2027"))
    }
}
