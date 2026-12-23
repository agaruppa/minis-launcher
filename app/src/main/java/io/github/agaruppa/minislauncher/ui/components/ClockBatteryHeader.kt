package io.github.agaruppa.minislauncher.ui.components

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.os.BatteryManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import io.github.agaruppa.minislauncher.ui.theme.ClockOrangeDark
import io.github.agaruppa.minislauncher.ui.theme.ClockOrangeLight
import io.github.agaruppa.minislauncher.R
import io.github.agaruppa.minislauncher.data.weather.WeatherFormat
import io.github.agaruppa.minislauncher.data.weather.WeatherIcons
import io.github.agaruppa.minislauncher.data.weather.WeatherLabels
import io.github.agaruppa.minislauncher.data.weather.WeatherRepository
import io.github.agaruppa.minislauncher.data.weather.WeatherSnapshot
import io.github.agaruppa.minislauncher.ui.theme.HomeTextColor
import io.github.agaruppa.minislauncher.ui.theme.NiagaraOrangePeach
import io.github.agaruppa.minislauncher.ui.theme.LocalOverlayText
import io.github.agaruppa.minislauncher.ui.theme.WallpaperTextShadow
import io.github.agaruppa.minislauncher.util.ClockFontPreset
import io.github.agaruppa.minislauncher.util.ClockFormat
import io.github.agaruppa.minislauncher.util.ClockFontSpec
import io.github.agaruppa.minislauncher.util.ClockStyle
import io.github.agaruppa.minislauncher.util.DEFAULT_CLOCK_SIZE_SP
import io.github.agaruppa.minislauncher.util.DEFAULT_DATE_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.DEFAULT_WEATHER_TEXT_SIZE_SP
import io.github.agaruppa.minislauncher.util.clampDateTextSizeSp
import io.github.agaruppa.minislauncher.util.clampWeatherTextSizeSp
import io.github.agaruppa.minislauncher.util.effectiveClockFontPresetId
import io.github.agaruppa.minislauncher.ui.theme.LocalAppFontPreset
import io.github.agaruppa.minislauncher.util.clockScaleForSizeSp
import io.github.agaruppa.minislauncher.util.resolveClockFontSpec
import io.github.agaruppa.minislauncher.util.resolveClockOutlineTypeface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date

