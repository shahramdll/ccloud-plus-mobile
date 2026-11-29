package com.farshidrezaei.ccloudplus.ui.components

import android.os.SystemClock
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.FocusInteraction
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

/**
 * Gives the remote control something to land on.
 *
 * A TV app that composes without requesting focus swallows the first D-pad press,
 * which reads as "the app is frozen". Call this on the primary action of a screen
 * (or on the item that had focus before navigating away).
 *
 * Screens are data driven, so the target often does not exist yet when the screen
 * first composes (the hero banner waits for the first payload). The request is
 * retried for [timeoutMs] instead of being lost with the first attempt.
 */
@Composable
fun RequestInitialTvFocus(
    focusRequester: FocusRequester,
    enabled: Boolean = true,
    frames: Int = 3,
    timeoutMs: Long = 3000L
) {
    if (!enabled) return
    LaunchedEffect(focusRequester) {
        // A few frames so the node is attached and any restored scroll position
        // has settled before the focus request is resolved.
        repeat(frames) { withFrameNanos { } }
        val deadline = SystemClock.uptimeMillis() + timeoutMs
        while (SystemClock.uptimeMillis() < deadline) {
            // requestFocus throws while the target is still detached; retry until
            // the screen has data to show.
            if (runCatching { focusRequester.requestFocus() }.isSuccess) return@LaunchedEffect
            delay(100)
        }
    }
}

/**
 * Holds a just-opened page's cursor on its primary action.
 *
 * [RequestInitialTvFocus] lands on the button the page is there for, but the
 * navigation hand-over can clear focus right after it was granted and leave the
 * page without a ring. For the first second the request is repeated while that
 * button does not own the cursor; once it holds it, the viewer is in charge.
 */
@Composable
fun KeepInitialTvFocus(
    focusRequester: FocusRequester,
    primaryFocused: State<Boolean>,
    enabled: Boolean = true,
    attempts: Int = 6,
    intervalMs: Long = 250L
) {
    if (!enabled) return
    LaunchedEffect(focusRequester) {
        repeat(attempts) {
            delay(intervalMs)
            if (!primaryFocused.value) runCatching { focusRequester.requestFocus() }
        }
    }
}

/**
 * Scales a focused element on the draw phase.
 *
 * `Modifier.scale` changes the layout node and re-measures every frame, which
 * stutters on TV boxes; `graphicsLayer` only re-records the draw.
 */
fun Modifier.tvFocusScale(scale: Float): Modifier = graphicsLayer {
    scaleX = scale
    scaleY = scale
}

/**
 * The one focus look of the app: a brand-red wash with a matching ring.
 *
 * A remote user has to spot the cursor from across the room, and a hairline
 * border is not enough, so focus fills the element as well as outlining it.
 * Red is the only accent that keeps its contrast on the black night page and
 * on the white day page, which is why the same colour serves both themes.
 */
fun Modifier.tvFocusFrame(
    isFocused: Boolean,
    shape: Shape,
    washAlpha: Float = 0.16f,
    ringWidth: Dp = 2.dp
): Modifier = this
    .background(
        color = if (isFocused) CCloudColors.AccentRed.copy(alpha = washAlpha) else Color.Transparent,
        shape = shape
    )
    // A `0.dp` stroke is not a no-op: the backend paints it as a hairline, so
    // the conditional border is appended only while the element has the cursor.
    .then(
        if (isFocused) Modifier.border(ringWidth, CCloudColors.AccentRed, shape) else Modifier
    )

/**
 * Draws a ring just inside the element, following its own shape.
 *
 * Used by filled buttons: their fill is the brand red, so an outline on the
 * outside of the fill would merge with it, while a white stroke a few pixels in
 * reads on top of the red in both themes.
 */
fun Modifier.tvInnerRing(
    isFocused: Boolean,
    shape: Shape,
    color: Color = Color.White,
    inset: Dp = 3.dp,
    ringWidth: Dp = 2.dp
): Modifier = if (!isFocused) this else this.drawWithContent {
    drawContent()

    val insetPx = inset.toPx()
    val widthPx = ringWidth.toPx()
    if (size.width <= insetPx * 2 || size.height <= insetPx * 2) return@drawWithContent

    val outline = shape.createOutline(
        Size(size.width - insetPx * 2, size.height - insetPx * 2),
        layoutDirection,
        this
    )
    translate(left = insetPx, top = insetPx) {
        drawOutline(outline, color = color, style = Stroke(width = widthPx))
    }
}

/**
 * The app-wide focus cue for every control that does not paint one itself.
 *
 * Provided as `LocalIndication`, so a plain `Modifier.clickable` (settings
 * rows, dropdown items, dialog options) gets the same ring as the hand-styled
 * cards without touching each call site.
 *
 * The ring is the brand red in both themes: it clears the black night page
 * and the white day page, while the resting borders stay neutral so a single
 * red outline always means "the remote is here".
 */
object TvFocusIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode =
        TvFocusIndicationNode(interactionSource)

    // A singleton factory: the indication only changes identity with the app.
    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = System.identityHashCode(this)
}

private class TvFocusIndicationNode(
    private val interactionSource: InteractionSource
) : Modifier.Node(), DrawModifierNode {

    private var focused = false
    private var pressed = false
    private var scope: CoroutineScope? = null
    private var watcher: Job? = null

    override fun onAttach() {
        // Focus is read from the interaction source rather than from a
        // FocusEventModifierNode. Registering a focus event node on every
        // clickable in the app left Compose 1.7.2 believing the focus system was
        // still invalidated, so the first D-pad press after a dialog opened
        // crashed with "Dispatching intercepted soft keyboard event while focus
        // system is invalidated". The interaction source reports the same focus
        // changes (it is what the ripple and collectIsFocusedAsState use) without
        // touching the focus tree.
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
        this.scope = scope
        watcher = scope.launch {
            interactionSource.interactions.collect { interaction ->
                when (interaction) {
                    is FocusInteraction.Focus -> update(focused = true)
                    is FocusInteraction.Unfocus -> update(focused = false)
                    is PressInteraction.Press -> update(pressed = true)
                    is PressInteraction.Release -> update(pressed = false)
                    is PressInteraction.Cancel -> update(pressed = false)
                    else -> Unit
                }
            }
        }
    }

    override fun onDetach() {
        watcher = null
        scope?.cancel()
        scope = null
    }

    private fun update(focused: Boolean = this.focused, pressed: Boolean = this.pressed) {
        if (this.focused == focused && this.pressed == pressed) return
        this.focused = focused
        this.pressed = pressed
        invalidateDraw()
    }

    override fun ContentDrawScope.draw() {
        drawContent()

        // Round wide rows and keep square-ish items from turning into circles:
        // the radius never exceeds a third of the shorter side.
        val radius = min(12.dp.toPx(), size.minDimension / 3f)

        // A press tints the surface the same red as focus, so the remote still
        // answers on devices where the ring is enough but the press is invisible.
        if (pressed) {
            drawRoundRect(
                color = CCloudColors.AccentRed.copy(alpha = 0.14f),
                cornerRadius = CornerRadius(radius, radius)
            )
        }

        if (!focused) return

        val stroke = 2.dp.toPx()
        drawRoundRect(
            color = CCloudColors.AccentRed,
            topLeft = Offset(stroke / 2f, stroke / 2f),
            size = Size(size.width - stroke, size.height - stroke),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = stroke)
        )
    }
}
