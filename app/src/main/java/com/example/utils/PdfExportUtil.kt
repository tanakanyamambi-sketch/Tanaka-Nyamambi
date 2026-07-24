package com.example.utils

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.InteractionAlert
import com.example.data.model.InteractionSeverity
import com.example.data.model.MedicationItem
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfExportUtil {

    fun generatePdfReport(
        context: Context,
        medications: List<MedicationItem>,
        alerts: List<InteractionAlert>
    ): File? {
        val pdfDocument = PdfDocument()

        // Standard Letter size in points (8.5 x 11 inches at 72 dpi -> 612 x 792 points)
        val pageWidth = 612
        val pageHeight = 792
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint()
        val titlePaint = Paint()
        val headerPaint = Paint()
        val textPaint = Paint()
        val boldTextPaint = Paint()

        // Background
        canvas.drawColor(Color.WHITE)

        // Header Banner (Primary Dark Blue)
        paint.color = Color.parseColor("#0F172A") // Slate 900
        canvas.drawRect(0f, 0f, pageWidth.toFloat(), 90f, paint)

        // Title text
        titlePaint.color = Color.WHITE
        titlePaint.textSize = 22f
        titlePaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("MedStack — Medication & Supplement Summary", 30f, 45f, titlePaint)

        // Date text
        val dateFormat = SimpleDateFormat("EEEE, MMMM d, yyyy 'at' h:mm a", Locale.getDefault())
        val dateStr = "Generated on ${dateFormat.format(Date())}"
        titlePaint.textSize = 10f
        titlePaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(dateStr, 30f, 68f, titlePaint)

        var y = 120f

        // Section 1: Medication Stack Table Header
        headerPaint.color = Color.parseColor("#1E293B")
        headerPaint.textSize = 14f
        headerPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Current Stack (${medications.size} Active Items)", 30f, y, headerPaint)
        y += 15f

        // Table Header Line
        paint.color = Color.parseColor("#0D9488") // Teal primary line
        paint.strokeWidth = 2f
        canvas.drawLine(30f, y, pageWidth - 30f, y, paint)
        y += 20f

        // Table Header Columns
        boldTextPaint.color = Color.parseColor("#334155")
        boldTextPaint.textSize = 10f
        boldTextPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)

        canvas.drawText("MEDICATION / SUPPL.", 35f, y, boldTextPaint)
        canvas.drawText("DOSAGE", 220f, y, boldTextPaint)
        canvas.drawText("FREQUENCY", 320f, y, boldTextPaint)
        canvas.drawText("CATEGORY", 430f, y, boldTextPaint)
        canvas.drawText("PURPOSE", 510f, y, boldTextPaint)
        y += 10f

        // Header bottom divider
        paint.color = Color.parseColor("#E2E8F0")
        paint.strokeWidth = 1f
        canvas.drawLine(30f, y, pageWidth - 30f, y, paint)
        y += 18f

        // Table Rows
        textPaint.color = Color.parseColor("#1E293B")
        textPaint.textSize = 9.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)

        if (medications.isEmpty()) {
            canvas.drawText("No medications currently added to stack.", 35f, y, textPaint)
            y += 25f
        } else {
            for (med in medications) {
                if (y > pageHeight - 180f) break // Simple 1-page guard for MVP

                canvas.drawText(truncateText(med.name, 25), 35f, y, textPaint)
                canvas.drawText(truncateText(med.dosage, 15), 220f, y, textPaint)
                canvas.drawText(truncateText(med.frequency, 18), 320f, y, textPaint)
                canvas.drawText(truncateText(med.category, 12), 430f, y, textPaint)
                canvas.drawText(truncateText(med.purpose.ifBlank { "-" }, 15), 510f, y, textPaint)

                y += 18f
                // Light row divider
                paint.color = Color.parseColor("#F1F5F9")
                canvas.drawLine(30f, y - 6f, pageWidth - 30f, y - 6f, paint)
            }
        }

        y += 20f

        // Section 2: Flagged Interactions
        headerPaint.color = Color.parseColor("#1E293B")
        headerPaint.textSize = 14f
        headerPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("Interaction Safety Analysis", 30f, y, headerPaint)
        y += 15f

        paint.color = if (alerts.isEmpty()) Color.parseColor("#10B981") else Color.parseColor("#EF4444")
        paint.strokeWidth = 2f
        canvas.drawLine(30f, y, pageWidth - 30f, y, paint)
        y += 20f

        if (alerts.isEmpty()) {
            textPaint.color = Color.parseColor("#047857")
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText("✓ NO KNOWN MAJOR INTERACTIONS DETECTED BETWEEN STACK ITEMS.", 35f, y, textPaint)
            y += 30f
        } else {
            for (alert in alerts) {
                if (y > pageHeight - 100f) break

                // Severity Badge
                val badgeColor = when (alert.severity) {
                    InteractionSeverity.HIGH -> Color.parseColor("#DC2626")
                    InteractionSeverity.MODERATE -> Color.parseColor("#D97706")
                    InteractionSeverity.MINOR -> Color.parseColor("#2563EB")
                    InteractionSeverity.SAFE -> Color.parseColor("#16A34A")
                }

                paint.color = badgeColor
                canvas.drawRoundRect(35f, y - 10f, 130f, y + 6f, 4f, 4f, paint)

                boldTextPaint.color = Color.WHITE
                boldTextPaint.textSize = 8.5f
                boldTextPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText(alert.severity.name + " RISK", 42f, y, boldTextPaint)

                // Pair Name
                boldTextPaint.color = Color.parseColor("#0F172A")
                boldTextPaint.textSize = 10f
                canvas.drawText("${alert.med1Name}  +  ${alert.med2Name}", 145f, y, boldTextPaint)
                y += 16f

                // Description
                textPaint.color = Color.parseColor("#334155")
                textPaint.textSize = 8.5f
                val wrappedDesc = wrapText(alert.description, 95)
                for (line in wrappedDesc) {
                    canvas.drawText(line, 35f, y, textPaint)
                    y += 12f
                }

                // Recommendation
                textPaint.color = Color.parseColor("#0284C7")
                val wrappedRec = wrapText("Clinical Note: " + alert.recommendation, 95)
                for (line in wrappedRec) {
                    canvas.drawText(line, 35f, y, textPaint)
                    y += 12f
                }

                y += 10f
            }
        }

        // Footer Disclaimer Box
        val footerY = pageHeight - 65f
        paint.color = Color.parseColor("#F8FAFC")
        canvas.drawRect(30f, footerY, pageWidth - 30f, pageHeight - 25f, paint)

        paint.color = Color.parseColor("#CBD5E1")
        paint.strokeWidth = 1f
        canvas.drawLine(30f, footerY, pageWidth - 30f, footerY, paint)

        textPaint.color = Color.parseColor("#64748B")
        textPaint.textSize = 7.5f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        canvas.drawText("DISCLAIMER: This report is generated for personal reference using RxNav NIH API data. It is not a substitute for professional", 40f, footerY + 16f, textPaint)
        canvas.drawText("medical advice, diagnosis, or treatment. Always present this stack to your licensed physician or pharmacist.", 40f, footerY + 28f, textPaint)

        pdfDocument.finishPage(page)

        // Save PDF to file
        val outputDir = context.getExternalFilesDir(null) ?: context.filesDir
        val pdfFile = File(outputDir, "MedStack_Summary.pdf")

        return try {
            val fileOutputStream = FileOutputStream(pdfFile)
            pdfDocument.writeTo(fileOutputStream)
            pdfDocument.close()
            fileOutputStream.close()
            pdfFile
        } catch (e: Exception) {
            e.printStackTrace()
            pdfDocument.close()
            null
        }
    }

    fun getSharePdfIntent(context: Context, pdfFile: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        return Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }

    fun getViewPdfIntent(context: Context, pdfFile: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )

        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
    }

    private fun truncateText(text: String, maxLength: Int): String {
        return if (text.length > maxLength) text.substring(0, maxLength - 2) + ".." else text
    }

    private fun wrapText(text: String, maxCharsPerLine: Int): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""

        for (word in words) {
            if ((currentLine + " " + word).trim().length <= maxCharsPerLine) {
                currentLine = (currentLine + " " + word).trim()
            } else {
                lines.add(currentLine)
                currentLine = word
            }
        }
        if (currentLine.isNotEmpty()) {
            lines.add(currentLine)
        }
        return lines
    }
}
