package com.steptracker.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Spacer
import com.steptracker.ui.theme.AppColors

/** Small earned/unearned achievement chip — colored + solid when earned, muted outline when not. */
@Composable
fun AchievementBadge(icon: ImageVector, label: String, earned: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier
            .width(78.dp)
            .background(
                // Solid, fully-opaque gradient when earned — a low-alpha wash
                // of a warm color over a near-black card just reads as muddy
                // brown instead of a celebratory badge.
                if (earned) Brush.verticalGradient(listOf(AppColors.Amber, AppColors.Orange))
                else Brush.verticalGradient(listOf(AppColors.BgInset, AppColors.BgInset)),
                RoundedCornerShape(16.dp)
            )
            .border(
                1.dp,
                if (earned) Color.Transparent else AppColors.Border,
                RoundedCornerShape(16.dp)
            )
            .padding(vertical = 12.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            icon, contentDescription = null,
            tint = if (earned) Color.White else AppColors.TextMuted,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.height(6.dp))
        Text(
            label, fontSize = 9.sp,
            color = if (earned) Color.White else AppColors.TextMuted,
            fontWeight = if (earned) FontWeight.SemiBold else FontWeight.Normal,
            textAlign = TextAlign.Center, lineHeight = 11.sp
        )
    }
}
