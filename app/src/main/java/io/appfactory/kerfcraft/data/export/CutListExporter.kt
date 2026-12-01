package io.appfactory.kerfcraft.data.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.model.CutPart
import io.appfactory.kerfcraft.domain.model.CutPlanResult
import io.appfactory.kerfcraft.domain.model.CutProject
import io.appfactory.kerfcraft.domain.model.SheetLayout
import io.appfactory.kerfcraft.domain.model.UnitSystem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

class CutListExporter {
    fun buildPlainTextSummary(
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        unitSystem: UnitSystem,
    ): String =
        buildString {
            appendLine("KERFCRAFT SHOP CUT LIST")
            appendLine("Project: ${project.name}")
            appendLine("Stock: ${project.materialName} (${DimensionFormatter.formatPair(project.stockLengthMm, project.stockWidthMm, unitSystem)})")
            appendLine(
                String.format(
                    Locale.US,
                    "Sheets: %d | Yield: %.1f%% | Waste: %.1f%% | Kerf: %s",
                    plan.sheets.size,
                    plan.yieldPercent,
                    plan.wastePercent,
                    DimensionFormatter.formatKerf(project.kerfMm, unitSystem),
                ),
            )
            appendLine()
            appendLine("PARTS:")
            parts.forEach { part ->
                appendLine(
                    "- ${part.label} (x${part.quantity}): " +
                        "${DimensionFormatter.formatPair(part.lengthMm, part.widthMm, unitSystem)} | " +
                        "Grain: ${part.grainLock.shortCode} | Banding: ${part.edgeBanding.summaryCode()}",
                )
            }
            appendLine()
            appendLine("CUT SEQUENCE (${plan.totalCutSteps.size} cuts):")
            plan.totalCutSteps.forEach { step ->
                val kind = if (step.isRip) "RIP" else "CROSS"
                appendLine(
                    "  [Sheet ${step.sheetIndex} #${step.order}] $kind @ " +
                        "${DimensionFormatter.formatDimension(step.fenceSettingMm, unitSystem)} — ${step.description}",
                )
            }
        }

    fun buildCsv(
        project: CutProject,
        parts: List<CutPart>,
        unitSystem: UnitSystem,
    ): String =
        buildString {
            appendLine("Project,PartLabel,Quantity,Length,Width,LengthMm,WidthMm,GrainLock,EdgeBanding")
            parts.forEach { part ->
                val safeProject = escapeCsv(project.name)
                val safeLabel = escapeCsv(part.label)
                val lenText = escapeCsv(DimensionFormatter.formatDimension(part.lengthMm, unitSystem))
                val widText = escapeCsv(DimensionFormatter.formatDimension(part.widthMm, unitSystem))
                appendLine(
                    "$safeProject,$safeLabel,${part.quantity},$lenText,$widText," +
                        "${String.format(Locale.US, "%.2f", part.lengthMm)}," +
                        "${String.format(Locale.US, "%.2f", part.widthMm)}," +
                        "${part.grainLock.shortCode},${part.edgeBanding.summaryCode()}",
                )
            }
        }

    suspend fun exportTextFile(
        context: Context,
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        unitSystem: UnitSystem,
    ): File =
        withContext(Dispatchers.IO) {
            val file = File(exportsDir(context), "${slug(project.name)}_cutlist.txt")
            file.writeText(buildPlainTextSummary(project, parts, plan, unitSystem))
            file
        }

    suspend fun exportCsvFile(
        context: Context,
        project: CutProject,
        parts: List<CutPart>,
        unitSystem: UnitSystem,
    ): File =
        withContext(Dispatchers.IO) {
            val file = File(exportsDir(context), "${slug(project.name)}_cutlist.csv")
            file.writeText(buildCsv(project, parts, unitSystem))
            file
        }

    suspend fun exportCutMapPng(
        context: Context,
        project: CutProject,
        sheet: SheetLayout,
        unitSystem: UnitSystem,
    ): File =
        withContext(Dispatchers.IO) {
            val widthPx = 1600
            val heightPx = 1080
            val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            drawBlueprintPage(canvas, widthPx.toFloat(), heightPx.toFloat(), project, sheet, unitSystem)
            val file = File(exportsDir(context), "${slug(project.name)}_sheet${sheet.sheetIndex}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            bitmap.recycle()
            file
        }

    suspend fun exportBlueprintPdf(
        context: Context,
        project: CutProject,
        plan: CutPlanResult,
        unitSystem: UnitSystem,
    ): File =
        withContext(Dispatchers.IO) {
            val pdf = PdfDocument()
            try {
                val sheetsToDraw = plan.sheets.ifEmpty { return@withContext File(exportsDir(context), "empty.pdf") }
                sheetsToDraw.forEachIndexed { idx, sheet ->
                    val pageInfo = PdfDocument.PageInfo.Builder(842, 595, idx + 1).create()
                    val page = pdf.startPage(pageInfo)
                    drawBlueprintPage(page.canvas, 842f, 595f, project, sheet, unitSystem)
                    pdf.finishPage(page)
                }
                val file = File(exportsDir(context), "${slug(project.name)}_blueprint.pdf")
                FileOutputStream(file).use { out -> pdf.writeTo(out) }
                file
            } finally {
                pdf.close()
            }
        }

    fun shareFile(context: Context, file: File, mimeType: String, title: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent =
            Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, title)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    private fun drawBlueprintPage(
        canvas: Canvas,
        width: Float,
        height: Float,
        project: CutProject,
        sheet: SheetLayout,
        unitSystem: UnitSystem,
    ) {
        canvas.drawColor(Color.parseColor("#F7F2E8"))
        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1C1915")
                textSize = width * 0.024f
                isFakeBoldText = true
            }
        val subPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#575046")
                textSize = width * 0.015f
            }
        val margin = width * 0.05f
        canvas.drawText("${project.name} — Sheet #${sheet.sheetIndex} (${sheet.stockName})", margin, margin * 0.9f, titlePaint)
        val meta =
            String.format(
                Locale.US,
                "Stock: %s | Yield: %.1f%% | Waste: %.1f%% | Kerf: %s | Cuts: %d",
                DimensionFormatter.formatPair(sheet.stockLengthMm, sheet.stockWidthMm, unitSystem),
                sheet.yieldPercent,
                sheet.wastePercent,
                DimensionFormatter.formatKerf(project.kerfMm, unitSystem),
                sheet.cutSteps.size,
            )
        canvas.drawText(meta, margin, margin * 1.45f, subPaint)

