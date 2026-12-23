package com.vknxworks.recorderctrl.ui.record

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.vknxworks.recorderctrl.record.RecorderService
import com.vknxworks.recorderctrl.record.RecState
import com.vknxworks.recorderctrl.record.Status
import com.vknxworks.recorderctrl.ui.common.formatDuration
import com.vknxworks.recorderctrl.ui.theme.CtrlColors
import com.vknxworks.recorderctrl.ui.theme.LocalCtrlColors
import com.vknxworks.recorderctrl.ui.theme.PulseColors
import com.vknxworks.recorderctrl.ui.theme.RingGlow
import com.vknxworks.recorderctrl.ui.theme.islandTicking
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

/** How the running time and the ring are paced. Plain numbers, so they can be tested. */
object RecordTick {
    /** The readout shows tenths: ten times a second. */
    const val DELAY_MS = 100L

    /** After this long without a touch the page goes on calmly: whole seconds, drawn twice a second. */
    const val CALM_AFTER_MS = 30_000L
    const val CALM_DELAY_MS = 500L

    /** [touched]: the last touch, or when the page began to show the recording if that is later. */
    fun calm(now: Long, touched: Long): Boolean = now - touched >= CALM_AFTER_MS

    /** Calmly: up to the next half second of the recording, so that the clock changes right when a second is over. */
    fun wait(elapsedMs: Long, calm: Boolean): Long =
        if (calm) CALM_DELAY_MS - elapsedMs.coerceAtLeast(0) % CALM_DELAY_MS else DELAY_MS

    /** The ring goes round once a minute. */
    fun fraction(elapsedMs: Long): Float = (elapsedMs.coerceAtLeast(0) % 60_000L) / 60_000f

    /** [shown] with every digit a 0: the digits are all as wide, so this gives every character's place. */
    fun template(shown: String): String = buildString(shown.length) { shown.forEach { append(if (it.isDigit()) '0' else it) } }
}

/** The running time's characters, each laid out once. */
private class ClockGlyphs(private val measurer: TextMeasurer, private val style: TextStyle) {
    private val made = HashMap<Char, TextLayoutResult>()
    private var template = ""
    private var layout: TextLayoutResult? = null

    fun character(c: Char): TextLayoutResult = made.getOrPut(c) { measurer.measure(c.toString(), style, maxLines = 1, softWrap = false) }

    fun places(shown: String): TextLayoutResult {
        val t = RecordTick.template(shown)
        layout?.let { if (t == template) return it }
        template = t
        return measurer.measure(t, style, maxLines = 1, softWrap = false).also { layout = it }
    }
}

/** The running time as text. The part before the tenths is only put together again when the second changes. */
private class ClockText {
    private val digits = Array(10) { ".%d".format(it) }
    private var second = -1L
    private var base = ""

    fun of(elapsedMs: Long, tenths: Boolean): String {
        val ms = elapsedMs.coerceAtLeast(0)
        if (ms / 1000 != second) {
            second = ms / 1000
            base = formatDuration(ms)
        }
        return if (tenths) base + digits[((ms % 1000) / 100).toInt()] else base
    }
}

/** The loudness bars: drawn in a few goes, one for each of [STEPS] strengths, instead of 120 separate shapes. */
private class LevelBars {
    private val lines = Array(STEPS) { FloatArray(RecorderService.LEVELS * 4) }
    private val used = IntArray(STEPS)
    private val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        style = android.graphics.Paint.Style.STROKE
        strokeCap = android.graphics.Paint.Cap.ROUND
    }

    fun DrawScope.draw(levels: List<Float>, color: Color) {
        val n = RecorderService.LEVELS
        val w = size.width / n
        val round = w * 0.3f
        val from = (levels.size - n).coerceAtLeast(0)
        val offset = n - (levels.size - from)
        used.fill(0)
        for (i in from until levels.size) {
            val l = levels[i]
            val half = ((size.height * (0.06f + 0.94f * l)).coerceAtMost(size.height) / 2 - round).coerceAtLeast(0.01f)
            val step = (l * (STEPS - 1) + 0.5f).toInt().coerceIn(0, STEPS - 1)
            val at = used[step]
            val x = (offset + i - from + 0.5f) * w
            val to = lines[step]
            to[at] = x
            to[at + 1] = size.height / 2 - half
            to[at + 2] = x
            to[at + 3] = size.height / 2 + half
            used[step] = at + 4
        }
        paint.strokeWidth = round * 2
        val canvas = drawContext.canvas.nativeCanvas
        for (step in 0 until STEPS) if (used[step] > 0) {
            paint.color = color.copy(alpha = 0.35f + 0.65f * step / (STEPS - 1)).toArgb()
            canvas.drawLines(lines[step], 0, used[step], paint)
        }
    }

    private companion object { const val STEPS = 12 }
}

