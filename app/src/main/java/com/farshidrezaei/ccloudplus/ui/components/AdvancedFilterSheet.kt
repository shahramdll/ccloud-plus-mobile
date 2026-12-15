package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.theme.TvDimens
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.TextUtils
import com.farshidrezaei.ccloudplus.data.model.AdvancedFilter
import com.farshidrezaei.ccloudplus.data.model.AudioType
import com.farshidrezaei.ccloudplus.data.model.ReleaseEra

/** Discrete IMDb thresholds offered on TV, where dragging is not an option. */
private val TvImdbSteps = listOf(0f, 6f, 7f, 7.5f, 8f, 8.5f, 9f)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdvancedFilterSheet(
    initialFilter: AdvancedFilter,
    onApply: (AdvancedFilter) -> Unit,
    onDismiss: () -> Unit
) {
    val localContext = LocalContext.current
    val isTv = remember(localContext) { DeviceUtils.isTv(localContext) }

    var minImdb by remember { mutableStateOf(initialFilter.minImdb) }
    var selectedEra by remember { mutableStateOf(initialFilter.era) }
    var selectedAudio by remember { mutableStateOf(initialFilter.audioType) }

    val reset = {
        minImdb = 0f
        selectedEra = ReleaseEra.ALL
        selectedAudio = AudioType.ALL
    }
    val apply = {
        onApply(AdvancedFilter(minImdb = minImdb, era = selectedEra, audioType = selectedAudio))
        onDismiss()
    }

    val body: @Composable ColumnScope.(Boolean, FocusRequester?) -> Unit = { tv, firstFocus ->
        FilterBody(
            isTv = tv,
            firstFocusRequester = firstFocus,
            minImdb = minImdb,
            onMinImdbChange = { minImdb = it },
            selectedEra = selectedEra,
            onEraChange = { selectedEra = it },
            selectedAudio = selectedAudio,
            onAudioChange = { selectedAudio = it },
            onReset = reset,
            onApply = apply
        )
    }

    if (isTv) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val firstFocus = remember { FocusRequester() }
            RequestInitialTvFocus(firstFocus)

            Column(
                modifier = Modifier
                    .width(760.dp)
                    .heightIn(max = 680.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CCloudColors.OnDarkSurface)
                    .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(20.dp))
                    .verticalScroll(rememberScrollState())
                    .padding(24.dp)
            ) {
                body(true, firstFocus)
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = CCloudColors.OnDarkSurface,
            scrimColor = Color.Black.copy(alpha = 0.75f),
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(top = 10.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.25f))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp)
            ) {
                body(false, null)
            }
        }
    }
}

@Composable
private fun ColumnScope.FilterBody(
    isTv: Boolean,
    firstFocusRequester: FocusRequester?,
    minImdb: Float,
    onMinImdbChange: (Float) -> Unit,
    selectedEra: ReleaseEra,
    onEraChange: (ReleaseEra) -> Unit,
    selectedAudio: AudioType,
    onAudioChange: (AudioType) -> Unit,
    onReset: () -> Unit,
    onApply: () -> Unit
) {
    // Header
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "فیلتر پیشرفته محتوا",
            style = CCloudTypography.TitleLarge,
            // The sheet keeps a dark container in both themes.
            color = CCloudColors.OnDarkPrimary
        )
        FilterChipBox(
            text = "بازنشانی",
            selected = false,
            accentText = true,
            onClick = onReset
        )
    }

    Spacer(modifier = Modifier.height(20.dp))

    // IMDb rating
    Text(
        text = "حداقل امتیاز IMDb: ${if (minImdb > 0f) TextUtils.format("%.1f+", minImdb) else "همه"}",
        style = CCloudTypography.TitleMedium,
        color = CCloudColors.OnDarkPrimary
    )
    Spacer(modifier = Modifier.height(6.dp))

    if (isTv) {
        // Slider needs a drag gesture; on TV the threshold is a set of buttons.
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(TvImdbSteps) { step ->
                FilterChipBox(
                    text = if (step == 0f) "همه" else TextUtils.format("%.1f+", step),
                    selected = kotlin.math.abs(minImdb - step) < 0.01f,
                    focusRequester = if (step == TvImdbSteps.first()) firstFocusRequester else null,
                    onClick = { onMinImdbChange(step) }
                )
            }
        }
    } else {
        Slider(
            value = minImdb,
            onValueChange = onMinImdbChange,
            valueRange = 0f..9f,
            steps = 17, // increments of 0.5
            colors = SliderDefaults.colors(
                thumbColor = CCloudColors.AccentRed,
                activeTrackColor = CCloudColors.AccentRed,
                inactiveTrackColor = Color.White.copy(alpha = 0.15f)
            )
        )
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Release Era
    Text(
        text = "دوره انتشار",
        style = CCloudTypography.TitleMedium,
        color = CCloudColors.OnDarkPrimary
    )
    Spacer(modifier = Modifier.height(8.dp))
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(ReleaseEra.values()) { era ->
            FilterChipBox(
                text = era.titleFa,
                selected = selectedEra == era,
                onClick = { onEraChange(era) }
            )
        }
    }

    Spacer(modifier = Modifier.height(16.dp))

    // Audio & Dubbing
    Text(
        text = "صوت و دوبله",
        style = CCloudTypography.TitleMedium,
        color = CCloudColors.OnDarkPrimary
    )
    Spacer(modifier = Modifier.height(8.dp))
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AudioType.values().forEach { audio ->
            FilterChipBox(
                text = audio.titleFa,
                selected = selectedAudio == audio,
                onClick = { onAudioChange(audio) }
            )
        }
    }

    Spacer(modifier = Modifier.height(26.dp))

    GlassButton(
        text = "اعمال فیلترها",
        isPrimary = true,
        modifier = Modifier.fillMaxWidth(),
        onClick = onApply
    )

    Spacer(modifier = Modifier.height(16.dp))
}

@Composable
private fun FilterChipBox(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    accentText: Boolean = false,
    focusRequester: FocusRequester? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Box(
        modifier = Modifier
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .clip(RoundedCornerShape(10.dp))
            .background(
                when {
                    isFocused -> CCloudColors.OnDarkSurfaceHover
                    selected -> CCloudColors.AccentRed
                    else -> CCloudColors.OnDarkSurfaceElevated
                }
            )
            .border(
                if (isFocused) TvDimens.FocusBorderWidth else 1.dp,
                when {
                    isFocused -> CCloudColors.GlassBorderFocus
                    selected || accentText -> CCloudColors.AccentRed
                    else -> CCloudColors.OnDarkSurfaceElevated
                },
                RoundedCornerShape(10.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 14.dp, vertical = 8.dp)
    ) {
        Text(
            text = text,
            style = CCloudTypography.LabelSmall,
            color = if (selected) Color.White else CCloudColors.OnDarkSecondary
        )
    }
}
