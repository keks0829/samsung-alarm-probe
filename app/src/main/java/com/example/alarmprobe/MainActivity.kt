package com.example.alarmprobe

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

class MainActivity : AppCompatActivity() {

    private lateinit var tvReport: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        tvReport = findViewById(R.id.tvReport)
        val btnRun = findViewById<Button>(R.id.btnRunProbe)
        val btnCopy = findViewById<Button>(R.id.btnCopyLog)

        btnRun.setOnClickListener { runProbe() }
        btnCopy.setOnClickListener {
            val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            cm.setPrimaryClip(ClipData.newPlainText("alarm_probe", tvReport.text))
            Toast.makeText(this, "Скопировано", Toast.LENGTH_SHORT).show()
        }

        runProbe()
    }

    private fun runProbe() {
        val sb = StringBuilder()
        val permName = "com.sec.android.app.clockpackage.permission.READ_ALARM"

        val permStatus = checkSelfPermission(permName)
        sb.appendLine("=== PERMISSION ===")
        sb.appendLine("READ_ALARM granted: ${permStatus == PackageManager.PERMISSION_GRANTED} ($permStatus)")

        val pkgInfo = try {
            if (Build.VERSION.SDK_INT >= 33) {
                packageManager.getPackageInfo(
                    "com.sec.android.app.clockpackage",
                    PackageManager.PackageInfoFlags.of(0)
                )
            } else {
                @Suppress("DEPRECATION")
                packageManager.getPackageInfo("com.sec.android.app.clockpackage", 0)
            }
        } catch (_: Exception) {
            null
        }
        sb.appendLine("clockpackage installed: ${pkgInfo != null} (v=${pkgInfo?.versionName ?: "n/a"})")
        sb.appendLine()

        sb.appendLine("=== CONTENT PROVIDERS ===")
        val candidates = listOf(
            "content://com.sec.android.app.clockpackage/alarm",
            "content://com.sec.android.app.clockpackage.alarm/alarm",
            "content://com.samsung.sec.android.clockpackage/alarm",
            "content://com.sec.android.app.clockpackage/alert",
            "content://com.sec.android.app.clockpackage.provider/alarm"
        )

        for (rawUri in candidates) {
            val uri = Uri.parse(rawUri)
            val providerInfo = packageManager.resolveContentProvider(uri.authority ?: "", 0)
            sb.appendLine("URI: $rawUri")
            sb.appendLine(
                "  provider: ${providerInfo?.name ?: "NOT_FOUND"}, " +
                    "exported=${providerInfo?.exported}, " +
                    "readPerm=${providerInfo?.readPermission}"
            )
            try {
                contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    sb.appendLine("  QUERY OK: rows=${cursor.count}, cols=${cursor.columnNames.joinToString()}")
                    val limit = minOf(cursor.count, 3)
                    var idx = 0
                    while (cursor.moveToNext() && idx < limit) {
                        val row = (0 until cursor.columnCount).joinToString("; ") { c ->
                            "${cursor.getColumnName(c)}=${cursor.getString(c)}"
                        }
                        sb.appendLine("    row[$idx]: $row")
                        idx++
                    }
                } ?: sb.appendLine("  QUERY NULL cursor")
            } catch (e: SecurityException) {
                sb.appendLine("  SecurityException: ${e.message}")
            } catch (e: Exception) {
                sb.appendLine("  ${e.javaClass.simpleName}: ${e.message}")
            }
        }

        tvReport.text = sb.toString()
    }
}