@Composable
fun ClockBatteryHeader(
    onClockClick: () -> Unit,
    onDateClick: () -> Unit,
    clockFontPreset: String = ClockFontPreset.JOSEFIN_BOLD.id,
    clockFontCustomName: String? = null,
    clockStyle: String = ClockStyle.OUTLINE.id,
    clockFormat: String = ClockFormat.SYSTEM.id,
    clockSizeSp: Int = DEFAULT_CLOCK_SIZE_SP,
    dateTextSizeSp: Int = DEFAULT_DATE_TEXT_SIZE_SP,
    /** Settings → Clock and weather → Weather size: the line under the date. */
    weatherTextSizeSp: Int = DEFAULT_WEATHER_TEXT_SIZE_SP,
    /** Settings → Appearance → Weather: the line under the date. */
    showWeather: Boolean = true,
    /** Settings → Appearance → Clock → Show battery: the `· 85%` tail of the date line. */
    showBattery: Boolean = true,
    /**
     * Current time from a shared ticker (Home already listens to ACTION_TIME_TICK). When set,
     * this header registers no time receiver of its own, so one minute produces one recomposition
     * instead of two independent broadcasts waking two composables.
     */
    nowMillis: Long? = null,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var currentTimeMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var batteryPercent by remember { mutableIntStateOf(readBatteryPercent(context)) }
    var weather by remember { mutableStateOf<WeatherSnapshot?>(null) }
    var weatherRefreshTick by remember { mutableIntStateOf(0) }

    val externalTime = rememberUpdatedState(nowMillis)
    DisposableEffect(context, lifecycleOwner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(ctx: Context?, intent: Intent?) {
                when (intent?.action) {
                    Intent.ACTION_BATTERY_CHANGED -> {
                        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
                        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1)
                        if (level >= 0 && scale > 0) {
                            batteryPercent = (level * 100) / scale
                        }
                    }
                    Intent.ACTION_TIME_TICK,
                    Intent.ACTION_TIME_CHANGED,
                    Intent.ACTION_TIMEZONE_CHANGED,
                    -> {
                        // Only used when nobody hands us a clock (standalone previews).
                        if (externalTime.value == null) currentTimeMs = System.currentTimeMillis()
                    }
                }
            }
        }
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            if (externalTime.value == null) {
                addAction(Intent.ACTION_TIME_TICK)
                addAction(Intent.ACTION_TIME_CHANGED)
                addAction(Intent.ACTION_TIMEZONE_CHANGED)
            }
        }
        var isRegistered = false

        fun register() {
            if (!isRegistered) {
                context.registerReceiver(receiver, filter)
                isRegistered = true
            }
            currentTimeMs = System.currentTimeMillis()
            batteryPercent = readBatteryPercent(context)
        }

        fun unregister() {
            if (isRegistered) {
                runCatching { context.unregisterReceiver(receiver) }
                isRegistered = false
            }
        }

        if (lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) {
            register()
        }
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> register()
                Lifecycle.Event.ON_RESUME -> weatherRefreshTick++
                Lifecycle.Event.ON_STOP -> unregister()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            unregister()
        }
    }

    // Weather: read on first show, again whenever Home comes back to the foreground and every
    // half hour while it stays there. The repository throttles the network, keeps a cache and
    // never throws, so an offline phone just keeps showing the last reading.
    LaunchedEffect(showWeather, weatherRefreshTick) {
        if (!showWeather) {
            weather = null
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) {
            runCatching { WeatherRepository.load(context) }.getOrNull()
        }
        if (loaded != null) weather = loaded
    }
    LaunchedEffect(showWeather) {
        if (!showWeather) return@LaunchedEffect
        while (true) {
            delay(WEATHER_REFRESH_INTERVAL_MS)
            weatherRefreshTick++
        }
    }

    val timeMs = nowMillis ?: currentTimeMs
    val date = remember(timeMs / 60_000L) { Date(timeMs) }
    val locale = rememberAppLocale()
    // Re-read each minute: the phone's 24-hour setting can change while Home is open.
    val use24h = remember(clockFormat, timeMs / 60_000L) {
        ClockFormat.fromId(clockFormat).is24Hour(context)
    }
    val hoursFormat = remember(locale, use24h) { SimpleDateFormat(if (use24h) "HH" else "h", locale) }
    val minutesFormat = remember(locale) { SimpleDateFormat("mm", locale) }
    // Full weekday and month: "Tuesday 22 December" instead of "Tue 22 dec".
    val dateFormat = remember(locale) { SimpleDateFormat("EEEE d MMMM", locale) }
    val overlayTextColor = LocalOverlayText.current.text
    val dateAnnotated = remember(date, batteryPercent, showBattery, locale, overlayTextColor) {
        // Keep the formatter's own casing (English gives "Tuesday 22 December") and only
        // capitalise the very first letter for languages that write the weekday lowercase.
        val rawDate = dateFormat.format(date)
            .replace(".", "")
            .replaceFirstChar { ch ->
                if (ch.isLowerCase()) ch.titlecase(locale) else ch.toString()
            }
        buildAnnotatedString {
            append(rawDate)
            if (showBattery && batteryPercent >= 0) {
                withStyle(SpanStyle(color = overlayTextColor.copy(alpha = 0.50f))) {
                    append("  ·  ")
                }
                withStyle(SpanStyle(color = overlayTextColor.copy(alpha = 0.90f))) {
                    append("$batteryPercent%")
                }
            }
        }
    }

    val weatherLabels = WeatherLabels(
        temperature = stringResource(R.string.weather_temp),
        precipitation = stringResource(R.string.weather_precip),
        wind = stringResource(R.string.weather_wind),
        feelsLike = stringResource(R.string.weather_feels),
    )
    val weatherLine = remember(weather, weatherLabels, locale) {
        weather?.let { WeatherFormat.line(it, weatherLabels, locale) }
    }

    // "Same as app font" resolves to the launcher-wide font; every other choice is the clock's own.
    val appFontPreset = LocalAppFontPreset.current
    val effectiveClockPreset = remember(clockFontPreset, appFontPreset) {
        effectiveClockFontPresetId(clockFontPreset, appFontPreset)
    }
    val fontSpec = remember(effectiveClockPreset, clockFontCustomName) {
        resolveClockFontSpec(context, effectiveClockPreset)
    }
    val resolvedStyle = remember(clockStyle) { ClockStyle.fromId(clockStyle) }
    // One size setting drives every clock style: the built-in metrics were drawn for 64 sp.
    val clockScale = remember(clockSizeSp) { clockScaleForSizeSp(clockSizeSp) }

    Column(modifier = modifier) {
        ClockTimeText(
            hours = hoursFormat.format(date),
            minutes = minutesFormat.format(date),
            fontSpec = fontSpec,
            style = resolvedStyle,
            scale = clockScale,
            clockFontPreset = effectiveClockPreset,
            clockFontCustomName = clockFontCustomName,
            modifier = Modifier.clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClockClick,
            ),
        )
        // Clamped to a positive range: the size slider can never feed a zero font size.
        val dateSizeSp = clampDateTextSizeSp(dateTextSizeSp)
        Text(
            text = dateAnnotated,
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = dateSizeSp.sp,
                lineHeight = (dateSizeSp * 1.375f).sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = (-0.15).sp,
                fontFeatureSettings = "tnum",
                shadow = LocalOverlayText.current.shadow,
            ),
            color = LocalOverlayText.current.text,
            maxLines = 2,
            softWrap = true,
            overflow = TextOverflow.Visible,
            modifier = Modifier
                .padding(top = 8.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDateClick,
                ),
        )
        if (showWeather && weatherLine != null) {
            // Own size setting (default 13 sp, the size the date used to give it), clamped to
            // a positive range so a wrapped line never clips; the text wraps, not cut off.
            val weatherSizeSp = clampWeatherTextSizeSp(weatherTextSizeSp).toFloat()
            val weatherKind = remember(weather) { WeatherIcons.kindFor(weather) }
            val density = LocalDensity.current
            // The glyph is sized off the weather text, not a fixed dp, so it grows with the
            // size slider and the system font scale.
            val iconSizeDp = with(density) { (weatherSizeSp * WEATHER_ICON_SCALE).sp.toDp() }
            val iconGapDp = with(density) { (weatherSizeSp * WEATHER_ICON_GAP_SCALE).sp.toDp() }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(top = 2.dp),
            ) {
                if (weatherKind != null) {
                    WeatherIcon(kind = weatherKind, sizeDp = iconSizeDp)
                    Spacer(Modifier.width(iconGapDp))
                }
                Text(
                    text = weatherLine,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = weatherSizeSp.sp,
                        lineHeight = (weatherSizeSp * 1.35f).sp,
                        fontWeight = FontWeight.Normal,
                        letterSpacing = (-0.1).sp,
                        fontFeatureSettings = "tnum",
                        shadow = LocalOverlayText.current.shadow,
                    ),
                    color = LocalOverlayText.current.text.copy(alpha = 0.88f),
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Visible,
                )
            }
        }
    }
}

