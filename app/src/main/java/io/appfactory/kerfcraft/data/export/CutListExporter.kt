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
import io.appfactory.kerfcraft.domain.model.WorkshopBackupPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

private data class BlueprintPageSpec(
    val width: Float,
    val height: Float,
    val project: CutProject,
    val sheet: SheetLayout,
    val unitSystem: UnitSystem,
)

private data class BlueprintOrigin(val originX: Float, val originY: Float, val scale: Float)

class CutListExporter {
    fun buildPlainTextSummary(
        project: CutProject,
        parts: List<CutPart>,
        plan: CutPlanResult,
        unitSystem: UnitSystem,
    ): String = buildString {
        val stockSize = DimensionFormatter.formatPair(project.stockLengthMm, project.stockWidthMm, unitSystem)
        appendLine("KERFCRAFT SHOP CUT LIST")
        appendLine("Project: ${project.name}")
        appendLine("Stock: ${project.materialName} ($stockSize)")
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

    fun buildCsv(project: CutProject, parts: List<CutPart>, unitSystem: UnitSystem): String = buildString {
        appendLine("Project,PartLabel,Quantity,Length,Width,LengthMm,WidthMm,GrainLock,EdgeBanding")
        parts.forEach { part ->
            val safeProject = escapeCsvField(project.name)
            val safeLabel = escapeCsvField(part.label)
            val lenText = escapeCsvField(DimensionFormatter.formatDimension(part.lengthMm, unitSystem))
            val widText = escapeCsvField(DimensionFormatter.formatDimension(part.widthMm, unitSystem))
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
    ): File = withContext(Dispatchers.IO) {
        val file = File(exportsDir(context), "${slugifyFileName(project.name)}_cutlist.txt")
        file.writeText(buildPlainTextSummary(project, parts, plan, unitSystem))
        file
    }

    suspend fun exportCsvFile(
        context: Context,
        project: CutProject,
        parts: List<CutPart>,
        unitSystem: UnitSystem,
    ): File = withContext(Dispatchers.IO) {
        val file = File(exportsDir(context), "${slugifyFileName(project.name)}_cutlist.csv")
        file.writeText(buildCsv(project, parts, unitSystem))
        file
    }

    suspend fun exportCutMapPng(
        context: Context,
        project: CutProject,
        sheet: SheetLayout,
        unitSystem: UnitSystem,
    ): File = withContext(Dispatchers.IO) {
        val widthPx = 1600
        val heightPx = 1080
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            val spec = BlueprintPageSpec(widthPx.toFloat(), heightPx.toFloat(), project, sheet, unitSystem)
            drawBlueprintPage(canvas, spec)
            val file = File(exportsDir(context), "${slugifyFileName(project.name)}_sheet${sheet.sheetIndex}.png")
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            file
        } finally {
            bitmap.recycle()
        }
    }

    suspend fun exportBlueprintPdf(
        context: Context,
        project: CutProject,
        plan: CutPlanResult,
        unitSystem: UnitSystem,
    ): File = withContext(Dispatchers.IO) {
        require(plan.sheets.isNotEmpty()) { "Cut plan has no sheets to export." }
        val pdf = PdfDocument()
        try {
            plan.sheets.forEachIndexed { idx, sheet ->
                val pageInfo = PdfDocument.PageInfo.Builder(842, 595, idx + 1).create()
                val page = pdf.startPage(pageInfo)
                drawBlueprintPage(page.canvas, BlueprintPageSpec(842f, 595f, project, sheet, unitSystem))
                pdf.finishPage(page)
            }
            val file = File(exportsDir(context), "${slugifyFileName(project.name)}_blueprint.pdf")
            FileOutputStream(file).use { out -> pdf.writeTo(out) }
            file
        } finally {
            pdf.close()
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, title: String): Result<Unit> = runCatching {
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

    private fun drawBlueprintPage(canvas: Canvas, spec: BlueprintPageSpec) {
        canvas.drawColor(Color.parseColor("#F7F2E8"))
        val titlePaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1C1915")
                textSize = spec.width * 0.024f
                isFakeBoldText = true
            }
        val subPaint =
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#575046")
                textSize = spec.width * 0.015f
            }
        val margin = spec.width * 0.05f
        val heading = "${spec.project.name} — Sheet #${spec.sheet.sheetIndex} (${spec.sheet.stockName})"
        canvas.drawText(heading, margin, margin * 0.9f, titlePaint)
        val meta =
            String.format(
                Locale.US,
                "Stock: %s | Yield: %.1f%% | Waste: %.1f%% | Kerf: %s | Cuts: %d",
                DimensionFormatter.formatPair(spec.sheet.stockLengthMm, spec.sheet.stockWidthMm, spec.unitSystem),
                spec.sheet.yieldPercent,
                spec.sheet.wastePercent,
                DimensionFormatter.formatKerf(spec.project.kerfMm, spec.unitSystem),
                spec.sheet.cutSteps.size,
            )
        canvas.drawText(meta, margin, margin * 1.45f, subPaint)

        val drawTop = margin * 1.9f
        val availW = spec.width - margin * 2f
        val availH = spec.height - drawTop - margin
        val scale =
            minOf(
                availW /
                    spec.sheet.stockLengthMm
                        .coerceAtLeast(1.0)
                        .toFloat(),
                availH /
                    spec.sheet.stockWidthMm
                        .coerceAtLeast(1.0)
                        .toFloat(),
            )
        val origin =
            BlueprintOrigin(
                originX = margin + (availW - spec.sheet.stockLengthMm.toFloat() * scale) / 2f,
                originY = drawTop + (availH - spec.sheet.stockWidthMm.toFloat() * scale) / 2f,
                scale = scale,
            )
        val sheetRect =
            RectF(
                origin.originX,
                origin.originY,
                origin.originX + spec.sheet.stockLengthMm.toFloat() * scale,
                origin.originY + spec.sheet.stockWidthMm.toFloat() * scale,
            )
        canvas.drawRect(sheetRect, Paint().apply { color = Color.parseColor("#EFE8DA") })
        canvas.drawRect(
            sheetRect,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#1D4ED8")
                style = Paint.Style.STROKE
                strokeWidth = 3f
            },
        )
        drawPartsAndCuts(canvas, origin, spec.sheet, spec.unitSystem)
    }

