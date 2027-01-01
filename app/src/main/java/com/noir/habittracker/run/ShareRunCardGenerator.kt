package com.noir.habittracker.run

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.noir.habittracker.domain.model.RoutePoint
import com.noir.habittracker.domain.model.RunMode
import com.noir.habittracker.domain.model.RunSession
import java.io.File
import java.io.FileOutputStream
import java.time.ZoneId
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min

/** 9 Strava-inspired 1080×1920 social-share PNG styles (default = MINIMAL). */
enum class ShareCardStyle(val displayName: String, val isTransparent: Boolean = false) {
    MINIMAL("Minimal"),
    TRANSPARENT("Overlay", isTransparent = true),
    ROUTE_HERO("Route Hero"),
    EDITORIAL("Editorial"),
    HORIZON("Horizon"),
    BLUEPRINT("Blueprint"),
    SIDE_RAIL("Side Rail"),
    GLASS_SPLIT("Glass"),
    VOLT_MONO("Volt");

    companion object {
        val DEFAULT: ShareCardStyle = MINIMAL
    }
}

/**
 * 100% offline 1080×1920 (9:16) social-ready workout PNG generator supporting 9 distinct themes,
 * including a TRUE transparent alpha PNG overlay for Instagram/Snapchat stories.
 */
object ShareRunCardGenerator {
    private const val WIDTH = 1080
    private const val HEIGHT = 1920
    private const val STRAVA_ORANGE = 0xFFFC4C02.toInt()
    private const val VOLT_GREEN = 0xFFCCFF00.toInt()
    private const val BLUEPRINT_CYAN = 0xFF38BDF8.toInt()

    fun renderCardBitmap(
        session: RunSession,
        style: ShareCardStyle = ShareCardStyle.DEFAULT,
        @Suppress("UNUSED_PARAMETER") zoneId: ZoneId = ZoneId.systemDefault(),
        @Suppress("UNUSED_PARAMETER") gapSecPerKm: Int = 0,
        scale: Float = 1f
    ): Bitmap {
        val outW = (WIDTH * scale).toInt().coerceAtLeast(108)
        val outH = (HEIGHT * scale).toInt().coerceAtLeast(192)
        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.scale(scale, scale)

        when (style) {
            ShareCardStyle.MINIMAL -> drawMinimal(canvas, session)
            ShareCardStyle.TRANSPARENT -> drawTransparentOverlay(canvas, session)
            ShareCardStyle.ROUTE_HERO -> drawRouteHero(canvas, session)
            ShareCardStyle.EDITORIAL -> drawEditorial(canvas, session)
            ShareCardStyle.HORIZON -> drawHorizon(canvas, session)
            ShareCardStyle.BLUEPRINT -> drawBlueprint(canvas, session)
            ShareCardStyle.SIDE_RAIL -> drawSideRail(canvas, session)
            ShareCardStyle.GLASS_SPLIT -> drawGlassSplit(canvas, session)
            ShareCardStyle.VOLT_MONO -> drawVoltMono(canvas, session)
        }
        return bitmap
    }

