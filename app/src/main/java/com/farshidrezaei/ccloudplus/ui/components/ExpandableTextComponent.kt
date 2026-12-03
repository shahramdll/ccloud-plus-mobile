package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.animation.animateContentSize
import android.content.Context
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.zIndex
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography

@Composable
fun ExpandableText(
    text: String,
    modifier: Modifier = Modifier,
    collapsedMaxLines: Int = 2
) {
    var expanded by remember { mutableStateOf(false) }
    var showReadMore by remember { mutableStateOf(false) }
    val context = LocalContext.current
    
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
                maxLines = if (expanded) Int.MAX_VALUE else collapsedMaxLines,
                overflow = TextOverflow.Ellipsis,
                onTextLayout = { textLayoutResult ->
                    // Check if text is truncated (more lines than maxLines)
                    showReadMore = textLayoutResult.hasVisualOverflow
                }
            )
            
            // Copy icon
            IconButton(
                onClick = {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
                    val clip = android.content.ClipData.newPlainText("Description", text)
                    clipboard.setPrimaryClip(clip)
                    
                    // Show a toast to indicate success
                    android.widget.Toast.makeText(context, "Description copied to clipboard", android.widget.Toast.LENGTH_SHORT).show()
                },
                modifier = Modifier
                    .padding(start = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = "Copy description",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
        
        if (showReadMore || expanded) {
            // Glass-like button for Show More/Show Less
            Card(
                modifier = Modifier
                    .padding(top = 8.dp)
                    .clickable { expanded = !expanded }
                    .clip(RoundedCornerShape(16.dp))
                    .zIndex(1f),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                ),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp)
                ) {
                    Text(
                        text = if (expanded) "Show Less" else "Show More",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

/**
 * Lines a synopsis shows before the reader has to ask for the rest.
 *
 * Six of them is roughly what the story block of a detail page holds, on a phone
 * as well as on a ten-foot screen, so the text stops pushing the actions away.
 */
private const val SYNOPSIS_MAX_LINES = 6

/**
 * The story of a title, cut to [maxLines] lines.
 *
 * A longer text ends with an "ادامه ..." toggle that gives the whole story back.
 * The toggle follows the measured text instead of a character count, so a story
 * that fits is never followed by a control that does nothing. [pillToggle] hands
 * it to the focusable TV pill: a bare clickable label answers the remote on
 * screen but shows the cursor nowhere.
 */
@Composable
fun ExpandableSynopsis(
    text: String,
    style: TextStyle,
    color: Color,
    modifier: Modifier = Modifier,
    lineHeight: TextUnit = 22.sp,
    maxLines: Int = SYNOPSIS_MAX_LINES,
    pillToggle: Boolean = false
) {
    var expanded by remember(text) { mutableStateOf(false) }
    var clamped by remember(text) { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = text,
            style = style,
            color = color,
            lineHeight = lineHeight,
            maxLines = if (expanded) Int.MAX_VALUE else maxLines,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.animateContentSize(),
            onTextLayout = { clamped = it.hasVisualOverflow }
        )

        if (clamped || expanded) {
            Spacer(modifier = Modifier.height(8.dp))
            if (pillToggle) {
                TvInlinePill(
                    text = if (expanded) "بستن متن" else "ادامه ...",
                    selected = false,
                    onClick = { expanded = !expanded }
                )
            } else {
                Text(
                    text = if (expanded) "بستن متن" else "ادامه ...",
                    style = CCloudTypography.LabelSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudColors.AccentRed,
                    modifier = Modifier.clickable { expanded = !expanded }
                )
            }
        }
    }
}