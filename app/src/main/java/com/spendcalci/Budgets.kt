package com.spendcalci

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import java.time.YearMonth

/** Sends one notification per category when spending first reaches 80% and then 100% of its monthly budget. */
object BudgetAlerts {
    private const val CHANNEL = "budgets"
    private const val ALERTED = "alerted:"

    suspend fun check(ctx: Context) {
        val db = AppDb.get(ctx)
        val month = YearMonth.now()
        val from = month.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val to = month.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
        val txns = db.dao().betweenList(from, to)
        val prefs = db.settings().prefsNow()
        val alerted = prefs.map { it.key }.toSet()
        val budgets = prefs.filter { it.key.startsWith(BUDGET_KEY) }
            .mapNotNull { s -> s.value.toDoubleOrNull()?.takeIf { it > 0 }?.let { s.key.removePrefix(BUDGET_KEY) to it } }

        budgets.forEach { (category, limit) ->
            val spent = txns.filter { it.category == category }.sumOf { it.myShare() }
            val level = when {
                spent >= limit -> 100
                spent >= limit * 0.8 -> 80
                else -> return@forEach
            }
            val keyFor = { lvl: Int -> "$ALERTED$category:$month:$lvl" }
            if (level == 100 && keyFor(100) !in alerted) {
                db.settings().saveSetting(AppSetting(keyFor(100), "1"))
                db.settings().saveSetting(AppSetting(keyFor(80), "1"))
                notify(ctx, "$category budget reached", "${money(spent)} of ${money(limit)} spent this month", category, 100)
            } else if (level == 80 && keyFor(80) !in alerted) {
                db.settings().saveSetting(AppSetting(keyFor(80), "1"))
                notify(ctx, "$category at 80% of budget", "${money(spent)} of ${money(limit)} spent this month", category, 80)
            }
        }
    }

    private fun notify(ctx: Context, title: String, text: String, category: String, level: Int) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CHANNEL, "Budget alerts", NotificationManager.IMPORTANCE_DEFAULT))
        val n = NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_dialog_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(ctx).notify(("budget:$category:$level").hashCode(), n)
    }
}
