package com.spendcalci

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class RecurringTest {
    private fun on(date: String, merchant: String, amount: Double, category: String? = "Miscellaneous") = Txn(
        hash = "$merchant$date$amount", amount = amount, merchant = merchant, source = "UPI", account = "3241",
        timestamp = LocalDate.parse(date).atStartOfDay(zone).toInstant().toEpochMilli(), category = category,
    )

    private fun rule(match: String, amount: Double, day: Int) =
        RecurringRule(label = match, match = match, amount = amount, day = day, category = "Miscellaneous")

    @Test fun detectsSameMerchantAcrossMonths() {
        val txns = listOf(on("2026-10-03", "Airtel", 3550.0), on("2026-11-03", "Airtel", 3600.0), on("2026-12-03", "Airtel", 3633.0))
        val s = Recurring.detect(txns, emptyList(), emptySet()).single()
        assertEquals("airtel", s.key)
        assertEquals(3600.0, s.amount, 0.001)
        assertEquals(3, s.months)
        assertEquals(3, s.day)
    }

    @Test fun ignoresOneOffAndUnsteadyPayments() {
        val txns = listOf(
            on("2026-11-05", "Swiggy", 300.0), on("2026-12-05", "Swiggy", 2000.0),
            on("2026-12-09", "Blinkit", 900.0),
        )
        assertTrue(Recurring.detect(txns, emptyList(), emptySet()).isEmpty())
    }

    @Test fun skipsAlreadyFixedAndDismissedMerchants() {
        val txns = listOf(on("2026-11-03", "Airtel", 3600.0), on("2026-12-03", "Airtel", 3600.0))
        assertTrue(Recurring.detect(txns, listOf(rule("airtel", 3600.0, 3)), emptySet()).isEmpty())
        assertTrue(Recurring.detect(txns, emptyList(), setOf("airtel")).isEmpty())
    }

    @Test fun statusShowsPartialThenPaid() {
        val sip = rule("indian clearing", 60000.0, 1)
        val dec = YearMonth.of(2026, 12)
        val partial = listOf(on("2026-12-01", "Indian Clearing Corpor", 55000.0, "Investment"))
        assertEquals(FixedState.PARTIAL, Recurring.status(sip, dec, partial, LocalDate.of(2026, 12, 10)).state)
        val full = partial + on("2026-12-01", "Indian Clearing Corpor", 5000.0, "Investment")
        assertEquals(FixedState.PAID, Recurring.status(sip, dec, full, LocalDate.of(2026, 12, 10)).state)
    }

    @Test fun statusIsUpcomingBeforeDueDay() {
        val airtel = rule("airtel", 3633.0, 3)
        val st = Recurring.status(airtel, YearMonth.of(2026, 12), emptyList(), LocalDate.of(2026, 12, 1))
        assertEquals(FixedState.UPCOMING, st.state)
        assertEquals(FixedState.OVERDUE, Recurring.status(airtel, YearMonth.of(2026, 12), emptyList(), LocalDate.of(2026, 12, 20)).state)
    }
}
