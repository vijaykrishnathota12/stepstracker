package com.steptracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.steptracker.ui.theme.AppColors

/**
 * Shared gradient pill button with a "saved" success state — replaces the
 * hand-rolled flat-color Box.clickable buttons that used to be duplicated
 * (with slightly different styling each time) across Profile, Goals, and
 * Weight screens. `fullWidth = false` gives a compact inline button (e.g.
 * next to a text field) instead of a full-width action bar.
 */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSaved: Boolean = false,
    savedText: String = "✓ Saved",
    fullWidth: Boolean = true,
    horizontalPadding: Dp = 0.dp,
    gradient: List<Color> = listOf(AppColors.Blue, AppColors.Purple)
) {
    Box(
        modifier
            .then(if (fullWidth) Modifier.fillMaxWidth() else Modifier)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.horizontalGradient(
                    if (isSaved) listOf(AppColors.Green, AppColors.Green.copy(alpha = 0.75f))
                    else gradient
                )
            )
            .clickable(onClick = onClick)
            .padding(horizontal = horizontalPadding, vertical = 16.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            if (isSaved) savedText else text,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold,
            color = Color.White
        )
    }
}
