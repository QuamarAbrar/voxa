package app.voxa.prototype

import android.app.Activity
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.provider.ContactsContract
import android.telephony.SmsManager
import androidx.core.content.ContextCompat
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

/** Direct SMS. Only [AgentRunner] calls it, after the user pressed "Yes, do it" for that message. */
object Sender {
    /** true = Android reported every part sent, false = a part failed, null = no answer in 30s. */
    suspend fun sms(context: Context, number: String, body: String): Boolean? = withTimeoutOrNull(30_000) {
        suspendCancellableCoroutine { cont ->
            val sms = if (Build.VERSION.SDK_INT >= 31) context.getSystemService(SmsManager::class.java) else @Suppress("DEPRECATION") SmsManager.getDefault()
            val parts = sms.divideMessage(body)
            val action = "app.voxa.prototype.SMS_SENT.${System.nanoTime()}"
            var remaining = parts.size
            var allOk = true
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) {
                    if (resultCode != Activity.RESULT_OK) allOk = false
                    if (--remaining == 0) { runCatching { context.unregisterReceiver(this) }; if (cont.isActive) cont.resume(allOk) }
                }
            }
            ContextCompat.registerReceiver(context, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
            cont.invokeOnCancellation { runCatching { context.unregisterReceiver(receiver) } }
            val sent = ArrayList(parts.indices.map { PendingIntent.getBroadcast(context, it, Intent(action).setPackage(context.packageName), PendingIntent.FLAG_IMMUTABLE) })
            sms.sendMultipartTextMessage(number, null, parts, sent, null)
        }
    }
}

/** Resolves "Sam", "+1 555…" or "a@b.com" to one address. Name lookups need READ_CONTACTS. */
object Contacts {
    data class Match(val label: String, val value: String)

    fun phone(context: Context, to: String): Match? {
        val digits = to.filter { it.isDigit() || it == '+' }
        if (digits.count(Char::isDigit) >= 3 && to.none { it.isLetter() }) return Match(to.trim(), digits)
        return lookup(context, to, ContactsContract.CommonDataKinds.Phone.CONTENT_FILTER_URI, ContactsContract.CommonDataKinds.Phone.NUMBER)
    }

    fun email(context: Context, to: String): Match? {
        if (Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$").matches(to.trim())) return Match(to.trim(), to.trim())
        return lookup(context, to, ContactsContract.CommonDataKinds.Email.CONTENT_FILTER_URI, ContactsContract.CommonDataKinds.Email.ADDRESS)
    }

    private fun lookup(context: Context, name: String, base: android.net.Uri, column: String): Match? = runCatching {
        context.contentResolver.query(android.net.Uri.withAppendedPath(base, android.net.Uri.encode(name.trim())),
            arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY, column), null, null, null)?.use { c ->
            if (c.moveToFirst()) Match("${c.getString(0)} (${c.getString(1)})", c.getString(1)) else null
        }
    }.getOrNull()
}
