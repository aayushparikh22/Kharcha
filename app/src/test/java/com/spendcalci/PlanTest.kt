package com.spendcalci

import org.junit.Assert.assertEquals
import org.junit.Test

class PlanTest {
    @Test fun alertsAtChosenThresholdThenAtFullPlan() {
        assertEquals(0, Plan.alertLevel(3000.0, 10000.0, 80))
        assertEquals(80, Plan.alertLevel(8000.0, 10000.0, 80))
        assertEquals(100, Plan.alertLevel(10000.0, 10000.0, 80))
        assertEquals(0, Plan.alertLevel(900.0, 0.0, 80))
    }

    @Test fun suggestsFiftyThirtyTwenty() {
        val s = Plan.suggest(50000.0)
        assertEquals(25000.0, s[Kind.NEED]!!, 0.001)
        assertEquals(15000.0, s[Kind.WANT]!!, 0.001)
        assertEquals(10000.0, s[Kind.SAVING]!!, 0.001)
    }

    @Test fun kindCodesRoundTrip() {
        assertEquals(Kind.WANT, Kind.of("WANT"))
        assertEquals(null, Kind.of(null))
    }
}