    /** 1. Default Minimal Black (exact 6 items: Distance, Pace, Time, Calories, Steps, Route) */
    private fun drawMinimal(canvas: Canvas, session: RunSession) {
        drawVerticalGradientBg(canvas, 0xFF000000.toInt(), 0xFF090B0E.toInt(), 0xFF000000.toInt())
        drawRadialGlow(canvas, WIDTH / 2f, HEIGHT * 0.72f, WIDTH * 0.58f, 0x2DFC4C02)

        val lbl = textPaint(0xB8FFFFFF.toInt(), 36f, bold = false, align = Paint.Align.CENTER, spacing = 0.05f)
        val big = textPaint(Color.WHITE, 122f, bold = true, align = Paint.Align.CENTER)
        val mid = textPaint(Color.WHITE, 90f, bold = true, align = Paint.Align.CENTER)
        val sm = textPaint(Color.WHITE, 68f, bold = true, align = Paint.Align.CENTER)

        canvas.drawText("Distance", WIDTH / 2f, 240f, lbl)
        canvas.drawText(fmtKm(session), WIDTH / 2f, 362f, big)
        canvas.drawText("Pace", WIDTH / 2f, 486f, lbl)
        canvas.drawText(formatSharePace(session.avgPaceSecPerKm), WIDTH / 2f, 584f, mid)
        canvas.drawText("Time", WIDTH / 2f, 704f, lbl)
        canvas.drawText(formatShareTime(session.durationSeconds), WIDTH / 2f, 802f, mid)

        canvas.drawText("Calories", WIDTH * 0.30f, 940f, lbl)
        canvas.drawText("${session.caloriesKcal}", WIDTH * 0.30f, 1020f, sm)
        canvas.drawText("Steps", WIDTH * 0.70f, 940f, lbl)
        canvas.drawText("${session.steps}", WIDTH * 0.70f, 1020f, sm)

        drawRoute(canvas, session.routePoints, RectF(120f, 1130f, WIDTH - 120f, 1760f), STRAVA_ORANGE, 15f)
    }

    /** 2. TRUE Transparent Alpha Overlay PNG (drop over any Instagram/Snapchat photo!) */
    private fun drawTransparentOverlay(canvas: Canvas, session: RunSession) {
        // Leave canvas completely transparent (ARGB 0x00000000)
        val shadowColor = 0x99000000.toInt()
        val lbl = textPaint(0xE6FFFFFF.toInt(), 32f, bold = true, align = Paint.Align.CENTER, spacing = 0.08f, shadowColor = shadowColor)
        val valBig = textPaint(Color.WHITE, 108f, bold = true, align = Paint.Align.CENTER, shadowColor = shadowColor)
        val valMid = textPaint(Color.WHITE, 78f, bold = true, align = Paint.Align.CENTER, shadowColor = shadowColor)
        val brand = textPaint(Color.WHITE, 46f, bold = true, align = Paint.Align.CENTER, spacing = 0.25f, shadowColor = shadowColor)

        canvas.drawText("NOIR", WIDTH / 2f, 220f, brand)
        canvas.drawText("DISTANCE", WIDTH / 2f, 340f, lbl)
        canvas.drawText(fmtKm(session), WIDTH / 2f, 448f, valBig)
        canvas.drawText("PACE", WIDTH / 2f, 560f, lbl)
        canvas.drawText(formatSharePace(session.avgPaceSecPerKm), WIDTH / 2f, 646f, valMid)
        canvas.drawText("TIME", WIDTH / 2f, 756f, lbl)
        canvas.drawText(formatShareTime(session.durationSeconds), WIDTH / 2f, 842f, valMid)

        canvas.drawText("CALORIES", WIDTH * 0.30f, 960f, lbl)
        canvas.drawText("${session.caloriesKcal}", WIDTH * 0.30f, 1034f, valMid)
        canvas.drawText("STEPS", WIDTH * 0.70f, 960f, lbl)
        canvas.drawText("${session.steps}", WIDTH * 0.70f, 1034f, valMid)

        drawRoute(canvas, session.routePoints, RectF(170f, 1130f, WIDTH - 170f, 1690f), STRAVA_ORANGE, 16f, drawGlow = false)
    }

