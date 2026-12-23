package com.vknxworks.recorderctrl.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import android.os.SystemClock
import android.view.View
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.platform.LocalDensity
import android.view.ViewTreeObserver
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.node.requireView
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.GraphicsContext
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.input.pointer.PointerEvent
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.GlobalPositionAwareModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.PointerInputModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.ceil

// Ctrl Tonal, the series' look: deep tones from the wallpaper (or the app's own colour), solid rounded
// cards one tone above the background, and a floating tab bar that blurs what scrolls under it.
// The same file in every Ctrl app; with "Reduce transparency" on, the tab bar is solid and nothing is blurred.

object IslandShapes {
    /** Cards and grouped lists. */
    val Island = RoundedCornerShape(28.dp)
    /** Small tiles and chips inside cards. */
    val Tile = RoundedCornerShape(12.dp)
}

/**
 * The blur of the floating tab bar. The page ([islandSource]) is recorded once and drawn twice: on the screen, and
 * blurred behind the bar ([islandBar]).
 *
 * Blurring is the dearest thing these apps draw (5 to 9 ms a frame on a 2018 phone), and Android blurs again in every
 * frame in which anything on the page changed, also far away from the bar. That is right while you scroll, and costs
 * nothing on a page at rest. But when a page redraws by itself (a running stopwatch, a countdown, an animation) the
 * bar shows a still picture of the same blur instead:
 *  - ticks of an [islandTicking] element away from the bar don't renew it;
 *  - anything else renews it, 4 times a second at most;
 *  - a touch, or the end of the redrawing, brings the live blur back.
 */
object IslandHaze {
    internal var sources by mutableIntStateOf(0)
    /** The page as it was last recorded, and where it sits in the window. */
    internal var page: GraphicsLayer? by mutableStateOf(null)
    internal var pageOrigin by mutableStateOf(Offset.Zero)
    private var touchedAt = 0L
    /** Set while a frame is drawn: the page itself was drawn again; an [islandTicking] element away from the bar was. */
    internal var pageDrew = false
    internal var tickDrew = false
    /** The bar's bounds in the window, grown by the blur's reach: whatever lies in here shows through the bar. */
    internal var barReach: Rect = Rect.Zero
    /** Called when a touch starts, so the bar goes back to blurring live. */
    internal var onTouch: (() -> Unit)? = null
    /** The still picture is renewed this often at most. */
    internal const val RefreshMs = 250L
    /** After a touch the bar follows the page frame by frame for this long (a scroll and its fling). */
    internal const val TouchMs = 3000L
    val BlurRadius = 44.dp

    internal fun touched() { touchedAt = SystemClock.uptimeMillis(); onTouch?.invoke() }
    internal fun sinceTouch() = SystemClock.uptimeMillis() - touchedAt
}

/** Marks the screen content as what the floating tab bar blurs. */
fun Modifier.islandSource(): Modifier = graphicsLayer { clip = true }.then(IslandSourceElement)

/**
 * For anything that redraws by itself more than a few times a second (a running stopwatch, a countdown, a ring, a
 * live graph): it gets a layer of its own, so a tick doesn't draw the page again, and away from the tab bar its ticks
 * don't make the bar blur again.
 */
fun Modifier.islandTicking(): Modifier = graphicsLayer().then(IslandTickElement)

private object IslandTickElement : ModifierNodeElement<IslandTickNode>() {
    override fun create() = IslandTickNode()
    override fun update(node: IslandTickNode) {}
    override fun hashCode() = 11
    override fun equals(other: Any?) = other === this
}

private class IslandTickNode : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode {
    private var bounds = Rect.Zero

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) { bounds = coordinates.boundsInWindow() }

    override fun ContentDrawScope.draw() {
        if (IslandHaze.barReach.overlaps(bounds)) IslandHaze.pageDrew = true else IslandHaze.tickDrew = true
        drawContent()
    }
}

