package com.example.data.sync

import com.example.data.model.RoadReportEntity
import com.example.util.Formatters
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class SheetSyncResult(
    val success: Boolean,
    val message: String,
    val rowNumber: Int? = null
)

class GoogleSheetsSyncService {
    private val client = OkHttpClient.Builder()
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(25, TimeUnit.SECONDS)
        .writeTimeout(25, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    suspend fun testConnection(webAppUrl: String): SheetSyncResult = withContext(Dispatchers.IO) {
        val cleanUrl = webAppUrl.trim()
        if (!cleanUrl.startsWith("https://")) {
            return@withContext SheetSyncResult(false, "กรุณาระบุ URL ที่ขึ้นต้นด้วย https://")
        }
        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .get()
                .build()
            client.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext SheetSyncResult(
                        false,
                        "เชื่อมต่อไม่สำเร็จ (HTTP ${response.code})"
                    )
                }
                val parsed = runCatching { JSONObject(bodyText) }.getOrNull()
                if (parsed != null && parsed.optBoolean("ok", false)) {
                    val sheetName = parsed.optString("sheetName", "RoadReports")
                    SheetSyncResult(true, "เชื่อมต่อ Google Sheets สำเร็จ (ชีต: $sheetName)")
                } else {
                    SheetSyncResult(true, "ตอบกลับ HTTP ${response.code} — พร้อมรับข้อมูลแล้ว")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            SheetSyncResult(false, "เครือข่ายมีปัญหา: ${e.localizedMessage ?: "ไม่สามารถเชื่อมต่อได้"}")
        } catch (e: Exception) {
            SheetSyncResult(false, "ผิดพลาด: ${e.localizedMessage ?: "ไม่ทราบสาเหตุ"}")
        }
    }

