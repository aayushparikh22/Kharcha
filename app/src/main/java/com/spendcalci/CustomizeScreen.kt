package com.spendcalci

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.Scope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

@Composable
fun CustomizeScreen(dao: TxnDao, settings: SettingsDao, onBack: () -> Unit, onUpdates: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cards by dao.cardAccounts().collectAsState(emptyList())
    var editingCat by remember { mutableStateOf<CustomCategory?>(null) }
    var addingCat by remember { mutableStateOf(false) }
    var editingMethod by remember { mutableStateOf<String?>(null) }
    var editingCard by remember { mutableStateOf<String?>(null) }
    var editingBudget by remember { mutableStateOf<String?>(null) }

    fun refreshWidget() = SpendWidget.refresh(ctx)

    Column(
        Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = onBack) { Text("‹ Back", fontSize = 16.sp) }
            Text("Customize", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        }

        CaptureSources(settings)

        SectionTitle("Categories")
        Store.categories.toList().forEach { c ->
            EditRow(c.color, "${c.emoji}  ${c.name}", null) { editingCat = c }
        }
        OutlinedButton(onClick = { addingCat = true }, modifier = Modifier.fillMaxWidth()) { Text("＋ Add category") }

        SectionTitle("Payment methods")
        listOf("UPI", "CASH", "OTHER").forEach { m ->
            EditRow(methodColorHex(m), methodLabel(m), null) { editingMethod = m }
        }

        SectionTitle("Monthly budgets")
        Store.categories.toList().forEach { c ->
            val limit = Store.budgets[c.name]
            EditRow(
                c.color, "${c.emoji}  ${c.name}",
                limit?.let { "Limit ${money(it)} / month" } ?: "No budget set",
            ) { editingBudget = c.name }
        }

        SectionTitle("Cards")
        if (cards.isEmpty()) {
            Text("Card payments will appear here once they're detected.", color = TextDim, style = MaterialTheme.typography.bodySmall)
        }
        cards.forEach { s ->
            EditRow(cardColorHex(s), cardName(s), "•••• $s") { editingCard = s }
        }

        SectionTitle("App")
        EditRow(
            "#7C9CFF", "🔄  Updates",
            if (UpdateCenter.updateAvailable) "New version available" else "Installed v${UpdateCenter.installed}",
        ) { onUpdates() }
    }

    editingCat?.let { c ->
        CategoryEditor(
            initial = c,
            canDelete = Store.categories.size > 1,
            onDismiss = { editingCat = null },
            onSave = { name, color, emoji ->
                scope.launch {
                    if (name != c.name) {
                        settings.saveCategory(CustomCategory(name, color, emoji))
                        dao.reassignCategory(c.name, name)
                        settings.deleteCategory(c.name)
                    } else {
                        settings.saveCategory(CustomCategory(name, color, emoji))
                    }
                    editingCat = null
                    refreshWidget()
                }
            },
            onDelete = {
                scope.launch {
                    val fallback = Store.categories.firstOrNull { it.name == "Miscellaneous" && it.name != c.name }
                        ?: Store.categories.firstOrNull { it.name != c.name } ?: return@launch
                    dao.reassignCategory(c.name, fallback.name)
                    settings.deleteCategory(c.name)
                    editingCat = null
                    refreshWidget()
                }
            },
        )
    }

    if (addingCat) {
        CategoryEditor(
            initial = null,
            canDelete = false,
            onDismiss = { addingCat = false },
            onSave = { name, color, emoji ->
                scope.launch {
                    settings.saveCategory(CustomCategory(name, color, emoji))
                    addingCat = false
                    refreshWidget()
                }
            },
            onDelete = {},
        )
    }

    editingMethod?.let { m ->
        ColorEditor(
            title = methodLabel(m), showName = false, initialName = "",
            initialColor = methodColorHex(m),
            onDismiss = { editingMethod = null },
        ) { _, color ->
            scope.launch {
                settings.saveSetting(AppSetting("method:$m", color))
                editingMethod = null
                refreshWidget()
            }
        }
    }

    editingBudget?.let { name ->
        BudgetDialog(
            category = name,
            current = Store.budgets[name],
            onDismiss = { editingBudget = null },
            onSave = { limit ->
                scope.launch {
                    if (limit == null) settings.deleteSetting(BUDGET_KEY + name)
                    else settings.saveSetting(AppSetting(BUDGET_KEY + name, limit.toString()))
                    editingBudget = null
                    refreshWidget()
                }
            },
        )
    }

    editingCard?.let { s ->
        ColorEditor(
            title = "Card •••• $s", showName = true, initialName = cardName(s),
            initialColor = cardColorHex(s),
            onDismiss = { editingCard = null },
        ) { name, color ->
            scope.launch {
                settings.saveCard(CardAlias(s, name.ifBlank { "Card $s" }, color))
                editingCard = null
                refreshWidget()
            }
        }
    }
}

