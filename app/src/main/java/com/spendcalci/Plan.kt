package com.spendcalci

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.sp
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

/** Dashboard card on Overview that opens the full Needs & Wants page. */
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
                    Text(
                        if (limit != null) "${money(spent)} of ${money(limit)}" else money(spent),
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
            if (Store.plan.isEmpty()) Text("Set a monthly plan to get alerts", color = TextDim, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun PlanScreen(all: List<Txn>, settings: SettingsDao, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val month = YearMonth.now()
    val monthTxns = remember(all) { all.filter { it.ym() == month } }
    val spent = Kind.values().associateWith { k -> monthTxns.filter { it.kind == k.code }.sumOf { it.myShare() } }
    val tagged = spent.values.sum()
    val untagged = monthTxns.count { it.kind == null }

    var income by remember { mutableStateOf("") }
    val amounts = remember {
        mutableStateMapOf<Kind, String>().apply { Kind.values().forEach { put(it, Store.plan[it.code]?.let(::fmt) ?: "") } }
    }
    val alerts = remember {
        mutableStateMapOf<Kind, Int>().apply { Kind.values().forEach { put(it, Store.alertAt[it.code] ?: 80) } }
    }
    val planned = Kind.values().sumOf { amounts[it]?.toDoubleOrNull() ?: 0.0 }
    val incomeValue = income.toDoubleOrNull()

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back", fontSize = 16.sp) }
            Text("Needs & Wants", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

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
                val limit = amounts[k]?.toDoubleOrNull()
                Column(Modifier.padding(vertical = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${k.emoji} ${k.label}", Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                        Text(money(v), fontWeight = FontWeight.Bold)
                        if (tagged > 0) Text("  ${"%.0f".format(v / tagged * 100)}%", color = TextDim)
                    }
                    if (limit != null && limit > 0) {
                        val over = v >= limit && k != Kind.SAVING
                        val color = if (over) Danger else k.color
                        Spacer(Modifier.height(4.dp))
                        LinearProgressIndicator(progress = { (v / limit).coerceIn(0.0, 1.0).toFloat() }, color = color, modifier = Modifier.fillMaxWidth())
                        Text(
                            when {
                                k == Kind.SAVING && v >= limit -> "Target reached 🎉"
                                over -> "Over plan by ${money(v - limit)}"
                                else -> "${money(limit - v)} left of ${money(limit)}"
                            },
                            color = if (over) Danger else TextDim, style = MaterialTheme.typography.bodySmall,
                        )
                    } else {
                        Text("No plan set yet", color = TextDim, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (untagged > 0) Text(
                "$untagged payment${if (untagged > 1) "s" else ""} not tagged. Tag them from Activity to track them here.",
                color = Amber, style = MaterialTheme.typography.labelSmall,
            )
        }

        Card2 {
            Text("Plan calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Text(
                "Enter your monthly income and tap Suggest for a 50 / 30 / 20 split, or type your own amounts.",
                color = TextDim, style = MaterialTheme.typography.bodySmall,
            )
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                income, { income = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text("Monthly income (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    incomeValue?.takeIf { it > 0 }?.let { inc ->
                        Plan.suggest(inc).forEach { (k, v) -> amounts[k] = fmt(v) }
                    }
                },
                enabled = incomeValue != null && incomeValue > 0,
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Suggest 50 / 30 / 20") }
            Spacer(Modifier.height(12.dp))
            Kind.values().forEach { k ->
                OutlinedTextField(
                    amounts[k] ?: "",
                    { s -> amounts[k] = s.filter { c -> c.isDigit() || c == '.' } },
                    Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("${k.emoji} ${k.label} plan (₹ / month)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                )
                if (k == Kind.SAVING) {
                    Text("Savings target: you're alerted when you reach it.", color = TextDim, style = MaterialTheme.typography.labelSmall)
                } else {
                    Text("Alert me at", color = TextDim, style = MaterialTheme.typography.labelSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Plan.thresholds.forEach { t ->
                            FilterChip(alerts[k] == t, { alerts[k] = t }, label = { Text("$t%") })
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            if (incomeValue != null && incomeValue > 0) {
                val left = incomeValue - planned
                Text(
                    if (left >= 0) "Planned ${money(planned)} of ${money(incomeValue)} • ${money(left)} unallocated"
                    else "Planned ${money(planned)} is ${money(-left)} more than your income",
                    color = if (left >= 0) TextDim else Danger, style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
            }
            Button(
                onClick = {
                    scope.launch {
                        Kind.values().forEach { k ->
                            val v = amounts[k]?.toDoubleOrNull()?.takeIf { it > 0 }
                            if (v == null) settings.deleteSetting(PLAN_KEY + k.code)
                            else settings.saveSetting(AppSetting(PLAN_KEY + k.code, v.toString()))
                            if (k != Kind.SAVING) settings.saveSetting(AppSetting(ALERT_AT_KEY + k.code, (alerts[k] ?: 80).toString()))
                        }
                        Toast.makeText(ctx, "Plan saved", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Save plan") }
        }
    }
}

private fun fmt(v: Double): String = if (v == kotlin.math.floor(v)) v.toLong().toString() else "%.2f".format(v)
