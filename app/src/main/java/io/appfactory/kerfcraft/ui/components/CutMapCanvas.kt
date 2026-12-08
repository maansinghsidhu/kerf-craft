package io.appfactory.kerfcraft.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CenterFocusStrong
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material.icons.outlined.ZoomOut
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerInputScope
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.domain.engine.DimensionFormatter
import io.appfactory.kerfcraft.domain.model.GrainDirection
import io.appfactory.kerfcraft.domain.model.PlacedPart
import io.appfactory.kerfcraft.domain.model.SheetLayout
import io.appfactory.kerfcraft.domain.model.UnitSystem
import io.appfactory.kerfcraft.ui.theme.BlueprintPartPaletteDark
import io.appfactory.kerfcraft.ui.theme.BlueprintPartPaletteLight
import io.appfactory.kerfcraft.ui.theme.MonoDimensionStyle

/**
 * Interactive 2D Sheet Cut-Map Blueprint Canvas.
 * Supports pan, pinch-zoom, button zoom, tap-to-inspect part highlight,
 * carpenter-vermilion kerf cut lines, directional wood-grain arrows, and reusable offcut zones.
 */
@Composable
fun CutMapCanvasCard(
    sheet: SheetLayout,
    unitSystem: UnitSystem,
    edgeTrimMm: Double,
    selectedPart: PlacedPart?,
    onSelectPart: (PlacedPart?) -> Unit,
    hapticsEnabled: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val colors = MaterialTheme.colorScheme
    val darkTheme = colors.surface.luminance() < 0.5f
    val partPalette = if (darkTheme) BlueprintPartPaletteDark else BlueprintPartPaletteLight

    var zoom by remember(sheet.sheetIndex) { mutableFloatStateOf(1f) }
    var pan by remember(sheet.sheetIndex) { mutableStateOf(Offset.Zero) }

    Surface(
        modifier = modifier.fillMaxWidth().testTag("cutmap_canvas_card"),
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        tonalElevation = 1.dp,
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            CanvasToolbarRow(
                sheet = sheet,
                unitSystem = unitSystem,
                zoom = zoom,
                onZoomIn = { zoom = (zoom * 1.25f).coerceIn(0.8f, 3.5f) },
                onZoomOut = { zoom = (zoom / 1.25f).coerceIn(0.8f, 3.5f) },
                onReset = {
                    zoom = 1f
                    pan = Offset.Zero
                },
            )
            CutMapViewport(
                sheet = sheet,
                unitSystem = unitSystem,
                edgeTrimMm = edgeTrimMm,
                selectedPart = selectedPart,
                partPalette = partPalette,
                zoom = zoom,
                pan = pan,
                onTransform = { nextZoom, nextPan ->
                    zoom = nextZoom
                    pan = nextPan
                },
                onSelectPart = { hit ->
                    if (hapticsEnabled && (hit != null || selectedPart != null)) {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onSelectPart(hit)
                },
            )
            CanvasLegendRow(
                kerfColor = colors.primary,
                grainColor = colors.secondary,
                offcutColor = colors.tertiary,
            )
            AnimatedVisibility(visible = selectedPart != null) {
                selectedPart?.let { SelectedPartInspector(part = it, unitSystem = unitSystem) }
            }
        }
    }
}

private class CutMapPaintResources(
    val labelPaint: android.graphics.Paint,
    val dimPaint: android.graphics.Paint,
    val trimDash: PathEffect,
    val offcutDash: PathEffect,
)

@Composable
private fun rememberCutMapPaints(): CutMapPaintResources {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val trimDash = remember { PathEffect.dashPathEffect(floatArrayOf(6f, 4f)) }
    val offcutDash = remember { PathEffect.dashPathEffect(floatArrayOf(10f, 6f)) }
    val labelTextPx = with(density) { 9.5f.sp.toPx() }
    val dimTextPx = with(density) { 8.sp.toPx() }
    val labelPaint =
        remember(colors.onSurface, labelTextPx) {
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.onSurface.toArgb()
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = labelTextPx
                isFakeBoldText = true
            }
        }
    val dimPaint =
        remember(colors.onSurface, dimTextPx) {
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                color = colors.onSurface.copy(alpha = 0.85f).toArgb()
                textAlign = android.graphics.Paint.Align.CENTER
                textSize = dimTextPx
            }
        }
    return remember(labelPaint, dimPaint, trimDash, offcutDash) {
        CutMapPaintResources(labelPaint, dimPaint, trimDash, offcutDash)
    }
}

