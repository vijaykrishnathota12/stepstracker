package com.steptracker.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ShowChart
import androidx.compose.material.icons.filled.Adjust
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.DonutLarge
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.steptracker.ui.theme.AppColors

/** The different ways a single dataset can be visualized — user-selectable per chart instance. */
enum class ChartType(val icon: ImageVector, val label: String) {
    BAR(Icons.Filled.BarChart, "Bar"),
    LINE(Icons.AutoMirrored.Filled.ShowChart, "Line"),
    DONUT(Icons.Filled.DonutLarge, "Donut"),
    RADIAL(Icons.Filled.Adjust, "Radial"),
    WORD_CLOUD(Icons.Filled.Cloud, "Words")
}

@Composable
fun ChartTypeSelector(
    selected: ChartType,
    onSelect: (ChartType) -> Unit,
    modifier: Modifier = Modifier,
    types: List<ChartType> = ChartType.entries
) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        types.forEach { type ->
            val active = type == selected
            Box(
                Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (active) AppColors.Blue.copy(alpha = 0.18f) else Color.Transparent)
                    .border(1.dp, if (active) AppColors.Blue else AppColors.Border, RoundedCornerShape(10.dp))
                    .clickable { onSelect(type) }
                    .padding(horizontal = 9.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    type.icon, contentDescription = type.label,
                    tint = if (active) AppColors.Blue else AppColors.TextMuted,
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

private val donutPalette = listOf(
    AppColors.Blue, AppColors.Purple, AppColors.Cyan, AppColors.Green,
    AppColors.Amber, AppColors.Orange, AppColors.Pink, AppColors.Red
)

/** Each entry as a proportional slice of the period total. */
@Composable
fun DonutChart(
    labels: List<String>,
    values: List<Float>,
    modifier: Modifier = Modifier,
    size: Dp = 140.dp
) {
    val total = values.sum()
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(size), contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) {
                val strokeW = this.size.minDimension * 0.2f
                val diameter = this.size.minDimension - strokeW
                val topLeft = Offset((this.size.width - diameter) / 2f, (this.size.height - diameter) / 2f)
                val arcSize = Size(diameter, diameter)
                if (total <= 0f) {
                    drawArc(
                        color = AppColors.BgInset, startAngle = -90f, sweepAngle = 360f,
                        useCenter = false, topLeft = topLeft, size = arcSize,
                        style = Stroke(strokeW, cap = StrokeCap.Butt)
                    )
                } else {
                    var start = -90f
                    values.forEachIndexed { i, v ->
                        if (v > 0f) {
                            val sweep = (360f * (v / total)).coerceAtLeast(2f)
                            drawArc(
                                color = donutPalette[i % donutPalette.size],
                                startAngle = start, sweepAngle = sweep,
                                useCenter = false, topLeft = topLeft, size = arcSize,
                                style = Stroke(strokeW, cap = StrokeCap.Butt)
                            )
                            start += sweep
                        }
                    }
                }
            }
            Text(
                if (total > 0) "%,d".format(total.toInt()) else "—",
                fontSize = 15.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary
            )
        }
        Spacer(Modifier.width(16.dp))
        Column {
            labels.forEachIndexed { i, label ->
                val v = values.getOrElse(i) { 0f }
                if (v > 0f) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(donutPalette[i % donutPalette.size]))
                        Spacer(Modifier.width(6.dp))
                        Text(label, fontSize = 11.sp, color = AppColors.TextSecondary)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "${((v / total) * 100).toInt()}%", fontSize = 11.sp,
                            color = AppColors.TextMuted
                        )
                    }
                    Spacer(Modifier.height(5.dp))
                }
            }
        }
    }
}