@Composable
private fun CaptureSources(settings: SettingsDao) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs by settings.prefs().collectAsState(emptyList())
    fun flag(key: String, default: Boolean) = prefs.firstOrNull { it.key == key }?.value?.let { it == "1" } ?: default
    val smsOn = flag(Sources.SMS, true)
    val emailOn = flag(Sources.EMAIL, false)
    val lastResult = prefs.firstOrNull { it.key == Sources.EMAIL_LAST_RESULT }?.value
    val client = remember {
        GoogleSignIn.getClient(
            ctx,
            GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                .requestEmail()
                .requestScopes(Scope(EmailSync.SCOPE))
                .build(),
        )
    }
    var account by remember { mutableStateOf(GoogleSignIn.getLastSignedInAccount(ctx)?.email) }
    var error by remember { mutableStateOf<String?>(null) }
    var syncing by remember { mutableStateOf(false) }

    fun syncNow() {
        scope.launch {
            syncing = true
            withContext(Dispatchers.IO) { EmailSync.sync(ctx) }
            syncing = false
        }
    }

    val signIn = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        try {
            val acct = GoogleSignIn.getSignedInAccountFromIntent(res.data).getResult(ApiException::class.java)
            account = acct.email
            error = null
            scope.launch {
                settings.saveSetting(AppSetting(Sources.EMAIL, "1"))
                EmailSync.schedule(ctx)
                syncNow()
            }
        } catch (e: ApiException) {
            error = "Sign-in failed (code ${e.statusCode})"
        }
    }

    SectionTitle("Capture sources")
    SourceRow(
        title = "SMS alerts",
        subtitle = "Bank debit texts received on this phone",
        checked = smsOn,
    ) { on -> scope.launch { settings.saveSetting(AppSetting(Sources.SMS, if (on) "1" else "0")) } }
    SourceRow(
        title = "Email alerts (Gmail)",
        subtitle = account ?: "Not connected",
        checked = emailOn && account != null,
    ) { on ->
        if (on && account == null) {
            signIn.launch(client.signInIntent)
        } else {
            scope.launch {
                settings.saveSetting(AppSetting(Sources.EMAIL, if (on) "1" else "0"))
                if (on) EmailSync.schedule(ctx) else EmailSync.cancel(ctx)
            }
        }
    }

    if (account == null) {
        // Gmail access is in Google testing mode, so the developer must add each Gmail as a test user before it can sign in.
        Text(
            "Email capture is in testing. Contact Aayush to add your Gmail before signing in.",
            color = TextDim, style = MaterialTheme.typography.bodySmall,
        )
        OutlinedButton(onClick = { signIn.launch(client.signInIntent) }, modifier = Modifier.fillMaxWidth()) {
            Text("Sign in with Google")
        }
    } else {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(onClick = { syncNow() }, enabled = !syncing, modifier = Modifier.weight(1f)) {
                Text(if (syncing) "Syncing…" else "Sync now")
            }
            OutlinedButton(
                onClick = {
                    scope.launch {
                        client.signOut()
                        settings.saveSetting(AppSetting(Sources.EMAIL, "0"))
                        EmailSync.cancel(ctx)
                        account = null
                    }
                },
                modifier = Modifier.weight(1f),
            ) { Text("Sign out") }
        }
    }
    lastResult?.let { Text("Last email sync: $it", color = TextDim, style = MaterialTheme.typography.bodySmall) }
    error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
}

@Composable
private fun SourceRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextDim, style = MaterialTheme.typography.bodySmall)
        }
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, color = TextDim, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 8.dp))
}

@Composable
private fun EditRow(color: String, title: String, subtitle: String?, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(Panel)
            .clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(22.dp).clip(CircleShape).background(hex(color)))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.Medium)
            subtitle?.let { Text(it, color = TextDim, style = MaterialTheme.typography.bodySmall) }
        }
        Text("Edit ›", color = TextDim)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryEditor(
    initial: CustomCategory?,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String, String) -> Unit,
    onDelete: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var color by remember { mutableStateOf(initial?.color ?: PALETTE.first()) }
    var emoji by remember { mutableStateOf(initial?.emoji ?: EMOJI_CHOICES.first()) }
    var typedEmoji by remember { mutableStateOf("") }
    val trimmed = name.trim()
    val duplicate = trimmed.isNotEmpty() && trimmed != initial?.name && Store.categories.any { it.name == trimmed }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(if (initial == null) "New category" else "Edit category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                OutlinedTextField(
                    name, { name = it }, Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Name") }, isError = duplicate,
                    supportingText = { if (duplicate) Text("A category with this name already exists") },
                )
                Text("Icon", color = TextDim, style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    EMOJI_CHOICES.forEach { e ->
                        Box(
                            Modifier.size(42.dp).clip(CircleShape)
                                .background(if (emoji == e) hex(color).copy(alpha = 0.35f) else Panel2)
                                .clickable { emoji = e },
                            contentAlignment = Alignment.Center,
                        ) { Text(e, fontSize = 20.sp) }
                    }
                }
                OutlinedTextField(
                    typedEmoji,
                    { s -> typedEmoji = s.trim().take(8); if (typedEmoji.isNotEmpty()) emoji = typedEmoji },
                    Modifier.fillMaxWidth(), singleLine = true,
                    label = { Text("Or type any emoji") },
                )
                Text("Colour", color = TextDim, style = MaterialTheme.typography.labelLarge)
                ColorSwatches(color) { color = it }
            }
        },
        confirmButton = {
            Button(onClick = { onSave(trimmed, color, emoji) }, enabled = trimmed.isNotEmpty() && !duplicate) { Text("Save") }
        },
        dismissButton = {
            Row {
                if (initial != null) TextButton(onClick = onDelete, enabled = canDelete) {
                    Text("Delete", color = if (canDelete) Danger else TextDim)
                }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ColorEditor(
    title: String,
    showName: Boolean,
    initialName: String,
    initialColor: String,
    onDismiss: () -> Unit,
    onSave: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var color by remember { mutableStateOf(initialColor) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Panel,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                if (showName) OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Name") })
                ColorSwatches(color) { color = it }
            }
        },
        confirmButton = { Button(onClick = { onSave(name.trim(), color) }) { Text("Save") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