        val drawTop = margin * 1.9f
        val availW = width - margin * 2f
        val availH = height - drawTop - margin
        val scale =
            minOf(
                availW / sheet.stockLengthMm.coerceAtLeast(1.0).toFloat(),
                availH / sheet.stockWidthMm.coerceAtLeast(1.0).toFloat(),
            )
        val originX = margin + (availW - sheet.stockLengthMm.toFloat() * scale) / 2f
        val originY = drawTop + (availH - sheet.stockWidthMm.toFloat() * scale) / 2f

        val sheetRect =
            RectF(
                originX,
                originY,
                originX + sheet.stockLengthMm.toFloat() * scale,
                originY + sheet.stockWidthMm.toFloat() * scale,
            )
        val sheetBg = Paint().apply { color = Color.parseColor("#EFE8DA") }
        val sheetBorder =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1D4ED8")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            }
        canvas.drawRect(sheetRect, sheetBg)
        canvas.drawRect(sheetRect, sheetBorder)

        drawPartsAndCuts(canvas, originX, originY, scale, sheet, unitSystem)
    }

    private fun drawPartsAndCuts(
        canvas: Canvas,
        originX: Float,
        originY: Float,
        scale: Float,
        sheet: SheetLayout,
        unitSystem: UnitSystem,
    ) {
        val fills = listOf("#DBEAFE", "#FDE3DC", "#DCFCE7", "#FEF3C7", "#E0E7FF", "#F3E8FF")
        val partStroke =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1C1915")
                style = Paint.Style.STROKE
                strokeWidth = 2f
            }
        val textPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1C1915")
                textSize = 14f
                textAlign = Paint.Align.CENTER
            }
        sheet.placedParts.forEach { part ->
            val rect =
                RectF(
                    originX + part.xMm.toFloat() * scale,
                    originY + part.yMm.toFloat() * scale,
                    originX + (part.xMm + part.lengthMm).toFloat() * scale,
                    originY + (part.yMm + part.widthMm).toFloat() * scale,
                )
            val fill = Paint().apply { color = Color.parseColor(fills[part.colorIndex % fills.size]) }
            canvas.drawRect(rect, fill)
            canvas.drawRect(rect, partStroke)
            if (rect.width() > 60f && rect.height() > 30f) {
                canvas.drawText(part.label.take(16), rect.centerX(), rect.centerY() - 2f, textPaint)
                val dim = DimensionFormatter.formatPair(part.lengthMm, part.widthMm, unitSystem)
                canvas.drawText(dim, rect.centerX(), rect.centerY() + 14f, textPaint)
            }
        }

        val offcutPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#2E7D32")
                style = Paint.Style.STROKE
                strokeWidth = 2f
                pathEffect = DashPathEffect(floatArrayOf(10f, 6f), 0f)
            }
        sheet.reusableOffcuts.forEach { offcut ->
            val rect =
                RectF(
                    originX + offcut.xMm.toFloat() * scale,
                    originY + offcut.yMm.toFloat() * scale,
                    originX + (offcut.xMm + offcut.lengthMm).toFloat() * scale,
                    originY + (offcut.yMm + offcut.widthMm).toFloat() * scale,
                )
            canvas.drawRect(rect, offcutPaint)
        }

        val kerfPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#D94826")
                strokeWidth = 2.5f
            }
        sheet.cutSteps.forEach { cut ->
            canvas.drawLine(
                originX + cut.x1Mm.toFloat() * scale,
                originY + cut.y1Mm.toFloat() * scale,
                originX + cut.x2Mm.toFloat() * scale,
                originY + cut.y2Mm.toFloat() * scale,
                kerfPaint,
            )
        }
    }

    private fun exportsDir(context: Context): File =
        File(context.filesDir, "exports").apply { mkdirs() }

    private fun slug(name: String): String =
        name.lowercase(Locale.US).replace(Regex("[^a-z0-9]+"), "_").trim('_').ifBlank { "kerfcraft" }

    private fun escapeCsv(value: String): String =
        if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
}
