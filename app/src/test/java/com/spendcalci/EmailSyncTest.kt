package com.spendcalci

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmailSyncTest {
    @Test fun acceptsBankAddressFromHeader() {
        assertTrue(EmailSync.isAllowedFrom("HDFC Bank InstaAlerts <alerts@hdfcbank.bank.in>"))
        assertTrue(EmailSync.isAllowedFrom("ALERTS@HDFCBANK.BANK.IN"))
    }

    @Test fun rejectsLookalikeAndPersonalSenders() {
        assertFalse(EmailSync.isAllowedFrom("alerts@hdfcbank.bank.in.evil.com"))
        assertFalse(EmailSync.isAllowedFrom("Friend <friend@gmail.com>"))
        assertFalse(EmailSync.isAllowedFrom(null))
    }
}