private object IslandSourceElement : ModifierNodeElement<IslandSourceNode>() {
    override fun create() = IslandSourceNode()
    override fun update(node: IslandSourceNode) {}
    override fun hashCode() = 7
    override fun equals(other: Any?) = other === this
}

private class IslandSourceNode : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode, PointerInputModifierNode, CompositionLocalConsumerModifierNode {
    private var context: GraphicsContext? = null
    private var layer: GraphicsLayer? = null

    override fun onAttach() { IslandHaze.sources++ }

    override fun onDetach() {
        IslandHaze.sources--
        layer?.let {
            if (IslandHaze.page === it) IslandHaze.page = null
            context?.releaseGraphicsLayer(it)
        }
        layer = null
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val at = coordinates.positionInWindow()
        if (at != IslandHaze.pageOrigin) IslandHaze.pageOrigin = at
    }

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        if (pass == PointerEventPass.Initial) IslandHaze.touched()
    }

    override fun onCancelPointerInput() {}

    override fun ContentDrawScope.draw() {
        val graphics = context ?: currentValueOf(LocalGraphicsContext).also { context = it }
        val page = layer?.takeUnless { it.isReleased } ?: graphics.createGraphicsLayer().also { layer = it }
        IslandHaze.pageDrew = true
        page.record { this@draw.drawContent() }
        drawLayer(page)
        if (IslandHaze.page !== page) IslandHaze.page = page
    }
}

private data class IslandBarElement(val background: Color, val fill: Color, val radius: Dp) : ModifierNodeElement<IslandBarNode>() {
    override fun create() = IslandBarNode(background, fill, radius)
    override fun update(node: IslandBarNode) {
        node.background = background; node.fill = fill; node.radius = radius
        node.goLive()
    }
}

/** Draws the page, blurred, behind the bar: [background] under it (where the page ends), [fill] over it. */
private class IslandBarNode(var background: Color, var fill: Color, var radius: Dp) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode, PointerInputModifierNode, CompositionLocalConsumerModifierNode {
    private var context: GraphicsContext? = null
    private var layer: GraphicsLayer? = null
    private var at = Offset.Zero
    private var blur: BlurEffect? = null
    private var blurPx = 0f
    /** The still picture of the blur; null while the bar blurs live. */
    private var still: ImageBitmap? = null
    private var takenAt = 0L
    private var work: Job? = null
    /** The next frame is the one that shows a new picture: not a reason to take another. */
    private var ownFrame = false
    private var drawnSize = Size.Zero
    private var area = Rect.Zero
    /** When the last frames were drawn (newest first), the last one that was only a tick, and the last other one. */
    private val frames = LongArray(4)
    private var tickAt = 0L
    private var changeAt = 0L
    private var observed: View? = null
    private var asked = false
    // What a frame drew is known once it has been drawn: look right after it.
    private val afterDraw = Runnable { asked = false; frameDrawn() }
    private val onWindowDraw = ViewTreeObserver.OnDrawListener {
        if (!asked) { asked = true; observed?.post(afterDraw) }
    }
    private val onTouch: () -> Unit = { goLive() }

    override fun onAttach() {
        IslandHaze.onTouch = onTouch
        observed = requireView().also { it.viewTreeObserver.addOnDrawListener(onWindowDraw) }
    }

    override fun onDetach() {
        if (IslandHaze.onTouch === onTouch) IslandHaze.onTouch = null
        // Another page's bar may have taken over already.
        if (IslandHaze.barReach === area) IslandHaze.barReach = Rect.Zero
        observed?.let { v ->
            v.removeCallbacks(afterDraw)
            v.viewTreeObserver.takeIf { it.isAlive }?.removeOnDrawListener(onWindowDraw)
        }
        observed = null; asked = false
        work?.cancel(); work = null
        still = null
        layer?.let { context?.releaseGraphicsLayer(it) }
        layer = null
    }

    fun goLive() {
        work?.cancel(); work = null
        if (still == null) return
        still = null
        ownFrame = true
        invalidateDraw()
    }

