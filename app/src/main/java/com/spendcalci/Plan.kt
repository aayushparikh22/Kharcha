package com.spendcalci

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import java.time.YearMonth

/** Tag a payment as a need, a want or savings. Independent of its category. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun KindPicker(selected: String?, onSelect: (String?) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Need, want or savings?", color = TextDim, style = MaterialTheme.typography.labelLarge)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(selected == null, { onSelect(null) }, label = { Text("Not tagged") })
            Kind.values().forEach { k ->
                FilterChip(selected == k.code, { onSelect(k.code) }, label = { Text("${k.emoji} ${k.label}") })
            }
        }
    }
}

/** Overview card that opens the Needs & Wants tab. */
fun LazyListScope.kindSection(txns: List<Txn>, onOpen: () -> Unit) {
    item {
        Card2(Modifier.clickable(onClick = onOpen)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Needs & Wants", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                Text("Open ›", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            }
            Spacer(Modifier.height(8.dp))
            Kind.values().forEach { k ->
                val spent = txns.filter { it.kind == k.code }.sumOf { it.myShare() }
                val limit = Store.plan[k.code]
                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${k.emoji} ${k.label}", Modifier.weight(1f))
                    Text(if (limit != null) "${money(spent)} of ${money(limit)}" else money(spent), fontWeight = FontWeight.SemiBold)
                }
            }
            if (Store.plan.isEmpty()) Text("Set a split to get alerts", color = TextDim, style = MaterialTheme.typography.bodySmall)
        }
    }
}

private fun alertLabel(pct: Int) = if (pct == 0) "Off" else "$pct%"

