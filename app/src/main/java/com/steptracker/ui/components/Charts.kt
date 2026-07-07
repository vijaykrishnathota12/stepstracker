package com.steptracker.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.steptracker.ui.theme.AppColors

/**
 * Bar chart with rounded gradient-filled bars, a grow-in animation, and a
 * glowing highlight bar (e.g. "today") — replaces the flat single-color
 * bars that used to be hand-duplicated across Weekly/Insights.
 */
@Composable
fun GradientBarChart(
    labels: List<String>,
    values: List<Float>,
    maxValue: Float,
    color: Color,
    modifier: Modifier = Modifier,
    highlightIndex: Int = -1,
    height: Dp = 100.dp,
    valueLabel: (Float) -> String = { "" }
) {
    Row(
        modifier.fillMaxWidth().height(height),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Bottom
    ) {
        labels.forEachIndexed { i, label ->
            val v = values.getOrElse(i) { 0f }
            val target = if (maxValue > 0 && v > 0) (v / maxValue).coerceIn(0f, 1f) else 0f
            val animated by animateFloatAsState(
                targetValue = target,
                animationSpec = tween(650, delayMillis = i * 45),
                label = "bar$i"
            )
            val isHighlight = i == highlightIndex

            Column(
                Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                if (v > 0) {
                    Text(valueLabel(v), fontSize = 8.sp, color = AppColors.TextMuted, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(2.dp))
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .fillMaxHeight(animated.coerceAtLeast(0.02f))
                        .then(
                            if (isHighlight && v > 0)
                                Modifier.shadow(6.dp, RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp), ambientColor = AppColors.Purple, spotColor = AppColors.Purple)
                            else Modifier
                        )
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 3.dp, bottomEnd = 3.dp))
                        .background(
                            when {
                                v <= 0 -> Brush.verticalGradient(listOf(AppColors.BgInset, AppColors.BgInset))
                                isHighlight -> Brush.verticalGradient(listOf(AppColors.Purple, AppColors.Pink))
                                else -> Brush.verticalGradient(listOf(color, color.copy(alpha = 0.55f)))
                            }
                        )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    label, fontSize = 10.sp,
                    color = if (isHighlight) AppColors.Blue else AppColors.TextMuted,
                    fontWeight = if (isHighlight) FontWeight.Medium else FontWeight.Normal
                )
            }
        }
    }
}

/**
 * Smooth line + gradient area-fill chart for continuous trend metrics (e.g.
 * weight) — a trend line reads better than daily bars for this kind of data,
 * matching how Apple Health / Samsung Health draw it.
 */
@Composable
fun GradientAreaChart(
    labels: List<String>,
    values: List<Float>, // 0f (or less) = no data for that slot
    color: Color,
    modifier: Modifier = Modifier,
    height: Dp = 120.dp
) {
    val present = values.mapIndexedNotNull { i, v -> if (v > 0f) i to v else null }
    val maxV = present.maxOfOrNull { it.second } ?: 0f
    val minV = present.minOfOrNull { it.second } ?: 0f
    val range = (maxV - minV).coerceAtLeast(1f)
    val lastIndex = (labels.size - 1).coerceAtLeast(1)

    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().height(height)) {
            if (present.isEmpty()) return@Canvas
            val stepX = size.width / lastIndex
            fun yFor(v: Float): Float {
                val frac = ((v - minV + range * 0.1f) / (range * 1.2f)).coerceIn(0f, 1f)
                return size.height - frac * size.height
            }
            val points = present.map { (i, v) -> Offset(i * stepX, yFor(v)) }

            if (points.size >= 2) {
                val linePath = Path().apply {
                    moveTo(points.first().x, points.first().y)
                    for (idx in 1 until points.size) {
                        val prev = points[idx - 1]
                        val cur = points[idx]
                        val midX = (prev.x + cur.x) / 2f
                        cubicTo(midX, prev.y, midX, cur.y, cur.x, cur.y)
                    }
                }
                val fillPath = Path().apply {
                    addPath(linePath)
                    lineTo(points.last().x, size.height)
                    lineTo(points.first().x, size.height)
                    close()
                }
                drawPath(
                    fillPath,
                    brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0f)))
                )
                drawPath(linePath, color = color, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
            }

            points.forEach { p ->
                drawCircle(color = color, radius = 4.5.dp.toPx(), center = p)
                drawCircle(color = AppColors.BgCard, radius = 2.dp.toPx(), center = p)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { l -> Text(l, fontSize = 10.sp, color = AppColors.TextMuted) }
        }
    }
}

@Composable
fun ChartEmptyState(
    message: String,
    icon: ImageVector = Icons.Filled.BarChart,
    height: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    Column(
        modifier.fillMaxWidth().height(height),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(icon, contentDescription = null, tint = AppColors.TextMuted.copy(alpha = 0.5f), modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(6.dp))
        Text(message, fontSize = 13.sp, color = AppColors.TextMuted)
    }
}