@Composable
private fun rememberViewportSemanticsModifier(
    sheet: SheetLayout,
    unitSystem: UnitSystem,
    onSelectPart: (PlacedPart?) -> Unit,
): Modifier {
    val currentOnSelect by rememberUpdatedState(onSelectPart)
    val sheetSummary =
        stringResource(io.appfactory.kerfcraft.R.string.canvas_sheet_title, sheet.sheetIndex, sheet.stockName) +
            " · " +
            stringResource(io.appfactory.kerfcraft.R.string.cutmap_parts_header, sheet.placedParts.size)
    val a11yActions =
        remember(sheet.placedParts, unitSystem) {
            sheet.placedParts.distinctBy { it.partId to it.instanceIndex }.take(12).map { part ->
                val dims = DimensionFormatter.formatPair(part.lengthMm, part.widthMm, unitSystem)
                CustomAccessibilityAction("${part.label} (#${part.instanceIndex}) $dims") {
                    currentOnSelect(part)
                    true
                }
            }
        }
    return Modifier.semantics {
        contentDescription = sheetSummary
        customActions = a11yActions
    }
}

@Composable
private fun CutMapViewport(
    sheet: SheetLayout,
    unitSystem: UnitSystem,
    edgeTrimMm: Double,
    selectedPart: PlacedPart?,
    partPalette: List<Color>,
    zoom: Float,
    pan: Offset,
    onTransform: (Float, Offset) -> Unit,
    onSelectPart: (PlacedPart?) -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val animatedZoom by animateFloatAsState(targetValue = zoom, label = "cutmap_zoom")
    val paints = rememberCutMapPaints()
    val a11yModifier = rememberViewportSemanticsModifier(sheet, unitSystem, onSelectPart)
    val currentSheet by rememberUpdatedState(sheet)
    val currentZoom by rememberUpdatedState(zoom)
    val currentPan by rememberUpdatedState(pan)
    val currentOnTransform by rememberUpdatedState(onTransform)
    val currentOnSelect by rememberUpdatedState(onSelectPart)

    Box(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(260.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(colors.surface)
            .border(1.dp, colors.outlineVariant, RoundedCornerShape(12.dp))
            .then(a11yModifier)
            .testTag("cutmap_canvas_viewport")
            .pointerInput(Unit) {
                detectBlueprintTransform(
                    zoomProvider = { currentZoom },
                    panProvider = { currentPan },
                    onTransform = currentOnTransform,
                )
            }.pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    val hit =
                        findTappedPart(
                            tap = tapOffset,
                            canvasSize = Size(size.width.toFloat(), size.height.toFloat()),
                            sheet = currentSheet,
                            zoom = currentZoom,
                            pan = currentPan,
                        )
                    currentOnSelect(hit)
                }
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawBlueprintGrid(colors.outlineVariant.copy(alpha = 0.32f))
            withTransform({
                translate(left = pan.x, top = pan.y)
                scale(scaleX = animatedZoom, scaleY = animatedZoom, pivot = center)
            }) {
                drawSheetBlueprint(
                    sheet = sheet,
                    unitSystem = unitSystem,
                    edgeTrimMm = edgeTrimMm,
                    selectedPart = selectedPart,
                    partPalette = partPalette,
                    frameColor = colors.secondary,
                    kerfColor = colors.primary,
                    offcutColor = colors.tertiary,
                    inkColor = colors.onSurface,
                    sheetFill = colors.surfaceContainerLow,
                    labelPaint = paints.labelPaint,
                    dimPaint = paints.dimPaint,
                    trimDash = paints.trimDash,
                    offcutDash = paints.offcutDash,
                )
            }
        }
    }
}

