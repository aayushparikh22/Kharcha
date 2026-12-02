package com.spendcalci

import android.content.Context
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.android.gms.auth.GoogleAuthException
import com.google.android.gms.auth.GoogleAuthUtil
import com.google.android.gms.auth.UserRecoverableAuthException
import com.google.android.gms.auth.api.signin.GoogleSignIn
import org.json.JSONObject
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.util.Base64
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking

/** Capture switches. Stored in app_setting as "1" (on) or "0" (off). */
object Sources {
    const val SMS = "src:sms"
    const val EMAIL = "src:email"
    const val EMAIL_LAST_SYNC = "email:lastSync"
    const val EMAIL_LAST_RESULT = "email:lastResult"

    suspend fun isOn(settings: SettingsDao, key: String, default: Boolean): Boolean {
        val v = settings.prefsNow().firstOrNull { it.key == key }?.value ?: return default
        return v == "1"
    }
}

/** Reads bank alert emails from Gmail (read-only) and stores them through the same hash key as SMS. */
object EmailSync {
    const val SCOPE = "https://www.googleapis.com/auth/gmail.readonly"
    /** OAuth client ID from Google Cloud. Public identifier, not a secret. */
    const val CLIENT_ID = "450695975583-4kq0ohiudvavdc8ufhs0rer8enqeg8vh.apps.googleusercontent.com"
    private const val WORK_NAME = "email-sync"

    /** Exact sender addresses. Only these are read; HDFC is confirmed, the others need checking against real alerts. */
    val SENDERS = listOf(
        "alerts@hdfcbank.bank.in",
        "alerts@axisbank.com",
        "alerts@sbi.co.in",
        "alerts@icicibank.com",
        "alerts@kotak.com",
        "alerts@idfcfirstbank.com",
        "alerts@yesbank.in",
        "alerts@pnb.co.in",
        "alerts@canarabank.com",
    )

    private val angleAddress = Regex("""<([^>]+)>""")
    private val tags = Regex("<[^>]+>")
    private val lock = Any()

    class QuotaException(msg: String) : IOException(msg)

    fun isAllowedFrom(header: String?): Boolean {
        val raw = header.orEmpty()
        val address = angleAddress.find(raw)?.groupValues?.get(1) ?: raw
        return SENDERS.any { it.equals(address.trim(), ignoreCase = true) }
    }

