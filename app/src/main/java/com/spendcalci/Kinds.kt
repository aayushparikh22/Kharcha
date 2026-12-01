package com.spendcalci

import androidx.compose.ui.graphics.Color

/** How a payment is used. Separate from categories: a payment can be "Food" and a "Want" at the same time. */
enum class Kind(val code: String, val label: String, val emoji: String, val hex: String) {
    NEED("NEED", "Need", "🛡️", "#38BDF8"),
    WANT("WANT", "Want", "🎉", "#F97316"),
    SAVING("SAVING", "Saving", "🏦", "#34D399");

    val color: Color get() = hex(hex)

    companion object {
        fun of(code: String?): Kind? = values().firstOrNull { it.code == code }
    }
}

object Plan {
    /** Alert percentages to choose from. 0 means no alert at all. */
    val alertOptions = listOf(0, 50, 60, 70, 80, 90, 100)

    const val DEFAULT_NEEDS_PCT = 50.0
    const val DEFAULT_WANTS_PCT = 30.0

    /** Percentage level to notify at: 100 once the plan is reached, the threshold when crossed, otherwise 0. Threshold 0 is off. */
    fun alertLevel(spent: Double, limit: Double, thresholdPct: Int): Int = when {
        limit <= 0 || thresholdPct <= 0 -> 0
        spent >= limit -> 100
        spent >= limit * thresholdPct / 100.0 -> thresholdPct
        else -> 0
    }

    /** Monthly amounts from income and percentages. Savings is whatever percentage is left. */
    fun amounts(income: Double, needsPct: Double, wantsPct: Double): Map<Kind, Double> = mapOf(
        Kind.NEED to round2(income * needsPct / 100),
        Kind.WANT to round2(income * wantsPct / 100),
        Kind.SAVING to round2(income * savingsPct(needsPct, wantsPct) / 100),
    )

    fun savingsPct(needsPct: Double, wantsPct: Double): Double = 100 - needsPct - wantsPct

    private fun round2(x: Double) = Math.round(x * 100) / 100.0
}
