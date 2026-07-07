package com.steptracker.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color

// Northern-hemisphere calendar seasons — a simplifying assumption; the app
// doesn't know the user's actual hemisphere/location for this purely
// cosmetic touch.
enum class Season(val emoji: String) {
    WINTER("❄️"), SPRING("🌸"), SUMMER("☀️"), AUTUMN("🍁");

    companion object {
        fun current(): Season = when (java.time.LocalDate.now().monthValue) {
            12, 1, 2 -> WINTER
            3, 4, 5  -> SPRING
            6, 7, 8  -> SUMMER
            else     -> AUTUMN
        }
    }
}

// ── Color Tokens ──────────────────────────────────────────────────────────────
object AppColors {
    // Shared accent colors — same in both modes
    val Blue      = Color(0xFF3B82F6)
    val BlueDark  = Color(0xFF1D4ED8)
    val Purple    = Color(0xFF8B5CF6)
    val Green     = Color(0xFF10B981)
    val Red       = Color(0xFFEF4444)
    val Amber     = Color(0xFFF59E0B)
    val Orange    = Color(0xFFF97316)
    val Cyan      = Color(0xFF06B6D4)
    val Pink      = Color(0xFFEC4899)

    // Dynamic colors — change with theme
    var BgDeep         = Color(0xFF0A0F1E)
    var BgCard         = Color(0xFF111827)
    var BgCardElevated = Color(0xFF16213A)
    var BgInset        = Color(0xFF1F2937)
    var Border         = Color(0xFF374151)
    var TextPrimary    = Color(0xFFF9FAFB)
    var TextSecondary  = Color(0xFF9CA3AF)
    var TextMuted      = Color(0xFF6B7280)
    var IsLight        = false

    fun applyDark() {
        IsLight        = false
        BgDeep         = Color(0xFF0A0F1E)
        BgCard         = Color(0xFF111827)
        BgCardElevated = Color(0xFF16213A)
        BgInset        = Color(0xFF1F2937)
        Border         = Color(0xFF374151)
        TextPrimary    = Color(0xFFF9FAFB)
        TextSecondary  = Color(0xFF9CA3AF)
        TextMuted      = Color(0xFF6B7280)
    }

    fun applyLight() {
        IsLight        = true
        BgDeep         = Color(0xFFF8FAFF)
        BgCard         = Color(0xFFFFFFFF)
        BgCardElevated = Color(0xFFEFF4FF)
        BgInset        = Color(0xFFF1F5F9)
        Border         = Color(0xFFE2E8F0)
        TextPrimary    = Color(0xFF0F172A)
        TextSecondary  = Color(0xFF475569)
        TextMuted      = Color(0xFF94A3B8)
    }

    // Rich multi-stop hero background — used behind the Home header and the
    // Profile banner instead of every screen inventing its own inline gradient.
    // The dark top stop needs to be genuinely brighter than BgDeep, not just a
    // slightly-different near-black, or the "banner" is invisible against the page.
    fun heroGradient(): Brush = Brush.verticalGradient(
        if (IsLight) listOf(Color(0xFFEFF6FF), Color(0xFFE0E9FF), Color(0xFFF8FAFF))
        else listOf(Color(0xFF2B3F7E), Color(0xFF17264C), BgDeep)
    )

    // Seasonally-tinted variant of heroGradient() — same structure (bright
    // top stop fading to BgDeep) so it stays legible and on-brand, just
    // re-hued per season. Used only for Home's hero, so the app gets a
    // seasonal touch without every screen's banner changing hue.
    fun seasonalHeroGradient(): Brush {
        val (top, mid) = if (IsLight) {
            when (Season.current()) {
                Season.WINTER -> Color(0xFFEAF4FE) to Color(0xFFDCEBFB)
                Season.SPRING -> Color(0xFFF3FBF0) to Color(0xFFE3F5E7)
                Season.SUMMER -> Color(0xFFE8F7FF) to Color(0xFFD3EEFF)
                Season.AUTUMN -> Color(0xFFFFF1E6) to Color(0xFFFFE0C2)
            }
        } else {
            when (Season.current()) {
                Season.WINTER -> Color(0xFF223B5C) to Color(0xFF162A44)
                Season.SPRING -> Color(0xFF1F4A3D) to Color(0xFF163329)
                Season.SUMMER -> Color(0xFF2C5D82) to Color(0xFF1A3A54)
                Season.AUTUMN -> Color(0xFF6B4423) to Color(0xFF432B16)
            }
        }
        return Brush.verticalGradient(listOf(top, mid, BgDeep))
    }

    // Soft radial glow dropped behind a focal element (the step ring, the
    // profile avatar) to fake depth without a real drop shadow.
    fun glow(color: Color): Brush = Brush.radialGradient(
        listOf(color.copy(alpha = 0.35f), color.copy(alpha = 0f))
    )

    // A halo that's brightest near the edge of whatever it sits behind and
    // fades out both inward and outward — unlike glow(), this doesn't fill in
    // as a solid disc behind a ring shape, which read as a muddy blob rather
    // than an ambient light.
    fun ringGlow(color: Color): Brush = Brush.radialGradient(
        colorStops = arrayOf(
            0.0f  to color.copy(alpha = 0f),
            0.62f to color.copy(alpha = 0f),
            0.78f to color.copy(alpha = 0.32f),
            1.0f  to color.copy(alpha = 0f)
        )
    )

}

// ── Theme State ───────────────────────────────────────────────────────────────
val LocalIsDarkTheme = compositionLocalOf { true }

@Composable
fun StepTrackerTheme(
    isDark: Boolean = true,
    content: @Composable () -> Unit
) {
    if (isDark) AppColors.applyDark() else AppColors.applyLight()

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary      = AppColors.Blue,
            secondary    = AppColors.Purple,
            tertiary     = AppColors.Green,
            background   = AppColors.BgDeep,
            surface      = AppColors.BgCard,
            onBackground = AppColors.TextPrimary,
            onSurface    = AppColors.TextPrimary,
        )
    } else {
        lightColorScheme(
            primary      = AppColors.Blue,
            secondary    = AppColors.Purple,
            tertiary     = AppColors.Green,
            background   = AppColors.BgDeep,
            surface      = AppColors.BgCard,
            onBackground = AppColors.TextPrimary,
            onSurface    = AppColors.TextPrimary,
        )
    }

    CompositionLocalProvider(LocalIsDarkTheme provides isDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            content     = content
        )
    }
}