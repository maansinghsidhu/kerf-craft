package io.appfactory.kerfcraft.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.ui.theme.MonoDimensionStyle

/**
 * Custom Japanese Joinery & Blueprint Workshop vector illustration card
 * used as branded hero artwork on Auth & Subscription screens.
 */
@Composable
fun WorkshopBlueprintHero(title: String, subtitle: String, badgeText: String? = null, modifier: Modifier = Modifier) {
    val colors = MaterialTheme.colorScheme
    Surface(
        shape = MaterialTheme.shapes.large,
        color = colors.surfaceContainerLow,
        modifier = modifier.fillMaxWidth(),
    ) {
        Box(modifier = Modifier.fillMaxWidth().heightIn(min = 148.dp)) {
            BlueprintHeroCanvas(
                gridColor = colors.outlineVariant.copy(alpha = 0.40f),
                frameColor = colors.secondary,
                kerfColor = colors.primary,
                offcutColor = colors.tertiary,
            )
            Column(
                modifier = Modifier.fillMaxWidth().heightIn(min = 148.dp).padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = stringResource(R.string.hero_blueprint_tag),
                        style = MonoDimensionStyle,
                        color = colors.secondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (badgeText != null) {
                        Surface(
                            shape = MaterialTheme.shapes.extraSmall,
                            color = colors.primaryContainer,
                        ) {
                            Text(
                                text = badgeText,
                                style = MaterialTheme.typography.labelSmall,
                                color = colors.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                maxLines = 1,
                            )
                        }
                    }
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = colors.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun BlueprintHeroCanvas(gridColor: Color, frameColor: Color, kerfColor: Color, offcutColor: Color) {
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Canvas(modifier = Modifier.fillMaxSize()) {
        val step = 24.dp.toPx()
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

        // Trailing-side blueprint panel & carpenter-vermilion saw kerf cut (mirrored for RTL)
        val boxW = size.width * 0.27f
        val boxH = size.height * 0.44f
        val left = if (isRtl) 14.dp.toPx() else size.width - boxW - 14.dp.toPx()
        val top = 12.dp.toPx()

        drawRect(color = frameColor.copy(alpha = 0.06f), topLeft = Offset(left, top), size = Size(boxW, boxH))
        drawRect(
            color = frameColor.copy(alpha = 0.30f),
            topLeft = Offset(left, top),
            size = Size(boxW, boxH),
            style = Stroke(width = 1.4f),
        )
        // Reusable offcut inset
        drawRect(
            color = offcutColor.copy(alpha = 0.32f),
            topLeft = Offset(left + boxW * 0.56f, top + 5.dp.toPx()),
            size = Size(boxW * 0.38f, boxH - 10.dp.toPx()),
            style = Stroke(width = 1.2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))),
        )
        // Vermilion saw kerf cut line + dovetail tooth accent
        val kerfX = left + boxW * 0.52f
        drawLine(
            color = kerfColor.copy(alpha = 0.55f),
            start = Offset(kerfX, top - 4.dp.toPx()),
            end = Offset(kerfX, top + boxH + 4.dp.toPx()),
            strokeWidth = 2.0f,
        )
        val dovetail = Path().apply {
            moveTo(left + 10.dp.toPx(), top + boxH * 0.35f)
            lineTo(left + 22.dp.toPx(), top + boxH * 0.25f)
            lineTo(left + 22.dp.toPx(), top + boxH * 0.55f)
            lineTo(left + 10.dp.toPx(), top + boxH * 0.45f)
            close()
        }
        drawPath(dovetail, color = kerfColor.copy(alpha = 0.22f))
    }
}
