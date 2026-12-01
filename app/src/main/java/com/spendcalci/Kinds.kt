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
    val thresholds = listOf(50, 70, 80, 90, 100)

    /** Percentage level to notify at: 100 once the plan is reached, the threshold when crossed, otherwise 0. */
    fun alertLevel(spent: Double, limit: Double, thresholdPct: Int): Int = when {
        limit <= 0 -> 0
        spent >= limit -> 100
        spent >= limit * thresholdPct / 100.0 -> thresholdPct
        else -> 0
    }

    /** The 50 / 30 / 20 rule applied to a monthly income. */
    fun suggest(income: Double): Map<Kind, Double> = mapOf(
        Kind.NEED to kotlin.math.round(income * 50) / 100.0,
        Kind.WANT to kotlin.math.round(income * 30) / 100.0,
        Kind.SAVING to kotlin.math.round(income * 20) / 100.0,
    )
}