/** A row of small ring gauges — one per label — each showing that entry's %-of-goal. */
@Composable
fun RadialMultiGauge(
    labels: List<String>,
    values: List<Float>,
    maxValue: Float,
    color: Color,
    modifier: Modifier = Modifier,
    gaugeSize: Dp = 40.dp
) {
    Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
        labels.forEachIndexed { i, label ->
            val v = values.getOrElse(i) { 0f }
            val target = if (maxValue > 0) (v / maxValue).coerceIn(0f, 1f) else 0f
            val animated by animateFloatAsState(
                targetValue = target,
                animationSpec = tween(700, delayMillis = i * 40),
                label = "gauge$i"
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(gaugeSize), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val strokeW = this.size.minDimension * 0.18f
                        val inset = strokeW / 2
                        val arcSize = Size(this.size.width - strokeW, this.size.height - strokeW)
                        drawArc(
                            color = AppColors.BgInset, startAngle = -90f, sweepAngle = 360f,
                            useCenter = false, topLeft = Offset(inset, inset), size = arcSize,
                            style = Stroke(strokeW, cap = StrokeCap.Round)
                        )
                        if (animated > 0f) {
                            drawArc(
                                brush = Brush.sweepGradient(listOf(color, color.copy(alpha = 0.6f))),
                                startAngle = -90f, sweepAngle = 360f * animated,
                                useCenter = false, topLeft = Offset(inset, inset), size = arcSize,
                                style = Stroke(strokeW, cap = StrokeCap.Round)
                            )
                        }
                    }
                    Text("${(target * 100).toInt()}", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = AppColors.TextPrimary)
                }
                Spacer(Modifier.height(4.dp))
                Text(label, fontSize = 9.sp, color = AppColors.TextMuted)
            }
        }
    }
}

/**
 * A tag cloud sized by frequency — a flexible-wrap approximation rather than
 * a physics-packed layout, which is the right amount of effort for this
 * app's scale. Renders category words (e.g. "Goal met", "Normal") instead
 * of raw numbers, since numbers aren't words.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordCloud(words: List<Pair<String, Int>>, color: Color, modifier: Modifier = Modifier) {
    if (words.isEmpty()) {
        ChartEmptyState("Not enough history yet", icon = Icons.Filled.Cloud, modifier = modifier)
        return
    }
    val maxCount = words.maxOf { it.second }.coerceAtLeast(1)
    FlowRow(
        modifier = modifier.fillMaxWidth().padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        words.sortedByDescending { it.second }.forEach { (word, count) ->
            val frac = count / maxCount.toFloat()
            Text(
                word,
                fontSize = (13 + frac * 15).sp,
                fontWeight = if (frac > 0.6f) FontWeight.Bold else FontWeight.Medium,
                color = color.copy(alpha = 0.55f + frac * 0.45f)
            )
        }
    }
}

/**
 * Wraps a [ChartTypeSelector] around the numeric renderers plus word cloud —
 * the one place all "pick your graph type" screens plug into. Selection is
 * local/ephemeral per chart instance (not persisted) by design — simple, and
 * each screen's chart is independent.
 */
@Composable
fun SelectableChart(
    labels: List<String>,
    values: List<Float>,
    maxValue: Float,
    color: Color,
    wordCloudWords: List<Pair<String, Int>>,
    modifier: Modifier = Modifier,
    highlightIndex: Int = -1,
    height: Dp = 100.dp,
    valueLabel: (Float) -> String = { "" },
    initialType: ChartType = ChartType.BAR
) {
    var selected by remember { mutableStateOf(initialType) }
    Column(modifier.fillMaxWidth()) {
        ChartTypeSelector(selected, { selected = it }, Modifier.padding(bottom = 12.dp))
        when (selected) {
            ChartType.BAR -> GradientBarChart(
                labels, values, maxValue, color,
                highlightIndex = highlightIndex, height = height, valueLabel = valueLabel
            )
            ChartType.LINE -> GradientAreaChart(labels, values, color, height = height + 20.dp)
            ChartType.DONUT -> DonutChart(labels, values, size = height + 40.dp)
            ChartType.RADIAL -> RadialMultiGauge(labels, values, maxValue, color)
            ChartType.WORD_CLOUD -> WordCloud(wordCloudWords, color)
        }
    }
}
