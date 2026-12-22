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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.geometry.Rect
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
import androidx.compose.ui.layout.boundsInWindow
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
 * Blurring is the dearest thing these apps draw (5 to 9 ms a frame on a 2018 phone), so the bar blurs again only
 * when what lies behind it may have changed:
 *  - the page sits in its own layer, so something redrawing elsewhere on the screen doesn't record it again;
 *  - anything that redraws by itself many times a second goes in [islandTicking], which keeps its redraws to its
 *    own bounds: away from the bar they cost no blur at all;
 *  - a page that redraws by itself (nobody touching the screen) is recorded for the bar at most 4 times a second,
 *    and once more when it comes to rest, so a still screen always shows the true blur.
 */
object IslandHaze {
    internal var sources by mutableIntStateOf(0)
    /** The page as it was last recorded for the bar, and where it sits in the window. */
    internal var page: GraphicsLayer? by mutableStateOf(null)
    internal var pageOrigin by mutableStateOf(Offset.Zero)
    /** The bar's bounds in the window, grown by the blur's reach: whatever lies in here shows through the bar. */
    internal var barReach: Rect = Rect.Zero
    private var touchedAt = 0L
    /** While a page redraws by itself, the bar's backdrop is renewed this often at most. */
    const val RefreshMs = 250L
    /** After a touch the bar follows the page frame by frame for this long (a scroll and its fling). */
    private const val TouchMs = 2000L
    val BlurRadius = 44.dp

    internal fun touched() { touchedAt = SystemClock.uptimeMillis() }
    internal fun touching(now: Long) = now - touchedAt < TouchMs
    /** Whether something with these window bounds shows through the bar. */
    fun underBar(bounds: Rect): Boolean = !barReach.isEmpty && barReach.overlaps(bounds)
}

/** Marks the screen content as what the floating tab bar blurs. */
fun Modifier.islandSource(): Modifier = graphicsLayer { clip = true }.then(IslandSourceElement)

/**
 * For anything that redraws by itself more than a few times a second (a running stopwatch, a countdown, a ring, a
 * live graph): its redraws stay inside its own bounds, so they don't make the tab bar blur again. Whatever it draws
 * outside its bounds (a glow, a shadow) is cut off. While it lies under the bar it does make the bar blur again:
 * [onUnderBar] says when, so it can tick slower there (4 times a second at most).
 */
fun Modifier.islandTicking(onUnderBar: ((Boolean) -> Unit)? = null): Modifier {
    // Two clipping layers, not one: a layer that changed and is drawn a second time (behind the bar) reports "everything
    // changed" to its parent, and only a clipping parent of its own size keeps that from reaching the bar.
    val layers = graphicsLayer { clip = true }.graphicsLayer { clip = true }
    if (onUnderBar == null) return this.then(layers)
    return composed {
        val last = remember { booleanArrayOf(false) }
        onGloballyPositioned {
            val under = IslandHaze.underBar(it.boundsInWindow())
            if (under != last[0]) { last[0] = under; onUnderBar(under) }
        }.then(layers)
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
    private var recordedAt = 0L
    private var later: Job? = null

    override fun onAttach() { IslandHaze.sources++ }

    override fun onDetach() {
        IslandHaze.sources--
        later?.cancel()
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

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: androidx.compose.ui.unit.IntSize) {
        if (pass == PointerEventPass.Initial) IslandHaze.touched()
    }

    override fun onCancelPointerInput() {}

    override fun ContentDrawScope.draw() {
        val now = SystemClock.uptimeMillis()
        if (now - recordedAt < IslandHaze.RefreshMs && !IslandHaze.touching(now) && layer != null) {
            // The page redraws by itself faster than the bar needs to follow: straight to the screen, and the bar
            // keeps what it has until the next refresh is due.
            drawContent()
            if (later?.isActive != true) {
                val wait = recordedAt + IslandHaze.RefreshMs - now
                later = coroutineScope.launch { delay(wait); invalidateDraw() }
            }
            return
        }
        later?.cancel()
        val graphics = context ?: currentValueOf(LocalGraphicsContext).also { context = it }
        val page = layer?.takeUnless { it.isReleased } ?: graphics.createGraphicsLayer().also { layer = it }
        page.record { this@draw.drawContent() }
        drawLayer(page)
        recordedAt = now
        if (IslandHaze.page !== page) IslandHaze.page = page
    }
}

private data class IslandBarElement(val background: Color, val fill: Color, val radius: Dp) : ModifierNodeElement<IslandBarNode>() {
    override fun create() = IslandBarNode(background, fill, radius)
    override fun update(node: IslandBarNode) {
        node.background = background; node.fill = fill; node.radius = radius
        node.invalidateDraw()
    }
}

/** Draws the page, blurred, behind the bar: [background] under it (where the page ends), [fill] over it. */
private class IslandBarNode(var background: Color, var fill: Color, var radius: Dp) : Modifier.Node(), DrawModifierNode, GlobalPositionAwareModifierNode, PointerInputModifierNode, CompositionLocalConsumerModifierNode {
    private var context: GraphicsContext? = null
    private var layer: GraphicsLayer? = null
    private var at = Offset.Zero
    private var blur: BlurEffect? = null
    private var blurPx = 0f

    override fun onDetach() {
        layer?.let { context?.releaseGraphicsLayer(it) }
        layer = null
        IslandHaze.barReach = Rect.Zero
    }

    override fun onGloballyPositioned(coordinates: LayoutCoordinates) {
        val bounds = coordinates.boundsInWindow()
        IslandHaze.barReach = bounds.inflate(with(currentValueOf(androidx.compose.ui.platform.LocalDensity)) { radius.toPx() })
        val now = coordinates.positionInWindow()
        if (now != at) { at = now; invalidateDraw() }
    }

    override fun onPointerEvent(pointerEvent: PointerEvent, pass: PointerEventPass, bounds: androidx.compose.ui.unit.IntSize) {
        // A tap on a tab may scroll the page (back to the top): the bar follows it frame by frame.
        if (pass == PointerEventPass.Initial) IslandHaze.touched()
    }

    override fun onCancelPointerInput() {}

    override fun ContentDrawScope.draw() {
        val page = IslandHaze.page?.takeUnless { it.isReleased }
        if (page == null) {
            drawRect(fill)
            drawContent()
            return
        }
        val origin = IslandHaze.pageOrigin
        val r = radius.toPx()
        val reach = ceil(r).toInt()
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
        drawRect(fill)
        drawContent()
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
