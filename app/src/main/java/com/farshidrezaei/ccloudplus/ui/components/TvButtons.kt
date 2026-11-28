package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape

/**
 * Material3 buttons run their own ripple and ignore `LocalIndication`, so the
 * app-wide focus ring never reaches them. These wrappers pass the button's own
 * interaction source into [tvFocusFrame], which gives every remote stop the
 * same red ring as the hand-styled cards.
 *
 * `content` receives the focus state as well, so the icon or the label can turn
 * brand red while the remote is on it.
 */
@Composable
fun TvIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    ringShape: Shape = CircleShape,
    content: @Composable (focused: Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    IconButton(
        onClick = onClick,
        modifier = modifier.tvFocusFrame(focused, ringShape),
        enabled = enabled,
        interactionSource = interactionSource
    ) {
        content(focused)
    }
}

/**
 * A text button with the shared focus ring. The container is transparent, so the
 * ring alone is the cue and the label keeps the colour the caller chose.
 */
@Composable
fun TvTextButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.textButtonColors(),
    contentPadding: PaddingValues = ButtonDefaults.TextButtonContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    TextButton(
        onClick = onClick,
        modifier = modifier.tvFocusFrame(focused, shape),
        enabled = enabled,
        shape = shape,
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}

/**
 * A filled button with the shared focus ring.
 *
 * The fill of every filled button in the app is the brand red, so a red ring
 * around it would disappear into the edge; focus therefore adds a white ring
 * just inside the fill, on top of the usual outer ring and a slight lift.
 */
@Composable
fun TvButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = ButtonDefaults.shape,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val focused by interactionSource.collectIsFocusedAsState()

    Button(
        onClick = onClick,
        modifier = modifier
            .tvFocusScale(if (focused) 1.03f else 1f)
            .tvFocusFrame(focused, shape, washAlpha = 0f)
            .tvInnerRing(focused, shape),
        enabled = enabled,
        shape = shape,
        colors = colors,
        contentPadding = contentPadding,
        interactionSource = interactionSource,
        content = content
    )
}