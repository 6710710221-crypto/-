package com.example

import com.example.data.model.DamageType
import com.example.data.model.RepairStatus
import com.example.data.model.RoadReportEntity
import com.example.data.model.UrgencyLevel
import com.example.data.sync.GoogleSheetsSyncService
import com.example.util.QrCodeGenerator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QrAndCsvUnitTest {

    @Test
    fun qrCode_encodesAppUrl_withValidFinderPatterns() {
        val url = "https://ais-pre-mea2nfhc2satgqyu3rsym2-52049385657.asia-northeast1.run.app"
        val matrix = QrCodeGenerator.encodeToMatrix(url)
        assertNotNull(matrix)
        val size = matrix!!.size
        // Expected QR version 4 (33x33) or higher for 73-byte URL
        assertTrue("QR size should be >= 29, got $size", size >= 29)
        assertEquals(size, matrix[0].size)

        // Verify top-left 7x7 finder corners are dark
        assertTrue(matrix[0][0])
        assertTrue(matrix[0][6])
        assertTrue(matrix[6][0])
        assertTrue(matrix[6][6])
        assertTrue(matrix[3][3])
        // Separator around top-left finder must be light
        assertTrue(!matrix[7][0])
        assertTrue(!matrix[0][7])
    }

    @Test
    fun csvExport_includesBomAndThaiHeadersAndFormulaProtection() {
        val service = GoogleSheetsSyncService()
        val report = RoadReportEntity(
            id = 1L,
            caseCode = "RD-2026-0001",
            damageType = DamageType.POTHOLE.name,
            urgency = UrgencyLevel.CRITICAL.name,
            roadName = "=SUM(A1:A2)",
            description = "หลุมลึกประมาณ 15 ซม.",
            latitude = 13.756331,
            longitude = 100.501762,
            status = RepairStatus.IN_PROGRESS.name
        )
        val csv = service.buildCsvContent(listOf(report))
        assertTrue("CSV must start with UTF-8 BOM", csv.startsWith("\uFEFF"))
        assertTrue(csv.contains("รหัสเคส"))
        assertTrue(csv.contains("RD-2026-0001"))
        assertTrue(csv.contains("หลุมบ่อ"))
        assertTrue(csv.contains("'=SUM(A1:A2)"))
    }
}