    fun schedule(ctx: Context) {
        val req = PeriodicWorkRequestBuilder<EmailSyncWorker>(15, TimeUnit.MINUTES)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(ctx).enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.UPDATE, req)
    }

    fun cancel(ctx: Context) {
        WorkManager.getInstance(ctx).cancelUniqueWork(WORK_NAME)
    }

    /** Returns a short human-readable result. Runs one at a time so overlapping triggers can't multiply Gmail requests. */
    fun sync(ctx: Context): String = synchronized(lock) {
        val account = GoogleSignIn.getLastSignedInAccount(ctx)?.account
        val result = if (account?.name == null) {
            "Not signed in"
        } else {
            try {
                val (checked, added) = runSync(ctx, account.name!!)
                "Synced: $added new of $checked mails"
            } catch (e: QuotaException) {
                "Gmail limit reached: ${e.message}"
            } catch (e: UserRecoverableAuthException) {
                "Re-approve Gmail access (sign out and in)"
            } catch (e: GoogleAuthException) {
                "Auth error: ${e.message}"
            } catch (e: IOException) {
                "Network error: ${e.message}"
            } catch (e: Exception) {
                "Error: ${e.message}"
            }
        }
        saveResult(ctx, result)
        result
    }

    private fun saveResult(ctx: Context, text: String) = runBlocking {
        AppDb.get(ctx).settings().saveSetting(AppSetting(Sources.EMAIL_LAST_RESULT, text))
    }

    /** Advances the sync checkpoint only after every page was read, so a failed run never skips emails. */
    private fun runSync(ctx: Context, accountName: String): Pair<Int, Int> {
        val settings = AppDb.get(ctx).settings()
        val lastSync = runBlocking {
            settings.prefsNow().firstOrNull { it.key == Sources.EMAIL_LAST_SYNC }?.value?.toLongOrNull()
        }
        // First sign-in starts from now: older bank mails are not imported, only new payments are captured.
        if (lastSync == null) {
            runBlocking { settings.saveSetting(AppSetting(Sources.EMAIL_LAST_SYNC, System.currentTimeMillis().toString())) }
            return Pair(0, 0)
        }
        val token = GoogleAuthUtil.getToken(ctx, android.accounts.Account(accountName, "com.google"), "oauth2:$SCOPE")
        val sinceSec = (lastSync / 1000) - 86_400
        val q = "(" + SENDERS.joinToString(" OR ") { "from:$it" } + ") after:$sinceSec"

        var inserted = 0
        var seen = 0
        var pageToken: String? = null
        do {
            val url = "https://gmail.googleapis.com/gmail/v1/users/me/messages?maxResults=100&q=" +
                URLEncoder.encode(q, "UTF-8") + (pageToken?.let { "&pageToken=$it" } ?: "")
            val page = try {
                getJson(url, token)
            } catch (e: QuotaException) {
                throw QuotaException("after $seen mails (page ${pageToken?.take(6) ?: "first"})")
            }
            val messages = page.optJSONArray("messages")
            for (i in 0 until (messages?.length() ?: 0)) {
                val id = messages!!.getJSONObject(i).getString("id")
                seen++
                Thread.sleep(150)
                val msg = try {
                    getJson("https://gmail.googleapis.com/gmail/v1/users/me/messages/$id?format=full", token)
                } catch (e: QuotaException) {
                    throw QuotaException("after $seen mails, $inserted new")
                }
                if (ingest(ctx, msg)) inserted++
            }
            pageToken = page.optString("nextPageToken").takeIf { it.isNotEmpty() }
        } while (pageToken != null)

        runBlocking {
            settings.saveSetting(AppSetting(Sources.EMAIL_LAST_SYNC, System.currentTimeMillis().toString()))
        }
        return Pair(seen, inserted)
    }

    /** Parses one Gmail message and saves it. Returns true only if a new row was inserted. */
    private fun ingest(ctx: Context, msg: JSONObject): Boolean {
        val payload = msg.optJSONObject("payload") ?: return false
        val from = header(payload, "From")
        if (!isAllowedFrom(from)) return false
        val receivedAt = msg.optString("internalDate").toLongOrNull() ?: return false
        val body = textBody(payload) ?: return false
        val parsed = SmsParser.parseEmail(body, receivedAt) ?: return false

        val dao = AppDb.get(ctx).dao()
        val id = runBlocking {
            dao.insert(
                Txn(
                    hash = parsed.hash, amount = parsed.amount, merchant = parsed.merchant,
                    source = parsed.source, account = parsed.account, timestamp = parsed.timestamp,
                    category = parsed.category, note = parsed.note,
                )
            )
        }
        if (id <= 0) return false
        SpendWidget.refresh(ctx)
        val recent = System.currentTimeMillis() - parsed.timestamp < 2 * 60 * 60 * 1000
        if (parsed.category == null && recent) SmsReceiver.prompt(ctx, id, parsed)
        return true
    }

    private fun header(payload: JSONObject, name: String): String? {
        val headers = payload.optJSONArray("headers") ?: return null
        for (i in 0 until headers.length()) {
            val h = headers.getJSONObject(i)
            if (h.optString("name").equals(name, ignoreCase = true)) return h.optString("value")
        }
        return null
    }

    private fun textBody(part: JSONObject): String? =
        findPart(part, "text/plain") ?: findPart(part, "text/html")?.let { html ->
            html.replace(tags, " ").replace("&nbsp;", " ").replace(Regex("\\s+"), " ").trim()
        }

    private fun findPart(part: JSONObject, mime: String): String? {
        if (part.optString("mimeType") == mime) {
            val data = part.optJSONObject("body")?.optString("data").orEmpty()
            if (data.isNotEmpty()) return String(Base64.getUrlDecoder().decode(data), Charsets.UTF_8)
        }
        val parts = part.optJSONArray("parts") ?: return null
        for (i in 0 until parts.length()) findPart(parts.getJSONObject(i), mime)?.let { return it }
        return null
    }

    private fun getJson(url: String, token: String): JSONObject {
        val c = URL(url).openConnection() as HttpURLConnection
        c.setRequestProperty("Authorization", "Bearer $token")
        c.connectTimeout = 15_000
        c.readTimeout = 20_000
        try {
            val code = c.responseCode
            if (code !in 200..299) {
                val detail = (c.errorStream ?: c.inputStream).bufferedReader().use { it.readText() }
                if (code == 429 || detail.contains("Quota exceeded", ignoreCase = true)) throw QuotaException("Gmail quota")
                throw IOException("Gmail HTTP $code: ${detail.take(200)}")
            }
            return JSONObject(c.inputStream.bufferedReader().use { it.readText() })
        } finally {
            c.disconnect()
        }
    }
}
