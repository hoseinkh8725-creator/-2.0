package com.example.util

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.data.local.CategoryEntity
import com.example.data.local.EventOccurrence
import java.io.OutputStream

object ExportHelper {

    /** Clean RTL-friendly tabular text for Eitaa, Bale, Telegram, WhatsApp */
    fun buildPlainTextTable(
        rangeLabel: String,
        occurrences: List<EventOccurrence>,
        categoriesById: Map<String, CategoryEntity>
    ): String {
        if (occurrences.isEmpty()) {
            return "برنامه‌ای در بازه «$rangeLabel» ثبت نشده است."
        }
        val sb = StringBuilder()
        sb.append("📅 برنامه زمان یار ($rangeLabel)\n")
        sb.append("──────────────────\n")
        occurrences.forEachIndexed { index, occ ->
            val dateStr = occ.date.formatShort()
            val timeStr = "${formatTimeMinutes(occ.startMinutes)} تا ${formatTimeMinutes(occ.endMinutes)}"
            val catName = categoriesById[occ.event.categoryId]?.nameFa ?: "عمومی"
            val locPart = if (occ.event.location.isNotBlank()) " | مکان: ${occ.event.location}" else ""
            val priorityPart = if (occ.event.isHighPriority) " ⭐" else ""
            sb.append("${(index + 1).toPersianDigits()}. ${occ.event.title}$priorityPart\n")
            sb.append("   تاریخ: $dateStr | ساعت: $timeStr | دسته: $catName$locPart\n")
            if (occ.event.hasNote()) {
                sb.append("   یادداشت: ${occ.event.note}\n")
            }
        }
        sb.append("──────────────────\n")
        sb.append("جمع: ${occurrences.size.toPersianDigits()} رویداد")
        return sb.toString()
    }

    /** UTF-8 BOM CSV so Microsoft Excel opens Persian text properly without mojibake */
    fun buildCsvContent(
        occurrences: List<EventOccurrence>,
        categoriesById: Map<String, CategoryEntity>
    ): String {
        val sb = StringBuilder()
        sb.append('\uFEFF')
        sb.append("تاریخ,از ساعت,تا ساعت,عنوان,دسته‌بندی,مکان,اولویت بالا,یادداشت\n")
        occurrences.forEach { occ ->
            val dateStr = occ.date.formatWithYear()
            val startStr = formatTimeMinutes(occ.startMinutes)
            val endStr = formatTimeMinutes(occ.endMinutes)
            val title = csvEscape(occ.event.title)
            val cat = csvEscape(categoriesById[occ.event.categoryId]?.nameFa ?: "عمومی")
            val loc = csvEscape(occ.event.location)
            val priority = if (occ.event.isHighPriority) "بله" else "خیر"
            val note = csvEscape(occ.event.note.orEmpty())
            sb.append("$dateStr,$startStr,$endStr,$title,$cat,$loc,$priority,$note\n")
        }
        return sb.toString()
    }

