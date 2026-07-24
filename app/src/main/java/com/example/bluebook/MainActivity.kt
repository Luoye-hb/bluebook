package com.example.bluebook

import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.webkit.JavascriptInterface
import android.webkit.JsResult
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.FileProvider
import org.json.JSONArray
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val uris = WebChromeClient.FileChooserParams.parseResult(result.resultCode, result.data)
        filePathCallback?.onReceiveValue(uris)
        filePathCallback = null
    }

    private class ExportBridge(private val activity: MainActivity) {
        @JavascriptInterface
        fun shareExcel(jsonData: String) {
            try {
                val rows = JSONArray(jsonData)
                val dateStr = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(Date())
                val file = File(activity.cacheDir, "蓝鲸记账_$dateStr.xlsx")
                createXlsx(rows, file)
                val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                Handler(Looper.getMainLooper()).post {
                    activity.startActivity(Intent.createChooser(intent, "分享记账数据"))
                }
            } catch (_: Exception) {
            }
        }

        @JavascriptInterface
        fun shareBackupJson(fileName: String, jsonData: String) {
            try {
                val safeName = fileName
                    .replace(Regex("""[\\/:*?"<>|]"""), "_")
                    .ifBlank { "bluebook_backup.json" }
                val file = File(activity.cacheDir, safeName)
                file.writeText(jsonData, Charsets.UTF_8)
                val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                Handler(Looper.getMainLooper()).post {
                    activity.startActivity(Intent.createChooser(intent, "分享备份文件"))
                }
            } catch (_: Exception) {
            }
        }

        private fun createXlsx(rows: JSONArray, file: File) {
            java.util.zip.ZipOutputStream(file.outputStream()).use { zip ->
                zip.putNextEntry(java.util.zip.ZipEntry("[Content_Types].xml"))
                zip.write(CT)
                zip.putNextEntry(java.util.zip.ZipEntry("_rels/.rels"))
                zip.write(RELS_ROOT)
                zip.putNextEntry(java.util.zip.ZipEntry("xl/workbook.xml"))
                zip.write(WB)
                zip.putNextEntry(java.util.zip.ZipEntry("xl/_rels/workbook.xml.rels"))
                zip.write(RELS_WB)
                zip.putNextEntry(java.util.zip.ZipEntry("xl/worksheets/sheet1.xml"))
                zip.write(buildSheet(rows))
                zip.putNextEntry(java.util.zip.ZipEntry("xl/styles.xml"))
                zip.write(STYLES)
            }
        }

        private fun buildSheet(rows: JSONArray): ByteArray {
            val sb = StringBuilder()
            var totalIncome = 0.0
            var totalExpense = 0.0
            val incomeByCat = mutableMapOf<String, Double>()
            val expenseByCat = mutableMapOf<String, Double>()

            sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <sheetData>
    <row r="1">""")
            for ((col, h) in listOf("日期", "类型", "分类", "金额", "备注", "账户").withIndex()) {
                val ref = ('A'.code + col).toChar().toString() + "1"
                sb.append("""<c r="$ref" t="inlineStr"><is><t>${esc(h)}</t></is></c>""")
            }
            sb.append("""</row>""")

            for (i in 0 until rows.length()) {
                val obj = rows.getJSONObject(i)
                val r = i + 2
                val isIncome = obj.getString("type") == "income"
                val typeStr = if (isIncome) "收入" else "支出"
                val styleId = if (isIncome) 2 else 1
                val date = obj.optString("date", "")
                val cat = obj.optString("category", "")
                val amount = obj.optDouble("amount", 0.0)
                val note = obj.optString("note", "")
                val account = obj.optString("account", "其他")

                if (isIncome) {
                    totalIncome += amount
                    incomeByCat[cat] = (incomeByCat[cat] ?: 0.0) + amount
                } else {
                    totalExpense += amount
                    expenseByCat[cat] = (expenseByCat[cat] ?: 0.0) + amount
                }

                sb.append("""<row r="$r">""")
                sb.append("""<c r="A$r" t="inlineStr"><is><t>${esc(date)}</t></is></c>""")
                sb.append("""<c r="B$r" t="inlineStr" s="$styleId"><is><t>${esc(typeStr)}</t></is></c>""")
                sb.append("""<c r="C$r" t="inlineStr"><is><t>${esc(cat)}</t></is></c>""")
                sb.append("""<c r="D$r" s="$styleId"><v>$amount</v></c>""")
                sb.append("""<c r="E$r" t="inlineStr"><is><t>${esc(note)}</t></is></c>""")
                sb.append("""<c r="F$r" t="inlineStr"><is><t>${esc(account)}</t></is></c>""")
                sb.append("""</row>""")
            }

            val balance = totalIncome - totalExpense
            var rowNum = rows.length() + 2

            // blank separator row
            sb.append("""<row r="$rowNum"></row>"""); rowNum++

            // summary section
            sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr" s="3"><is><t>${esc("【汇总】")}</t></is></c></row>"""); rowNum++
            sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr"><is><t>${esc("总收入")}</t></is></c><c r="B$rowNum" s="2"><v>$totalIncome</v></c></row>"""); rowNum++
            sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr"><is><t>${esc("总支出")}</t></is></c><c r="B$rowNum" s="1"><v>$totalExpense</v></c></row>"""); rowNum++
            sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr"><is><t>${esc("结余")}</t></is></c><c r="B$rowNum" s="${if (balance >= 0) 2 else 1}"><v>$balance</v></c></row>"""); rowNum++

            // blank row
            sb.append("""<row r="$rowNum"></row>"""); rowNum++

            // expense analysis
            sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr" s="3"><is><t>${esc("【支出分析】")}</t></is></c></row>"""); rowNum++
            if (expenseByCat.isNotEmpty()) {
                sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr"><is><t>${esc("分类")}</t></is></c><c r="B$rowNum" t="inlineStr"><is><t>${esc("金额")}</t></is></c><c r="C$rowNum" t="inlineStr"><is><t>${esc("占比")}</t></is></c></row>"""); rowNum++
                expenseByCat.entries.sortedByDescending { it.value }.forEach { (cat, amt) ->
                    val pct = if (totalExpense > 0) String.format("%.1f%%", amt / totalExpense * 100) else "0%"
                    sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr"><is><t>${esc(cat)}</t></is></c><c r="B$rowNum" s="1"><v>$amt</v></c><c r="C$rowNum" t="inlineStr"><is><t>${esc(pct)}</t></is></c></row>"""); rowNum++
                }
            } else {
                sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr"><is><t>${esc("暂无支出数据")}</t></is></c></row>"""); rowNum++
            }

            // blank row
            sb.append("""<row r="$rowNum"></row>"""); rowNum++

            // income analysis
            sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr" s="3"><is><t>${esc("【收入分析】")}</t></is></c></row>"""); rowNum++
            if (incomeByCat.isNotEmpty()) {
                sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr"><is><t>${esc("分类")}</t></is></c><c r="B$rowNum" t="inlineStr"><is><t>${esc("金额")}</t></is></c><c r="C$rowNum" t="inlineStr"><is><t>${esc("占比")}</t></is></c></row>"""); rowNum++
                incomeByCat.entries.sortedByDescending { it.value }.forEach { (cat, amt) ->
                    val pct = if (totalIncome > 0) String.format("%.1f%%", amt / totalIncome * 100) else "0%"
                    sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr"><is><t>${esc(cat)}</t></is></c><c r="B$rowNum" s="2"><v>$amt</v></c><c r="C$rowNum" t="inlineStr"><is><t>${esc(pct)}</t></is></c></row>"""); rowNum++
                }
            } else {
                sb.append("""<row r="$rowNum"><c r="A$rowNum" t="inlineStr"><is><t>${esc("暂无收入数据")}</t></is></c></row>"""); rowNum++
            }

            sb.append("""  </sheetData>
</worksheet>""")
            return sb.toString().toByteArray()
        }

        private fun esc(s: String) = s
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")

        companion object {
            private val CT = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
  <Override PartName="/xl/styles.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.styles+xml"/>
</Types>""".toByteArray()

            private val RELS_ROOT = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>""".toByteArray()

            private val WB = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="记账数据" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>""".toByteArray()

            private val RELS_WB = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
  <Relationship Id="rId2" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" Target="styles.xml"/>
</Relationships>""".toByteArray()

            private val STYLES = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<styleSheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main">
  <fonts count="4">
    <font><sz val="11"/><name val="Microsoft YaHei"/></font>
    <font><sz val="11"/><name val="Microsoft YaHei"/><color rgb="FFE53935"/></font>
    <font><sz val="11"/><name val="Microsoft YaHei"/><color rgb="FF43A047"/></font>
    <font><sz val="13"/><name val="Microsoft YaHei"/><b/><color rgb="FF37474F"/></font>
  </fonts>
  <fills count="2">
    <fill><patternFill patternType="none"/></fill>
    <fill><patternFill patternType="gray125"/></fill>
  </fills>
  <borders count="1">
    <border><left/><right/><top/><bottom/><diagonal/></border>
  </borders>
  <cellStyleXfs count="1">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0"/>
  </cellStyleXfs>
  <cellXfs count="4">
    <xf numFmtId="0" fontId="0" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="1" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="2" fillId="0" borderId="0" xfId="0"/>
    <xf numFmtId="0" fontId="3" fillId="0" borderId="0" xfId="0"/>
  </cellXfs>
</styleSheet>""".toByteArray()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val webView = WebView(this).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = true
            settings.allowContentAccess = true
            settings.loadWithOverviewMode = true
            settings.useWideViewPort = true
            settings.builtInZoomControls = false
            settings.displayZoomControls = false
            webViewClient = WebViewClient()
            webChromeClient = object : WebChromeClient() {
                override fun onJsConfirm(
                    view: WebView?, url: String?, message: String?,
                    result: JsResult
                ): Boolean {
                    AlertDialog.Builder(this@MainActivity).apply {
                        setMessage(message)
                        setPositiveButton("确定") { _, _ -> result.confirm() }
                        setNegativeButton("取消") { _, _ -> result.cancel() }
                        setOnCancelListener { result.cancel() }
                    }.show()
                    return true
                }

                override fun onJsPrompt(
                    view: WebView?, url: String?, message: String?,
                    defaultValue: String?, result: android.webkit.JsPromptResult
                ): Boolean {
                    val input = android.widget.EditText(this@MainActivity).apply {
                        setText(defaultValue ?: "")
                    }
                    AlertDialog.Builder(this@MainActivity).apply {
                        setMessage(message)
                        setView(input)
                        setPositiveButton("确定") { _, _ -> result.confirm(input.text.toString()) }
                        setNegativeButton("取消") { _, _ -> result.cancel() }
                        setOnCancelListener { result.cancel() }
                    }.show()
                    return true
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    filePathCallback: ValueCallback<Array<Uri>>,
                    fileChooserParams: FileChooserParams
                ): Boolean {
                    this@MainActivity.filePathCallback?.onReceiveValue(null)
                    this@MainActivity.filePathCallback = filePathCallback
                    return try {
                        fileChooserLauncher.launch(fileChooserParams.createIntent())
                        true
                    } catch (_: Exception) {
                        this@MainActivity.filePathCallback = null
                        filePathCallback.onReceiveValue(null)
                        false
                    }
                }
            }
            addJavascriptInterface(ExportBridge(this@MainActivity), "AndroidExport")
            loadUrl("file:///android_asset/index.html")
        }

        setContentView(webView)
    }
}
