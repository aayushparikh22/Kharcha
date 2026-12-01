package com.spendcalci

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.YearMonth

fun LazyListScope.fixedSection(
    all: List<Txn>,
    rules: List<RecurringRule>,
    onAccept: (Suggestion) -> Unit,
    onIgnore: (Suggestion) -> Unit,
    onRemove: (RecurringRule) -> Unit,
) {
    val suggestions = Recurring.detect(all, rules, Store.dismissed.keys).take(3)
    if (suggestions.isNotEmpty()) {
        item { Text("Looks recurring", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(suggestions, key = { "s:${it.key}" }) { s ->
            Card2 {
                Text(s.label, fontWeight = FontWeight.SemiBold, maxLines = 1)
                Text(
                    "${money(s.amount)} a month • seen in ${s.months} months • usually on day ${s.day}",
                    color = TextDim, style = MaterialTheme.typography.bodySmall,
                )
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onAccept(s) }) { Text("Mark as fixed") }
                    TextButton(onClick = { onIgnore(s) }) { Text("Not fixed") }
                }
            }
        }
    }

    if (rules.isNotEmpty()) {
        val month = YearMonth.now()
        val today = LocalDate.now()
        item { Text("Fixed this month", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
        items(rules, key = { "r:${it.id}" }) { r ->
            val st = Recurring.status(r, month, all, today)
            Card2 {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(r.label, fontWeight = FontWeight.SemiBold, maxLines = 1)
                        Text("Expected ${money(r.amount)} • day ${r.day}", color = TextDim, style = MaterialTheme.typography.bodySmall)
                    }
                    Text(fixedLabel(st), color = fixedColor(st.state), fontWeight = FontWeight.SemiBold)
                }
                if (st.state == FixedState.PAID || st.state == FixedState.PARTIAL) {
                    Spacer(Modifier.height(6.dp))
                    LinearProgressIndicator(
                        progress = { (st.paid / r.amount).coerceIn(0.0, 1.0).toFloat() },
                        color = fixedColor(st.state),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                TextButton(onClick = { onRemove(r) }) { Text("Remove", color = Danger) }
            }
        }
    }
}

fun LazyListScope.budgetSection(txns: List<Txn>, budgets: Map<String, Double>) {
    val rows = budgets.filterValues { it > 0 }.map { (cat, limit) ->
        Triple(cat, txns.filter { it.category == cat }.sumOf { it.myShare() }, limit)
    }
    if (rows.isEmpty()) return
    item { Text("Budgets this month", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold) }
    item {
        Card2 {
            rows.forEach { (cat, spent, limit) ->
                val color = when {
                    spent >= limit -> Danger
                    spent >= limit * 0.8 -> Amber
                    else -> catColor(cat)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${catEmoji(cat)} $cat", Modifier.weight(1f))
                    Text("${money(spent)} / ${money(limit)}", color = color, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                LinearProgressIndicator(
                    progress = { (spent / limit).coerceIn(0.0, 1.0).toFloat() },
                    color = color,
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
            }
        }
    }
}

private fun fixedLabel(st: FixedStatus): String = when (st.state) {
    FixedState.PAID -> "✓ Paid ${money(st.paid)}"
    FixedState.PARTIAL -> "${money(st.paid)} of ${money(st.rule.amount)}"
    FixedState.UPCOMING -> "Due day ${st.rule.day}"
    FixedState.OVERDUE -> "Not paid yet"
}

private fun fixedColor(s: FixedState): androidx.compose.ui.graphics.Color = when (s) {
    FixedState.PAID -> Positive
    FixedState.PARTIAL -> Amber
    FixedState.UPCOMING -> TextDim
    FixedState.OVERDUE -> Danger
}

@Composable
fun BudgetDialog(category: String, current: Double?, onDismiss: () -> Unit, onSave: (Double?) -> Unit) {
    var text by remember { mutableStateOf(current?.let { if (it == it.toLong().toDouble()) it.toLong().toString() else it.toString() } ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text("${catEmoji(category)} $category budget") },
        text = {
            OutlinedTextField(
                text, { text = it.filter { c -> c.isDigit() || c == '.' } }, Modifier.fillMaxWidth(),
                singleLine = true, label = { Text("Monthly limit (₹) — leave empty to remove") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            )
        },
        confirmButton = { Button(onClick = { onSave(text.toDoubleOrNull()?.takeIf { it > 0 }) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