    private fun csvEscape(value: String): String {
        return if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    /** Generates a clean A4 printable RTL PDF table using Android's built-in PdfDocument API */
    fun writePdfReport(
        outputStream: OutputStream,
        rangeLabel: String,
        occurrences: List<EventOccurrence>,
        categoriesById: Map<String, CategoryEntity>,
        typeface: Typeface?
    ) {
        val pageWidth = 595 // A4 points
        val pageHeight = 842
        val margin = 36f
        val rowHeight = 28f
        val pdfDocument = PdfDocument()

        val headerBgPaint = Paint().apply { color = Color.parseColor("#0052CC") }
        val tableHeaderPaint = Paint().apply { color = Color.parseColor("#E9EEF5") }
        val stripePaint = Paint().apply { color = Color.parseColor("#F4F6FA") }
        val borderPaint = Paint().apply {
            color = Color.parseColor("#DCE3EC")
            style = Paint.Style.STROKE
            strokeWidth = 1f
        }
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            textAlign = Paint.Align.RIGHT
            this.typeface = Typeface.create(typeface ?: Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5F0FF")
            textSize = 11f
            textAlign = Paint.Align.RIGHT
            this.typeface = typeface ?: Typeface.DEFAULT
        }
        val cellHeaderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#12161C")
            textSize = 11f
            textAlign = Paint.Align.RIGHT
            this.typeface = Typeface.create(typeface ?: Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#12161C")
            textSize = 10f
            textAlign = Paint.Align.RIGHT
            this.typeface = typeface ?: Typeface.DEFAULT
        }

        // Column widths from right to left: Date(72), Time(86), Title(185), Category(74), Location(106) => total 523
        val tableWidth = pageWidth - margin * 2
        val colWidths = floatArrayOf(72f, 86f, 185f, 74f, tableWidth - 417f)
        val headers = listOf("تاریخ", "ساعت", "عنوان", "دسته", "مکان")

        val rowsPerPage = ((pageHeight - 170f) / rowHeight).toInt().coerceAtLeast(10)
        val chunks = if (occurrences.isEmpty()) listOf(emptyList()) else occurrences.chunked(rowsPerPage)

        chunks.forEachIndexed { pageIndex, pageRows ->
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
            val page = pdfDocument.startPage(pageInfo)
            val canvas: Canvas = page.canvas

            // Header banner
            val bannerRect = RectF(margin, margin, pageWidth - margin, margin + 62f)
            canvas.drawRoundRect(bannerRect, 12f, 12f, headerBgPaint)
            canvas.drawText("گزارش برنامه زمان یار", pageWidth - margin - 16f, margin + 28f, titlePaint)
            canvas.drawText(
                "بازه: $rangeLabel  •  صفحه ${(pageIndex + 1).toPersianDigits()} از ${chunks.size.toPersianDigits()}",
                pageWidth - margin - 16f,
                margin + 48f,
                subPaint
            )

            var y = margin + 80f

            // Table Header
            val headRect = RectF(margin, y, pageWidth - margin, y + rowHeight)
            canvas.drawRect(headRect, tableHeaderPaint)
            canvas.drawRect(headRect, borderPaint)
            var xRight = pageWidth - margin
            headers.forEachIndexed { idx, label ->
                canvas.drawText(label, xRight - 8f, y + 18f, cellHeaderPaint)
                xRight -= colWidths[idx]
            }
            y += rowHeight

            if (pageRows.isEmpty()) {
                val emptyRect = RectF(margin, y, pageWidth - margin, y + rowHeight)
                canvas.drawRect(emptyRect, borderPaint)
                canvas.drawText("رویدادی برای نمایش وجود ندارد", pageWidth - margin - 12f, y + 18f, cellPaint)
            } else {
                pageRows.forEachIndexed { rowIdx, occ ->
                    val rect = RectF(margin, y, pageWidth - margin, y + rowHeight)
                    if (rowIdx % 2 == 1) canvas.drawRect(rect, stripePaint)
                    canvas.drawRect(rect, borderPaint)

                    val values = listOf(
                        occ.date.formatShort(),
                        "${formatTimeMinutes(occ.startMinutes)}-${formatTimeMinutes(occ.endMinutes)}",
                        truncate(occ.event.title, 26),
                        categoriesById[occ.event.categoryId]?.nameFa ?: "عمومی",
                        truncate(occ.event.location.ifBlank { "—" }, 16)
                    )
                    var colRight = pageWidth - margin
                    values.forEachIndexed { idx, v ->
                        canvas.drawText(v, colRight - 8f, y + 18f, cellPaint)
                        colRight -= colWidths[idx]
                    }
                    y += rowHeight
                }
            }

            pdfDocument.finishPage(page)
        }

        pdfDocument.writeTo(outputStream)
        pdfDocument.close()
    }

    private fun truncate(text: String, maxChars: Int): String {
        return if (text.length <= maxChars) text else text.take(maxChars - 1) + "…"
    }
}
