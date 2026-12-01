package com.spendcalci

import java.time.LocalDate
import java.time.YearMonth

enum class FixedState { PAID, PARTIAL, UPCOMING, OVERDUE }

data class FixedStatus(val rule: RecurringRule, val paid: Double, val state: FixedState)

/** A merchant that repeats across months with a steady amount, offered as a fixed expense. */
data class Suggestion(val key: String, val label: String, val amount: Double, val category: String?, val day: Int, val months: Int)

object Recurring {
    private val generic = setOf("bank payment", "manual expense")

    /** First two alphabetic words, lower-cased: "INDIAN CLEARING CORPOR" -> "indian clearing". */
    fun keyOf(merchant: String): String = merchant.lowercase()
        .split(Regex("[^a-z]+")).filter { it.isNotBlank() }.take(2).joinToString(" ")

    fun matches(rule: RecurringRule, t: Txn): Boolean =
        t.merchant.lowercase().contains(rule.match.lowercase())

    /** Payments with the same merchant in at least two months and a steady monthly total (within ±30%). */
    fun detect(txns: List<Txn>, rules: List<RecurringRule>, dismissed: Set<String>): List<Suggestion> =
        txns.filter { it.amount > 0 }
            .groupBy { keyOf(it.merchant) }
            .mapNotNull { (key, list) ->
                if (key.isBlank() || key in generic || key in dismissed) return@mapNotNull null
                if (rules.any { r -> key.contains(r.match.lowercase()) || r.match.lowercase().contains(key) }) return@mapNotNull null
                val perMonth = list.groupBy { it.ym() }.mapValues { e -> e.value.sumOf { it.myShare() } }
                if (perMonth.size < 2) return@mapNotNull null
                val sorted = perMonth.values.sorted()
                val median = sorted[sorted.size / 2]
                if (median <= 0 || sorted.any { it < median * 0.7 || it > median * 1.3 }) return@mapNotNull null
                Suggestion(
                    key = key,
                    label = list.groupBy { it.merchant }.maxByOrNull { it.value.size }!!.key,
                    amount = median,
                    category = list.mapNotNull { it.category }.groupingBy { it }.eachCount().maxByOrNull { it.value }?.key,
                    day = list.groupingBy { it.day().dayOfMonth }.eachCount().maxByOrNull { it.value }!!.key,
                    months = perMonth.size,
                )
            }
            .sortedByDescending { it.amount }

    /** Paid-so-far for [month] and whether the rule is paid, partly paid, upcoming or overdue. */
    fun status(rule: RecurringRule, month: YearMonth, txns: List<Txn>, today: LocalDate): FixedStatus {
        val paid = txns.filter { it.ym() == month && matches(rule, it) }.sumOf { it.myShare() }
        val due = month.atDay(minOf(rule.day, month.lengthOfMonth()))
        val state = when {
            paid >= rule.amount * 0.95 -> FixedState.PAID
            paid > 0 -> FixedState.PARTIAL
            today.isBefore(due) -> FixedState.UPCOMING
            else -> FixedState.OVERDUE
        }
        return FixedStatus(rule, paid, state)
    }
}
