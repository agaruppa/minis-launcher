package io.github.agaruppa.minislauncher.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import io.github.agaruppa.minislauncher.data.weather.WeatherIconKind
import kotlin.math.cos
import kotlin.math.sin

// Colours picked to read on both a dark and a light wallpaper, the way the category
// folder glyphs are: saturated enough to stay coloured, not so bright they glow.
private val SunYellow = Color(0xFFFFC107)
private val SunCore = Color(0xFFFFD54F)
private val CloudGreyBlue = Color(0xFFB0BEC5)
private val CloudGreyBlueDark = Color(0xFF90A4AE)
private val FogGrey = Color(0xFFCFD8DC)
private val RainBlue = Color(0xFF42A5F5)
private val SnowBlue = Color(0xFF81D4FA)
private val BoltYellow = Color(0xFFFFCA28)

/** The 24-unit design grid the shapes below are laid out in. */
private const val GRID = 24f

/**
 * The coloured weather glyph in front of the weather line.
 *
 * Drawn with Canvas rather than an emoji or a monochrome icon: an emoji is a font glyph the
 * launcher cannot size or colour, and a tinted vector would lose the sun yellow / rain blue
 * the line is meant to carry. [sizeDp] is the caller's choice, so the glyph grows with the
 * weather text instead of sitting at a fixed dp.
 */
@Composable
fun WeatherIcon(
    kind: WeatherIconKind,
    sizeDp: Dp,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier = modifier.size(sizeDp)) {
        val u = this.size.minDimension / GRID
        when (kind) {
            WeatherIconKind.SUN -> drawSun(u, centerX = 12f, centerY = 12f, radius = 5.2f, rayInner = 7.4f, rayOuter = 10.4f)
            WeatherIconKind.SUN_CLOUD -> {
                drawSun(u, centerX = 8.4f, centerY = 8.0f, radius = 3.4f, rayInner = 5.0f, rayOuter = 7.0f)
                drawCloud(u, color = CloudGreyBlue, shiftX = 1.2f, shiftY = 2.6f, scale = 0.86f)
            }
            WeatherIconKind.CLOUD -> drawCloud(u, color = CloudGreyBlue, shiftX = 0f, shiftY = 1.0f, scale = 1f)
            WeatherIconKind.FOG -> drawFog(u)
            WeatherIconKind.RAIN -> {
                drawCloud(u, color = CloudGreyBlue, shiftX = 0f, shiftY = -2.0f, scale = 1f)
                drawRain(u)
            }
            WeatherIconKind.SNOW -> drawSnowflake(u)
            WeatherIconKind.THUNDERSTORM -> {
                drawCloud(u, color = CloudGreyBlueDark, shiftX = 0f, shiftY = -2.6f, scale = 1f)
                drawBolt(u)
            }
        }
    }
}

/** Sun: a filled disc with eight short rays. All coordinates are in grid units. */
private fun DrawScope.drawSun(
    u: Float,
    centerX: Float,
    centerY: Float,
    radius: Float,
    rayInner: Float,
    rayOuter: Float,
) {
    val center = Offset(centerX * u, centerY * u)
    drawCircle(color = SunYellow, radius = radius * u, center = center)
    drawCircle(color = SunCore, radius = radius * 0.62f * u, center = center)
    val stroke = Stroke(width = (radius * 0.32f).coerceAtLeast(0.9f) * u, cap = StrokeCap.Round)
    for (i in 0 until 8) {
        val angle = Math.toRadians(i * 45.0)
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        drawLine(
            color = SunYellow,
            start = Offset(center.x + dx * rayInner * u, center.y + dy * rayInner * u),
            end = Offset(center.x + dx * rayOuter * u, center.y + dy * rayOuter * u),
            strokeWidth = stroke.width,
            cap = StrokeCap.Round,
        )
    }
}

/**
 * A cloud built from three overlapping discs on a rounded base. [shiftX]/[shiftY] move it in
 * grid units and [scale] shrinks it around its own centre, so the same shape serves the
 * overcast, rain, storm and sun-behind-cloud glyphs.
 */