/** While Home stays on screen, re-check the weather this often (the cache lasts 45 minutes). */
private const val WEATHER_REFRESH_INTERVAL_MS = 30 * 60_000L

/** Weather glyph size and its gap to the text, as fractions of the weather font size. */
private const val WEATHER_ICON_SCALE = 1.05f
private const val WEATHER_ICON_GAP_SCALE = 0.30f

@Composable
fun ClockTimeText(
    hours: String,
    minutes: String,
    fontSpec: ClockFontSpec,
    style: ClockStyle,
    scale: Float = 1f,
    clockFontPreset: String = ClockFontPreset.JOSEFIN_BOLD.id,
    clockFontCustomName: String? = null,
    modifier: Modifier = Modifier,
) {
    // Idempotent: the header already resolved "inherit", previews in Settings pass it raw.
    val appFontPreset = LocalAppFontPreset.current
    val effectiveClockPreset = remember(clockFontPreset, appFontPreset) {
        effectiveClockFontPresetId(clockFontPreset, appFontPreset)
    }
    val baseStyle = MaterialTheme.typography.displayLarge
    val overlayText = LocalOverlayText.current
    val textColor = overlayText.text
    val textShadow = overlayText.shadow
    // Niagara-style orange clock: bright orange on a dark wallpaper, the deeper sample orange
    // on a light one, so the time stays readable either way.
    val clockColor = if (overlayText.isDarkText) ClockOrangeLight else ClockOrangeDark
    val clockColorSecondary = if (overlayText.isDarkText) ClockOrangeLight else NiagaraOrangePeach
    when (style) {
        ClockStyle.CLASSIC,
        ClockStyle.MINIMAL,
        -> {
            val isMinimal = style == ClockStyle.MINIMAL
            val fontSizeSp = (if (isMinimal) 64f else 62f) * scale
            val lineHeightSp = (if (isMinimal) 66f else 64f) * scale
            val letterSpacingSp = (if (isMinimal) -0.5f else -1.2f) * scale
            val weight = if (isMinimal) FontWeight.Light else fontSpec.fontWeight
            val colonAlpha = if (isMinimal) 0.50f else 0.62f

            val textStyle = remember(baseStyle, fontSpec, weight, fontSizeSp, lineHeightSp, letterSpacingSp, textShadow) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = weight,
                    fontSize = fontSizeSp.sp,
                    lineHeight = lineHeightSp.sp,
                    letterSpacing = letterSpacingSp.sp,
                    fontFeatureSettings = "tnum",
                    shadow = textShadow,
                )
            }
            val timeAnnotated = remember(hours, minutes, colonAlpha, clockColor, clockColorSecondary) {
                buildAnnotatedString {
                    withStyle(SpanStyle(color = clockColor)) { append(hours) }
                    withStyle(SpanStyle(color = clockColor.copy(alpha = colonAlpha))) { append(":") }
                    withStyle(SpanStyle(color = clockColorSecondary)) { append(minutes) }
                }
            }
            Text(
                text = timeAnnotated,
                style = textStyle,
                color = clockColor,
                modifier = modifier,
            )
        }

        ClockStyle.OUTLINE -> {
            val timeText = remember(hours, minutes) { "$hours:$minutes" }
            CleanOutlineClockText(
                timeText = timeText,
                clockFontPreset = effectiveClockPreset,
                clockFontCustomName = clockFontCustomName,
                scale = scale,
                fillColor = clockColor,
                modifier = modifier,
            )
        }

        ClockStyle.STACKED -> {
            val lineSize = (58f * scale).sp
            val lineHeight = (54f * scale).sp
            val tracking = (-1.5f * scale).sp
            val hourStyle = remember(baseStyle, fontSpec, lineSize, lineHeight, tracking, textShadow) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = fontSpec.fontWeight,
                    fontSize = lineSize,
                    lineHeight = lineHeight,
                    letterSpacing = tracking,
                    fontFeatureSettings = "tnum",
                    shadow = textShadow,
                )
            }
            val minStyle = remember(baseStyle, fontSpec, lineSize, lineHeight, tracking, textShadow) {
                baseStyle.copy(
                    fontFamily = fontSpec.fontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = lineSize,
                    lineHeight = lineHeight,
                    letterSpacing = tracking,
                    fontFeatureSettings = "tnum",
                    shadow = textShadow,
                )
            }
            Column(modifier = modifier) {
                Text(text = hours, style = hourStyle, color = clockColor)
                Text(text = minutes, style = minStyle, color = clockColorSecondary)
            }
        }
    }
}