private val RingSize = 236.dp
private val RingStroke = 18.dp
/** Room around the ring for its glow: the ring's own layer is this much larger on every side. */
private val GlowRoom = 28.dp

/**
 * The Record page's hero: the recording time inside one glowing ring that goes round once a minute, the
 * [label] under the time, then [line], [sub] and the loudness bars. It looks like the Pulse ring hero of the
 * other pages; the difference is how it is drawn. The time, the ring and the bars change many times a second
 * while recording, so they read the clock only while drawing, inside layers of their own: nothing is laid out
 * again, the rest of the page isn't drawn again, and the blurred tab bar isn't blurred again for each tenth.
 * Nothing ticks while the app isn't on screen, and after half a minute without a touch the page draws only
 * twice a second, without the tenths, until the next touch.
 */
@Composable
fun RecordHero(state: RecState, label: String, line: String?, sub: String?, modifier: Modifier = Modifier) {
    val text = MaterialTheme.colorScheme.onBackground
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val current = rememberUpdatedState(state)
    val now = remember { mutableLongStateOf(android.os.SystemClock.elapsedRealtime()) }
    // Once a second, for TalkBack and for tests: the time without tenths.
    val spokenSeconds = remember { mutableLongStateOf(0L) }
    val held = remember { mutableStateOf<List<Float>>(emptyList()) }
    val calm = remember { mutableStateOf(false) }
    // The first look at this recording counts as a touch.
    val shownAt = remember(state.status) { android.os.SystemClock.elapsedRealtime() }
    // At rest (ready, paused, saving) the ring moves to its place over 0.9 s, as on the other pages.
    val rest = remember { Animatable(0f) }
    val drawn = remember { floatArrayOf(0f) }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(state.status, state.accumulatedMs, state.runningSince, lifecycle) {
        if (state.status != Status.RECORDING) {
            calm.value = false
            RecorderService.calmMeter = false
            val t = android.os.SystemClock.elapsedRealtime()
            now.longValue = t
            spokenSeconds.longValue = state.elapsed(t) / 1000
            rest.snapTo(drawn[0])
            rest.animateTo(RecordTick.fraction(state.elapsed(t)), tween(900))
            return@LaunchedEffect
        }
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val backAt = android.os.SystemClock.elapsedRealtime()
            while (true) {
                val touch = Touches.last.value
                val t = android.os.SystemClock.elapsedRealtime()
                val elapsed = current.value.elapsed(t)
                now.longValue = t
                if (elapsed / 1000 != spokenSeconds.longValue) spokenSeconds.longValue = elapsed / 1000
                // With the clock, in the same frame: the microphone gives 20 levels a second, the page draws ten times.
                held.value = RecorderService.levels.value
                calm.value = RecordTick.calm(t, maxOf(touch, shownAt, backAt))
                RecorderService.calmMeter = calm.value
                val wait = RecordTick.wait(elapsed, calm.value)
                // A touch ends the calm at once.
                if (calm.value) withTimeoutOrNull(wait) { Touches.last.first { it != touch } } else delay(wait)
            }
        }
    }

    // Being looked at keeps the level meter going (RecorderService). While recording the levels are taken with the
    // clock above; the last ones, and the empty line after saving, come from here.
    LaunchedEffect(lifecycle) {
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            RecorderService.levels.collect { if (RecorderService.state.value.status != Status.RECORDING) held.value = it }
        }
    }

    /** The lit share of the ring right now. Read while drawing only. */
    fun fractionNow(): Float {
        val s = current.value
        val f = if (s.status == Status.RECORDING) RecordTick.fraction(s.elapsed(now.longValue)) else rest.value
        drawn[0] = f
        return f
    }

    val dark = LocalCtrlColors.current.isDark
    val track = if (dark) Color(0xFF16171B) else Color(0xFFE6E8EC)
    val accent = PulseColors.Glow
    val brush = remember(accent) { Brush.sweepGradient(0f to accent, 0.5f to lerp(accent, Color.White, 0.45f), 1f to accent) }
    fun DrawScope.arc(fraction: Float, alpha: Float = 1f) {
        if (fraction <= 0f) return
        val w = RingStroke.toPx()
        val inset = w / 2 + 8.dp.toPx()
        val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
        rotate(-90f) { drawArc(brush, 0f, fraction * 360f, false, Offset(inset, inset), arcSize, alpha = alpha, style = Stroke(w, cap = StrokeCap.Round)) }
    }

    val measurer = rememberTextMeasurer(cacheSize = 0)
    val valueStyle = TextStyle(
        fontSize = 56.sp, lineHeight = 60.sp, fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.045).em, fontFeatureSettings = "tnum", color = text,
    )
    val clock = remember(measurer, valueStyle) { ClockGlyphs(measurer, valueStyle) }
    val clockText = remember { ClockText() }
    val bars = remember { LevelBars() }
    val valueHeight = with(LocalDensity.current) { 60.sp.toDp() }

    Column(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp)
            .semantics(mergeDescendants = true) {},
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.size(RingSize), contentAlignment = Alignment.Center) {
            // The ring's own layer, larger than the ring so the glow isn't cut off.
            Box(
                Modifier
                    .requiredSize(RingSize + GlowRoom * 2)
                    .islandTicking()
                    .padding(GlowRoom),
                contentAlignment = Alignment.Center,
            ) {
                Spacer(
                    Modifier.fillMaxSize().drawWithCache {
                        val w = RingStroke.toPx()
                        val inset = w / 2 + 8.dp.toPx()
                        val glow = RingGlow(lerp(accent, Color.White, 0.22f), size.minDimension, w, inset)
                        onDrawBehind {
                            val f = fractionNow()
                            if (f > 0f) with(glow) { draw(f * 360f, alpha = if (dark) 0.55f else 0.35f) }
                            drawArc(track, 0f, 360f, false, Offset(inset, inset), Size(size.width - inset * 2, size.height - inset * 2), style = Stroke(w))
                            arc(f)
                        }
                    },
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(horizontal = RingStroke * 2)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(valueHeight)
                            .semantics { this.text = AnnotatedString(formatDuration(spokenSeconds.longValue * 1000)) }
                            .drawBehind {
                                val shown = clockText.of(current.value.elapsed(now.longValue), tenths = !calm.value)
                                // The places come from a layout that is made again only when the time gets longer; the
                                // digits are ready-made too: no text is laid out for each tenth of a second.
                                val places = clock.places(shown)
                                // Long times and large text shrink to fit inside the ring.
                                val fit = minOf(size.width / places.size.width, size.height / places.size.height, 1f)
                                withTransform({
                                    translate((size.width - places.size.width * fit) / 2f, (size.height - places.size.height * fit) / 2f)
                                    scale(fit, fit, Offset.Zero)
                                }) {
                                    shown.forEachIndexed { i, ch -> drawText(clock.character(ch), topLeft = Offset(places.getHorizontalPosition(i, true), 0f)) }
                                }
                            },
                    )
                    // One long word shrinks to fit inside the ring instead of breaking in the middle.
                    BasicText(
                        label,
                        style = MaterialTheme.typography.bodyMedium.copy(color = muted, textAlign = TextAlign.Center),
                        maxLines = if (' ' in label) 2 else 1,
                        overflow = TextOverflow.Ellipsis,
                        autoSize = TextAutoSize.StepBased(minFontSize = 8.sp, maxFontSize = 15.sp),
                    )
                }
            }
        }
        if (line != null) {
            Spacer(Modifier.height(14.dp))
            Text(
                line,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 17.sp, fontWeight = FontWeight.Normal),
                color = text,
                textAlign = TextAlign.Center,
            )
        }
        if (sub != null) {
            Text(sub, style = MaterialTheme.typography.bodyMedium, color = muted, textAlign = TextAlign.Center)
        }
        Spacer(Modifier.height(12.dp))
        // Loudness bars, newest on the right: 20 new ones a second, drawn two at a time together with the clock, in a layer of their own.
        val bar = CtrlColors.Text
        Canvas(Modifier.fillMaxWidth().height(64.dp).islandTicking()) {
            with(bars) { draw(held.value, bar) }
        }
    }
}