/** Needs & Wants tab: this month's progress, a percentage-based split calculator, and alert choices. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun PlanScreen(all: List<Txn>, settings: SettingsDao) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val month = YearMonth.now()
    val monthTxns = remember(all) { all.filter { it.ym() == month } }
    val spent = Kind.values().associateWith { k -> monthTxns.filter { it.kind == k.code }.sumOf { it.myShare() } }
    val tagged = spent.values.sum()
    val untagged = monthTxns.count { it.kind == null }

    var income by remember { mutableStateOf(Store.planIncome?.let(::fmt) ?: "") }
    var needsText by remember { mutableStateOf(fmt(Store.planPct["NEED"] ?: Plan.DEFAULT_NEEDS_PCT)) }
    var wantsText by remember { mutableStateOf(fmt(Store.planPct["WANT"] ?: Plan.DEFAULT_WANTS_PCT)) }
    val alerts = remember {
        mutableStateMapOf<Kind, Int>().apply { Kind.values().forEach { put(it, Store.alertAt[it.code] ?: if (it == Kind.SAVING) 100 else 80) } }
    }

    val needsPct = needsText.toDoubleOrNull() ?: 0.0
    val wantsPct = wantsText.toDoubleOrNull() ?: 0.0
    val savingsPct = Plan.savingsPct(needsPct, wantsPct)
    val splitValid = needsPct >= 0 && wantsPct >= 0 && savingsPct >= 0
    val incomeValue = income.toDoubleOrNull()
    val previewAmounts = incomeValue?.let { Plan.amounts(it, needsPct, wantsPct) }

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(start = 16.dp, top = 16.dp, end = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text("Needs & Wants", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold)

        Card2 {
            Text("This month", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth().height(12.dp).clip(CircleShape).background(Panel2)) {
                if (tagged > 0) Kind.values().forEach { k ->
                    val v = spent[k] ?: 0.0
                    if (v > 0) Box(Modifier.weight(v.toFloat()).fillMaxHeight().background(k.color))
                }
            }
            Spacer(Modifier.height(10.dp))
            Kind.values().forEach { k ->
                val v = spent[k] ?: 0.0
                val limit = Store.plan[k.code]
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${k.emoji} ${k.label}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text(money(v), fontWeight = FontWeight.Bold)
                        if (tagged > 0) Text("  ${"%.0f".format(v / tagged * 100)}%", color = TextDim)
                    }
                    if (limit != null && limit > 0) {
                        val over = v >= limit && k != Kind.SAVING
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { (v / limit).coerceIn(0.0, 1.0).toFloat() },
                            color = if (over) Danger else k.color,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            when {
                                k == Kind.SAVING && v >= limit -> "Target reached 🎉"
                                over -> "Over plan by ${money(v - limit)}"
                                else -> "${money(limit - v)} left of ${money(limit)}"
                            },
                            color = if (over) Danger else TextDim, style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        Text("No split set yet", color = TextDim, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (untagged > 0) Text(
                "$untagged payment${if (untagged > 1) "s" else ""} not tagged yet. Tag them in Activity.",
                color = Amber, style = MaterialTheme.typography.labelSmall,
            )
        }

        Card2 {
            Text("Your monthly split", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Enter your take-home income and the percentage you want for needs and wants. Savings gets the rest.",
                color = TextDim, style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                income, { income = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Monthly income (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    needsText, { needsText = it.filter { c -> c.isDigit() || c == '.' }.take(5) }, Modifier.weight(1f), singleLine = true,
                    label = { Text("🛡️ Needs %") }, suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                OutlinedTextField(
                    wantsText, { wantsText = it.filter { c -> c.isDigit() || c == '.' }.take(5) }, Modifier.weight(1f), singleLine = true,
                    label = { Text("🎉 Wants %") }, suffix = { Text("%") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("🏦 Savings", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                Text(
                    "${fmt(savingsPct)}% (what's left)",
                    color = if (splitValid) TextDim else Danger, fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(Triple("50 / 30 / 20", 50, 30), Triple("60 / 20 / 20", 60, 20), Triple("40 / 30 / 30", 40, 30)).forEach { (label, n, w) ->
                    FilterChip(
                        needsPct == n.toDouble() && wantsPct == w.toDouble(),
                        { needsText = n.toString(); wantsText = w.toString() },
                        label = { Text(label) },
                    )
                }
            }
            if (!splitValid) Text("Needs and wants together can't exceed 100%.", color = Danger, style = MaterialTheme.typography.labelSmall)
            if (previewAmounts != null && splitValid) {
                Spacer(Modifier.height(10.dp))
                Kind.values().forEach { k ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("${k.emoji} ${k.label}", Modifier.weight(1f))
                        Text("${money(previewAmounts[k] ?: 0.0)} / month", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Button(
                onClick = {
                    scope.launch {
                        settings.saveSetting(AppSetting("planpct:NEED", fmt(needsPct)))
                        settings.saveSetting(AppSetting("planpct:WANT", fmt(wantsPct)))
                        settings.saveSetting(AppSetting("planpct:SAVING", fmt(savingsPct)))
                        if (incomeValue != null && incomeValue > 0) {
                            settings.saveSetting(AppSetting(INCOME_KEY, incomeValue.toString()))
                            Plan.amounts(incomeValue, needsPct, wantsPct).forEach { (k, v) ->
                                settings.saveSetting(AppSetting(PLAN_KEY + k.code, v.toString()))
                            }
                        } else {
                            settings.deleteSetting(INCOME_KEY)
                            Kind.values().forEach { settings.deleteSetting(PLAN_KEY + it.code) }
                        }
                        Toast.makeText(ctx, "Split saved", Toast.LENGTH_SHORT).show()
                    }
                },
                enabled = splitValid,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save split") }
        }

        Card2 {
            Text("Alerts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Choose when to be told. Off means no notification at all. You're also alerted once a plan is fully used.",
                color = TextDim, style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(10.dp))
            Kind.values().forEach { k ->
                Text("${k.emoji} ${k.label}", fontWeight = FontWeight.SemiBold)
                FlowRow(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Plan.alertOptions.forEach { pct ->
                        FilterChip(alerts[k] == pct, { alerts[k] = pct }, label = { Text(alertLabel(pct)) })
                    }
                }
            }
            Button(
                onClick = {
                    scope.launch {
                        Kind.values().forEach { k -> settings.saveSetting(AppSetting(ALERT_AT_KEY + k.code, (alerts[k] ?: 0).toString())) }
                        Toast.makeText(ctx, "Alerts saved", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save alerts") }
        }
    }
}

private fun fmt(v: Double): String = if (v == kotlin.math.floor(v)) v.toLong().toString() else "%.2f".format(v)
