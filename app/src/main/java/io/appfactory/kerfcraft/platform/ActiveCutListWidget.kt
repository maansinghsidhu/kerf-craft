package io.appfactory.kerfcraft.platform

import android.content.Context
import android.content.Intent
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.material3.ColorProviders
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.appfactory.kerfcraft.KerfCraftApplication
import io.appfactory.kerfcraft.MainActivity
import io.appfactory.kerfcraft.R
import io.appfactory.kerfcraft.data.repository.WidgetCutSnapshot
import kotlinx.coroutines.flow.first
import java.util.Locale

private data class WidgetStrings(
    val header: String,
    val boardFtChip: String,
    val sheetsSuffix: String,
    val wasteSuffix: String,
    val footerText: String,
)

private val KerfCraftWidgetColors =
    ColorProviders(
        light =
        lightColorScheme(
            primary = Color(0xFFC43B1B),
            onPrimary = Color.White,
            primaryContainer = Color(0xFFFDE3DC),
            onPrimaryContainer = Color(0xFF5E1707),
            secondary = Color(0xFF1D4ED8),
            onSecondary = Color.White,
            tertiary = Color(0xFF2E7D32),
            surface = Color(0xFFF7F2E8),
            onSurface = Color(0xFF1C1915),
        ),
        dark =
        darkColorScheme(
            primary = Color(0xFFF26D4B),
            onPrimary = Color(0xFF2E0A02),
            primaryContainer = Color(0xFF5E1D0E),
            onPrimaryContainer = Color(0xFFFFDAD0),
            secondary = Color(0xFF60A5FA),
            onSecondary = Color(0xFF0B2249),
            tertiary = Color(0xFF66BB6A),
            surface = Color(0xFF161412),
            onSurface = Color(0xFFF4EFE6),
        ),
    )

/**
 * Resizable Jetpack Glance Home Screen Widget:
 * "Active Cut-List Sheets & Waste %" with quick-launch buttons for Cut-Map & Board-Foot Calc.
 */
class ActiveCutListWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(setOf(SMALL, MEDIUM, LARGE))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val localizedContext = AppLocaleManager.wrapContext(context)
        val snapshot =
            runCatching {
                val app = context.applicationContext as KerfCraftApplication
                val activeId =
                    app.container.preferencesRepository.preferences
                        .first()
                        .activeProjectId
                app.container.repository.snapshotForWidget(activeId)
            }.getOrElse {
                WidgetCutSnapshot(
                    projectName = localizedContext.getString(R.string.app_name),
                    materialName = localizedContext.getString(R.string.widget_default_material),
                    sheetCount = 1,
                    partCount = 10,
                    yieldPercent = 82.4,
                    wastePercent = 17.6,
                )
            }
        val strings =
            WidgetStrings(
                header = localizedContext.getString(R.string.widget_header),
                boardFtChip = localizedContext.getString(R.string.widget_board_ft_chip),
                sheetsSuffix = localizedContext.getString(R.string.widget_sheets_suffix),
                wasteSuffix = localizedContext.getString(R.string.widget_waste_suffix),
                footerText =
                localizedContext.getString(
                    R.string.widget_footer_summary,
                    snapshot.materialName,
                    snapshot.partCount,
                ),
            )

        provideContent {
            GlanceTheme(colors = KerfCraftWidgetColors) {
                WidgetContent(context = context, snapshot = snapshot, strings = strings)
            }
        }
    }

    companion object {
        val SMALL = DpSize(120.dp, 110.dp)
        val MEDIUM = DpSize(240.dp, 110.dp)
        val LARGE = DpSize(240.dp, 200.dp)
    }
}

@Composable
private fun WidgetContent(context: Context, snapshot: WidgetCutSnapshot, strings: WidgetStrings) {
    val size = LocalSize.current
    val openCutMap = buildWidgetIntent(context, MainActivity.ACTION_OPEN_CUTMAP)
    val openBoardFoot = buildWidgetIntent(context, MainActivity.ACTION_BOARD_FOOT)

    Column(
        modifier =
        GlanceModifier
            .fillMaxSize()
            .background(GlanceTheme.colors.surface)
            .cornerRadius(20.dp)
            .padding(12.dp)
            .clickable(actionStartActivity(openCutMap)),
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = strings.header,
                style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 11.sp),
                modifier = GlanceModifier.defaultWeight(),
            )
            if (size.width >= 190.dp) {
                Box(
                    modifier =
                    GlanceModifier
                        .background(GlanceTheme.colors.secondary)
                        .cornerRadius(8.dp)
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                        .clickable(actionStartActivity(openBoardFoot)),
                ) {
                    Text(
                        text = strings.boardFtChip,
                        style =
                        TextStyle(
                            color = GlanceTheme.colors.onSecondary,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                        ),
                    )
                }
            }
        }
        Spacer(GlanceModifier.height(4.dp))
        Text(
            text = snapshot.projectName,
            style = TextStyle(color = GlanceTheme.colors.onSurface, fontWeight = FontWeight.Bold, fontSize = 14.sp),
            maxLines = 1,
        )
        Spacer(GlanceModifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "${snapshot.sheetCount}",
                style = TextStyle(color = GlanceTheme.colors.primary, fontWeight = FontWeight.Bold, fontSize = 22.sp),
            )
            Text(
                text = strings.sheetsSuffix,
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
            )
            Spacer(GlanceModifier.width(10.dp))
            Text(
                text = String.format(Locale.US, "%.0f%%", snapshot.wastePercent),
                style = TextStyle(color = GlanceTheme.colors.tertiary, fontWeight = FontWeight.Bold, fontSize = 22.sp),
            )
            Text(
                text = strings.wasteSuffix,
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 12.sp),
            )
        }
        if (size.height >= 150.dp) {
            Spacer(GlanceModifier.height(6.dp))
            Text(
                text = strings.footerText,
                style = TextStyle(color = GlanceTheme.colors.onSurface, fontSize = 11.sp),
                maxLines = 1,
            )
        }
    }
}

private fun buildWidgetIntent(context: Context, actionName: String): Intent =
    Intent(context, MainActivity::class.java).apply {
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        action = actionName
    }

class ActiveCutListWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ActiveCutListWidget()
}