private data class PreparedOutlineClock(
    val path: AndroidPath,
    val widthPx: Float,
    val heightPx: Float,
)

@Composable
private fun CleanOutlineClockText(
    timeText: String,
    clockFontPreset: String,
    clockFontCustomName: String?,
    scale: Float,
    fillColor: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val typeface = remember(context, clockFontPreset, clockFontCustomName) {
        resolveClockOutlineTypeface(context, clockFontPreset)
    }
    val textSizePx = with(density) { (64f * scale).sp.toPx() }
    val strokePx = with(density) { (1.45f * scale).dp.toPx().coerceAtLeast(1.2f) }
    val shadowOffsetPx = with(density) { (1f * scale).dp.toPx() }

    val prepared = remember(timeText, typeface, textSizePx, strokePx, shadowOffsetPx) {
        val measurePaint = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            this.textSize = textSizePx
            letterSpacing = 0.045f
            fontFeatureSettings = "tnum"
        }

        val rawPath = AndroidPath()
        measurePaint.getTextPath(timeText, 0, timeText.length, 0f, 0f, rawPath)
        rawPath.fillType = AndroidPath.FillType.WINDING

        val simplified = AndroidPath()
        val ok = simplified.op(rawPath, AndroidPath(), AndroidPath.Op.UNION)
        val finalPath = if (ok && !simplified.isEmpty) simplified else rawPath

        val refPath = AndroidPath()
        measurePaint.getTextPath("08", 0, 2, 0f, 0f, refPath)
        val refBounds = RectF()
        refPath.computeBounds(refBounds, true)

        val textBounds = RectF()
        finalPath.computeBounds(textBounds, true)

        val pad = strokePx * 0.75f
        val topRef = minOf(refBounds.top, textBounds.top)
        val bottomRef = maxOf(refBounds.bottom, textBounds.bottom)
        finalPath.offset(-textBounds.left + pad, -topRef + pad)

        PreparedOutlineClock(
            path = finalPath,
            widthPx = (textBounds.width() + pad * 2f).coerceAtLeast(1f),
            heightPx = (bottomRef - topRef + pad * 2f + shadowOffsetPx).coerceAtLeast(1f),
        )
    }

    val overlayText = LocalOverlayText.current
    val fgColorInt = fillColor.toArgb()
    val shadowColorInt = if (overlayText.shadow != null) {
        Color.Black.copy(alpha = 0.38f).toArgb()
    } else {
        Color.Transparent.toArgb()
    }
    val shadowPaint = remember(strokePx, shadowColorInt) {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
            strokeWidth = strokePx
            color = shadowColorInt
        }
    }
    val fgPaint = remember(strokePx, fgColorInt) {
        AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
            style = AndroidPaint.Style.STROKE
            strokeJoin = AndroidPaint.Join.ROUND
            strokeCap = AndroidPaint.Cap.ROUND
            strokeWidth = strokePx
            color = fgColorInt
        }
    }

    val widthDp = with(density) { prepared.widthPx.toDp() }
    val heightDp = with(density) { prepared.heightPx.toDp() }

    Canvas(
        modifier = modifier
            .size(widthDp, heightDp)
            .semantics { contentDescription = timeText },
    ) {
        val canvas = drawContext.canvas.nativeCanvas
        canvas.save()
        canvas.translate(0f, shadowOffsetPx)
        canvas.drawPath(prepared.path, shadowPaint)
        canvas.restore()
        canvas.drawPath(prepared.path, fgPaint)
    }
}

private fun readBatteryPercent(context: Context): Int {
    val bm = context.getSystemService(Context.BATTERY_SERVICE) as? BatteryManager ?: return -1
    val pct = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
    return if (pct in 0..100) pct else -1
}
