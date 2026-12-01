package com.spendcalci

import org.junit.Assert.assertEquals
import org.junit.Test

class PlanTest {
    @Test fun noAlertMeansNoAlertAtAll() {
        assertEquals(0, Plan.alertLevel(20000.0, 10000.0, 0))
    }

    @Test fun alertsAtChosenThresholdThenAtFullPlan() {
        assertEquals(0, Plan.alertLevel(5000.0, 10000.0, 60))
        assertEquals(60, Plan.alertLevel(6000.0, 10000.0, 60))
        assertEquals(100, Plan.alertLevel(10000.0, 10000.0, 60))
    }

    @Test fun amountsFromCustomPercentages() {
        val a = Plan.amounts(50000.0, 50.0, 30.0)
        assertEquals(25000.0, a[Kind.NEED]!!, 0.001)
        assertEquals(15000.0, a[Kind.WANT]!!, 0.001)
        assertEquals(10000.0, a[Kind.SAVING]!!, 0.001)
    }

    @Test fun savingsTakesTheRemainder() {
        assertEquals(20.0, Plan.savingsPct(60.0, 20.0), 0.001)
        assertEquals(12000.0, Plan.amounts(60000.0, 60.0, 20.0)[Kind.SAVING]!!, 0.001)
    }
}
