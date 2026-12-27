package com.northfield.slabyard.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.northfield.slabyard.MainActivity
import com.northfield.slabyard.R
import com.northfield.slabyard.data.local.SlabYardPreferencesDataStore
import com.northfield.slabyard.domain.engine.ConcreteMathEngine
import com.northfield.slabyard.domain.engine.FeetInchParser

class SlabYardGlanceWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val prefs = SlabYardPreferencesDataStore(context).getSnapshot()
        val input = prefs.activeClipboardInput
        val result = ConcreteMathEngine.calculate(input)

        provideContent {
            GlanceTheme {
                WidgetContent(
                    context = context,
                    jobName = input.name.ifBlank { input.shape.label },
                    orderYards = FeetInchParser.formatDecimal(result.orderCubicYards),
                    truckCount = result.truckSplits.size,
                    wastePercent = FeetInchParser.formatDecimal(input.wastePercent, 0),
                    bags80 = result.bags80Lb,
                    launchTimerIntent =
                        Intent(context, MainActivity::class.java).apply {
                            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                            putExtra(PourTimerNotificationHelper.EXTRA_START_POUR_TIMER, true)
                        },
                )
            }
        }
    }

    @Composable
    private fun WidgetContent(
        context: Context,
        jobName: String,
        orderYards: String,
        truckCount: Int,
        wastePercent: String,
        bags80: Int,
        launchTimerIntent: Intent,
    ) {
        Column(
            modifier =
                GlanceModifier
                    .fillMaxSize()
                    .background(GlanceTheme.colors.surface)
                    .padding(12.dp)
                    .clickable(actionStartActivity(launchTimerIntent)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = context.getString(R.string.widget_header_fmt, jobName),
                style =
                    TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    ),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.height(4.dp))
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = context.getString(R.string.banner_order_yards_fmt, orderYards),
                    style =
                        TextStyle(
                            color = GlanceTheme.colors.primary,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                )
                Spacer(modifier = GlanceModifier.defaultWeight())
                Text(
                    text = context.getString(R.string.widget_trucks_fmt, truckCount),
                    style =
                        TextStyle(
                            color = GlanceTheme.colors.onSurface,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                )
            }
            Spacer(modifier = GlanceModifier.height(4.dp))
            Text(
                text = context.getString(R.string.widget_footer_fmt, wastePercent, bags80),
                style =
                    TextStyle(
                        color = GlanceTheme.colors.onSurfaceVariant,
                        fontSize = 11.sp,
                    ),
                maxLines = 1,
            )
        }
    }

    companion object {
        suspend fun refreshAll(context: Context) {
            runCatching {
                val manager = GlanceAppWidgetManager(context)
                val ids = manager.getGlanceIds(SlabYardGlanceWidget::class.java)
                val widget = SlabYardGlanceWidget()
                ids.forEach { glanceId -> widget.update(context, glanceId) }
            }
        }
    }
}

class SlabYardGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = SlabYardGlanceWidget()
}