    private fun frameDrawn() {
        val now = SystemClock.uptimeMillis()
        val page = IslandHaze.pageDrew
        val tickOnly = IslandHaze.tickDrew && !page
        IslandHaze.pageDrew = false
        IslandHaze.tickDrew = false
        if (ownFrame) {
            ownFrame = false
            if (!page && !tickOnly) return
        }
        val ticking = now - tickAt < TICKING_MS
        val changed = changeAt
        if (tickOnly) tickAt = now else changeAt = now
        frames.copyInto(frames, 1, 0, frames.size - 1)
        frames[0] = now
        if (IslandHaze.sinceTouch() < IslandHaze.TouchMs) return
        if (still == null) {
            // Blur live until something ticks away from the bar (and nothing changes under it), or the page redraws
            // many times a second. A few changes a second are cheaper blurred live than as pictures.
            if ((tickOnly && ticking && now - changeAt > QUIET_MS) || now - frames.last() < FAST_MS) renew(0L)
            return
        }
        when {
            // A tick away from the bar: nothing to see behind the bar. Look again now and then all the same.
            tickOnly -> if (now - takenAt > IDLE_RENEW_MS) renew(0L)
            // One change with nothing ticking, or only a few frames a second in all: live again.
            (!ticking && now - changed > IslandHaze.RefreshMs) || now - frames.last() > SLOW_MS -> goLive()
            else -> renew(takenAt + IslandHaze.RefreshMs - now)
        }
    }

    /** Takes a new still picture after [wait] ms. */
    private fun renew(wait: Long) {
        if (work?.isActive == true) return
        work = coroutineScope.launch {
            if (wait > 0) delay(wait)
            val backdrop = layer?.takeUnless { it.isReleased } ?: return@launch
            if (backdrop.size.width <= 0 || backdrop.size.height <= 0 || IslandHaze.page?.isReleased != false) return@launch
            // No picture (out of graphics memory): the bar stays with what it has.
            still = runCatching { backdrop.toImageBitmap() }.getOrElse { if (it is CancellationException) throw it; null } ?: return@launch
            takenAt = SystemClock.uptimeMillis()
            ownFrame = true
            invalidateDraw()
        }
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        area = coordinates.boundsInWindow().inflate(with(currentValueOf(LocalDensity)) { radius.toPx() })
        IslandHaze.barReach = area
        val now = coordinates.positionInWindow()
        if (now != at) { at = now; goLive(); invalidateDraw() }
    }

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: IntSize) {
        // A tap on a tab may scroll the page (back to the top): the bar follows it frame by frame.
        if (pass == PointerEventPass.Initial) IslandHaze.touched()
    }

    override fun onCancelPointerInput() {}

    override fun ContentDrawScope.draw() {
        val page = IslandHaze.page?.takeUnless { it.isReleased }
        val origin = IslandHaze.pageOrigin
        if (page == null) {
            drawRect(fill)
            drawContent()
            return
        }
        val r = radius.toPx()
        val reach = ceil(r).toInt()
        if (size != drawnSize) { drawnSize = size; still = null }
        val picture = still
        if (picture != null) {
            clipRect { drawImage(picture, Offset(-reach.toFloat(), -reach.toFloat())) }
        } else {
            val graphics = context ?: currentValueOf(LocalGraphicsContext).also { context = it }
            val backdrop = layer?.takeUnless { it.isReleased } ?: graphics.createGraphicsLayer().also { layer = it }
            if (blur == null || blurPx != r) { blur = BlurEffect(r, r, TileMode.Clamp); blurPx = r }
            // The backdrop reaches one blur radius beyond the bar, so the blur at the bar's edge takes in what lies just outside it.
            backdrop.record(IntSize(ceil(size.width).toInt() + 2 * reach, ceil(size.height).toInt() + 2 * reach)) {
                drawRect(background)
                translate(reach + origin.x - at.x, reach + origin.y - at.y) { drawLayer(page) }
            }
            backdrop.renderEffect = blur
            backdrop.topLeft = IntOffset(-reach, -reach)
            clipRect { drawLayer(backdrop) }
        }
        drawRect(fill)
        drawContent()
    }

    private companion object {
        /** Two ticks this close together: something is ticking. */
        const val TICKING_MS = 1500L
        /** Four frames within this time without a touch: the page redraws by itself. */
        const val FAST_MS = 450L
        /** Four frames taking longer than this: only a few a second. */
        const val SLOW_MS = 700L
        const val QUIET_MS = 1200L
        const val IDLE_RENEW_MS = 5000L
    }
}

