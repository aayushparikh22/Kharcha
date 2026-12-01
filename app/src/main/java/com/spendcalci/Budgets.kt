package com.spendcalci

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.YearMonth

/**
 * Notifies once per level per month when spending reaches a threshold:
 * category budgets at 80% and 100%, and Need / Want / Saving plans at the chosen percentage and 100%.
 * Only increasing levels notify, so nothing repeats within a month.
 */
object BudgetAlerts {
    private const val CHANNEL = "budgets"
    private const val SEEN = "alerted:"

    suspend fun check(ctx: Context) {
        val db = AppDb.get(ctx)
        val month = YearMonth.now()
        val from = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val txns = db.dao().betweenList(from, to)
        val prefs = db.settings().prefsNow()
        val seen = prefs.filter { it.key.startsWith(SEEN) }.associate { it.key to (it.value.toIntOrNull() ?: 0) }

        suspend fun fire(scope: String, level: Int, title: String, text: String) {
            val key = "$SEEN$scope:$month"
            if (level > (seen[key] ?: 0)) {
                db.settings().saveSetting(AppSetting(key, level.toString()))
                notify(ctx, "$key:$level", title, text)
            }
        }

        prefs.filter { it.key.startsWith(BUDGET_KEY) }.forEach { s ->
            val limit = s.value.toDoubleOrNull() ?: return@forEach
            val category = s.key.removePrefix(BUDGET_KEY)
            val spent = txns.filter { it.category == category }.sumOf { it.myShare() }
            val level = Plan.alertLevel(spent, limit, 80)
            if (level > 0) fire(
                "cat:$category", level,
                if (level == 100) "$category budget reached" else "$category at 80% of budget",
                "${money(spent)} of ${money(limit)} this month",
            )
        }

        prefs.filter { it.key.startsWith(PLAN_KEY) }.forEach { s ->
            val limit = s.value.toDoubleOrNull() ?: return@forEach
            val kind = Kind.of(s.key.removePrefix(PLAN_KEY)) ?: return@forEach
            val spent = txns.filter { it.kind == kind.code }.sumOf { it.myShare() }
            val threshold = prefs.firstOrNull { it.key == ALERT_AT_KEY + kind.code }?.value?.toIntOrNull()
                ?: if (kind == Kind.SAVING) 100 else 80
            val level = Plan.alertLevel(spent, limit, threshold)
            if (level > 0) fire(
                "kind:${kind.code}", level,
                when {
                    kind == Kind.SAVING && level == 100 -> "Savings target reached"
                    level == 100 -> "${kind.label}s plan reached"
                    else -> "${kind.label}s at $level% of plan"
                },
                "${money(spent)} of ${money(limit)} this month",
            )
        }
    }

    private fun notify(ctx: Context, id: String, title: String, text: String) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Budget alerts", NotificationManager.IMPORTANCE_DEFAULT))
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(id.hashCode(), n)
    }
}
