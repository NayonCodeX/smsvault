package com.nayoncodex.smsvault

import android.Manifest
import android.content.ContentValues
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.Telephony
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * SMSVault — backs up, searches and exports the phone owner's own SMS
 * messages (inbox + sent) through the official Android SMS provider.
 * Read-only: it never sends, deletes or intercepts anything, and it has
 * no internet permission, so backups stay on the phone until exported.
 */
class MainActivity : AppCompatActivity() {

    data class Sms(
        val address: String,
        val body: String,
        val date: Long,
        val type: Int // 1 = inbox, 2 = sent
    )

    private val allMessages = mutableListOf<Sms>()
    private val shownMessages = mutableListOf<Sms>()
    private lateinit var listAdapter: ArrayAdapter<String>
    private lateinit var statsView: TextView
    private lateinit var emptyView: TextView

    private val dateFmt = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.ENGLISH)
    private val fileFmt = SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ENGLISH)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        buildUi()
        if (hasSmsPermission()) {
            loadMessages()
        } else {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.READ_SMS), REQ_SMS
            )
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == REQ_SMS) {
            if (grantResults.isNotEmpty() &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED
            ) {
                loadMessages()
            } else {
                statsView.text = "SMS permission দরকার — Settings থেকে Allow করো।"
                emptyView.visibility = View.VISIBLE
                emptyView.text = "Permission ছাড়া তোমার SMS পড়া যাবে না।"
            }
        }
    }

    private fun hasSmsPermission(): Boolean =
        ContextCompat.checkSelfPermission(
            this, Manifest.permission.READ_SMS
        ) == PackageManager.PERMISSION_GRANTED

    // ------------------------------------------------------------- UI

    private fun dp(v: Int): Int = (v * resources.displayMetrics.density).toInt()

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#0B0B18"))
            setPadding(dp(16), dp(20), dp(16), dp(12))
        }

        val title = TextView(this).apply {
            text = "SMSVault"
            textSize = 30f
            setTextColor(Color.parseColor("#4DD0E1"))
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        root.addView(title)

        val subtitle = TextView(this).apply {
            text = "তোমার নিজের SMS ব্যাকআপ · সার্চ · এক্সপোর্ট"
            textSize = 14f
            setTextColor(Color.parseColor("#9E9EB8"))
            setPadding(0, dp(2), 0, dp(10))
        }
        root.addView(subtitle)

        statsView = TextView(this).apply {
            text = "লোড হচ্ছে…"
            textSize = 15f
            setTextColor(Color.WHITE)
            setPadding(0, 0, 0, dp(10))
        }
        root.addView(statsView)

        val search = EditText(this).apply {
            hint = "খুঁজো — নাম্বার বা লেখা দিয়ে"
            setHintTextColor(Color.parseColor("#6E6E8C"))
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#17172E"))
            setPadding(dp(12), dp(10), dp(12), dp(10))
            addTextChangedListener(object : TextWatcher {
                override fun afterTextChanged(s: Editable?) = applyFilter(s?.toString() ?: "")
                override fun beforeTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
                override fun onTextChanged(s: CharSequence?, a: Int, b: Int, c: Int) {}
            })
        }
        root.addView(search, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })

        val backupBtn = Button(this).apply {
            text = "⬇  এখনই ব্যাকআপ করো (Downloads-এ সেভ হবে)"
            textSize = 16f
            setTextColor(Color.parseColor("#0B0B18"))
            setBackgroundColor(Color.parseColor("#4DD0E1"))
            setOnClickListener { backupNow() }
        }
        root.addView(backupBtn, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT
        ).apply { bottomMargin = dp(10) })

        emptyView = TextView(this).apply {
            text = "কোনো SMS পাওয়া যায়নি।"
            textSize = 15f
            setTextColor(Color.parseColor("#9E9EB8"))
            gravity = Gravity.CENTER
            visibility = View.GONE
            setPadding(0, dp(24), 0, dp(24))
        }
        root.addView(emptyView)

        listAdapter = ArrayAdapter(this, android.R.layout.simple_list_item_1, mutableListOf())
        val list = ListView(this).apply {
            adapter = listAdapter
            divider = null
            setBackgroundColor(Color.TRANSPARENT)
        }
        root.addView(list, LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f
        ))

        val credit = TextView(this).apply {
            text = "Made by Nayon Ahamed (NayonCodeX)\n" +
                "github.com/NayonCodeX · facebook.com/profile.php?id=100090252753097"
            textSize = 12f
            setTextColor(Color.parseColor("#6E6E8C"))
            gravity = Gravity.CENTER
            setPadding(0, dp(10), 0, 0)
        }
        root.addView(credit)

        setContentView(root)
    }

    // ------------------------------------------------------------- data

    private fun loadMessages() {
        allMessages.clear()
        val uri: Uri = Telephony.Sms.CONTENT_URI
        val projection = arrayOf(
            Telephony.Sms.ADDRESS, Telephony.Sms.BODY,
            Telephony.Sms.DATE, Telephony.Sms.TYPE
        )
        try {
            contentResolver.query(uri, projection, null, null,
                Telephony.Sms.DATE + " DESC")?.use { cursor ->
                val iAddr = cursor.getColumnIndex(Telephony.Sms.ADDRESS)
                val iBody = cursor.getColumnIndex(Telephony.Sms.BODY)
                val iDate = cursor.getColumnIndex(Telephony.Sms.DATE)
                val iType = cursor.getColumnIndex(Telephony.Sms.TYPE)
                while (cursor.moveToNext()) {
                    allMessages.add(
                        Sms(
                            address = cursor.getString(iAddr) ?: "Unknown",
                            body = cursor.getString(iBody) ?: "",
                            date = cursor.getLong(iDate),
                            type = cursor.getInt(iType)
                        )
                    )
                }
            }
        } catch (e: SecurityException) {
            statsView.text = "SMS permission পাওয়া যায়নি।"
        }
        applyFilter("")
        updateStats()
    }

    private fun applyFilter(query: String) {
        val q = query.trim().lowercase(Locale.ROOT)
        shownMessages.clear()
        shownMessages.addAll(
            if (q.isEmpty()) allMessages
            else allMessages.filter {
                it.address.lowercase(Locale.ROOT).contains(q) ||
                    it.body.lowercase(Locale.ROOT).contains(q)
            }
        )
        val rows = shownMessages.map { sms ->
            val arrow = if (sms.type == Telephony.Sms.MESSAGE_TYPE_SENT) "➤" else "⬇"
            "$arrow ${sms.address} · ${dateFmt.format(Date(sms.date))}\n${sms.body}"
        }
        listAdapter.clear()
        listAdapter.addAll(rows)
        listAdapter.notifyDataSetChanged()
        emptyView.visibility = if (shownMessages.isEmpty()) View.VISIBLE else View.GONE
        if (shownMessages.isEmpty() && allMessages.isNotEmpty()) {
            emptyView.text = "খোঁজে কিছু পাওয়া যায়নি।"
        }
    }

    private fun updateStats() {
        val prefs = getSharedPreferences("smsvault", MODE_PRIVATE)
        val last = prefs.getLong("last_backup", 0L)
        val lastText = if (last == 0L) "এখনো ব্যাকআপ হয়নি"
        else "শেষ ব্যাকআপ: " + dateFmt.format(Date(last))
        statsView.text = "মোট ${allMessages.size} টি SMS · $lastText"
    }

    // ------------------------------------------------------------- backup

    private fun backupNow() {
        if (!hasSmsPermission()) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.READ_SMS), REQ_SMS
            )
            return
        }
        if (allMessages.isEmpty()) loadMessages()
        if (allMessages.isEmpty()) {
            Toast.makeText(this, "ব্যাকআপ করার মতো SMS নেই।", Toast.LENGTH_LONG).show()
            return
        }

        val arr = JSONArray()
        for (sms in allMessages) {
            arr.put(JSONObject().apply {
                put("address", sms.address)
                put("body", sms.body)
                put("date", sms.date)
                put("type", if (sms.type == Telephony.Sms.MESSAGE_TYPE_SENT) "sent" else "inbox")
            })
        }
        val payload = JSONObject().apply {
            put("app", "SMSVault")
            put("version", "1.0.0")
            put("exported_at", System.currentTimeMillis())
            put("count", allMessages.size)
            put("messages", arr)
        }.toString(2)

        val fileName = "smsvault-backup-" + fileFmt.format(Date()) + ".json"

        // 1) private copy inside the app
        try {
            File(filesDir, fileName).writeText(payload)
        } catch (e: Exception) {
            // non-fatal; the Downloads copy below is the one the user keeps
        }

        // 2) user-visible copy in Downloads/SMSVault via MediaStore (no extra permission)
        var savedToDownloads = false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/json")
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/SMSVault"
                    )
                }
                val itemUri = contentResolver.insert(
                    MediaStore.Downloads.EXTERNAL_CONTENT_URI, values
                )
                if (itemUri != null) {
                    contentResolver.openOutputStream(itemUri)?.use { out ->
                        out.write(payload.toByteArray(Charsets.UTF_8))
                    }
                    savedToDownloads = true
                }
            } catch (e: Exception) {
                savedToDownloads = false
            }
        }

        getSharedPreferences("smsvault", MODE_PRIVATE)
            .edit().putLong("last_backup", System.currentTimeMillis()).apply()
        updateStats()

        val msg = if (savedToDownloads)
            "✅ ${allMessages.size} টি SMS ব্যাকআপ হয়েছে!\nDownloads/SMSVault/$fileName"
        else
            "✅ ${allMessages.size} টি SMS অ্যাপের ভিতরে ব্যাকআপ হয়েছে।"
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show()
    }

    companion object {
        private const val REQ_SMS = 1001
    }
}
