package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors

/**
 * The mark of an episode the viewer has already opened.
 *
 * A tick rather than a dimmed card: the question a viewer asks of an episode list
 * is "have I seen this one", and the answer has to survive being ten feet away
 * and laid over a still that is mostly dark. Green is the colour the app already
 * uses for something completed, and the dark rim keeps it legible on a bright
 * frame.
 *
 * Shared by the series page, where it marks the season's stills, and by the
 * player's episode list, so the two never disagree about what "watched" looks
 * like.
 */
@Composable
fun EpisodeWatchedTick(
    visible: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp
) {
    if (!visible) return

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(Color(0xCC000000))
            .padding(1.5.dp)
            .background(CCloudColors.SuccessGreen, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Default.Check,
            contentDescription = "دیده شده",
            tint = Color.White,
            modifier = Modifier.size(size * 0.72f)
        )
    }
}