@Composable
private fun CanvasToolbarRow(
    sheet: SheetLayout,
    unitSystem: UnitSystem,
    zoom: Float,
    onZoomIn: () -> Unit,
    onZoomOut: () -> Unit,
    onReset: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text =
                stringResource(
                    R.string.canvas_sheet_title,
                    sheet.sheetIndex,
                    localizedMaterialName(sheet.stockName),
                ),
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = DimensionFormatter.formatPair(sheet.stockLengthMm, sheet.stockWidthMm, unitSystem),
                style = MonoDimensionStyle,
                color = MaterialTheme.colorScheme.secondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onZoomOut, modifier = Modifier.testTag("canvas_zoom_out")) {
                Icon(Icons.Outlined.ZoomOut, contentDescription = stringResource(R.string.cd_canvas_zoom_out))
            }
            Text(
                text = "${(zoom * 100).toInt()}%",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
            )
            IconButton(onClick = onZoomIn, modifier = Modifier.testTag("canvas_zoom_in")) {
                Icon(Icons.Outlined.ZoomIn, contentDescription = stringResource(R.string.cd_canvas_zoom_in))
            }
            IconButton(onClick = onReset, modifier = Modifier.testTag("canvas_zoom_reset")) {
                Icon(
                    Icons.Outlined.CenterFocusStrong,
                    contentDescription = stringResource(R.string.cd_canvas_zoom_reset),
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CanvasLegendRow(kerfColor: Color, grainColor: Color, offcutColor: Color) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        LegendDot(color = kerfColor, label = stringResource(R.string.legend_saw_kerf))
        LegendDot(color = grainColor, label = stringResource(R.string.legend_grain_lock))
        LegendDot(color = offcutColor, label = stringResource(R.string.legend_reusable_offcut))
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Box(
            modifier =
            Modifier
                .size(8.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SelectedPartInspector(part: PlacedPart, unitSystem: UnitSystem) {
    Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier.fillMaxWidth().testTag("selected_part_inspector"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.canvas_part_instance, part.label, part.instanceIndex),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text =
                    stringResource(
                        R.string.part_grain_banding,
                        stringResource(part.grainLock.labelRes),
                        localizedEdgeBandingSummary(part.edgeBanding),
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = DimensionFormatter.formatPair(part.lengthMm, part.widthMm, unitSystem),
                style = MonoDimensionStyle,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                maxLines = 1,
            )
        }
    }
}

private fun DrawScope.drawBlueprintGrid(gridColor: Color) {
    val step = 28.dp.toPx()
    var x = step
    while (x < size.width) {
        drawLine(gridColor, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1f)
        x += step
    }
    var y = step
    while (y < size.height) {
        drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1f)
        y += step
    }
}

private data class SheetProjection(val originX: Float, val originY: Float, val scale: Float)

private fun computeProjection(canvasSize: Size, sheet: SheetLayout): SheetProjection {
    val pad = 28f
    val availW = (canvasSize.width - pad * 2f).coerceAtLeast(10f)
    val availH = (canvasSize.height - pad * 2f).coerceAtLeast(10f)
    val scale =
        minOf(
            availW / sheet.stockLengthMm.coerceAtLeast(1.0).toFloat(),
            availH / sheet.stockWidthMm.coerceAtLeast(1.0).toFloat(),
        )
    val drawnW = sheet.stockLengthMm.toFloat() * scale
    val drawnH = sheet.stockWidthMm.toFloat() * scale
    return SheetProjection(
        originX = (canvasSize.width - drawnW) / 2f,
        originY = (canvasSize.height - drawnH) / 2f,
        scale = scale,
    )
}

private fun findTappedPart(tap: Offset, canvasSize: Size, sheet: SheetLayout, zoom: Float, pan: Offset): PlacedPart? {
    val cx = canvasSize.width / 2f
    val cy = canvasSize.height / 2f
    val unshiftedX = (tap.x - pan.x - cx) / zoom + cx
    val unshiftedY = (tap.y - pan.y - cy) / zoom + cy
    val proj = computeProjection(canvasSize, sheet)
    val mmX = (unshiftedX - proj.originX) / proj.scale
    val mmY = (unshiftedY - proj.originY) / proj.scale
    return sheet.placedParts.firstOrNull { part ->
        mmX >= part.xMm &&
            mmX <= part.xMm + part.lengthMm &&
            mmY >= part.yMm &&
            mmY <= part.yMm + part.widthMm
    }
}

@Suppress("LongParameterList")
private fun DrawScope.drawSheetBlueprint(
    sheet: SheetLayout,
    unitSystem: UnitSystem,
    edgeTrimMm: Double,
    selectedPart: PlacedPart?,
    partPalette: List<Color>,
    frameColor: Color,
    kerfColor: Color,
    offcutColor: Color,
    inkColor: Color,
    sheetFill: Color,
    labelPaint: android.graphics.Paint,
    dimPaint: android.graphics.Paint,
    trimDash: PathEffect,
    offcutDash: PathEffect,
) {
    val proj = computeProjection(size, sheet)
    val sheetW = sheet.stockLengthMm.toFloat() * proj.scale
    val sheetH = sheet.stockWidthMm.toFloat() * proj.scale

    drawRect(color = sheetFill, topLeft = Offset(proj.originX, proj.originY), size = Size(sheetW, sheetH))
    drawRect(
        color = frameColor,
        topLeft = Offset(proj.originX, proj.originY),
        size = Size(sheetW, sheetH),
        style = Stroke(width = 2.5f),
    )

    if (!sheet.isOffcutStock && edgeTrimMm > 0.0) {
        val trimPx = edgeTrimMm.toFloat() * proj.scale
        drawRect(
            color = frameColor.copy(alpha = 0.45f),
            topLeft = Offset(proj.originX + trimPx, proj.originY + trimPx),
            size = Size((sheetW - trimPx * 2f).coerceAtLeast(1f), (sheetH - trimPx * 2f).coerceAtLeast(1f)),
            style = Stroke(width = 1.2f, pathEffect = trimDash),
        )
    }

    drawPlacedParts(
        sheet = sheet,
        proj = proj,
        unitSystem = unitSystem,
        selectedPart = selectedPart,
        partPalette = partPalette,
        grainColor = frameColor,
        inkColor = inkColor,
        labelPaint = labelPaint,
        dimPaint = dimPaint,
    )
    drawReusableOffcuts(sheet, proj, offcutColor, offcutDash)
    drawKerfCuts(sheet, proj, kerfColor)
}

@Suppress("LongParameterList")
private fun DrawScope.drawPlacedParts(
    sheet: SheetLayout,
    proj: SheetProjection,
    unitSystem: UnitSystem,
    selectedPart: PlacedPart?,
    partPalette: List<Color>,
    grainColor: Color,
    inkColor: Color,
    labelPaint: android.graphics.Paint,
    dimPaint: android.graphics.Paint,
) {
    sheet.placedParts.forEach { part ->
        val left = proj.originX + part.xMm.toFloat() * proj.scale
        val top = proj.originY + part.yMm.toFloat() * proj.scale
        val w = part.lengthMm.toFloat() * proj.scale
        val h = part.widthMm.toFloat() * proj.scale
        val isSelected =
            selectedPart != null &&
                selectedPart.partId == part.partId &&
                selectedPart.instanceIndex == part.instanceIndex

        drawRect(
            color = partPalette[Math.floorMod(part.colorIndex, partPalette.size)],
            topLeft = Offset(left, top),
            size = Size(w, h),
        )
        drawRect(
            color = if (isSelected) grainColor else inkColor.copy(alpha = 0.7f),
            topLeft = Offset(left, top),
            size = Size(w, h),
            style = Stroke(width = if (isSelected) 4f else 1.5f),
        )

        if (part.grainLock != GrainDirection.NONE && w > 28f && h > 16f) {
            val midY = top + h * 0.22f
            drawLine(
                color = grainColor.copy(alpha = 0.65f),
                start = Offset(left + 8f, midY),
                end = Offset(left + w - 8f, midY),
                strokeWidth = 1.6f,
            )
        }

        val lineGap = (labelPaint.textSize * 0.25f).coerceAtLeast(2f)
        val minTextHeight = labelPaint.textSize + dimPaint.textSize + lineGap + 6f
        val minTextWidth = (labelPaint.textSize * 3.2f).coerceAtLeast(48f)
        if (w > minTextWidth && h > minTextHeight) {
            val centerY = top + h / 2f
            val labelY = centerY - (lineGap / 2f)
            val dimY = centerY + dimPaint.textSize + (lineGap / 2f)
            drawContext.canvas.nativeCanvas.drawText(part.label.take(12), left + w / 2f, labelY, labelPaint)
            val dim = DimensionFormatter.formatPair(part.lengthMm, part.widthMm, unitSystem)
            drawContext.canvas.nativeCanvas.drawText(dim, left + w / 2f, dimY, dimPaint)
        }
    }
}

private fun DrawScope.drawReusableOffcuts(
    sheet: SheetLayout,
    proj: SheetProjection,
    offcutColor: Color,
    offcutDash: PathEffect,
) {
    sheet.reusableOffcuts.forEach { offcut ->
        val left = proj.originX + offcut.xMm.toFloat() * proj.scale
        val top = proj.originY + offcut.yMm.toFloat() * proj.scale
        val w = offcut.lengthMm.toFloat() * proj.scale
        val h = offcut.widthMm.toFloat() * proj.scale
        drawRect(color = offcutColor.copy(alpha = 0.14f), topLeft = Offset(left, top), size = Size(w, h))
        drawRect(
            color = offcutColor,
            topLeft = Offset(left, top),
            size = Size(w, h),
            style = Stroke(width = 2f, pathEffect = offcutDash),
        )
    }
}

private fun DrawScope.drawKerfCuts(sheet: SheetLayout, proj: SheetProjection, kerfColor: Color) {
    sheet.cutSteps.forEach { cut ->
        val x1 = proj.originX + cut.x1Mm.toFloat() * proj.scale
        val y1 = proj.originY + cut.y1Mm.toFloat() * proj.scale
        val x2 = proj.originX + cut.x2Mm.toFloat() * proj.scale
        val y2 = proj.originY + cut.y2Mm.toFloat() * proj.scale
        drawLine(color = kerfColor, start = Offset(x1, y1), end = Offset(x2, y2), strokeWidth = 2.6f)
    }
}

private suspend fun PointerInputScope.detectBlueprintTransform(
    zoomProvider: () -> Float,
    panProvider: () -> Offset,
    onTransform: (Float, Offset) -> Unit,
) {
    awaitEachGesture {
        awaitFirstDown(requireUnconsumed = false)
        do {
            val event = awaitPointerEvent()
            val pointerCount = event.changes.count { it.pressed }
            val activeZoom = zoomProvider()
            val activePan = panProvider()
            val isZoomed = activeZoom > 1.01f || activePan != Offset.Zero
            if (pointerCount > 1 || isZoomed) {
                val zoomChange = event.calculateZoom()
                val panChange = event.calculatePan()
                if (zoomChange != 1f || panChange != Offset.Zero) {
                    val nextZoom = (activeZoom * zoomChange).coerceIn(0.8f, 3.5f)
                    val nextPan =
                        Offset(
                            x = (activePan.x + panChange.x).coerceIn(-400f, 400f),
                            y = (activePan.y + panChange.y).coerceIn(-300f, 300f),
                        )
                    onTransform(nextZoom, nextPan)
                    event.changes.forEach { if (it.positionChanged()) it.consume() }
                }
            }
        } while (event.changes.any { it.pressed })
    }
}
