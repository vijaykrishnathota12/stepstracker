package com.steptracker.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileOutputStream

/**
 * Renders the "beautiful card" achievement images shared to WhatsApp and
 * exports them via FileProvider. Built with plain android.graphics rather
 * than capturing a Composable, so it works without a live UI tree and stays
 * a fixed, predictable size regardless of screen density.
 */
object ShareCards {
    private const val SIZE = 1080

    fun renderDailyCard(steps: Int, goal: Int, dateLabel: String, streak: Int): Bitmap =
        renderCard(
            title = "GOAL REACHED",
            headline = "%,d".format(steps),
            subline = "steps today · goal %,d".format(goal),
            footer = if (streak > 1) "$streak-day streak · $dateLabel" else dateLabel
        )

    fun renderWeeklyCard(totalSteps: Int, avgPerDay: Int, activeDays: Int, weekLabel: String): Bitmap =
        renderCard(
            title = "WEEKLY RECAP",
            headline = "%,d".format(totalSteps),
            subline = "steps this week · %,d avg/day".format(avgPerDay),
            footer = "$activeDays/7 active days · $weekLabel"
        )

    private fun renderCard(title: String, headline: String, subline: String, footer: String): Bitmap {
        val bmp = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        // Deep-space background gradient, matching the app's own theme.
        val bgPaint = Paint().apply {
            shader = LinearGradient(
                0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
                intArrayOf(Color.parseColor("#0A0F1E"), Color.parseColor("#122145"), Color.parseColor("#1B1035")),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)

        // Soft glow behind the mark
        val glowPaint = Paint().apply {
            shader = RadialGradient(
                SIZE * 0.5f, SIZE * 0.27f, SIZE * 0.42f,
                Color.parseColor("#553B82F6"), Color.TRANSPARENT, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), glowPaint)

        drawMiniLogo(canvas, SIZE * 0.5f, SIZE * 0.24f, SIZE * 0.065f)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#93C5FD")
            textSize = 42f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        }
        canvas.drawText(title, SIZE * 0.5f, SIZE * 0.40f, titlePaint)

        val headlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 150f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        }
        canvas.drawText(headline, SIZE * 0.5f, SIZE * 0.535f, headlinePaint)

        val sublinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#CBD5F5")
            textSize = 40f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(subline, SIZE * 0.5f, SIZE * 0.595f, sublinePaint)

        val dividerPaint = Paint().apply { color = Color.parseColor("#33FFFFFF") }
        canvas.drawRect(SIZE * 0.30f, SIZE * 0.68f, SIZE * 0.70f, SIZE * 0.68f + 3f, dividerPaint)

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#93A3C4")
            textSize = 32f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(footer, SIZE * 0.5f, SIZE * 0.75f, footerPaint)

        val brandPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#5B8DEF")
            textSize = 36f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT_BOLD, Typeface.BOLD)
        }
        canvas.drawText("O R B I T R A", SIZE * 0.5f, SIZE * 0.90f, brandPaint)

        return bmp
    }

    // A small Saturn-ringed planet mark, echoing OrbitraLogo's back/front ring
    // split so the shared card reads as unmistakably "Orbitra" at a glance.
    private fun drawMiniLogo(canvas: Canvas, cx: Float, cy: Float, r: Float) {
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = r * 0.18f
            strokeCap = Paint.Cap.ROUND
            shader = LinearGradient(
                cx - r * 1.8f, cy, cx + r * 1.8f, cy,
                intArrayOf(
                    Color.TRANSPARENT, Color.parseColor("#C084FC"), Color.parseColor("#F472B6"),
                    Color.parseColor("#C084FC"), Color.TRANSPARENT
                ),
                null, Shader.TileMode.CLAMP
            )
        }
        val ringRect = RectF(cx - r * 1.7f, cy - r * 0.62f, cx + r * 1.7f, cy + r * 0.62f)

        canvas.save()
        canvas.rotate(-18f, cx, cy)
        canvas.drawArc(ringRect, 180f, 180f, false, ringPaint)
        canvas.restore()

        val planetPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx - r * 0.3f, cy - r * 0.3f, r * 1.7f,
                intArrayOf(Color.parseColor("#6EC1E8"), Color.parseColor("#2E75B6"), Color.parseColor("#14385E")),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r, planetPaint)

        canvas.save()
        canvas.rotate(-18f, cx, cy)
        canvas.drawArc(ringRect, 0f, 180f, false, ringPaint)
        canvas.restore()
    }

    /**
     * Saves [bitmap] to the app cache and opens a share sheet targeted at
     * WhatsApp when it's installed, falling back to the generic chooser
     * (any image-capable app, including WhatsApp Business) otherwise.
     */
    fun shareToWhatsApp(context: Context, bitmap: Bitmap, fileName: String, caption: String) {
        val dir = File(context.cacheDir, "share_images").apply { mkdirs() }
        val file = File(dir, fileName)
        FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
        val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_TEXT, caption)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        val whatsAppPackage = listOf("com.whatsapp", "com.whatsapp.w4b")
            .firstOrNull { pkg -> runCatching { context.packageManager.getPackageInfo(pkg, 0) }.isSuccess }

        if (whatsAppPackage != null) {
            val whatsAppIntent = Intent(sendIntent).setPackage(whatsAppPackage)
            runCatching { context.startActivity(whatsAppIntent) }
                .onFailure { context.startActivity(Intent.createChooser(sendIntent, "Share achievement")) }
        } else {
            context.startActivity(Intent.createChooser(sendIntent, "Share achievement"))
        }
    }
}
