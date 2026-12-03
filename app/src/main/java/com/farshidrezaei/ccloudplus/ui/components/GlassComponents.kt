package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography

@Composable
fun GlassBox(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(16.dp),
    backgroundColor: Color = CCloudColors.GlassSurface,
    borderColor: Color = CCloudColors.GlassBorder,
    borderWidth: Dp = 1.dp,
    enableDpadFocus: Boolean = false,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    // A clickable box is a focus target even when `enableDpadFocus` is left at
    // its default, so its cursor has to be visible as well.
    val showFocus = isFocused && (enableDpadFocus || onClick != null)

    val scale by animateFloatAsState(
        targetValue = if (showFocus) 1.05f else 1.0f,
        animationSpec = tween(durationMillis = 200),
        label = "glass_scale"
    )

    val currentBorderColor = if (showFocus) {
        CCloudColors.GlassBorderFocus
    } else {
        borderColor
    }

    val currentBorderWidth = if (showFocus) 2.dp else borderWidth

    Box(
        modifier = modifier
            .tvFocusScale(scale)
            .then(
                if (showFocus) {
                    Modifier.shadow(16.dp, shape, spotColor = CCloudColors.AccentRedGlow)
                } else Modifier
            )
            .clip(shape)
            .background(backgroundColor)
            // A remote user has to spot the cursor from across the room, so the
            // focused element fills with the accent as well as wearing its ring.
            // A red surface would swallow a red wash, so it takes a white one.
            .background(
                color = when {
                    !showFocus -> Color.Transparent
                    backgroundColor == CCloudColors.AccentRed -> Color.White.copy(alpha = 0.18f)
                    else -> CCloudColors.AccentRed.copy(alpha = 0.16f)
                },
                shape = shape
            )
            .border(currentBorderWidth, currentBorderColor, shape)
            // `clickable` already publishes a focus target; chaining `focusable`
            // after it adds a second node and eats the first D-pad press.
            .then(
                if (onClick != null) {
                    Modifier.clickable(
                        interactionSource = interactionSource,
                        indication = null,
                        onClick = onClick
                    )
                } else if (enableDpadFocus) {
                    Modifier.focusable(interactionSource = interactionSource)
                } else Modifier
            ),
        content = content
    )
}

@Composable
fun GlassButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPrimary: Boolean = false,
    focusRequester: FocusRequester? = null,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    val scale by animateFloatAsState(
        targetValue = if (isFocused) 1.06f else 1.0f,
        animationSpec = tween(180),
        label = "btn_scale"
    )

    val bgBrush = if (isPrimary) {
        Brush.horizontalGradient(
            listOf(CCloudColors.AccentRed, CCloudColors.AccentRedHover)
        )
    } else {
        Brush.horizontalGradient(
            listOf(CCloudColors.GlassSurfaceElevated, CCloudColors.GlassSurface)
        )
    }

    val border = when {
        // The primary button is already red, so its ring has to come off the
        // accent instead of blending into it.
        isFocused && isPrimary -> CCloudColors.OnDarkPrimary
        isFocused -> CCloudColors.GlassBorderFocus
        isPrimary -> CCloudColors.AccentRed
        else -> CCloudColors.GlassBorder
    }

    val focusFill = when {
        !isFocused -> Color.Transparent
        isPrimary -> Color.White.copy(alpha = 0.14f)
        else -> CCloudColors.AccentRed.copy(alpha = 0.16f)
    }

    // Primary sits on the accent gradient (always dark enough for white), the
    // secondary keeps the palette text color so it stays readable in light mode.
    val contentColor = if (isPrimary) Color.White else CCloudColors.TextPrimary

    Box(
        modifier = modifier
            .tvFocusScale(scale)
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .then(
                if (isFocused) {
                    Modifier.shadow(16.dp, RoundedCornerShape(12.dp), spotColor = CCloudColors.AccentRedGlow)
                } else Modifier
            )
            .clip(RoundedCornerShape(12.dp))
            .background(bgBrush)
            .background(focusFill, RoundedCornerShape(12.dp))
            .border(if (isFocused) 2.dp else 1.dp, border, RoundedCornerShape(12.dp))
            // One focus target only: `clickable` already handles D-pad focus.
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = androidx.compose.ui.Alignment.Center
    ) {
        androidx.compose.foundation.layout.Row(
            verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
            horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
        ) {
            CompositionLocalProvider(LocalContentColor provides contentColor) {
                leadingIcon?.invoke()
                // An icon-only button (blank text) keeps the icon centred instead
                // of leaving the gap the label would have taken.
                if (leadingIcon != null && text.isNotBlank()) {
                    androidx.compose.foundation.layout.Spacer(modifier = Modifier.padding(horizontal = 4.dp))
                }
                if (text.isNotBlank()) {
                    androidx.compose.material3.Text(
                        text = text,
                        style = com.farshidrezaei.ccloudplus.core.theme.CCloudTypography.ButtonText,
                        color = contentColor
                    )
                }
            }
        }
    }
}

/**
 * A wrapped row of pickable tags: genres, cast names, the director.
 *
 * A name on a detail page used to be a caption nobody could answer to. Each one
 * is a query instead, so picking it opens the catalogue or the search filtered
 * by that label.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TagChipRow(
    labels: List<String>,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    if (labels.isEmpty()) return

    FlowRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        labels.forEach { label ->
            GlassBox(
                shape = RoundedCornerShape(8.dp),
                backgroundColor = CCloudTheme.colors.surfaceCard,
                borderColor = CCloudTheme.colors.glassBorder,
                borderWidth = 0.8.dp,
                onClick = { onPick(label) }
            ) {
                Text(
                    text = label,
                    style = CCloudTypography.LabelSmall.copy(fontSize = 12.sp),
                    color = CCloudTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
        }
    }
}
