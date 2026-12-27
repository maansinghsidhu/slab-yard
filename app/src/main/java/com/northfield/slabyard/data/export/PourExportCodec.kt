package com.northfield.slabyard.data.export

import com.northfield.slabyard.domain.engine.FeetInchParser
import com.northfield.slabyard.domain.model.PourCalculationResult
import com.northfield.slabyard.domain.model.PourLedgerEntry
import com.northfield.slabyard.domain.model.PourProject
import com.northfield.slabyard.domain.model.SlabElementInput
import com.northfield.slabyard.domain.model.SupplierMixPreset
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class SlabYardBackupEnvelope(
    val schemaVersion: Int = 1,
    val exportedAtEpochMs: Long,
    val projects: List<PourProject>,
    val entries: List<PourLedgerEntry>,
    val presets: List<SupplierMixPreset>,
)

object PourExportCodec {
    const val MAX_IMPORT_BYTES = 512 * 1024
    const val MAX_PROJECTS = 250
    const val MAX_ENTRIES = 500
    const val MAX_PRESETS = 200

    private val FORMULA_PREFIX_CHARS = setOf('=', '+', '-', '@', '\t', '\r')

    private val json =
        Json {
            prettyPrint = true
            ignoreUnknownKeys = true
            encodeDefaults = true
        }

    fun sanitizeCsvCell(raw: String): String {
        val trimmed = raw.trimStart()
        val neutralized =
            if (trimmed.isNotEmpty() && trimmed.first() in FORMULA_PREFIX_CHARS) {
                "'$raw"
            } else {
                raw
            }
        val needsQuotes =
            neutralized.contains(',') ||
                neutralized.contains('"') ||
                neutralized.contains('\n') ||
                neutralized.contains('\r')
        return if (needsQuotes) {
            "\"${neutralized.replace("\"", "\"\"")}\""
        } else {
            neutralized
        }
    }

    fun buildDispatcherSummaryText(
        projectName: String,
        input: SlabElementInput,
        result: PourCalculationResult,
    ): String =
        buildString {
            appendLine("SLABYARD CONCRETE DISPATCH ORDER")
            appendLine("Project: ${projectName.ifBlank { "Active Job Site" }}")
            appendLine("Element: ${input.name.ifBlank { input.shape.label }} (${input.shape.label})")
            appendLine(
                "Mix: ${input.psiRating} PSI | Waste: ${FeetInchParser.formatDecimal(input.wastePercent, 0)}%",
            )
            appendLine("Net Volume: ${FeetInchParser.formatDecimal(result.netCubicYards)} yd3")
            appendLine("Order Total: ${FeetInchParser.formatDecimal(result.orderCubicYards)} yd3")
            if (result.truckSplits.isNotEmpty()) {
                val truckDesc =
                    result.truckSplits.joinToString(" + ") { split ->
                        "T${split.truckNumber}: ${FeetInchParser.formatDecimal(split.cubicYards)} yd3" +
                            if (split.isShortLoad) " [SHORT]" else ""
                    }
                appendLine("Trucks (${result.truckSplits.size}): $truckDesc")
            }
            appendLine(
                "Bag Equiv: ${result.bags80Lb}x 80lb | ${result.bags60Lb}x 60lb | ${result.bags40Lb}x 40lb",
            )
            if (input.includeRebar) {
                appendLine(
                    "Rebar: ${input.rebarSize.code} @ ${input.rebarSpacing.label} -> " +
                        "${result.rebar.stock20FtBars}x 20ft bars " +
                        "(${FeetInchParser.formatDecimal(result.rebar.totalLinearFeet, 1)} ft, " +
                        "${result.rebar.lapSpliceCount} splices @ ${result.rebar.lapSpliceInches}\")",
                )
                appendLine(
                    "Hardware: ${result.rebar.chairCount} chairs, ${result.rebar.tieWireRolls} tie-wire rolls",
                )
            }
            append("Est. Concrete Material: $${FeetInchParser.formatDecimal(result.estimatedConcreteCostUsd)}")
        }

    fun exportLedgerCsv(entries: List<PourLedgerEntry>): String {
        val header =
            listOf(
                "Entry ID",
                "Project ID",
                "Element Name",
                "Shape",
                "PSI",
                "Net yd3",
                "Order yd3",
                "Trucks",
                "80lb Bags",
                "Rebar Size",
                "Rebar 20ft Bars",
                "Est Material USD",
            ).joinToString(",")
        val rows =
            entries.map { entry ->
                val i = entry.input
                val r = entry.result
                listOf(
                    entry.id,
                    entry.projectId,
                    i.name,
                    i.shape.label,
                    i.psiRating.toString(),
                    FeetInchParser.formatDecimal(r.netCubicYards),
                    FeetInchParser.formatDecimal(r.orderCubicYards),
                    r.truckSplits.size.toString(),
                    r.bags80Lb.toString(),
                    if (i.includeRebar) i.rebarSize.code else "None",
                    r.rebar.stock20FtBars.toString(),
                    FeetInchParser.formatDecimal(r.estimatedConcreteCostUsd),
                ).joinToString(",") { cell -> sanitizeCsvCell(cell) }
            }
        return (listOf(header) + rows).joinToString("\n")
    }

    fun encodeBackupJson(envelope: SlabYardBackupEnvelope): String = json.encodeToString(envelope)

    fun decodeBackupJson(rawJson: String): Result<SlabYardBackupEnvelope> =
        runCatching {
            val bytes = rawJson.toByteArray(Charsets.UTF_8).size
            require(bytes <= MAX_IMPORT_BYTES) {
                "Backup exceeds ${MAX_IMPORT_BYTES / 1024} KB safety limit ($bytes bytes)."
            }
            val parsed = json.decodeFromString<SlabYardBackupEnvelope>(rawJson)
            require(parsed.projects.size <= MAX_PROJECTS) {
                "Backup contains too many projects (${parsed.projects.size} > $MAX_PROJECTS)."
            }
            require(parsed.entries.size <= MAX_ENTRIES) {
                "Backup contains too many pour elements (${parsed.entries.size} > $MAX_ENTRIES)."
            }
            require(parsed.presets.size <= MAX_PRESETS) {
                "Backup contains too many supplier presets (${parsed.presets.size} > $MAX_PRESETS)."
            }
            parsed
        }
}