private fun DrawScope.drawCloud(
    u: Float,
    color: Color,
    shiftX: Float,
    shiftY: Float,
    scale: Float,
) {
    val cx = 12f
    val cy = 12f
    fun px(x: Float) = ((x - cx) * scale + cx + shiftX) * u
    fun py(y: Float) = ((y - cy) * scale + cy + shiftY) * u
    fun r(radius: Float) = radius * scale * u

    drawCircle(color = color, radius = r(4.2f), center = Offset(px(9.4f), py(13.6f)))
    drawCircle(color = color, radius = r(5.0f), center = Offset(px(14.2f), py(11.6f)))
    drawCircle(color = color, radius = r(3.6f), center = Offset(px(18.0f), py(14.4f)))
    drawRoundRect(
        color = color,
        topLeft = Offset(px(5.3f), py(13.2f)),
        size = Size(r(16.0f), r(4.8f)),
        cornerRadius = CornerRadius(r(2.4f), r(2.4f)),
    )
}

/** Three slanted blue drops under the cloud. */
private fun DrawScope.drawRain(u: Float) {
    val width = 1.5f * u
    for (x in floatArrayOf(9.2f, 13.0f, 16.8f)) {
        drawLine(
            color = RainBlue,
            start = Offset(x * u, 18.6f * u),
            end = Offset((x - 1.3f) * u, 22.4f * u),
            strokeWidth = width,
            cap = StrokeCap.Round,
        )
    }
}

/** Three grey bars for fog and mist. */
private fun DrawScope.drawFog(u: Float) {
    val width = 1.9f * u
    val bars = listOf(
        Triple(4.6f, 19.4f, 8.6f),
        Triple(3.4f, 20.6f, 13.2f),
        Triple(5.6f, 18.4f, 17.8f),
    )
    for ((from, to, y) in bars) {
        drawLine(
            color = FogGrey,
            start = Offset(from * u, y * u),
            end = Offset(to * u, y * u),
            strokeWidth = width,
            cap = StrokeCap.Round,
        )
    }
}

/** A six-armed light-blue snowflake with short branches on every arm. */
private fun DrawScope.drawSnowflake(u: Float) {
    val center = Offset(12f * u, 12f * u)
    val arm = 8.6f * u
    val width = 1.5f * u
    val branch = 2.9f * u
    for (i in 0 until 6) {
        val angle = Math.toRadians(i * 60.0)
        val dx = cos(angle).toFloat()
        val dy = sin(angle).toFloat()
        val tip = Offset(center.x + dx * arm, center.y + dy * arm)
        drawLine(color = SnowBlue, start = center, end = tip, strokeWidth = width, cap = StrokeCap.Round)
        // Two short twigs at 60% of the arm, opened like a V.
        val root = Offset(center.x + dx * arm * 0.62f, center.y + dy * arm * 0.62f)
        for (side in intArrayOf(-1, 1)) {
            val branchAngle = angle + side * Math.toRadians(50.0)
            val bx = cos(branchAngle).toFloat()
            val by = sin(branchAngle).toFloat()
            drawLine(
                color = SnowBlue,
                start = root,
                end = Offset(root.x + bx * branch, root.y + by * branch),
                strokeWidth = width * 0.85f,
                cap = StrokeCap.Round,
            )
        }
    }
}

/** A yellow bolt under the storm cloud. */
private fun DrawScope.drawBolt(u: Float) {
    val path = Path().apply {
        moveTo(14.6f * u, 13.6f * u)
        lineTo(10.4f * u, 19.0f * u)
        lineTo(12.7f * u, 19.0f * u)
        lineTo(11.4f * u, 23.6f * u)
        lineTo(15.8f * u, 17.2f * u)
        lineTo(13.3f * u, 17.2f * u)
        close()
    }
    drawPath(path = path, color = BoltYellow)
}
