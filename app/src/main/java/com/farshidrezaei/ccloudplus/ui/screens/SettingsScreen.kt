package com.farshidrezaei.ccloudplus.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import com.farshidrezaei.ccloudplus.BuildConfig
import com.farshidrezaei.ccloudplus.core.config.AppConstants
import com.farshidrezaei.ccloudplus.core.network.DnsPreset
import com.farshidrezaei.ccloudplus.core.network.OkHttpClientProvider
import com.farshidrezaei.ccloudplus.core.theme.AppThemeMode
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTheme
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.theme.ThemeManager
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import com.farshidrezaei.ccloudplus.core.utils.TitleOverrides
import com.farshidrezaei.ccloudplus.data.model.SubtitleSettings
import com.farshidrezaei.ccloudplus.data.model.TitleNameLanguage
import com.farshidrezaei.ccloudplus.data.model.TitleOverride
import com.farshidrezaei.ccloudplus.data.model.VideoPlayerSettings
import com.farshidrezaei.ccloudplus.player.ExoPlayerManager
import com.farshidrezaei.ccloudplus.ui.components.CustomTitleDialog
import com.farshidrezaei.ccloudplus.ui.components.GlassBox
import com.farshidrezaei.ccloudplus.ui.components.GlassButton
import com.farshidrezaei.ccloudplus.ui.components.TvTextButton
import com.farshidrezaei.ccloudplus.ui.components.tvFocusFrame
import com.farshidrezaei.ccloudplus.ui.navigation.AppScreens
import java.io.File

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    navController: NavController
) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTv(context) }

    var selectedThemeMode by remember { mutableStateOf(ThemeManager.currentThemeMode) }
    var showThemeDialog by remember { mutableStateOf(false) }

    // TV layout: the platform decides until the viewer picks a side in Settings.
    val tvDetected = remember { DeviceUtils.isTvDevice(context) }
    var tvModeOverride by remember { mutableStateOf(StorageUtils.loadTvModeOverride(context)) }
    var tvModeOn by remember { mutableStateOf(DeviceUtils.isTv(context)) }

    val tvModeStatus = when {
        tvModeOn && tvModeOverride == null -> "فعال • شناسایی خودکار دستگاه"
        tvModeOn -> "فعال • انتخاب دستی"
        tvDetected -> "غیرفعال • انتخاب دستی روی دستگاه تی وی"
        else -> "غیرفعال • دستگاه، تی وی شناسایی نشد"
    }

    fun applyTvMode(enabled: Boolean) {
        if (enabled == tvModeOn) return
        tvModeOn = enabled
        tvModeOverride = enabled
        StorageUtils.saveTvModeOverride(context, enabled)
        Toast.makeText(
            context,
            if (enabled) "حالت اندروید تی وی فعال شد" else "حالت اندروید تی وی غیرفعال شد",
            Toast.LENGTH_SHORT
        ).show()
        // Every screen reads the flag inside a `remember`, so the new layout only
        // appears once the activity — and with it the composition — is rebuilt.
        context.findActivity()?.recreate()
    }

    var selectedDns by remember { mutableStateOf(OkHttpClientProvider.getCurrentPreset()) }
    var showDnsDialog by remember { mutableStateOf(false) }

    var videoSettings by remember { mutableStateOf(StorageUtils.loadVideoPlayerSettings(context)) }
    var subtitleSettings by remember { mutableStateOf(StorageUtils.loadSubtitleSettings(context)) }
    var showSubtitleDialog by remember { mutableStateOf(false) }

    var cacheSizeMb by remember { mutableStateOf(0L) }
    var watchedCount by remember { mutableStateOf(0) }

    // Custom titles. The dialog opens either on a stored entry (edit) or on the
    // catalogue search (add), so the screen keeps which one it was called for.
    var showTitleDialog by remember { mutableStateOf(false) }
    var editingTitle by remember { mutableStateOf<TitleOverride?>(null) }

    fun calculateCache() {
        val cacheDir = File(context.cacheDir, AppConstants.VIDEO_CACHE_DIR_NAME)
        var totalBytes = 0L
        if (cacheDir.exists()) {
            cacheDir.walkTopDown().forEach {
                if (it.isFile) totalBytes += it.length()
            }
        }
        cacheSizeMb = totalBytes / (1024 * 1024)
        watchedCount = StorageUtils.loadAllWatchedEpisodes(context).size
    }

    LaunchedEffect(Unit) {
        calculateCache()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CCloudTheme.colors.background)
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = if (isTv) 24.dp else 32.dp
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header with Back button
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val backInteraction = remember { MutableInteractionSource() }
                    val backFocused by backInteraction.collectIsFocusedAsState()

                    IconButton(
                        onClick = { navController.popBackStack() },
                        interactionSource = backInteraction,
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(CCloudColors.GlassSurface)
                            .tvFocusFrame(backFocused, CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                            tint = if (backFocused) CCloudColors.AccentRed else CCloudColors.TextPrimary
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Text(
                        text = "تنظیمات CCloud+",
                        style = CCloudTypography.TitleMedium.copy(fontWeight = FontWeight.Bold),
                        color = CCloudColors.TextPrimary
                    )
                }
            }

            // 1. Theme Selection (ظاهر و تم)
            item {
                Text(
                    text = "ظاهر و تم",
                    style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudColors.AccentRed
                )
                Spacer(modifier = Modifier.height(6.dp))

                GlassBox(
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = CCloudColors.GlassSurfaceElevated,
                    onClick = { showThemeDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Palette,
                                contentDescription = null,
                                tint = CCloudColors.AccentRed,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "حالت تم (رنگ‌بندی)",
                                    style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CCloudColors.TextPrimary
                                )
                                Text(
                                    text = selectedThemeMode.titleFa,
                                    style = CCloudTypography.LabelSmall,
                                    color = CCloudColors.TextSecondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = CCloudColors.TextMuted
                        )
                    }
                }
            }

            // 2. Android TV Mode (10-foot layout)
            item {
                Text(
                    text = "اندروید تی وی",
                    style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudColors.AccentRed
                )
                Spacer(modifier = Modifier.height(6.dp))

                GlassBox(
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = CCloudColors.GlassSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tv,
                                contentDescription = null,
                                tint = CCloudColors.AccentRed,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "حالت اندروید تی وی",
                                    style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CCloudColors.TextPrimary
                                )
                                Text(
                                    text = tvModeStatus,
                                    style = CCloudTypography.LabelSmall,
                                    color = CCloudColors.TextSecondary
                                )
                            }
                        }

                        // Two full-width segments instead of a small switch: the
                        // remote reaches them from the card above, which a compact
                        // control parked at the row's edge did not allow.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SettingsChip(
                                label = "فعال",
                                selected = tvModeOn,
                                onClick = { applyTvMode(true) },
                                modifier = Modifier.weight(1f),
                                fillWidth = true
                            )
                            SettingsChip(
                                label = "غیرفعال",
                                selected = !tvModeOn,
                                onClick = { applyTvMode(false) },
                                modifier = Modifier.weight(1f),
                                fillWidth = true
                            )
                        }

                        Text(
                            text = "روی دستگاه‌های اندروید تی وی به‌صورت پیش‌فرض فعال است. اگر تلویزیون یا باکس شما به‌عنوان تی وی شناسایی نشد، «فعال» را انتخاب کنید تا رابط ۱۰ فوتی، ریل کناری و ناوبری با ریموت روشن شود. برنامه برای اعمال تغییر دوباره بارگذاری می‌شود.",
                            style = CCloudTypography.BodySmall,
                            color = CCloudColors.TextSecondary,
                            lineHeight = 19.sp
                        )
                    }
                }
            }

            // 3. Playback & Player Options (کیفیت و پخش)
            item {
                Text(
                    text = "پلیر و پخش ویدیو",
                    style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudColors.AccentRed
                )
                Spacer(modifier = Modifier.height(6.dp))

                GlassBox(
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = CCloudColors.GlassSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Subtitle Preferences Trigger
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showSubtitleDialog = true },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Subtitles,
                                    contentDescription = null,
                                    tint = CCloudColors.AccentRed,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column {
                                    Text(
                                        text = "تنظیمات زیرنویس",
                                        style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = CCloudColors.TextPrimary
                                    )
                                    Text(
                                        text = "اندازه ${subtitleSettings.textSize.toInt()}sp • رنگ ${if (subtitleSettings.textColor == android.graphics.Color.YELLOW) "زرد" else "سفید"}",
                                        style = CCloudTypography.LabelSmall,
                                        color = CCloudColors.TextSecondary
                                    )
                                }
                            }

                            Icon(
                                imageVector = Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = CCloudColors.TextMuted
                            )
                        }

                        Divider(color = CCloudColors.GlassBorder, thickness = 1.dp)

                        // Seek duration chips (3s / 5s / 10s / 15s / 30s). The
                        // options share the full row width: a narrow pill parked at
                        // the row's edge sat just outside the focus rectangle of the
                        // row above and the remote walked straight past it.
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Column {
                                Text(
                                    text = "مدت زمان پرش (ثانیه)",
                                    style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CCloudColors.TextPrimary
                                )
                                Text(
                                    text = "${videoSettings.seekTimeSeconds} ثانیه با هر ضربه",
                                    style = CCloudTypography.LabelSmall,
                                    color = CCloudColors.TextSecondary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VideoPlayerSettings.SEEK_TIME_OPTIONS_SECONDS.forEach { sec ->
                                    SettingsChip(
                                        label = "$sec s",
                                        selected = videoSettings.seekTimeSeconds == sec,
                                        onClick = {
                                            val updated = videoSettings.copy(seekTimeSeconds = sec)
                                            videoSettings = updated
                                            StorageUtils.saveVideoPlayerSettings(context, updated)
                                        },
                                        modifier = Modifier.weight(1f),
                                        fillWidth = true
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 4. DNS Sanction Bypass (ضد تحریم)
            item {
                Text(
                    text = "شبکه و گذر از تحریم",
                    style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudColors.AccentRed
                )
                Spacer(modifier = Modifier.height(6.dp))

                GlassBox(
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = CCloudColors.GlassSurfaceElevated,
                    onClick = { showDnsDialog = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Dns,
                                contentDescription = null,
                                tint = CCloudColors.AccentRed,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "دی‌ان‌اس ضدتحریم داخلی (DoH)",
                                    style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CCloudColors.TextPrimary
                                )
                                Text(
                                    text = selectedDns.titleFa,
                                    style = CCloudTypography.LabelSmall,
                                    color = CCloudColors.TextSecondary
                                )
                            }
                        }

                        Icon(
                            imageVector = Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = CCloudColors.TextMuted
                        )
                    }
                }
            }

            // 5. Cache & Storage Section
            item {
                Text(
                    text = "حافظه و پخش محلی",
                    style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudColors.AccentRed
                )
                Spacer(modifier = Modifier.height(6.dp))

                GlassBox(
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = CCloudColors.GlassSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Disk budget of the media cache. Kept as a setting instead
                        // of a constant: a TV box has little free storage, and only
                        // the user knows how much of it the app may hold.
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "کش فیلم (مگابایت)",
                                style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = CCloudColors.TextPrimary
                            )
                            Text(
                                text = "حداکثر ${videoSettings.cacheSizeMb} مگابایت • از پخش بعدی اعمال می‌شود",
                                style = CCloudTypography.LabelSmall,
                                color = CCloudColors.TextSecondary
                            )

                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                VideoPlayerSettings.CACHE_SIZE_OPTIONS_MB.forEach { size ->
                                    val isCur = videoSettings.cacheSizeMb == size
                                    SettingsChip(
                                        label = "$size",
                                        selected = isCur,
                                        onClick = {
                                            val updated = videoSettings.copy(cacheSizeMb = size)
                                            videoSettings = updated
                                            StorageUtils.saveVideoPlayerSettings(context, updated)
                                            // The eviction budget is fixed when a cache is
                                            // opened, so drop the open one and let the next
                                            // playback rebuild it with the new limit.
                                            ExoPlayerManager.releaseCache()
                                        }
                                    )
                                }
                            }
                        }

                        Divider(color = CCloudColors.GlassBorder, thickness = 1.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "حجم کش ویدیوها",
                                    style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CCloudColors.TextPrimary
                                )
                                Text(
                                    text = "$cacheSizeMb مگابایت استفاده شده",
                                    style = CCloudTypography.LabelSmall,
                                    color = CCloudColors.TextSecondary
                                )
                            }

                            GlassButton(
                                text = "پاکسازی",
                                isPrimary = false,
                                onClick = {
                                    ExoPlayerManager.clearCache(context)
                                    calculateCache()
                                    Toast.makeText(context, "کش ویدیو با موفقیت پاک شد", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }

                        Divider(color = CCloudColors.GlassBorder, thickness = 1.dp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = "تاریخچه قسمت‌های دیده‌شده",
                                    style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CCloudColors.TextPrimary
                                )
                                Text(
                                    text = "$watchedCount قسمت ذخیره شده",
                                    style = CCloudTypography.LabelSmall,
                                    color = CCloudColors.TextSecondary
                                )
                            }

                            GlassButton(
                                text = "ریست",
                                isPrimary = false,
                                onClick = {
                                    StorageUtils.clearAllWatchedEpisodes(context)
                                    calculateCache()
                                    Toast.makeText(context, "تاریخچه مشاهده پاک شد", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }
            }

            // 6. Custom Titles (نام دلخواه فیلم و سریال)
            item {
                Text(
                    text = "نام فیلم و سریال",
                    style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudColors.AccentRed
                )
                Spacer(modifier = Modifier.height(6.dp))

                GlassBox(
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = CCloudColors.GlassSurfaceElevated,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Title,
                                contentDescription = null,
                                tint = CCloudColors.AccentRed,
                                modifier = Modifier.size(22.dp)
                            )
                            Column {
                                Text(
                                    text = "تغییر نام فیلم و سریال",
                                    style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = CCloudColors.TextPrimary
                                )
                            }
                        }

                        Divider(color = CCloudColors.GlassBorder, thickness = 1.dp)

                        // Both spellings are stored for every title; this picks the
                        // one the cards print, so the same entry serves a viewer who
                        // wants the Persian name and one who only translates to Latin.
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TitleNameLanguage.entries.forEach { mode ->
                                SettingsChip(
                                    label = mode.labelFa,
                                    selected = TitleOverrides.language == mode,
                                    onClick = { TitleOverrides.setLanguage(context, mode) },
                                    modifier = Modifier.weight(1f),
                                    fillWidth = true
                                )
                            }
                        }

                        val customNames = TitleOverrides.names
                        // Both spellings come from the catalogue by itself now, so
                        // holding no hand-written name is the normal state and needs
                        // no notice; only the entries typed by hand get a row.
                        if (customNames.isNotEmpty()) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                customNames.forEach { entry ->
                                    val shown =
                                        TitleOverrides.nameFor(entry.id, entry.type, entry.original)
                                    GlassBox(
                                        shape = RoundedCornerShape(12.dp),
                                        backgroundColor = CCloudColors.GlassSurface,
                                        borderColor = CCloudColors.GlassBorder,
                                        enableDpadFocus = isTv,
                                        onClick = {
                                            editingTitle = entry
                                            showTitleDialog = true
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = shown,
                                                    style = CCloudTypography.BodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                                    color = CCloudColors.TextPrimary,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                if (shown != entry.original) {
                                                    Text(
                                                        text = entry.original,
                                                        style = CCloudTypography.LabelSmall,
                                                        color = CCloudColors.TextSecondary,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }

                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "ویرایش نام",
                                                tint = CCloudColors.TextMuted,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // What is left of the manual path is the way out of a
                            // name written earlier by hand.
                            GlassButton(
                                text = "حذف همه",
                                isPrimary = false,
                                onClick = {
                                    TitleOverrides.clearAll(context)
                                    Toast.makeText(
                                        context,
                                        "نام‌های دلخواه حذف شدند",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            )
                        }
                    }
                }
            }

            // 7. About & Attribution Section
            item {
                Text(
                    text = "درباره و توسعه‌دهندگان",
                    style = CCloudTypography.TitleSmall.copy(fontWeight = FontWeight.Bold),
                    color = CCloudColors.AccentRed
                )
                Spacer(modifier = Modifier.height(6.dp))

                // Nothing below the storage card is interactive, and a remote
                // only scrolls a list to reach a focus target. Without a cursor
                // here the about section stayed below the fold for good.
                GlassBox(
                    shape = RoundedCornerShape(14.dp),
                    backgroundColor = CCloudColors.GlassSurfaceElevated,
                    enableDpadFocus = isTv,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // The version comes from the build itself, so the card can
                        // never advertise a release that is no longer installed.
                        Text(
                            text = "CCloud+ نسخه ${BuildConfig.VERSION_NAME}",
                            style = CCloudTypography.TitleMedium.copy(fontWeight = FontWeight.Bold),
                            color = CCloudColors.TextPrimary
                        )
                        Text(
                            text = "طراحی و توسعه‌یافته توسط فرشید رضایی",
                            style = CCloudTypography.BodyMedium,
                            color = CCloudColors.TextSecondary
                        )
                        Text(
                            text = "بهینه‌سازی برای اندروید تی‌وی توسط shahramdll",
                            style = CCloudTypography.BodyMedium,
                            color = CCloudColors.TextSecondary
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(CCloudTheme.colors.background, RoundedCornerShape(10.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "با تقدیر و سپاس ویژه از حسین پیرا (code3-dev) خالق و بنیان‌گذار اولیه پروژه ارزشمند CCloud برای جامعه متن‌باز فارسی.",
                                style = CCloudTypography.BodySmall,
                                color = CCloudColors.TextSecondary,
                                lineHeight = 19.sp
                            )
                        }
                    }
                }
            }
        }

        // Theme Selector Dialog
        if (showThemeDialog) {
            AlertDialog(
                onDismissRequest = { showThemeDialog = false },
                containerColor = CCloudColors.OnDarkSurface,
                title = {
                    Text(
                        text = "انتخاب حالت تم",
                        style = CCloudTypography.TitleMedium,
                        color = CCloudColors.OnDarkPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        AppThemeMode.entries.forEach { mode ->
                            val isCurrent = selectedThemeMode == mode
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCurrent) CCloudColors.OnDarkSurfaceElevated else Color.Transparent)
                                    .clickable {
                                        selectedThemeMode = mode
                                        ThemeManager.setThemeMode(context, mode)
                                        showThemeDialog = false
                                        Toast.makeText(context, "تم به ${mode.titleFa} تغییر یافت", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = mode.titleFa,
                                    style = CCloudTypography.BodyMedium,
                                    color = if (isCurrent) CCloudColors.AccentRed else CCloudColors.OnDarkPrimary
                                )
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = CCloudColors.AccentRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TvTextButton(onClick = { showThemeDialog = false }) {
                        Text("بستن", color = CCloudColors.AccentRed)
                    }
                }
            )
        }

        // Subtitle Settings Dialog
        if (showSubtitleDialog) {
            AlertDialog(
                onDismissRequest = { showSubtitleDialog = false },
                containerColor = CCloudColors.OnDarkSurface,
                title = {
                    Text(
                        text = "تنظیمات زیرنویس",
                        style = CCloudTypography.TitleMedium,
                        color = CCloudColors.OnDarkPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        // Font size
                        Text("اندازه قلم:", style = CCloudTypography.BodyMedium, color = CCloudColors.OnDarkPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(16f to "کوچک", 22f to "متوسط", 28f to "بزرگ").forEach { (sz, label) ->
                                val isCur = subtitleSettings.textSize == sz
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isCur) CCloudColors.AccentRed else CCloudColors.OnDarkSurfaceElevated)
                                        .clickable {
                                            val updated = subtitleSettings.copy(textSize = sz)
                                            subtitleSettings = updated
                                            StorageUtils.saveSubtitleSettings(context, updated)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(label, color = if (isCur) Color.White else CCloudColors.OnDarkSecondary)
                                }
                            }
                        }

                        // Color
                        Text("رنگ متن:", style = CCloudTypography.BodyMedium, color = CCloudColors.OnDarkPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(android.graphics.Color.WHITE to "سفید", android.graphics.Color.YELLOW to "زرد").forEach { (clr, label) ->
                                val isCur = subtitleSettings.textColor == clr
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(if (isCur) CCloudColors.AccentRed else CCloudColors.OnDarkSurfaceElevated)
                                        .clickable {
                                            val updated = subtitleSettings.copy(textColor = clr)
                                            subtitleSettings = updated
                                            StorageUtils.saveSubtitleSettings(context, updated)
                                        }
                                        .padding(horizontal = 14.dp, vertical = 7.dp)
                                ) {
                                    Text(label, color = if (isCur) Color.White else CCloudColors.OnDarkSecondary)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TvTextButton(onClick = { showSubtitleDialog = false }) {
                        Text("بستن", color = CCloudColors.AccentRed)
                    }
                }
            )
        }

        // DNS Selector Dialog
        if (showDnsDialog) {
            AlertDialog(
                onDismissRequest = { showDnsDialog = false },
                containerColor = CCloudColors.OnDarkSurface,
                title = {
                    Text(
                        text = "انتخاب دی‌ان‌اس تحریم‌شکن (DoH)",
                        style = CCloudTypography.TitleMedium,
                        color = CCloudColors.OnDarkPrimary
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        DnsPreset.entries.forEach { preset ->
                            val isCurrent = selectedDns == preset
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isCurrent) CCloudColors.OnDarkSurfaceElevated else Color.Transparent)
                                    .clickable {
                                        selectedDns = preset
                                        OkHttpClientProvider.setDnsPreset(preset)
                                        showDnsDialog = false
                                        Toast.makeText(context, "دی‌ان‌اس به ${preset.titleFa} تغییر یافت", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = preset.titleFa,
                                    style = CCloudTypography.BodyMedium,
                                    color = if (isCurrent) CCloudColors.AccentRed else CCloudColors.OnDarkPrimary
                                )
                                if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = null,
                                        tint = CCloudColors.AccentRed,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TvTextButton(onClick = { showDnsDialog = false }) {
                        Text("بستن", color = CCloudColors.AccentRed)
                    }
                }
            )
        }

        // Custom Title Dialog
        if (showTitleDialog) {
            CustomTitleDialog(
                existing = editingTitle,
                onDismiss = { showTitleDialog = false },
                onSave = { id, type, original, fa, en ->
                    TitleOverrides.save(context, id, type, original, fa, en)
                    showTitleDialog = false
                    Toast.makeText(context, "نام ذخیره شد", Toast.LENGTH_SHORT).show()
                },
                onRemove = {
                    editingTitle?.let { TitleOverrides.remove(context, it.id, it.type) }
                    showTitleDialog = false
                    Toast.makeText(context, "نام دلخواه حذف شد", Toast.LENGTH_SHORT).show()
                }
            )
        }
    }
}

/**
 * Walks the context chain: `LocalContext` hands out a wrapper rather than the
 * activity itself, and only the activity can recreate the layout.
 */
private fun Context.findActivity(): Activity? {
    var current: Context = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext ?: return null
    }
    return null
}

/**
 * One option of a numeric settings row (seek step, cache budget).
 *
 * Goes through [GlassBox] so the chip carries the same focus ring, wash and
 * scale as the cards above it; a bare `clickable` box showed nothing at all when
 * the remote landed on it.
 */
@Composable
private fun SettingsChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    fillWidth: Boolean = false
) {
    GlassBox(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        backgroundColor = if (selected) CCloudColors.AccentRed else CCloudColors.GlassSurface,
        borderColor = if (selected) CCloudColors.AccentRed else CCloudColors.GlassBorder,
        onClick = onClick
    ) {
        Box(
            modifier = (if (fillWidth) Modifier.fillMaxWidth() else Modifier)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                style = CCloudTypography.LabelSmall,
                color = if (selected) Color.White else CCloudColors.TextSecondary
            )
        }
    }
}