private val islandDark: Boolean
    @Composable @ReadOnlyComposable get() = LocalCtrlColors.current.isDark

/** The fill of a card: the surface tone, solid. */
val glassFill: Color
    @Composable @ReadOnlyComposable get() = PulseColors.Card

/** The fill of the floating tab bar: the highest tone, see-through so the blur shows, or solid with "Reduce transparency". */
val glassBarFill: Color
    @Composable @ReadOnlyComposable get() = if (PulseAccent.reduceTransparency) PulseColors.BarTone else PulseColors.BarTone.copy(alpha = 0.42f)

/** A faint edge on the floating bar, so it reads as a separate layer. */
val glassEdge: Color
    @Composable @ReadOnlyComposable get() = if (islandDark) Color.White.copy(alpha = 0.07f) else Color.White.copy(alpha = 0.6f)

/** A card (the name is from Ctrl Island): a solid rounded block in the surface tone (or [fill]), clipped to [shape]. Put it before padding. */
fun Modifier.glass(shape: Shape = IslandShapes.Island, fill: Color? = null): Modifier = composed {
    val f = fill ?: glassFill
    this.clip(shape).background(f, shape)
}

/**
 * Room inside a card: content laid out with only top and bottom padding gets 16dp at the sides too,
 * so nothing touches the card's edge.
 */
fun Modifier.islandInset(padding: PaddingValues): Modifier =
    if (padding.calculateLeftPadding(LayoutDirection.Ltr) < 8.dp && padding.calculateTopPadding() > 0.dp) padding(horizontal = 16.dp) else this

fun Modifier.islandInset(@Suppress("UNUSED_PARAMETER") padding: Dp): Modifier = this

/** The floating tab bar: a strong blur of what scrolls under it, or a solid fill with "Reduce transparency". Clip the bar to its shape before this. */
fun Modifier.islandBar(shape: Shape = RoundedCornerShape(percent = 50)): Modifier = composed {
    val fill = glassBarFill
    val bg = MaterialTheme.colorScheme.background
    val look = if (IslandHaze.sources > 0 && !PulseAccent.reduceTransparency) IslandBarElement(bg, fill, IslandHaze.BlurRadius) else Modifier.background(fill)
    this.then(look).border(1.dp, glassEdge, shape)
}

/** A switch track in the accent when on (Ctrl Tonal keeps it one solid colour). */
@Suppress("UNUSED_PARAMETER")
fun Modifier.islandTrack(checked: Boolean, track: Color, alpha: Float = 1f): Modifier =
    background(track.copy(alpha = track.alpha * alpha))

/** Wraps a switch's change so it ticks (on) or clicks (off) like the system switches. */
@Composable
fun islandToggle(onChange: (Boolean) -> Unit): (Boolean) -> Unit {
    val haptics = LocalHapticFeedback.current
    return {
        haptics.performHapticFeedback(if (it) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
        onChange(it)
    }
}

/** The plain background tone (Ctrl Tonal has no glows; kept so older callers still work). */
@Suppress("UNUSED_PARAMETER")
fun DrawScope.islandBackdrop(bg: Color, a: Color, b: Color, dark: Boolean, origin: Offset, window: Size) {
    drawRect(bg)
}

/** Paints the background tone behind this element. */
fun Modifier.islandBackground(): Modifier = composed { background(MaterialTheme.colorScheme.background) }
