package com.just_sri.suvidha.expenses

import com.just_sri.suvidha.expenses.domain.UpiPayment
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiPaymentTest {
    @Test fun acceptsUsualUpiIds() {
        val inputIds: List<String> = listOf("aman.k@okaxis", "9876543210@ybl", " priya_s@oksbi ")
        val actualValid: List<Boolean> = inputIds.map(UpiPayment::isValidUpiId)
        assertTrue(actualValid.all { it })
    }

    @Test fun rejectsMalformedUpiIds() {
        val inputIds: List<String> = listOf("", "aman", "@okaxis", "aman@", "am an@okaxis", "a@1bank")
        val actualValid: List<Boolean> = inputIds.map(UpiPayment::isValidUpiId)
        assertFalse(actualValid.any { it })
    }

    @Test fun buildsEncodedPayLink() {
        val actualUri: String? = UpiPayment.buildUri("aman.k@okaxis", "Aman K", 50.0, "Suvidha: cafe & snacks")
        val expectedUri: String = "upi://pay?pa=aman.k%40okaxis&pn=Aman%20K&am=50.00&cu=INR&tn=Suvidha%3A%20cafe%20%26%20snacks"
        assertEquals(expectedUri, actualUri)
    }

    @Test fun refusesZeroAmountOrBadId() {
        val actualZero: String? = UpiPayment.buildUri("aman@okaxis", "Aman", 0.0, "")
        val actualBadId: String? = UpiPayment.buildUri("aman", "Aman", 10.0, "")
        assertNull(actualZero)
        assertNull(actualBadId)
    }
}