    /** 3. Route Hero — massive glowing route map across top half + crisp metric footer */
    private fun drawRouteHero(canvas: Canvas, session: RunSession) {
        drawVerticalGradientBg(canvas, 0xFF0A0D12.toInt(), 0xFF060709.toInt(), 0xFF000000.toInt())
        drawSubtleGrid(canvas, 90f, 0x10FFFFFF)
        drawRadialGlow(canvas, WIDTH / 2f, 680f, 520f, 0x36FC4C02)

        drawRoute(canvas, session.routePoints, RectF(100f, 200f, WIDTH - 100f, 1130f), STRAVA_ORANGE, 18f)

        val line = Paint().apply { color = 0x28FFFFFF; strokeWidth = 2f }
        canvas.drawLine(90f, 1220f, WIDTH - 90f, 1220f, line)

        val lbl = textPaint(0x99FFFFFF.toInt(), 28f, bold = true, spacing = 0.14f)
        val valBig = textPaint(Color.WHITE, 114f, bold = true)
        val valSm = textPaint(Color.WHITE, 60f, bold = true)

        canvas.drawText("DISTANCE", 90f, 1300f, lbl)
        canvas.drawText(fmtKm(session), 90f, 1418f, valBig)

        canvas.drawText("PACE", 90f, 1524f, lbl)
        canvas.drawText(formatSharePace(session.avgPaceSecPerKm), 90f, 1594f, valSm)
        canvas.drawText("TIME", 560f, 1524f, lbl)
        canvas.drawText(formatShareTime(session.durationSeconds), 560f, 1594f, valSm)

        canvas.drawText("CALORIES", 90f, 1700f, lbl)
        canvas.drawText("${session.caloriesKcal}", 90f, 1768f, valSm)
        canvas.drawText("STEPS", 560f, 1700f, lbl)
        canvas.drawText("${session.steps}", 560f, 1768f, valSm)
    }

    /** 4. Editorial Swiss — bold left-aligned magazine layout */
    private fun drawEditorial(canvas: Canvas, session: RunSession) {
        canvas.drawColor(0xFF0A0A0A.toInt())
        val accentPaint = Paint().apply { color = STRAVA_ORANGE }
        canvas.drawRect(88f, 140f, 180f, 150f, accentPaint)

        val tag = textPaint(0xCCFFFFFF.toInt(), 30f, bold = true, spacing = 0.22f)
        canvas.drawText(if (session.mode == RunMode.INDOOR) "WALK LOG" else "RUN LOG", 88f, 206f, tag)

        val huge = textPaint(Color.WHITE, 196f, bold = true)
        canvas.drawText(String.format(Locale.ENGLISH, "%.2f", session.distanceKm), 82f, 410f, huge)
        val unit = textPaint(STRAVA_ORANGE, 56f, bold = true, spacing = 0.14f)
        canvas.drawText("KILOMETERS", 90f, 480f, unit)

        val divider = Paint().apply { color = 0x28FFFFFF; strokeWidth = 2f }
        val lbl = textPaint(0x88FFFFFF.toInt(), 28f, bold = true, spacing = 0.14f)
        val v = textPaint(Color.WHITE, 72f, bold = true)

        val rows = listOf(
            "PACE" to formatSharePace(session.avgPaceSecPerKm),
            "TIME" to formatShareTime(session.durationSeconds),
            "CALORIES" to "${session.caloriesKcal} kcal",
            "STEPS" to "${session.steps}"
        )
        var y = 620f
        rows.forEach { (k, value) ->
            canvas.drawLine(88f, y - 56f, WIDTH - 88f, y - 56f, divider)
            canvas.drawText(k, 88f, y + 6f, lbl)
            canvas.drawText(value, 88f, y + 84f, v)
            y += 172f
        }

        drawRoute(canvas, session.routePoints, RectF(510f, 1280f, WIDTH - 80f, 1790f), STRAVA_ORANGE, 13f)
    }

