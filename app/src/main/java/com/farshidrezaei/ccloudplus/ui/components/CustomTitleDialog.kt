package com.farshidrezaei.ccloudplus.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.farshidrezaei.ccloudplus.core.theme.CCloudColors
import com.farshidrezaei.ccloudplus.core.theme.CCloudTypography
import com.farshidrezaei.ccloudplus.core.utils.TitleOverrides
import com.farshidrezaei.ccloudplus.data.model.Poster
import com.farshidrezaei.ccloudplus.data.model.TitleOverride
import com.farshidrezaei.ccloudplus.data.repository.SearchRepository
import kotlinx.coroutines.launch

/**
 * The dialog behind "تغییر نام فیلم و سریال".
 *
 * A title is picked from the catalogue rather than typed in, because the name
 * only replaces the original for one entry: the id has to come from the feed,
 * otherwise nothing on the shelves would match it. Passing [existing] skips that
 * step and opens straight on the two fields of a title already renamed.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomTitleDialog(
    existing: TitleOverride?,
    onDismiss: () -> Unit,
    onSave: (id: Int, type: String, original: String, nameFa: String, nameEn: String) -> Unit,
    onRemove: () -> Unit
) {
    val scope = rememberCoroutineScope()

    var target by remember { mutableStateOf(existing) }
    var nameFa by remember { mutableStateOf(existing?.nameFa ?: "") }
    var nameEn by remember { mutableStateOf(existing?.nameEn ?: "") }

    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Poster>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf(false) }

    val picked = target

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CCloudColors.OnDarkSurface,
        shape = RoundedCornerShape(18.dp),
        title = {
            Text(
                text = if (picked == null) "انتخاب فیلم یا سریال" else "نام دلخواه برای ${picked.original}",
                style = CCloudTypography.TitleMedium.copy(fontWeight = FontWeight.Bold),
                color = CCloudColors.OnDarkPrimary
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (picked == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            placeholder = { Text("نام اصلی در کاتالوگ", color = CCloudColors.OnDarkSecondary) },
                            textStyle = CCloudTypography.BodyMedium.copy(color = CCloudColors.OnDarkPrimary),
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = CCloudColors.AccentRed,
                                unfocusedBorderColor = CCloudColors.GlassBorder,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = CCloudColors.OnDarkPrimary,
                                unfocusedTextColor = CCloudColors.OnDarkPrimary,
                                cursorColor = CCloudColors.AccentRed
                            ),
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = {
                            val term = query.trim()
                            if (term.isEmpty()) return@IconButton
                            searching = true
                            failure = false
                            scope.launch {
                                results = try {
                                    SearchRepository().search(term).posters
                                } catch (e: Exception) {
                                    failure = true
                                    emptyList()
                                }
                                searching = false
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "جستجو",
                                tint = CCloudColors.AccentRed
                            )
                        }
                    }

                    if (searching) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            CircularProgressIndicator(
                                color = CCloudColors.AccentRed,
                                modifier = Modifier.padding(8.dp).size(26.dp)
                            )
                        }
                    } else if (failure) {
                        Text(
                            text = "جستجو انجام نشد. اتصال اینترنت را بررسی کنید.",
                            style = CCloudTypography.BodySmall,
                            color = CCloudColors.TextSecondary
                        )
                    } else if (results.isNotEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            results.forEach { poster ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CCloudColors.OnDarkSurfaceElevated)
                                        .clickable {
                                            // The info sheet usually publishes both
                                            // spellings, so the fields open filled
                                            // in and only a wrong name is retyped.
                                            val (autoFa, autoEn) =
                                                TitleOverrides.apiNames(poster.description, poster.title)
                                            target = TitleOverride(
                                                id = poster.id,
                                                type = poster.type,
                                                original = poster.title
                                            )
                                            nameFa = autoFa
                                            nameEn = autoEn
                                            results = emptyList()
                                        }
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = poster.title,
                                        style = CCloudTypography.BodyMedium,
                                        color = CCloudColors.OnDarkPrimary,
                                        maxLines = 1,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Text(
                                        text = if (poster.type == "series") "سریال" else "فیلم",
                                        style = CCloudTypography.LabelSmall,
                                        color = CCloudColors.OnDarkSecondary
                                    )
                                }
                            }
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = nameFa,
                        onValueChange = { nameFa = it },
                        label = { Text("نام فارسی") },
                        placeholder = { Text("مثلاً: مرد عنکبوتی") },
                        textStyle = CCloudTypography.BodyMedium.copy(color = CCloudColors.OnDarkPrimary),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CCloudColors.AccentRed,
                            unfocusedBorderColor = CCloudColors.GlassBorder,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = CCloudColors.OnDarkPrimary,
                            unfocusedTextColor = CCloudColors.OnDarkPrimary,
                            cursorColor = CCloudColors.AccentRed
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = { Text("نام انگلیسی") },
                        placeholder = { Text("e.g. Spider-Man") },
                        textStyle = CCloudTypography.BodyMedium.copy(color = CCloudColors.OnDarkPrimary),
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = CCloudColors.AccentRed,
                            unfocusedBorderColor = CCloudColors.GlassBorder,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            focusedTextColor = CCloudColors.OnDarkPrimary,
                            unfocusedTextColor = CCloudColors.OnDarkPrimary,
                            cursorColor = CCloudColors.AccentRed
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(
                        text = if (existing == null) {
                            "نام‌ها از کاتالوگ پر شده‌اند؛ در صورت نیاز اصلاح کنید. همانی نمایش داده می‌شود که در تنظیمات انتخاب کرده‌اید."
                        } else {
                            "هر دو نام را می‌توانید پر کنید؛ همانی نمایش داده می‌شود که در تنظیمات انتخاب کرده‌اید."
                        },
                        style = CCloudTypography.BodySmall,
                        color = CCloudColors.OnDarkSecondary,
                        modifier = Modifier.padding(top = 2.dp)
                    )

                    if (existing != null) {
                        TvTextButton(onClick = onRemove) {
                            Text("حذف این نام", color = CCloudColors.AccentRed)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TvTextButton(
                onClick = {
                    val entry = target
                    if (entry != null) {
                        onSave(entry.id, entry.type, entry.original, nameFa, nameEn)
                    }
                },
                enabled = picked != null && (nameFa.isNotBlank() || nameEn.isNotBlank())
            ) {
                Text("ذخیره", color = CCloudColors.AccentRed)
            }
        },
        dismissButton = {
            TvTextButton(onClick = { if (picked == null || existing != null) onDismiss() else target = null }) {
                Text(if (picked == null) "انصراف" else "انتخاب عنوان دیگر", color = CCloudColors.OnDarkSecondary)
            }
        }
    )
}
