package com.northfield.slabyard.data.export

import com.northfield.slabyard.domain.engine.ConcreteMathEngine
import com.northfield.slabyard.domain.model.PourLedgerEntry
import com.northfield.slabyard.domain.model.PourProject
import com.northfield.slabyard.domain.model.SlabElementInput
import com.northfield.slabyard.domain.model.SupplierMixPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PourExportCodecTest {
    @Test
    fun csvSanitizesFormulaInjectionPrefixes() {
        assertEquals("'=CMD|'/C calc'!A0", PourExportCodec.sanitizeCsvCell("=CMD|'/C calc'!A0"))
        assertEquals("\"'+SUM(1,2)\"", PourExportCodec.sanitizeCsvCell("+SUM(1,2)"))
        assertEquals("'-10+2", PourExportCodec.sanitizeCsvCell("-10+2"))
        assertEquals("'@HYPERLINK", PourExportCodec.sanitizeCsvCell("@HYPERLINK"))
        assertEquals("Normal Slab", PourExportCodec.sanitizeCsvCell("Normal Slab"))
    }

    @Test
    fun csvExportQuotesCommasAndNeutralizesMaliciousEntryName() {
        val input = SlabElementInput(name = "=2+2, Driveway")
        val entry =
            PourLedgerEntry(
                id = "e1",
                projectId = "p1",
                input = input,
                result = ConcreteMathEngine.calculate(input),
                updatedAtEpochMs = 1L,
            )
        val csv = PourExportCodec.exportLedgerCsv(listOf(entry))
        assertTrue(csv.contains("\"'=2+2, Driveway\""))
    }

    @Test
    fun backupRoundTripAndSizeLimitEnforced() {
        val envelope =
            SlabYardBackupEnvelope(
                exportedAtEpochMs = 1234L,
                projects = listOf(PourProject(id = "p1", name = "Shop Pad", updatedAtEpochMs = 1234L)),
                entries = emptyList(),
                presets = listOf(SupplierMixPreset("m1", "Vulcan", 4000, 168.0, 9.0)),
            )
        val encoded = PourExportCodec.encodeBackupJson(envelope)
        val decoded = PourExportCodec.decodeBackupJson(encoded).getOrThrow()
        assertEquals(1, decoded.projects.size)
        assertEquals("Shop Pad", decoded.projects.first().name)

        val oversized = "{\"projects\":[\"${"x".repeat(PourExportCodec.MAX_IMPORT_BYTES + 100)}\"]}"
        assertTrue(PourExportCodec.decodeBackupJson(oversized).isFailure)
    }
}
