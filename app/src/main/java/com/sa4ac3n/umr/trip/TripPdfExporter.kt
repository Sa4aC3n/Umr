package com.sa4ac3n.umr.trip

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.sa4ac3n.umr.R
import java.io.File
import java.io.FileOutputStream

/**
 * Generates an offline A4 PDF itinerary locally in app cache and shares it via Android Sharesheet.
 * No files are uploaded automatically and no external storage permission is required.
 */
object TripPdfExporter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 44f
    private const val CONTENT_WIDTH = (PAGE_WIDTH - MARGIN * 2).toInt()

    fun exportAndShare(context: Context, details: TripWithDetails): Result<File> = runCatching {
        val file = writePdf(context, details)
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, details.trip.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(
            shareIntent,
            context.getString(R.string.trip_export_share_title)
        ).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
        file
    }

    private fun writePdf(context: Context, details: TripWithDetails): File {
        val isRtl = context.resources.getBoolean(R.bool.is_rtl)
        val alignment = if (isRtl) Layout.Alignment.ALIGN_OPPOSITE else Layout.Alignment.ALIGN_NORMAL

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(23, 107, 82)
            textSize = 20f
            isFakeBoldText = true
        }
        val sectionPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(178, 138, 69)
            textSize = 14f
            isFakeBoldText = true
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(32, 41, 35)
            textSize = 11.5f
        }
        val notePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.rgb(100, 110, 104)
            textSize = 9.5f
        }

        val document = PdfDocument()
        var pageNumber = 1
        var page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var y = MARGIN

        fun ensureSpace(neededHeight: Float) {
            if (y + neededHeight > PAGE_HEIGHT - MARGIN) {
                document.finishPage(page)
                pageNumber++
                page = document.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
                y = MARGIN
            }
        }

        fun drawText(text: String, paint: TextPaint, spacingAfter: Float = 8f) {
            val layout = StaticLayout.Builder.obtain(text, 0, text.length, paint, CONTENT_WIDTH)
                .setAlignment(alignment)
                .setLineSpacing(2f, 1.15f)
                .build()
            ensureSpace(layout.height + spacingAfter)
            val canvas = page.canvas
            canvas.save()
            canvas.translate(MARGIN, y)
            layout.draw(canvas)
            canvas.restore()
            y += layout.height + spacingAfter
        }

        drawText("${context.getString(R.string.app_name)} — ${details.trip.title}", titlePaint, 10f)

        val typeLabel = when (details.trip.tripType) {
            TripType.UMRAH -> context.getString(R.string.trip_type_umrah)
            TripType.HAJJ -> context.getString(R.string.trip_type_hajj)
            TripType.ZIYARAH -> context.getString(R.string.trip_type_ziyarah)
            TripType.COMBINED -> context.getString(R.string.trip_type_combined)
        }
        val orderLabel = when (details.trip.arrivalOrder) {
            ArrivalOrder.MAKKAH_FIRST -> context.getString(R.string.arrival_makkah_first)
            ArrivalOrder.MADINAH_FIRST -> context.getString(R.string.arrival_madinah_first)
        }
        val dateRange = listOfNotNull(details.trip.startDate, details.trip.endDate)
            .joinToString(" → ")
            .takeIf { it.isNotBlank() }

        drawText("$typeLabel • $orderLabel", bodyPaint, 4f)
        if (dateRange != null) {
            drawText(dateRange, bodyPaint, 14f)
        } else {
            y += 8f
        }

        drawText(context.getString(R.string.trip_tab_timeline), sectionPaint, 8f)
        val timeline = buildTripTimeline(details)
        if (timeline.isEmpty()) {
            drawText(context.getString(R.string.trip_timeline_empty), bodyPaint, 12f)
        } else {
            timeline.forEach { event ->
                val kindLabel = when (event.kind) {
                    TimelineEventKind.FLIGHT -> context.getString(R.string.timeline_flight)
                    TimelineEventKind.STAY_CHECK_IN -> context.getString(R.string.timeline_check_in)
                    TimelineEventKind.TRANSFER -> context.getString(R.string.timeline_transfer)
                    TimelineEventKind.STAY_CHECK_OUT -> context.getString(R.string.timeline_check_out)
                }
                val whenStr = event.timestampMillis?.let { formatTimestamp(it) }
                    ?: context.getString(R.string.trip_undated)
                val line = buildString {
                    append("• [$kindLabel] ${event.title} ($whenStr)")
                    if (!event.subtitle.isNullOrBlank()) {
                        append(" — ${event.subtitle}")
                    }
                }
                drawText(line, bodyPaint, 6f)
            }
        }

        y += 12f
        drawText(context.getString(R.string.trip_pdf_footer), notePaint, 4f)

        document.finishPage(page)

        val exportsDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val safeName = details.trip.title.replace(Regex("[^\\p{L}\\p{N}_-]+"), "_").take(32).ifBlank { "trip" }
        val file = File(exportsDir, "manasek_${safeName}.pdf")
        FileOutputStream(file).use { out ->
            document.writeTo(out)
        }
        document.close()
        return file
    }
}