    /** 5. Horizon Dusk — warm sunset ember glow */
    private fun drawHorizon(canvas: Canvas, session: RunSession) {
        drawVerticalGradientBg(canvas, 0xFF040404.toInt(), 0xFF1F0C04.toInt(), 0xFF471A06.toInt())
        drawRadialGlow(canvas, WIDTH / 2f, HEIGHT * 0.90f, WIDTH * 0.85f, 0x55FC4C02)

        val lbl = textPaint(0xBBFFD6C2.toInt(), 32f, bold = true, align = Paint.Align.CENTER, spacing = 0.16f)
        val big = textPaint(Color.WHITE, 142f, bold = true, align = Paint.Align.CENTER)
        val sm = textPaint(Color.WHITE, 74f, bold = true, align = Paint.Align.CENTER)

        canvas.drawText("DISTANCE", WIDTH / 2f, 290f, lbl)
        canvas.drawText(fmtKm(session), WIDTH / 2f, 430f, big)

        drawRoute(canvas, session.routePoints, RectF(130f, 540f, WIDTH - 130f, 1210f), Color.WHITE, 14f)

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x26FFFFFF }
        val cardRect = RectF(76f, 1320f, WIDTH - 76f, 1750f)
        canvas.drawRoundRect(cardRect, 48f, 48f, cardPaint)
        canvas.drawRoundRect(cardRect, 48f, 48f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 2f; color = 0x44FFFFFF
        })

        canvas.drawText("PACE", WIDTH * 0.30f, 1435f, lbl)
        canvas.drawText(formatSharePace(session.avgPaceSecPerKm), WIDTH * 0.30f, 1515f, sm)
        canvas.drawText("TIME", WIDTH * 0.70f, 1435f, lbl)
        canvas.drawText(formatShareTime(session.durationSeconds), WIDTH * 0.70f, 1515f, sm)
        canvas.drawText("CALORIES", WIDTH * 0.30f, 1625f, lbl)
        canvas.drawText("${session.caloriesKcal}", WIDTH * 0.30f, 1705f, sm)
        canvas.drawText("STEPS", WIDTH * 0.70f, 1625f, lbl)
        canvas.drawText("${session.steps}", WIDTH * 0.70f, 1705f, sm)
    }

    /** 6. Blueprint Tech — slate grid & precision cyan route */
    private fun drawBlueprint(canvas: Canvas, session: RunSession) {
        drawVerticalGradientBg(canvas, 0xFF06101B.toInt(), 0xFF0A1929.toInt(), 0xFF040A12.toInt())
        drawSubtleGrid(canvas, 64f, 0x1A38BDF8)

        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 3f; color = 0x6638BDF8
        }
        canvas.drawRect(60f, 100f, WIDTH - 60f, HEIGHT - 120f, border)

        val lbl = textPaint(0xB338BDF8.toInt(), 28f, bold = true, spacing = 0.2f)
        val valBig = textPaint(Color.WHITE, 128f, bold = true)
        val valMid = textPaint(Color.WHITE, 68f, bold = true)

        canvas.drawText("ROUTE / TELEMETRY", 104f, 180f, lbl)
        drawRoute(canvas, session.routePoints, RectF(110f, 250f, WIDTH - 110f, 1060f), BLUEPRINT_CYAN, 14f)

        canvas.drawLine(60f, 1140f, WIDTH - 60f, 1140f, border)
        canvas.drawText("DISTANCE", 104f, 1220f, lbl)
        canvas.drawText(fmtKm(session), 104f, 1346f, valBig)
        canvas.drawText("PACE", 104f, 1456f, lbl)
        canvas.drawText(formatSharePace(session.avgPaceSecPerKm), 104f, 1528f, valMid)
        canvas.drawText("TIME", 570f, 1456f, lbl)
        canvas.drawText(formatShareTime(session.durationSeconds), 570f, 1528f, valMid)
        canvas.drawText("CALORIES", 104f, 1640f, lbl)
        canvas.drawText("${session.caloriesKcal}", 104f, 1712f, valMid)
        canvas.drawText("STEPS", 570f, 1640f, lbl)
        canvas.drawText("${session.steps}", 570f, 1712f, valMid)
    }

    /** 7. Side Rail — left-stacked metrics + large right route shape */
    private fun drawSideRail(canvas: Canvas, session: RunSession) {
        drawVerticalGradientBg(canvas, 0xFF000000.toInt(), 0xFF101010.toInt(), 0xFF000000.toInt())
        val rail = Paint().apply { color = STRAVA_ORANGE }
        canvas.drawRect(0f, 0f, 20f, HEIGHT.toFloat(), rail)

        val lbl = textPaint(0x88FFFFFF.toInt(), 28f, bold = true, spacing = 0.14f)
        val v = textPaint(Color.WHITE, 78f, bold = true)
        val vBig = textPaint(STRAVA_ORANGE, 108f, bold = true)

        canvas.drawText("DISTANCE", 86f, 340f, lbl)
        canvas.drawText(fmtKm(session), 86f, 446f, vBig)
        canvas.drawText("PACE", 86f, 620f, lbl)
        canvas.drawText(formatSharePace(session.avgPaceSecPerKm), 86f, 704f, v)
        canvas.drawText("TIME", 86f, 880f, lbl)
        canvas.drawText(formatShareTime(session.durationSeconds), 86f, 964f, v)
        canvas.drawText("CALORIES", 86f, 1140f, lbl)
        canvas.drawText("${session.caloriesKcal}", 86f, 1224f, v)
        canvas.drawText("STEPS", 86f, 1400f, lbl)
        canvas.drawText("${session.steps}", 86f, 1484f, v)

        drawRoute(canvas, session.routePoints, RectF(500f, 420f, WIDTH - 64f, 1480f), STRAVA_ORANGE, 14f)
    }

    /** 8. Glass Split — floating frosted glass card over full-bleed dark map */
    private fun drawGlassSplit(canvas: Canvas, session: RunSession) {
        drawVerticalGradientBg(canvas, 0xFF080A0F.toInt(), 0xFF141821.toInt(), 0xFF050609.toInt())
        drawRadialGlow(canvas, WIDTH * 0.25f, HEIGHT * 0.20f, 480f, 0x30B7F7C2)
        drawRadialGlow(canvas, WIDTH * 0.80f, HEIGHT * 0.78f, 520f, 0x2DFC4C02)

        // Subtle oversized route backdrop
        drawRoute(canvas, session.routePoints, RectF(90f, 190f, WIDTH - 90f, 1120f), 0xFFB7F7C2.toInt(), 16f)

        val cardRect = RectF(72f, 1160f, WIDTH - 72f, 1790f)
        canvas.drawRoundRect(cardRect, 54f, 54f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x1DFFFFFF })
        canvas.drawRoundRect(cardRect, 54f, 54f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = 2.5f; color = 0x3DFFFFFF
        })

        val lbl = textPaint(0xAAFFFFFF.toInt(), 28f, bold = true, align = Paint.Align.CENTER, spacing = 0.14f)
        val big = textPaint(Color.WHITE, 120f, bold = true, align = Paint.Align.CENTER)
        val sm = textPaint(Color.WHITE, 64f, bold = true, align = Paint.Align.CENTER)

        canvas.drawText("DISTANCE", WIDTH / 2f, 1264f, lbl)
        canvas.drawText(fmtKm(session), WIDTH / 2f, 1384f, big)

        canvas.drawText("PACE", WIDTH * 0.30f, 1490f, lbl)
        canvas.drawText(formatSharePace(session.avgPaceSecPerKm), WIDTH * 0.30f, 1558f, sm)
        canvas.drawText("TIME", WIDTH * 0.70f, 1490f, lbl)
        canvas.drawText(formatShareTime(session.durationSeconds), WIDTH * 0.70f, 1558f, sm)
        canvas.drawText("CALORIES", WIDTH * 0.30f, 1656f, lbl)
        canvas.drawText("${session.caloriesKcal}", WIDTH * 0.30f, 1724f, sm)
        canvas.drawText("STEPS", WIDTH * 0.70f, 1656f, lbl)
        canvas.drawText("${session.steps}", WIDTH * 0.70f, 1724f, sm)
    }

    /** 9. Volt Mono — Nike Run Club acid-volt accent over stealth charcoal */
    private fun drawVoltMono(canvas: Canvas, session: RunSession) {
        drawVerticalGradientBg(canvas, 0xFF0A0A0A.toInt(), 0xFF141414.toInt(), 0xFF060606.toInt())
        drawRadialGlow(canvas, WIDTH / 2f, 1420f, 480f, 0x26CCFF00)

        val pill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = VOLT_GREEN }
        canvas.drawRoundRect(RectF(WIDTH / 2f - 120f, 170f, WIDTH / 2f + 120f, 232f), 31f, 31f, pill)
        val pillText = textPaint(Color.BLACK, 28f, bold = true, align = Paint.Align.CENTER, spacing = 0.16f)
        canvas.drawText(if (session.mode == RunMode.INDOOR) "WALK" else "RUN", WIDTH / 2f, 211f, pillText)

        val lbl = textPaint(0x99FFFFFF.toInt(), 30f, bold = true, align = Paint.Align.CENTER, spacing = 0.16f)
        val huge = textPaint(VOLT_GREEN, 146f, bold = true, align = Paint.Align.CENTER)
        val sm = textPaint(Color.WHITE, 72f, bold = true, align = Paint.Align.CENTER)

        canvas.drawText("DISTANCE", WIDTH / 2f, 340f, lbl)
        canvas.drawText(fmtKm(session), WIDTH / 2f, 484f, huge)

        canvas.drawText("PACE", WIDTH * 0.30f, 624f, lbl)
        canvas.drawText(formatSharePace(session.avgPaceSecPerKm), WIDTH * 0.30f, 704f, sm)
        canvas.drawText("TIME", WIDTH * 0.70f, 624f, lbl)
        canvas.drawText(formatShareTime(session.durationSeconds), WIDTH * 0.70f, 704f, sm)

        canvas.drawText("CALORIES", WIDTH * 0.30f, 824f, lbl)
        canvas.drawText("${session.caloriesKcal}", WIDTH * 0.30f, 904f, sm)
        canvas.drawText("STEPS", WIDTH * 0.70f, 824f, lbl)
        canvas.drawText("${session.steps}", WIDTH * 0.70f, 904f, sm)

        drawRoute(canvas, session.routePoints, RectF(120f, 1060f, WIDTH - 120f, 1740f), VOLT_GREEN, 16f)
    }

    private fun drawVerticalGradientBg(canvas: Canvas, top: Int, mid: Int, bottom: Int) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, HEIGHT.toFloat(),
                intArrayOf(top, mid, bottom),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)
    }

    private fun drawRadialGlow(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, radius,
                intArrayOf(color, color and 0x00FFFFFF),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private fun drawSubtleGrid(canvas: Canvas, step: Float, color: Int) {
        val paint = Paint().apply { this.color = color; strokeWidth = 1.5f }
        var x = 0f
        while (x <= WIDTH) {
            canvas.drawLine(x, 0f, x, HEIGHT.toFloat(), paint)
            x += step
        }
        var y = 0f
        while (y <= HEIGHT) {
            canvas.drawLine(0f, y, WIDTH.toFloat(), y, paint)
            y += step
        }
    }

    private fun textPaint(
        color: Int,
        size: Float,
        bold: Boolean,
        align: Paint.Align = Paint.Align.LEFT,
        spacing: Float = 0f,
        shadowColor: Int? = null
    ) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        textSize = size
        letterSpacing = spacing
        typeface = Typeface.create(Typeface.SANS_SERIF, if (bold) Typeface.BOLD else Typeface.NORMAL)
        textAlign = align
        if (shadowColor != null) setShadowLayer(12f, 0f, 4f, shadowColor)
    }

    private fun drawRoute(
        canvas: Canvas,
        pts: List<RoutePoint>,
        bounds: RectF,
        lineColor: Int,
        strokeW: Float,
        drawGlow: Boolean = true
    ) {
        if (pts.size < 2) return
        val avgLat = pts.map { it.lat }.average()
        val lngScale = cos(avgLat * PI / 180.0).coerceAtLeast(0.2)
        val xs = pts.map { it.lng * lngScale }
        val ys = pts.map { it.lat }
        val minX = xs.minOrNull() ?: return
        val maxX = xs.maxOrNull() ?: return
        val minY = ys.minOrNull() ?: return
        val maxY = ys.maxOrNull() ?: return
        val spanX = max(maxX - minX, 0.0001)
        val spanY = max(maxY - minY, 0.0001)

        val scale = min(bounds.width() / spanX, bounds.height() / spanY) * 0.90
        val offsetX = bounds.left + (bounds.width() - (spanX * scale).toFloat()) / 2f
        val offsetY = bounds.top + (bounds.height() - (spanY * scale).toFloat()) / 2f

        val mapped = pts.indices.map { i ->
            val mx = offsetX + ((xs[i] - minX) * scale).toFloat()
            val my = bounds.bottom - (offsetY - bounds.top) - ((ys[i] - minY) * scale).toFloat()
            mx to my
        }

        val path = Path().apply {
            moveTo(mapped.first().first, mapped.first().second)
            for (i in 1 until mapped.size) {
                val p0 = mapped[i - 1]
                val p1 = mapped[i]
                quadTo(p0.first, p0.second, (p0.first + p1.first) / 2f, (p0.second + p1.second) / 2f)
            }
            lineTo(mapped.last().first, mapped.last().second)
        }

        if (drawGlow) {
            canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokeW * 2.5f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = (lineColor and 0x00FFFFFF) or 0x3A000000
            })
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            color = lineColor
        })
        // Start & finish markers
        canvas.drawCircle(mapped.first().first, mapped.first().second, strokeW * 1.15f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lineColor })
        canvas.drawCircle(mapped.first().first, mapped.first().second, strokeW * 0.55f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawCircle(mapped.last().first, mapped.last().second, strokeW * 1.5f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = (lineColor and 0x00FFFFFF) or 0x55000000 })
        canvas.drawCircle(mapped.last().first, mapped.last().second, strokeW * 0.9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = lineColor })
        canvas.drawCircle(mapped.last().first, mapped.last().second, strokeW * 0.45f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
    }

    /** Saves crisp PNG directly to `Pictures/NOIR/` with zero storage permissions on Android 10+. */
    fun saveToGallery(
        context: Context,
        session: RunSession,
        zoneId: ZoneId,
        gapSecPerKm: Int = 0,
        style: ShareCardStyle = ShareCardStyle.DEFAULT
    ): Result<String> = runCatching {
        val bitmap = renderCardBitmap(session, style, zoneId, gapSecPerKm)
        val fileName = "NOIR_${if (session.mode == RunMode.INDOOR) "Walk" else "Run"}_${style.name.lowercase(Locale.ENGLISH)}_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/NOIR")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: error("Could not create image file")
        try {
            resolver.openOutputStream(uri)?.use { out ->
                if (!bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)) {
                    error("Failed to encode PNG")
                }
            } ?: error("Output stream unavailable")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            }
        } finally {
            bitmap.recycle()
        }
        "Downloaded · Pictures/NOIR"
    }

    /** Renders temporary PNG and opens native Android Share Sheet. */
    fun shareRunCard(
        context: Context,
        session: RunSession,
        zoneId: ZoneId,
        gapSecPerKm: Int = 0,
        style: ShareCardStyle = ShareCardStyle.DEFAULT
    ): Result<Unit> = runCatching {
        val bitmap = renderCardBitmap(session, style, zoneId, gapSecPerKm)
        val dir = File(context.cacheDir, "shared_runs").apply { mkdirs() }
        dir.listFiles()?.forEach { f ->
            if (System.currentTimeMillis() - f.lastModified() > 86_400_000L) f.delete()
        }
        val outFile = File(dir, "noir_run_${style.name.lowercase(Locale.ENGLISH)}_${System.currentTimeMillis()}.png")
        try {
            FileOutputStream(outFile).use { out ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
        } finally {
            bitmap.recycle()
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            outFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Share Workout"))
    }

    private fun fmtKm(session: RunSession): String =
        String.format(Locale.ENGLISH, "%.2f km", session.distanceKm)

    private fun formatSharePace(secPerKm: Int): String {
        if (secPerKm <= 0 || secPerKm > 3600) return "--:-- /km"
        return String.format(Locale.ENGLISH, "%d:%02d /km", secPerKm / 60, secPerKm % 60)
    }

    private fun formatShareTime(totalSeconds: Long): String {
        val hrs = totalSeconds / 3600
        val mins = (totalSeconds % 3600) / 60
        val secs = totalSeconds % 60
        return if (hrs > 0) String.format(Locale.ENGLISH, "%dh %02dm", hrs, mins)
        else String.format(Locale.ENGLISH, "%dm %02ds", mins, secs)
    }
}
