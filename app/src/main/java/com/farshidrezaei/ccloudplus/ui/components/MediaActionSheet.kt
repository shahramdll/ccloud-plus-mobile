package com.farshidrezaei.ccloudplus.ui.components

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.theme.TvDimens
import com.farshidrezaei.ccloudplus.core.utils.DeviceUtils
import com.farshidrezaei.ccloudplus.core.utils.DownloadUtils
import com.farshidrezaei.ccloudplus.core.utils.StorageUtils
import com.farshidrezaei.ccloudplus.core.utils.displayName
import com.farshidrezaei.ccloudplus.data.model.Movie
import com.farshidrezaei.ccloudplus.data.model.Series
import com.farshidrezaei.ccloudplus.data.model.toFavoriteItem
import com.farshidrezaei.ccloudplus.player.VideoPlayerActivity

private data class MediaAction(
    val icon: ImageVector,
    val title: String,
    val tint: Color,
    val onClick: () -> Unit
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MediaActionSheet(
    item: Any,
    mediaType: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val isTv = remember { DeviceUtils.isTv(context) }

    val id: Int
    val title: String
    val image: String
    val year: String
    val imdb: String
    val videoUrl: String

    when (item) {
        is Movie -> {
            id = item.id
            title = item.displayName()
            image = item.image
            year = item.year.toString()
            imdb = item.imdb.toString()
            videoUrl = item.sources.firstOrNull()?.url ?: ""
        }
        is Series -> {
            id = item.id
            title = item.displayName()
            image = item.image
            year = item.year.toString()
            imdb = item.imdb.toString()
            videoUrl = ""
        }
        else -> return
    }

    val isFav = StorageUtils.isFavorite(context, id, mediaType)

    val actions = buildList {
        if (videoUrl.isNotBlank()) {
            add(
                MediaAction(
                    icon = Icons.Default.PlayArrow,
                    title = "پخش در پلیر CCloud+",
                    tint = CCloudColors.AccentRed,
                    onClick = {
                        onDismiss()
                        val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                            putExtra("video_url", videoUrl)
                            putExtra("video_title", title)
                            putExtra("media_id", id)
                            putExtra("media_type", mediaType)
                            putExtra("media_poster", image)
                        }
                        context.startActivity(intent)
                    }
                )
            )
            add(
                MediaAction(
                    icon = Icons.Default.OpenInNew,
                    title = "پخش در پلیر خارجی (VLC / MX Player)",
                    tint = CCloudColors.OnDarkPrimary,
                    onClick = {
                        onDismiss()
                        try {
                            val intent = Intent(Intent.ACTION_VIEW).apply {
                                setDataAndType(Uri.parse(videoUrl), "video/*")
                                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            Toast.makeText(context, "پلیر خارجی یافت نشد", Toast.LENGTH_SHORT).show()
                        }
                    }
                )
            )
            add(
                MediaAction(
                    icon = Icons.Default.Download,
                    title = "دانلود با مرورگر یا ADM",
                    tint = CCloudColors.OnDarkPrimary,
                    onClick = {
                        onDismiss()
                        DownloadUtils.openUrl(context, videoUrl)
                    }
                )
            )
            add(
                MediaAction(
                    icon = Icons.Default.ContentCopy,
                    title = "کپی آدرس استریم / دانلود",
                    tint = CCloudColors.OnDarkPrimary,
                    onClick = {
                        onDismiss()
                        DownloadUtils.copyToClipboard(context, videoUrl)
                    }
                )
            )
        }

        add(
            MediaAction(
                icon = if (isFav) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                title = if (isFav) "حذف از نشان‌شده‌ها" else "افزودن به نشان‌شده‌ها",
                tint = if (isFav) CCloudColors.AccentRed else CCloudColors.OnDarkPrimary,
                onClick = {
                    onDismiss()
                    if (isFav) {
                        StorageUtils.removeFavorite(context, id, mediaType)
                        Toast.makeText(context, "از نشان‌شده‌ها حذف شد", Toast.LENGTH_SHORT).show()
                    } else {
                        val favItem = when (item) {
                            is Movie -> item.toFavoriteItem()
                            is Series -> item.toFavoriteItem()
                            else -> null
                        }
                        favItem?.let { StorageUtils.saveFavorite(context, it) }
                        Toast.makeText(context, "به نشان‌شده‌ها افزوده شد", Toast.LENGTH_SHORT).show()
                    }
                }
            )
        )
    }

    val header: @Composable () -> Unit = {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AsyncImage(
                model = image,
                contentDescription = title,
                modifier = Modifier
                    .size(width = 56.dp, height = 80.dp)
                    .clip(RoundedCornerShape(8.dp))
            )

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = CCloudTypography.TitleMedium,
                    color = CCloudColors.OnDarkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "$year · امتیاز: $imdb",
                    style = CCloudTypography.BodySmall,
                    color = CCloudColors.OnDarkSecondary
                )
            }
        }
    }

    if (isTv) {
        // A bottom sheet is a touch affordance: it has a drag handle, ignores the
        // D-pad and cannot be dismissed with a remote. On TV the same actions are
        // a centered dialog with one focusable row per action.
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            val firstActionFocus = remember { FocusRequester() }
            RequestInitialTvFocus(firstActionFocus)

            Column(
                modifier = Modifier
                    .width(620.dp)
                    .heightIn(max = 640.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(CCloudColors.OnDarkSurface)
                    .border(1.dp, CCloudColors.GlassBorder, RoundedCornerShape(20.dp))
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                header()
                Divider(color = CCloudColors.GlassBorder, thickness = 1.dp)
                actions.forEachIndexed { index, action ->
                    ActionRow(
                        action = action,
                        focusRequester = if (index == 0) firstActionFocus else null
                    )
                }
            }
        }
    } else {
        ModalBottomSheet(
            onDismissRequest = onDismiss,
            containerColor = CCloudColors.OnDarkSurface,
            dragHandle = {
                Box(
                    modifier = Modifier
                        .padding(vertical = 10.dp)
                        .width(40.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.3f))
                )
            }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                header()
                Divider(color = CCloudColors.GlassBorder, thickness = 1.dp)
                actions.forEach { action -> ActionRow(action = action) }
            }
        }
    }
}

@Composable
private fun ActionRow(
    action: MediaAction,
    focusRequester: FocusRequester? = null
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isFocused by interactionSource.collectIsFocusedAsState()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (focusRequester != null) Modifier.focusRequester(focusRequester) else Modifier)
            .clip(RoundedCornerShape(12.dp))
            .background(
                if (isFocused) CCloudColors.OnDarkSurfaceHover else Color.White.copy(alpha = 0.05f)
            )
            .border(
                width = if (isFocused) TvDimens.FocusBorderWidth else 0.dp,
                color = if (isFocused) CCloudColors.GlassBorderFocus else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = action.onClick
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Icon(
            imageVector = action.icon,
            contentDescription = null,
            tint = action.tint,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = action.title,
            style = CCloudTypography.BodyLarge,
            color = CCloudColors.OnDarkPrimary
        )
    }
}