    suspend fun upsertReport(
        webAppUrl: String,
        report: RoadReportEntity
    ): SheetSyncResult = withContext(Dispatchers.IO) {
        val cleanUrl = webAppUrl.trim()
        if (!cleanUrl.startsWith("https://")) {
            return@withContext SheetSyncResult(false, "ยังไม่ได้ตั้งค่า URL ของ Google Apps Script")
        }
        try {
            val payload = JSONObject().apply {
                put("action", "upsert")
                put("report", reportToJson(report))
            }
            val request = Request.Builder()
                .url(cleanUrl)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                val bodyText = response.body?.string().orEmpty()
                if (!response.isSuccessful) {
                    return@withContext SheetSyncResult(
                        false,
                        "Google Sheets ตอบกลับ HTTP ${response.code}"
                    )
                }
                val json = runCatching { JSONObject(bodyText) }.getOrNull()
                val ok = json?.optBoolean("ok", true) ?: true
                if (ok) {
                    val row = json?.optInt("row", -1)?.takeIf { it > 0 }
                    SheetSyncResult(true, "บันทึกข้อมูลลง Google Sheets สำเร็จ", rowNumber = row)
                } else {
                    SheetSyncResult(false, json?.optString("error", "Apps Script ปฏิเสธข้อมูล").orEmpty())
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: IOException) {
            SheetSyncResult(false, "ไม่สามารถเชื่อมต่ออินเทอร์เน็ตได้")
        } catch (e: Exception) {
            SheetSyncResult(false, e.localizedMessage ?: "เกิดข้อผิดพลาดในการซิงก์")
        }
    }

    suspend fun syncBatch(
        webAppUrl: String,
        reports: List<RoadReportEntity>
    ): Pair<Int, Int> = withContext(Dispatchers.IO) {
        val cleanUrl = webAppUrl.trim()
        if (!cleanUrl.startsWith("https://") || reports.isEmpty()) return@withContext 0 to reports.size
        val arr = JSONArray()
        reports.forEach { arr.put(reportToJson(it)) }
        val payload = JSONObject().apply {
            put("action", "batch_upsert")
            put("reports", arr)
        }
        try {
            val request = Request.Builder()
                .url(cleanUrl)
                .post(payload.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext 0 to reports.size
                val json = runCatching { JSONObject(response.body?.string().orEmpty()) }.getOrNull()
                val synced = json?.optInt("synced", reports.size) ?: reports.size
                synced to (reports.size - synced).coerceAtLeast(0)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            0 to reports.size
        }
    }

    private fun reportToJson(report: RoadReportEntity): JSONObject {
        val mapsLink = if (report.hasGps) {
            "https://maps.google.com/?q=${report.latitude},${report.longitude}"
        } else {
            ""
        }
        return JSONObject().apply {
            put("caseCode", report.caseCode)
            put("createdAt", Formatters.formatDateTimeIso(report.createdAt))
            put("damageType", report.damageTypeEnum.labelTh)
            put("urgency", report.urgencyEnum.labelTh)
            put("roadName", report.roadName)
            put("description", report.description)
            put("latitude", report.latitude?.toString().orEmpty())
            put("longitude", report.longitude?.toString().orEmpty())
            put("gpsAccuracy", report.gpsAccuracyMeters?.let { "%.1f m".format(it) }.orEmpty())
            put("googleMapsUrl", mapsLink)
            put("address", report.addressText)
            put("status", report.statusEnum.labelTh)
            put("reporterName", report.reporterName)
            put("reporterPhone", report.reporterPhone)
            put("updatedAt", Formatters.formatDateTimeIso(report.updatedAt))
            put("latestNote", report.latestNote)
        }
    }

    fun buildCsvContent(reports: List<RoadReportEntity>): String {
        val sb = StringBuilder()
        // UTF-8 BOM so Thai characters open cleanly in Google Sheets and Excel
        sb.append('\uFEFF')
        sb.appendLine(
            listOf(
                "รหัสเคส",
                "วันที่แจ้ง",
                "ประเภทความชำรุด",
                "ระดับความเร่งด่วน",
                "ชื่อถนน/สถานที่",
                "รายละเอียด",
                "ละติจูด",
                "ลองจิจูด",
                "ความแม่นยำ GPS",
                "ลิงก์ Google Maps",
                "ที่อยู่",
                "สถานะ",
                "ชื่อผู้แจ้ง",
                "เบอร์ติดต่อ",
                "อัปเดตล่าสุด",
                "หมายเหตุล่าสุด"
            ).joinToString(",") { csvEscape(it) }
        )
        reports.forEach { report ->
            val mapsLink = if (report.hasGps) {
                "https://maps.google.com/?q=${report.latitude},${report.longitude}"
            } else {
                ""
            }
            sb.appendLine(
                listOf(
                    report.caseCode,
                    Formatters.formatDateTimeIso(report.createdAt),
                    report.damageTypeEnum.labelTh,
                    report.urgencyEnum.labelTh,
                    report.roadName,
                    report.description,
                    report.latitude?.toString().orEmpty(),
                    report.longitude?.toString().orEmpty(),
                    report.gpsAccuracyMeters?.let { "%.1f m".format(it) }.orEmpty(),
                    mapsLink,
                    report.addressText,
                    report.statusEnum.labelTh,
                    report.reporterName,
                    report.reporterPhone,
                    Formatters.formatDateTimeIso(report.updatedAt),
                    report.latestNote
                ).joinToString(",") { csvEscape(it) }
            )
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        // Prevent CSV formula injection while preserving Thai text and numbers
        val safe = if (value.startsWith("=") || value.startsWith("+") || value.startsWith("-") || value.startsWith("@")) {
            "'$value"
        } else {
            value
        }
        val escaped = safe.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    companion object {
        val APPS_SCRIPT_TEMPLATE = """
            const SHEET_NAME = 'RoadReports';
            const HEADERS = [
              'รหัสเคส', 'วันที่แจ้ง', 'ประเภทความชำรุด', 'ระดับความเร่งด่วน',
              'ชื่อถนน/สถานที่', 'รายละเอียด', 'ละติจูด', 'ลองจิจูด',
              'ความแม่นยำ GPS', 'ลิงก์ Google Maps', 'ที่อยู่', 'สถานะ',
              'ชื่อผู้แจ้ง', 'เบอร์ติดต่อ', 'อัปเดตล่าสุด', 'หมายเหตุล่าสุด'
            ];

            function getSheet_() {
              const ss = SpreadsheetApp.getActiveSpreadsheet();
              let sheet = ss.getSheetByName(SHEET_NAME);
              if (!sheet) {
                sheet = ss.insertSheet(SHEET_NAME);
                sheet.appendRow(HEADERS);
                sheet.getRange(1, 1, 1, HEADERS.length).setFontWeight('bold').setBackground('#0E4D64').setFontColor('#FFFFFF');
                sheet.setFrozenRows(1);
              }
              return sheet;
            }

            function rowFromReport_(r) {
              return [
                r.caseCode || '', r.createdAt || '', r.damageType || '', r.urgency || '',
                r.roadName || '', r.description || '', r.latitude || '', r.longitude || '',
                r.gpsAccuracy || '', r.googleMapsUrl || '', r.address || '', r.status || '',
                r.reporterName || '', r.reporterPhone || '', r.updatedAt || '', r.latestNote || ''
              ];
            }

            function upsertRow_(sheet, report) {
              const values = sheet.getDataRange().getValues();
              const rowData = rowFromReport_(report);
              for (let i = 1; i < values.length; i++) {
                if (String(values[i][0]) === String(report.caseCode)) {
                  sheet.getRange(i + 1, 1, 1, HEADERS.length).setValues([rowData]);
                  return i + 1;
                }
              }
              sheet.appendRow(rowData);
              return sheet.getLastRow();
            }

            function doGet() {
              const sheet = getSheet_();
              return ContentService
                .createTextOutput(JSON.stringify({ ok: true, sheetName: sheet.getName(), rows: sheet.getLastRow() - 1 }))
                .setMimeType(ContentService.MimeType.JSON);
            }

            function doPost(e) {
              try {
                const payload = JSON.parse(e.postData.contents);
                const sheet = getSheet_();
                if (payload.action === 'batch_upsert' && Array.isArray(payload.reports)) {
                  payload.reports.forEach(r => upsertRow_(sheet, r));
                  return ContentService
                    .createTextOutput(JSON.stringify({ ok: true, synced: payload.reports.length }))
                    .setMimeType(ContentService.MimeType.JSON);
                }
                const row = upsertRow_(sheet, payload.report);
                return ContentService
                  .createTextOutput(JSON.stringify({ ok: true, row: row }))
                  .setMimeType(ContentService.MimeType.JSON);
              } catch (err) {
                return ContentService
                  .createTextOutput(JSON.stringify({ ok: false, error: String(err) }))
                  .setMimeType(ContentService.MimeType.JSON);
              }
            }
        """.trimIndent()
    }
}
