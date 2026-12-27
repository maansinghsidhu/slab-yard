package com.northfield.slabyard.data.export

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.northfield.slabyard.domain.engine.FeetInchParser
import com.northfield.slabyard.domain.model.PourLedgerEntry
import com.northfield.slabyard.domain.model.PourProject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PdfBidGenerator(
    private val context: Context,
) {
    suspend fun generatePourBidPdf(
        project: PourProject,
        entries: List<PourLedgerEntry>,
        companyName: String,
        companyLicense: String,
        bidTerms: String,
    ): File =
        withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            val safeSlug = project.name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "-").trim('-')
            val file = File(exportDir, "slabyard-bid-${safeSlug.ifBlank { "pour" }}.pdf")

            val document = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(612, 792, 1).create()
            val page = document.startPage(pageInfo)
            drawBidPage(page.canvas, project, entries, companyName, companyLicense, bidTerms)
            document.finishPage(page)

            file.outputStream().use { stream -> document.writeTo(stream) }
            document.close()
            file
        }

    private fun drawBidPage(
        canvas: Canvas,
        project: PourProject,
        entries: List<PourLedgerEntry>,
        companyName: String,
        companyLicense: String,
        bidTerms: String,
    ) {
        val paints = createBidPaints()
        drawBidHeader(canvas, companyName, companyLicense, paints)
        var y = drawProjectBlock(canvas, project, paints)
        y = drawScheduleTable(canvas, entries, y, paints)
        drawTermsFooter(canvas, bidTerms, y, paints)
    }

    private fun drawBidHeader(
        canvas: Canvas,
        companyName: String,
        companyLicense: String,
        paints: BidPaints,
    ) {
        canvas.drawRect(0f, 0f, 612f, 86f, paints.headerBg)
        canvas.drawRect(0f, 86f, 612f, 92f, paints.accent)
        canvas.drawText(companyName.ifBlank { "SLABYARD CONCRETE BID" }, 36f, 38f, paints.title)
        val dateStr = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        canvas.drawText(
            "${companyLicense.ifBlank { "PRO ESTIMATE" }}  |  Generated $dateStr  |  SlabYard",
            36f,
            60f,
            paints.subHeader,
        )
    }

    private fun drawProjectBlock(
        canvas: Canvas,
        project: PourProject,
        paints: BidPaints,
    ): Float {
        var y = 120f
        canvas.drawText("PROJECT & JOB SITE", 36f, y, paints.section)
        y += 16f
        canvas.drawText("Job: ${project.name}", 36f, y, paints.body)
        y += 14f
        if (project.clientName.isNotBlank()) {
            canvas.drawText("Client: ${project.clientName}", 36f, y, paints.body)
            y += 14f
        }
        if (project.siteAddress.isNotBlank()) {
            canvas.drawText("Site: ${project.siteAddress}", 36f, y, paints.body)
            y += 14f
        }
        canvas.drawLine(36f, y + 6f, 576f, y + 6f, paints.rule)
        return y + 24f
    }

    private fun drawScheduleTable(
        canvas: Canvas,
        entries: List<PourLedgerEntry>,
        startY: Float,
        paints: BidPaints,
    ): Float {
        var y = startY
        canvas.drawText("POUR & REBAR SCHEDULE", 36f, y, paints.section)
        y += 18f
        canvas.drawText("ELEMENT", 36f, y, paints.mono)
        canvas.drawText("ORD YD3", 260f, y, paints.mono)
        canvas.drawText("TRUCKS", 335f, y, paints.mono)
        canvas.drawText("20FT BARS", 405f, y, paints.mono)
        canvas.drawText("MAT COST", 500f, y, paints.mono)
        y += 6f
        canvas.drawLine(36f, y, 576f, y, paints.rule)
        y += 16f

        var totalYd3 = 0.0
        var totalCost = 0.0
        var totalBars = 0
        entries.take(14).forEach { entry ->
            val r = entry.result
            val i = entry.input
            totalYd3 += r.orderCubicYards
            totalCost += r.estimatedConcreteCostUsd
            totalBars += r.rebar.stock20FtBars
            canvas.drawText(i.name.take(28), 36f, y, paints.body)
            canvas.drawText(FeetInchParser.formatDecimal(r.orderCubicYards), 260f, y, paints.mono)
            canvas.drawText("${r.truckSplits.size}x", 335f, y, paints.mono)
            canvas.drawText("${r.rebar.stock20FtBars} (${i.rebarSize.code.take(2)})", 405f, y, paints.mono)
            canvas.drawText("$${FeetInchParser.formatDecimal(r.estimatedConcreteCostUsd)}", 500f, y, paints.mono)
            y += 16f
        }
        y += 8f
        canvas.drawLine(36f, y, 576f, y, paints.rule)
        y += 20f
        canvas.drawText(
            "TOTAL ORDER: ${FeetInchParser.formatDecimal(totalYd3)} yd3 | REBAR: $totalBars x 20ft | " +
                "EST: $${FeetInchParser.formatDecimal(totalCost)}",
            36f,
            y,
            paints.section,
        )
        return y
    }

    private fun drawTermsFooter(
        canvas: Canvas,
        bidTerms: String,
        startY: Float,
        paints: BidPaints,
    ) {
        var y = startY + 28f
        canvas.drawText("PUMP, FINISH & ACCEPTANCE TERMS", 36f, y, paints.section)
        y += 16f
        bidTerms.chunked(88).take(4).forEach { line ->
            canvas.drawText(line, 36f, y, paints.body)
            y += 14f
        }
        y += 26f
        canvas.drawLine(36f, y, 260f, y, paints.rule)
        canvas.drawLine(320f, y, 540f, y, paints.rule)
        y += 14f
        canvas.drawText("Client Acceptance Signature", 36f, y, paints.footerLabel)
        canvas.drawText("Date", 320f, y, paints.footerLabel)
    }

    private fun createBidPaints(): BidPaints =
        BidPaints(
            headerBg = Paint().apply { color = Color.parseColor("#121417") },
            accent = Paint().apply { color = Color.parseColor("#D95D24") },
            title =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.WHITE
                    textSize = 18f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                },
            subHeader =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#D8DEE6")
                    textSize = 10f
                },
            section =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#121417")
                    textSize = 12f
                    typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                },
            body =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#24292F")
                    textSize = 10f
                },
            mono =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.parseColor("#121417")
                    textSize = 10f
                    typeface = Typeface.MONOSPACE
                },
            footerLabel =
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = Color.DKGRAY
                    textSize = 10f
                },
            rule =
                Paint().apply {
                    color = Color.parseColor("#C7CDD6")
                    strokeWidth = 1f
                },
        )
}

private data class BidPaints(
    val headerBg: Paint,
    val accent: Paint,
    val title: Paint,
    val subHeader: Paint,
    val section: Paint,
    val body: Paint,
    val mono: Paint,
    val footerLabel: Paint,
    val rule: Paint,
)