    private fun drawPartsAndCuts(canvas: Canvas, origin: BlueprintOrigin, sheet: SheetLayout, unitSystem: UnitSystem) {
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
                    origin.originX + part.xMm.toFloat() * origin.scale,
                    origin.originY + part.yMm.toFloat() * origin.scale,
                    origin.originX + (part.xMm + part.lengthMm).toFloat() * origin.scale,
                    origin.originY + (part.yMm + part.widthMm).toFloat() * origin.scale,
                )
            val fill = Paint().apply { color = Color.parseColor(fills[Math.floorMod(part.colorIndex, fills.size)]) }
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
                    origin.originX + offcut.xMm.toFloat() * origin.scale,
                    origin.originY + offcut.yMm.toFloat() * origin.scale,
                    origin.originX + (offcut.xMm + offcut.lengthMm).toFloat() * origin.scale,
                    origin.originY + (offcut.yMm + offcut.widthMm).toFloat() * origin.scale,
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
                origin.originX + cut.x1Mm.toFloat() * origin.scale,
                origin.originY + cut.y1Mm.toFloat() * origin.scale,
                origin.originX + cut.x2Mm.toFloat() * origin.scale,
                origin.originY + cut.y2Mm.toFloat() * origin.scale,
                kerfPaint,
            )
        }
    }

    private fun exportsDir(context: Context): File = File(context.filesDir, "exports").apply { mkdirs() }
}

private val sharedBackupJson =
    Json {
        prettyPrint = false
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

fun CutListExporter.encodeBackupJson(payload: WorkshopBackupPayload): String = sharedBackupJson.encodeToString(payload)

fun CutListExporter.decodeBackupJson(rawJson: String): WorkshopBackupPayload =
    sharedBackupJson.decodeFromString(rawJson)

suspend fun CutListExporter.exportBackupJsonFile(context: Context, payload: WorkshopBackupPayload): File =
    withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val file = File(dir, "kerfcraft_workshop_backup.json")
        file.writeText(encodeBackupJson(payload))
        file
    }

suspend fun CutListExporter.clearExportCache(@Suppress("UNUSED_RECEIVER") context: Context): Int =
    withContext(Dispatchers.IO) {
        val dir = File(context.filesDir, "exports")
        if (!dir.exists()) return@withContext 0
        val files = dir.listFiles().orEmpty()
        var deleted = 0
        files.forEach { file ->
            if (file.isFile && file.delete()) deleted++
        }
        deleted
    }

private const val MAX_FILENAME_SLUG_CHARS = 64

private fun slugifyFileName(name: String): String = name
    .lowercase(Locale.US)
    .replace(Regex("[^a-z0-9]+"), "_")
    .trim('_')
    .take(MAX_FILENAME_SLUG_CHARS)
    .trimEnd('_')
    .ifBlank { "kerfcraft" }

private fun escapeCsvField(value: String): String =
    if (value.contains(',') || value.contains('"') || value.contains('\n')) {
        "\"${value.replace("\"", "\"\"")}\""
    } else {
        value
    }
