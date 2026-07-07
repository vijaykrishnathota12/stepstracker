package com.steptracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.steptracker.ui.theme.AppColors

fun bmiCategoryLabel(bmi: Float): String = when {
    bmi <= 0f   -> "—"
    bmi < 18.5f -> "Underweight"
    bmi < 25f   -> "Normal"
    bmi < 30f   -> "Overweight"
    else        -> "Obese"
}

fun bmiCategoryColor(bmi: Float): Color = when {
    bmi <= 0f   -> AppColors.TextMuted
    bmi < 18.5f -> AppColors.Amber
    bmi < 25f   -> AppColors.Green
    bmi < 30f   -> AppColors.Amber
    else        -> AppColors.Red
}

private const val BMI_MIN = 15f
private const val BMI_MAX = 40f

/**
 * A single continuous color-coded gauge with a pointer — the conventional
 * way health apps (Fitbit, Samsung Health, etc.) show where a BMI falls,
 * replacing four disconnected flat category bars with one readable gradient.
 */
@Composable
fun BmiGradientScale(bmi: Float, modifier: Modifier = Modifier) {
    val pct = ((bmi - BMI_MIN) / (BMI_MAX - BMI_MIN)).coerceIn(0f, 1f)

    Column(modifier.fillMaxWidth()) {
        BoxWithConstraints(Modifier.fillMaxWidth().height(24.dp)) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .align(Alignment.BottomStart)
                    .clip(RoundedCornerShape(8.dp))
                    .background(
                        Brush.horizontalGradient(
                            colorStops = arrayOf(
                                0.00f to AppColors.Amber,
                                0.14f to AppColors.Green,
                                0.40f to AppColors.Green,
                                0.60f to AppColors.Amber,
                                1.00f to AppColors.Red
                            )
                        )
                    )
            )
            if (bmi > 0f) {
                val markerX = (maxWidth * pct - 8.dp).coerceIn(0.dp, maxWidth - 16.dp)
                Box(
                    Modifier
                        .offset(x = markerX)
                        .align(Alignment.TopStart)
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .border(2.5.dp, bmiCategoryColor(bmi), CircleShape)
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("15", fontSize = 9.sp, color = AppColors.TextMuted)
            Text("18.5", fontSize = 9.sp, color = AppColors.TextMuted)
            Text("25", fontSize = 9.sp, color = AppColors.TextMuted)
            Text("30", fontSize = 9.sp, color = AppColors.TextMuted)
            Text("40", fontSize = 9.sp, color = AppColors.TextMuted)
        }
        if (bmi > 0f) {
            Spacer(Modifier.height(10.dp))
            Text(
                "Your BMI: %.1f — %s".format(bmi, bmiCategoryLabel(bmi)),
                fontSize = 12.sp, color = bmiCategoryColor(bmi), fontWeight = FontWeight.Medium
            )
        }
    }
}
